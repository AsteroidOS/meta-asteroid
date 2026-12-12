SUMMARY = "This is a daemon which can hanlde setting different usb profiles with gadget drivers"
HOMEPAGE = "https://github.com/philippedeswert/usb-moded"
LICENSE = "LGPL-2.1-or-later"
LIC_FILES_CHKSUM = "file://LICENSE;md5=5f30f0716dfdd0d91eb439ebec522ec2"

SRC_URI = "gitsm://github.com/sailfishos/usb-moded.git;protocol=https;branch=master \
           file://0003-usb-moded-Return-success-when-already-mounted.patch \
           file://0004-usb-moded-Move-ifconfig-to-ip.patch \
           file://0007-Keep-the-udev-watch-when-a-message-does-not-pass-the.patch \
           file://0008-Wait-longer-for-the-network-interface-of-a-network-m.patch \
           file://0009-android-Use-the-last-androidboot.serialno-on-the-comman.patch \
           file://0010-udev-Let-android_usb-tracking-only-report-a-connecti.patch \
           file://0011-appsync-Wait-for-pre-enumeration-units-to-be-up-not-.patch \
           file://0012-network-Drop-the-IPv4-address-when-a-network-mode-e.patch \
           file://usb-moded.service \
           file://asteroid-defaults.ini \
           file://50-usb-moded.conf \
           file://usb-moded-select \
           file://android \
           file://configfs \
           file://com.meego.usb_moded.service \
           file://udhcp-daemon.service \
           file://usb-moded"
SRCREV = "454cbddc6cbb7276a9090be2736ca90ca94aa75a"
PR = "r1"
PV = "+git${SRCPV}"

inherit autotools pkgconfig

B = "${S}"
EXTRA_OECONF = "--enable-systemd --enable-debug --enable-app-sync --enable-connman"
DEPENDS += "dbus dbus-glib glib-2.0 udev kmod systemd libdsme"

do_configure:prepend() {
    sed -i "s@systemd-daemon@systemd@" configure.ac
    sed -i "s@shell@ceres@g" systemd/adbd-functionfs.sh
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
    # The configuration for both USB gadget stacks. usb-moded-select copies what this watch
    # needs to /run/usb-moded at boot; /etc/usb-moded points there. A machine adds its own
    # settings as an ini file in conf.d.
    A=${D}/usr/share/usb-moded/asteroid
    for stack in android configfs; do
        install -d $A/$stack/dyn-modes
        install -m 644 ${UNPACKDIR}/$stack/dyn-modes/*.ini $A/$stack/dyn-modes/
        install -m 644 ${UNPACKDIR}/$stack/stack.ini $A/$stack/stack.ini
    done
    install -d $A/run $A/conf.d
    install -m 644 ${UNPACKDIR}/usb-moded/run/*.ini $A/run/
    install -m 644 ${UNPACKDIR}/asteroid-defaults.ini $A/conf.d/10-asteroid-defaults.ini
    ln -s /run/usb-moded ${D}/etc/usb-moded

    touch ${D}/etc/modprobe.d/g_ether.conf
    touch ${D}/etc/udhcpd.conf

    install -d ${D}${systemd_system_unitdir}/multi-user.target.wants/
    install -m 644 -D ${UNPACKDIR}/usb-moded.service ${D}${systemd_system_unitdir}/usb-moded.service
    ln -s ../usb-moded.service ${D}${systemd_system_unitdir}/multi-user.target.wants/usb-moded.service
    install -m 644 -D ${UNPACKDIR}/udhcp-daemon.service ${D}${systemd_system_unitdir}/udhcp-daemon.service

    install -d ${D}/usr/share/dbus-1/services/
    install -m 644 -D ${UNPACKDIR}/com.meego.usb_moded.service ${D}/usr/share/dbus-1/services/com.meego.usb_moded.service

    install -m 644 -D systemd/usb-moded.conf ${D}/etc/tmpfiles.d/usb-moded.conf

    install -m 755 -D systemd/adbd-functionfs.sh ${D}/usr/sbin/adbd-functionfs.sh
    install -d ${D}${systemd_system_unitdir}/android-tools-adbd.service.d
    install -m 644 ${UNPACKDIR}/50-usb-moded.conf ${D}${systemd_system_unitdir}/android-tools-adbd.service.d/

    install -d ${D}/usr/bin/
    install -m 755 ${UNPACKDIR}/usb-moded-select ${D}/usr/bin/usb-moded-select

    install -d ${D}/var/lib/misc/
    touch ${D}/var/lib/misc/udhcpd.leases

    touch ${D}/etc/usb-debugging-enabled
}

FILES:${PN} += " ${systemd_system_unitdir} /usr/share/dbus-1/services/ /var/lib/misc/udhcpd.leases"

# usb-moded starts adbd for adb_mode and developer_mode on every watch.
RDEPENDS:${PN} += "android-tools-adbd"

INSANE_SKIP:${PN} = "ldflags"
INSANE_SKIP:${PN}-dbg += "buildpaths"
