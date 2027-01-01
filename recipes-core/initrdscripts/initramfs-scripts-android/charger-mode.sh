#!/bin/sh
# Charge-only mode for the initramfs.
#
# When a charger switches a powered-off watch on, do not start AsteroidOS:
# stay in the initramfs, show the battery level (charger-face: the battery
# ring of the watchfaces with the level in the middle), dim the display after
# a while and charge. The picture moves every 30 s against burn-in.
#
#   charger-mode --detect     exit status 0 if this boot is a charger boot
#   charger-mode --supported  exit status 0 if the mode is enabled
#   charger-mode              run the mode; restarts the watch into the system
#                             when the power key is held, powers it off when
#                             the charger is removed
#   charger-mode --failed     the same after a failed boot, so that a damaged
#                             root file system does not end in a boot loop
#
# Everything it needs is in the initramfs.
#
# To enable it for a watch, set CHARGER_MODE = "1" in its machine
# configuration. Battery, charger, power key and brightness are found in
# sysfs. What does not fit can be set in /etc/charger-mode.conf, which the
# machine's bbappend installs into the initramfs:
#   CHARGER_CMDLINE   words of /proc/cmdline or /proc/bootconfig that mark a
#                     charger boot ("androidboot.mode=charger")
#   CHARGER_PON       text in the kernel log that marks a power-on by the
#                     charger, for bootloaders that do not pass a mode
#   CHARGER_BATTERY   power_supply directory of the battery
#   CHARGER_INPUT     power_supply directory of the charger input
#   CHARGER_KEY_DEV   input devices with the power key
#   CHARGER_KEY_CODE  key that starts the system (116, KEY_POWER)
#   CHARGER_HOLD      seconds to hold it (2)
#   CHARGER_GONE      seconds without a charger before powering off (5), so
#                     that a bad contact does not switch the watch off
#   CHARGER_SCREEN    seconds at full brightness, before dimming (10)
#   CHARGER_SHIFT     seconds between two positions of the picture (30)
#   CHARGER_BACKLIGHT brightness file
#   CHARGER_LEVEL     full brightness (40 % of the maximum)
#   CHARGER_DIM       brightness after dimming (28 %, as the always-on
#                     display); 0 switches the display off instead
#   charger_setup     shell function, run once at the start
#
# For tests, asteroid.charger=1 on the kernel command line forces the mode
# and asteroid.charger.timeout=N reboots after N seconds in it. CHARGER_CONF
# names another configuration, CHARGER_ROOT a directory with stand-ins for
# /sys, /proc and /dev.

CONF=${CHARGER_CONF:-/etc/charger-mode.conf}
[ -r "$CONF" ] || exit 1

ROOT=$CHARGER_ROOT
CHARGER_CMDLINE="androidboot.mode=charger"
CHARGER_PON=
CHARGER_BATTERY=
CHARGER_INPUT=
CHARGER_KEY_DEV=
CHARGER_KEY_CODE=116
CHARGER_HOLD=2
CHARGER_GONE=5
CHARGER_SCREEN=10
CHARGER_SHIFT=30
CHARGER_BACKLIGHT=
CHARGER_LEVEL=
CHARGER_DIM=

power_off() {
    sync
    # Not every busybox has poweroff; the kernel can always do it.
    command -v poweroff > /dev/null && poweroff -f
    echo o > /proc/sysrq-trigger
    sleep 10
}

# A restart is not a power-on by the charger, so this starts the system, and
# with a clean boot.
restart() {
    sync
    reboot -f
    echo b > /proc/sysrq-trigger
    sleep 10
}

. "$CONF"

[ "$1" = --supported ] && exit 0

# Bootconfig lines look like: androidboot.mode = "charger"
boot_words() {
    cat "$ROOT/proc/cmdline"
    [ -r "$ROOT/proc/bootconfig" ] && sed 's/ = /=/; s/"//g' "$ROOT/proc/bootconfig"
}

if [ "$1" = --detect ]; then
    for word in $(boot_words); do
        for mark in asteroid.charger=1 $CHARGER_CMDLINE; do
            [ "$word" = "$mark" ] && exit 0
        done
    done
    [ -n "$CHARGER_PON" ] && dmesg | grep -qF "$CHARGER_PON" && exit 0
    exit 1
fi

FAILED=
[ "$1" = --failed ] && FAILED=1

info() {
    # Not every kernel has ttyprintk; kmsg always reaches the kernel log.
    echo "charger-mode: $*" > "$ROOT/dev/kmsg"
}

uptime_s() { cut -d. -f1 /proc/uptime; }

### Finding the hardware ###

value() { cat "$1" 2>/dev/null; }

