#! /bin/sh
# Unified AsteroidOS initramfs init.
#
# All device variation is expressed through /machine.conf variables and two
# optional hook scripts -- this file is identical on every watch:
#
#   /init.early    runs right after /dev is up, BEFORE any block-device or USB
#                  access (vendor module loading, SoC USB gating, ...).
#   /init.machine  runs after the rootfs is mounted, before switch_root
#                  (persist/nvdata mounts, wifi MAC seeding, extra binds).
#
# USB debug/recovery gadget bring-up lives in /usb-gadget.sh, which picks the
# right gadget backend at runtime from the kernel's virtual filesystems.

. /machine.conf
. /usb-gadget.sh

# ---- logging -------------------------------------------------------------
# /dev/ttyprintk is absent when CONFIG_TTY_PRINTK=n (e.g. GKI kernels); fall
# back to the printk ring buffer so info() is never a silent no-op.
if [ -c /dev/ttyprintk ]; then LOGDEV=/dev/ttyprintk; else LOGDEV=/dev/kmsg; fi
info() { echo "init: $1" > "$LOGDEV" 2>/dev/null; }
fail() {
    info "FAILED: $1"
    info "Waiting 15s before rebooting ..."
    sleep 15; reboot
}

setup_devtmpfs() {
    mount -t devtmpfs -o mode=0755,nr_inodes=0 devtmpfs "$1/dev"
    mkdir "$1/dev/pts"; mount -t devpts none "$1/dev/pts/"
    test -c "$1/dev/fd"     || ln -sf /proc/self/fd "$1/dev/fd"
    test -c "$1/dev/stdin"  || ln -sf fd/0 "$1/dev/stdin"
    test -c "$1/dev/stdout" || ln -sf fd/1 "$1/dev/stdout"
    test -c "$1/dev/stderr" || ln -sf fd/2 "$1/dev/stderr"
    test -c "$1/dev/socket" || mkdir -m 0755 "$1/dev/socket"
}

info "Mounting relevant filesystems ..."
mkdir -m 0755 /proc; mount -t proc proc /proc
mkdir -m 0755 /sys;  mount -t sysfs sys /sys
mkdir -p /dev;       setup_devtmpfs ""

# Cache cmdline now: the proc/sys move before switch_root frees /proc/cmdline.
CMDLINE=$(cat /proc/cmdline 2>/dev/null)

# ---- early machine hook (module loading, USB gating, ...) ----------------
[ -x /init.early ] && { info "Running /init.early"; /init.early > "$LOGDEV" 2>&1; }

# ---- debug-ramdisk: interactive debug access over USB --------------------
case "$CMDLINE" in
  *debug-ramdisk*)
    info "debug-ramdisk: bringing up USB debug access"
    usb_debug_start
    if [ "${debug_ramdisk_sticky:-0}" = "1" ]; then
        info "debug-ramdisk: staying in initramfs, not switching root"
        while true; do sleep 3600; done
    fi
    ;;
esac

# ---- splash --------------------------------------------------------------
rotation=0
[ -e /etc/rotation ] && read rotation < /etc/rotation
[ -x /usr/bin/msm-fb-refresher ] && /usr/bin/msm-fb-refresher
/usr/bin/psplash --angle "$rotation" --no-console-switch &

# ---- userdata / rootfs partition -----------------------------------------
# sdcard_partition may be a glob (e.g. mmcblk*p29 on kernels that enumerate
# mmcblk devices in a nondeterministic order); resolve it each iteration.
# Unquoted set-- expands the glob, or leaves it literal (-> -e false) if unmet.
info "Mounting sdcard..."
mkdir -m 0777 /sdcard /loop
# If the partition does not show up within 15 s the device is probably not
# enumerating its storage (seen on msm8226 mainline after warm reboots): bring
# up the USB debug gadget once so the kernel log can be read, keep waiting.
waited=0
while :; do
    set -- /dev/$sdcard_partition
    [ -e "$1" ] && break
    info "Waiting for $sdcard_partition..."; sleep 1
    waited=$((waited + 1))
    [ "$waited" -eq 15 ] && { info "Storage missing after 15 s: USB debug on"; usb_debug_start; USB_DEBUG_FALLBACK=1; }
