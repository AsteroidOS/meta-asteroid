#! /bin/sh
# Shared USB debug/recovery gadget bring-up for the AsteroidOS initramfs.
#
# The transport is auto-detected from the kernel's virtual filesystems, so a
# device normally needs NO usb configuration in machine.conf:
#   * /sys/class/android_usb/android0 present  -> legacy android_usb gadget
#     (old msm 3.x/4.x vendor kernels with CONFIG_USB_G_ANDROID)
#   * configfs usb_gadget available            -> modern configfs gadget
#     (WearOS 3100/4100 vendor kernels, GKI, mainline)
#
# Optional machine.conf knobs (all have sane defaults):
#   usb_debug_function  configfs function to expose: adb (default) | rndis.
#                       adb-vs-rndis is a policy choice, not a hardware
#                       property, so it cannot be auto-detected; only targets
#                       that debug over telnet instead of adb set it to rndis.
#   usb_manufacturer / usb_product   gadget identity strings.
#   udc_wait            seconds to wait for a UDC to appear (default 30).
#                       Harmless where the UDC is already present: the poll
#                       returns immediately. Only deferred-probe UDCs (e.g.
#                       dwc3 built as a module) ever actually wait.

_usb_serial() { sed 's/.*androidboot.serialno=//;s/ .*//' /proc/cmdline; }

# Bind gadget $1 (dir name under configfs/usb_gadget) to the first UDC.
_udc_bind() {
    i=0
    while [ "$i" -lt "${udc_wait:-30}" ]; do
        udc=$(cd /sys/class/udc 2>/dev/null && echo *)
        case "$udc" in '*'|''|.|..) udc= ;; esac
        [ -n "$udc" ] && break
        sleep 1; i=$((i + 1))
    done
    [ -n "$udc" ] && echo "${udc%% *}" > "/sys/kernel/config/usb_gadget/$1/UDC" 2>/dev/null
}

# Ensure configfs is mounted and libcomposite loaded; succeed iff usb_gadget/ exists.
_configfs_ready() {
    [ -d /sys/kernel/config/usb_gadget ] && return 0
    mkdir -p /sys/kernel/config
    mount -t configfs none /sys/kernel/config 2>/dev/null
    modprobe libcomposite 2>/dev/null
    [ -d /sys/kernel/config/usb_gadget ]
}

_start_android_usb() {
    [ -x /usr/bin/adbd ] || return 0
    mkdir -p /dev/usb-ffs/adb
    mount -t functionfs adb /dev/usb-ffs/adb
    a=/sys/class/android_usb/android0
    echo 0    > $a/enable
    echo 18d1 > $a/idVendor
    echo d002 > $a/idProduct
    echo adb  > $a/f_ffs/aliases
    echo ffs  > $a/functions
    echo "${usb_manufacturer:-AsteroidOS}" > $a/iManufacturer
    echo "${usb_product:-InitRamDisk}"     > $a/iProduct
    _usb_serial > $a/iSerial
    echo 1    > $a/enable
    /usr/bin/android-gadget-setup adb
    /usr/bin/adbd &
}

_start_configfs_adb() {
    [ -x /usr/bin/adbd ] || return 0
    # android-gadget-setup (configfs flavour) reads identity from this file.
    cat > /etc/android-gadget-setup.machine <<EOF
manufacturer="${usb_manufacturer:-AsteroidOS}"
model="${usb_product:-InitRamDisk}"
serial=$(_usb_serial)
EOF
    /usr/bin/android-gadget-setup adb   # creates gadget "adb" + mounts functionfs
    /usr/bin/adbd &
    _udc_bind adb
}

_start_configfs_rndis() {
    g=/sys/kernel/config/usb_gadget/g1
    mkdir -p $g/strings/0x409 $g/configs/c.1/strings/0x409 $g/functions/rndis.usb0
    echo 0x18D1 > $g/idVendor
    echo 0xD001 > $g/idProduct
    echo "$(_usb_serial)"                  > $g/strings/0x409/serialnumber
    echo "${usb_manufacturer:-AsteroidOS}" > $g/strings/0x409/manufacturer
    echo "${usb_product:-InitRamDisk}"     > $g/strings/0x409/product
    echo rndis > $g/configs/c.1/strings/0x409/configuration
    ln -s $g/functions/rndis.usb0 $g/configs/c.1
    _udc_bind g1
    ifconfig usb0 192.168.2.15          # host side: ifconfig <iface> 192.168.2.1
    telnetd -F -l /bin/sh &
}

# Auto-detect the transport and start the appropriate gadget. No-op on devices
# with neither an android_usb nor a configfs gadget backend.
usb_debug_start() {
    if [ -d /sys/class/android_usb/android0 ]; then
        _start_android_usb
    elif _configfs_ready; then
        case "${usb_debug_function:-adb}" in
            rndis) _start_configfs_rndis ;;
            *)     _start_configfs_adb ;;
        esac
    fi
}