find_battery() {
    for d in "$ROOT"/sys/class/power_supply/*; do
        [ "$(value "$d/type")" = Battery ] && [ -r "$d/capacity" ] && echo "$d" && return
    done
}

# 32 or 64: what the kernel's input interface looks like to this userspace,
# which may be 32-bit on a 64-bit kernel. Byte 4 of an ELF file is its class.
user_bits() {
    [ "$(dd if=/proc/self/exe bs=1 skip=4 count=1 2>/dev/null | hexdump -v -e '1/1 "%u"')" = 2 ] &&
        echo 64 || echo 32
}

# Input devices that report the key. /proc/bus/input/devices lists the keys
# as a bit map in hexadecimal words, the lowest one last.
find_key_devs() {
    awk -v bits="$BITS" -v key="$CHARGER_KEY_CODE" -v dev="$ROOT/dev/input/" '
        /^N:/ { event = "" }
        /^H:/ { if (match($0, /event[0-9]+/)) event = substr($0, RSTART, RLENGTH) }
        /^B: KEY=/ {
            sub(/^B: KEY=/, "")
            n = split($0, word, " ")
            w = word[n - int(key / bits)]
            digit = substr(w, length(w) - int((key % bits) / 4), 1)
            if (digit == "" || event == "") next
            v = index("0123456789abcdef", digit) - 1
            for (i = 0; i < key % 4; i++) v = int(v / 2)
            if (v % 2) print dev event
        }' "$ROOT/proc/bus/input/devices"
}

find_backlight() {
    for f in "$ROOT"/sys/class/backlight/*/brightness "$ROOT"/sys/class/leds/lcd-backlight*/brightness; do
        [ -w "$f" ] && echo "$f" && return
    done
}

charger_connected() {
    if [ -n "$CHARGER_INPUT" ]; then
        # "present" first: some drivers report "online" as 0 on the USB port
        # of a computer and until they have detected the charger type.
        for f in "$CHARGER_INPUT/present" "$CHARGER_INPUT/online"; do
            [ -r "$f" ] && { [ "$(value "$f")" != 0 ]; return; }
        done
    fi
    [ "$(value "$CHARGER_BATTERY/status")" = Charging ] && return 0
    known=
    for d in "$ROOT"/sys/class/power_supply/*; do
        case "$(value "$d/type")" in Battery | BMS | "") continue ;; esac
        for f in "$d/present" "$d/online"; do
            v=$(value "$f")
            [ -n "$v" ] && known=1
            [ "${v:-0}" != 0 ] && return 0
        done
    done
    # Without any charger input to look at, go by the battery.
    [ -z "$known" ] && [ "$(value "$CHARGER_BATTERY/status")" != Discharging ]
}

if [ -n "$FAILED" ]; then
    info "boot failed, staying in charge-only mode"
else
    info "charger boot, starting charge-only mode"
fi

timeout=$(boot_words | sed -n 's/.*asteroid\.charger\.timeout=\([0-9]*\).*/\1/p')
watchdog=
if [ -n "$timeout" ]; then
    info "rebooting in $timeout s (asteroid.charger.timeout)"
    ( sleep "$timeout"; echo b > /proc/sysrq-trigger ) &
    watchdog=$!
fi

command -v charger_setup > /dev/null && charger_setup

BITS=$(user_bits)
# Drivers may still be starting.
i=0
while [ $i -lt 5 ]; do
    [ -n "$CHARGER_BATTERY" ] || CHARGER_BATTERY=$(find_battery)
    [ -n "$CHARGER_KEY_DEV" ] || CHARGER_KEY_DEV=$(find_key_devs)
    [ -n "$CHARGER_BATTERY" ] && [ -n "$CHARGER_KEY_DEV" ] && break
    sleep 1
    i=$((i + 1))
done
[ -n "$CHARGER_BACKLIGHT" ] || CHARGER_BACKLIGHT=$(find_backlight)
if [ -n "$CHARGER_BACKLIGHT" ]; then
    max=$(value "${CHARGER_BACKLIGHT%/*}/max_brightness")
    : "${CHARGER_LEVEL:=$((${max:-255} * 40 / 100 + 1))}" "${CHARGER_DIM:=$((${max:-255} * 28 / 100 + 1))}"
fi
info "battery ${CHARGER_BATTERY:-none}, charger ${CHARGER_INPUT:-any}," \
    "power key" ${CHARGER_KEY_DEV:-none}, \
    "brightness ${CHARGER_BACKLIGHT:-none} ${CHARGER_LEVEL:+$CHARGER_LEVEL/$CHARGER_DIM}"

### Display ###

rotation=0
[ -r /etc/rotation ] && read rotation < /etc/rotation
position=0
drawn_at=0
face=

draw() {
    level=$(value "$CHARGER_BATTERY/capacity")
    if [ -n "$FAILED" ]; then
        state=failed
    else
        case "$(value "$CHARGER_BATTERY/status")" in
            Full) state=full ;;
            Charging) state=charging ;;
            *) state=battery ;;
        esac
    fi
    if [ -n "$face" ]; then
        echo "$state ${level:-0} $position" >&6
    elif [ -p /run/psplash_fifo ]; then
        [ "$state" = failed ] && text="Start failed" || text=Charging
        echo "MSG $text ${level}%" > /run/psplash_fifo
    fi
    drawn_at=$(uptime_s)
}

