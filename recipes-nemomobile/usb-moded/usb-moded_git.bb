SUMMARY = "This is a daemon which can hanlde setting different usb profiles with gadget drivers"
HOMEPAGE = "https://github.com/philippedeswert/usb-moded"
LICENSE = "LGPL-2.1-or-later"
LIC_FILES_CHKSUM = "file://LICENSE;md5=5f30f0716dfdd0d91eb439ebec522ec2"

SRC_URI = "gitsm://github.com/sailfishos/usb-moded.git;protocol=https;branch=master \
           file://0001-Correct-rndis-configfs-function-name.patch \
           file://0003-usb-moded-Return-success-when-already-mounted.patch \
           file://0004-usb-moded-Move-ifconfig-to-ip.patch \
           file://usb-moded.service \
           file://usb-moded-configfs.service \
           file://com.meego.usb_moded.service \
           file://udhcp-daemon.service \
           file://usb-moded \
           file://init_ffs \
           file://init_gfs"
SRCREV = "4b7da5afee06332ac175a5b2772a55e416756f74"

# USB gadget stack this machine's kernel exposes:
#   "android"  - legacy /sys/class/android_usb/android0 (default; the Android
#                container's gadget driver on almost every hybris watch).
#                usb-moded uses its sysfs branch; init_ffs sets the strings.
#   "configfs" - mainline / GKI kernels with only the configfs gadget
#                framework. usb-moded uses its configfs branch; init_gfs stages
#                the g1 skeleton (usb-moded's configfs_probe() needs it to
#                already exist) and adb_mode uses the ffs.adb function name.
# The default reproduces the pre-existing android output byte-for-byte; machines
# with a configfs-only kernel set USB_MODED_STACK = "configfs" in their .conf.
USB_MODED_STACK ?= "android"
USB_MODED_SERVICE = "${@'usb-moded-configfs.service' if d.getVar('USB_MODED_STACK') == 'configfs' else 'usb-moded.service'}"
PR = "r1"
PV = "+git${SRCPV}"

inherit autotools pkgconfig

B = "${S}"
EXTRA_OECONF = "--enable-systemd --enable-debug --enable-app-sync --enable-connman"
DEPENDS += "dbus dbus-glib glib-2.0 udev kmod systemd libdsme"

do_configure:prepend() {
    sed -i "s@systemd-daemon@systemd@" configure.ac
    sed -i "s@shell@ceres@g" systemd/adbd-functionfs.sh
    sed -i "s@adbd.service@android-tools-adbd.service@" ${S}/systemd/adbd-prepare.service
    sed -i "s@umount adb@umount /dev/usb-ffs/adb@" ${S}/systemd/adbd-prepare.service
}

do_install:append() {
    install -m 644 -D src/usb_moded-dbus.h ${D}/usr/include/usb-moded/usb_moded-dbus.h
    install -m 644 -D src/usb_moded-modes.h ${D}/usr/include/usb-moded/usb_moded-modes.h
    install -m 644 -D src/usb_moded-appsync-dbus.h ${D}/usr/include/usb-moded/usb_moded-appsync-dbus.h
    install -m 644 -D src/com.meego.usb_moded.xml ${D}/usr/include/usb-moded/com.meego.usb_moded.xml
    install -m 644 -D usb_moded.pc ${D}/usr/lib/pkgconfig/usb_moded.pc
    install -m 644 -D debian/manpage.1 ${D}/usr/share/man/man1/usb-moded.1
    install -m 644 -D debian/usb_moded.conf ${D}/etc/dbus-1/system.d/usb_moded.conf
    install -d ${D}/etc/modprobe.d
    echo "options g_file_storage stall=0 removable=1" > ${D}/etc/modprobe.d/usb_moded.conf
    install -d ${D}/etc/usb-moded
    install -d ${D}/etc/usb-moded/run
    install -d ${D}/etc/usb-moded/dyn-modes
    install -m 644 -D ${UNPACKDIR}/usb-moded/usb-moded.ini ${D}/etc/usb-moded/usb-moded.ini
    install -m 644 -D ${UNPACKDIR}/usb-moded/run/* ${D}/etc/usb-moded/run/
    install -m 644 -D ${UNPACKDIR}/usb-moded/dyn-modes/* ${D}/etc/usb-moded/dyn-modes/

    touch ${D}/etc/modprobe.d/g_ether.conf
    touch ${D}/etc/udhcpd.conf

    install -d ${D}${systemd_system_unitdir}/multi-user.target.wants/
    install -m 644 -D ${UNPACKDIR}/${USB_MODED_SERVICE} ${D}${systemd_system_unitdir}/usb-moded.service
    ln -s ../usb-moded.service ${D}${systemd_system_unitdir}/multi-user.target.wants/usb-moded.service
    install -m 644 -D ${UNPACKDIR}/udhcp-daemon.service ${D}${systemd_system_unitdir}/udhcp-daemon.service

    install -d ${D}/usr/share/dbus-1/services/
    install -m 644 -D ${UNPACKDIR}/com.meego.usb_moded.service ${D}/usr/share/dbus-1/services/com.meego.usb_moded.service

    install -m 644 -D systemd/usb-moded.conf ${D}/etc/tmpfiles.d/usb-moded.conf

    install -m 755 -D systemd/adbd-functionfs.sh ${D}/usr/sbin/adbd-functionfs.sh
    install -m 644 -D systemd/adbd-prepare.service ${D}${systemd_system_unitdir}/adbd-prepare.service

    install -d ${D}/usr/bin/
    install -m 755 ${UNPACKDIR}/init_ffs ${D}/usr/bin/init_ffs
    install -m 755 ${UNPACKDIR}/init_gfs ${D}/usr/bin/init_gfs

    install -d ${D}/var/lib/misc/
    touch ${D}/var/lib/misc/udhcpd.leases

    touch ${D}/etc/usb-debugging-enabled

    # On configfs-only kernels, adb is a FunctionFS function that must be named
    # ffs.adb (not "adb") -- swap in the configfs adb_mode. developer_mode is
    # unchanged: usb-moded's configfs_map_function() maps "rndis" -> rndis.rndis.
    if [ "${USB_MODED_STACK}" = "configfs" ]; then
        install -m 644 ${UNPACKDIR}/usb-moded/dyn-modes-configfs/adb_mode.ini \
            ${D}/etc/usb-moded/dyn-modes/adb_mode.ini
    fi
}

FILES:${PN} += " ${systemd_system_unitdir} /usr/share/dbus-1/services/ /var/lib/misc/udhcpd.leases"

INSANE_SKIP:${PN} = "ldflags"
INSANE_SKIP:${PN}-dbg += "buildpaths"