done
# Storage showed up after all: hand a clean gadget to the rootfs' usb-moded.
[ "${USB_DEBUG_FALLBACK:-0}" = 1 ] && { info "Storage found, USB debug off"; usb_debug_stop; }
SDCARD_DEV="$1"
/sbin/fsck.ext4 -p "$SDCARD_DEV"
mount -t auto -o rw,noatime,nodiratime "$SDCARD_DEV" /sdcard \
    || fail "Failed to mount the sdcard. Cannot continue."

# ---- optional loop-mounted rootfs image ----------------------------------
info "Checking for a loop rootfs image on the sdcard..."
MEDIA=/sdcard/media
[ -d /sdcard/media/0 ]         && MEDIA=/sdcard/media/0
[ -e /sdcard/asteroidos.ext4 ] && MEDIA=/sdcard
BOOT_DIR=/sdcard
if [ -e "$MEDIA/asteroidos.ext4" ]; then
    /sbin/fsck.ext4 -p "$MEDIA/asteroidos.ext4"
    info "Rootfs image found at $MEDIA/asteroidos.ext4; mounting it ..."
    mount -o noatime,nodiratime,sync,rw,loop "$MEDIA/asteroidos.ext4" /loop \
        && BOOT_DIR=/loop
fi

# ---- optional read-only Android partitions -------------------------------
# Mount only what machine.conf actually declares (empty var => skipped).
mount_ro() { # $1=partition (bare mmcblkNpM or mapper/xxx)  $2=name
    [ -n "$1" ] || return 0
    info "Mounting $2..."
    mkdir -m 0777 "$BOOT_DIR/$2"
    mount -t auto -o ro "/dev/$1" "$BOOT_DIR/$2"
    mount --bind "$BOOT_DIR/$2" "/$2"
}
mount_ro "$system_partition"   system
mount_ro "$vendor_partition"   vendor
mount_ro "$firmware_partition" firmware

# ---- optional Android boot+system partition (hal-droid WearOS devices) ----
# Some devices keep the boot ramdisk and the /system tree on one partition.
# Mount it ro, bind ld.config.28.txt in for hal-droid's bionic linker, and
# surface its system/ subdir as /system. boot_mountpoint defaults to "boot"
# (rubyfish's rootfs fstab expects "android-root").
if [ -n "$boot_partition" ]; then
    bm=${boot_mountpoint:-boot}
    info "Mounting $bm (boot+system)..."
    mkdir -m 0777 "$BOOT_DIR/$bm"
    mount -t auto -o ro "/dev/$boot_partition" "$BOOT_DIR/$bm"
    mount --bind /ld.config.28.txt "$BOOT_DIR/$bm/system/etc/ld.config.28.txt"
    ln -s "/$bm/system" "$BOOT_DIR/system"
fi

# ---- recovery: rootfs not provisioned yet --------------------------------
# When the target rootfs has no AsteroidOS marker, come up in a USB mode so the
# user can push asteroidos.ext4. usb_debug_start is a no-op when the device has
# no usable gadget backend, so this is safe everywhere.
if [ ! -e "$BOOT_DIR/etc/asteroid/machine.conf" ]; then
    info "No provisioned rootfs found -- entering recovery"
    echo MSG "Push asteroidos.ext4 via USB" > /run/psplash_fifo 2>/dev/null
    usb_debug_start
fi

# ---- machine hook (extra mounts, wifi MAC, symlinks) ---------------------
if [ -x /init.machine ]; then
    info "Running /init.machine"
    /init.machine "$BOOT_DIR" > "$LOGDEV" 2>&1 || true
fi

# ---- hand over to systemd ------------------------------------------------
setup_devtmpfs "$BOOT_DIR"
info "Moving /proc and /sys ..."
umount -l /proc; umount -l /sys
mount -t proc proc "$BOOT_DIR/proc"
mount -t sysfs sys "$BOOT_DIR/sys"
mount -t tmpfs run "$BOOT_DIR/run"
echo FIFO "$BOOT_DIR/run" > /run/psplash_fifo
sleep 1   # give psplash time to recreate the FIFO

# Never exec switch_root into a rootfs with no systemd: a failed exec makes
# PID 1 exit and the kernel panics. Hold instead so adb/telnet stays usable.
if [ ! -x "$BOOT_DIR/lib/systemd/systemd" ]; then
    info "$BOOT_DIR/lib/systemd/systemd missing -- holding for USB debug"
    while true; do sleep 60; info "waiting (rootfs not switchable)"; done
fi

info "Switching to rootfs..."
exec switch_root -c "$LOGDEV" "$BOOT_DIR" /lib/systemd/systemd