backlight() {
    [ -w "$CHARGER_BACKLIGHT" ] && echo "$1" > "$CHARGER_BACKLIGHT"
}

# $1: on, dim or off. Blanking drops the picture, so draw it again after
# switching the display on.
display=
screen() {
    was=$display
    display=$1
    [ "$display" = dim ] && [ "${CHARGER_DIM:-0}" = 0 ] && display=off
    if [ "$display" = off ]; then
        { echo 1 > "$ROOT/sys/class/graphics/fb0/blank"; } 2>/dev/null
    else
        if [ -z "$was" ] || [ "$was" = off ]; then
            { echo 0 > "$ROOT/sys/class/graphics/fb0/blank"; } 2>/dev/null
            draw
        fi
        [ "$display" = on ] && backlight "$CHARGER_LEVEL" || backlight "$CHARGER_DIM"
    fi
    info "display $display"
}

# Start charger-face before stopping the splash, which would draw over it:
# some drivers (Qualcomm mdss) turn the panel off when the last user closes
# the framebuffer. Without a framebuffer the splash shows the level.
if [ -e "$ROOT/dev/fb0" ] && command -v charger-face > /dev/null; then
    # Keep charging without a picture if charger-face should die.
    trap '' PIPE
    rm -f /run/charger-face
    mkfifo /run/charger-face
    charger-face -a "$rotation" < /run/charger-face 2> "$ROOT/dev/kmsg" &
    face=$!
    exec 6> /run/charger-face
    sleep 1
    for pid in $(pidof psplash); do kill $pid; done
fi

### Power key ###

# Events as "seconds microseconds type code value", one per line. The size of
# struct input_event depends on the size of a long. dd reads exactly one
# event per read(), leaving the rest queued; hexdump alone reads ahead and
# buffers its output, which loses or delays events.
if [ "$BITS" = 64 ]; then
    size=24
    fmt='1/8 "%u " 1/8 "%u " 1/2 "%u " 1/2 "%u " 1/4 "%d\n"'
else
    size=16
    fmt='1/4 "%u " 1/4 "%u " 1/2 "%u " 1/2 "%u " 1/4 "%d\n"'
fi
rm -f /run/charger-keys
mkfifo /run/charger-keys
exec 3<> /run/charger-keys
readers=
for dev in $CHARGER_KEY_DEV; do
    while :; do
        event=$(dd bs=$size count=1 2>/dev/null | hexdump -v -e "$fmt")
        [ -n "$event" ] || break
        echo "$event"
    done < "$dev" > /run/charger-keys &
    readers="$readers $!"
done

start_system() {
    info "power key held, restarting into the system"
    [ -n "$watchdog" ] && kill $watchdog 2>/dev/null
    restart
    exit 1
}

battery_now() {
    value "$CHARGER_BATTERY/capacity"
    value "$CHARGER_BATTERY/status"
}

screen on
on_until=$(($(uptime_s) + CHARGER_SCREEN))
shown=$(battery_now)
pressed=
gone_since=

while :; do
    now=$(uptime_s)
    if charger_connected; then
        gone_since=
    elif [ -z "$gone_since" ]; then
        gone_since=$now
    elif [ $((now - gone_since)) -ge "$CHARGER_GONE" ]; then
        info "charger removed, powering off"
        power_off
        exit 1
    fi

    [ -n "$pressed" ] && [ $((now - pressed)) -ge "$CHARGER_HOLD" ] && start_system
    if [ "$display" = on ] && [ "$now" -ge "$on_until" ] && [ -z "$pressed" ]; then
        screen dim
    fi
    # Drawing takes a while, so only do it when something changes.
    if [ "$display" != off ]; then
        if [ $((now - drawn_at)) -ge "$CHARGER_SHIFT" ]; then
            position=$((position + 1))
            shown=$(battery_now)
            draw
        elif [ "$(battery_now)" != "$shown" ]; then
            shown=$(battery_now)
            draw
        fi
    fi

    # Wait for a key event, more briefly while the key is down.
    wait_s=2
    [ -n "$pressed" ] && wait_s=1
    read -t $wait_s sec usec type code val <&3 || continue
    [ "$type" = 1 ] && [ "$code" = "$CHARGER_KEY_CODE" ] || continue
    if [ "$val" = 1 ]; then
        pressed=$(uptime_s)
        press_ms=$((sec * 1000 + usec / 1000))
        shown=$(battery_now)
        [ "$display" = on ] || screen on
        on_until=$((pressed + CHARGER_SCREEN))
    elif [ "$val" = 0 ] && [ -n "$pressed" ]; then
        # Released before the loop looked: the events carry the exact times.
        [ $((sec * 1000 + usec / 1000 - press_ms)) -ge $((CHARGER_HOLD * 1000)) ] && start_system
        pressed=
    fi
done
