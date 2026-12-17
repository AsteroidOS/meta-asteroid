SUMMARY = "This is a daemon which can hanlde setting different usb profiles with gadget drivers"
HOMEPAGE = "https://github.com/philippedeswert/usb-moded"
LICENSE = "LGPL-2.1-or-later"
LIC_FILES_CHKSUM = "file://LICENSE;md5=5f30f0716dfdd0d91eb439ebec522ec2"

SRC_URI = "gitsm://github.com/sailfishos/usb-moded.git;protocol=https;branch=master \
           file://0001-Correct-rndis-configfs-function-name.patch \
           file://0003-usb-moded-Return-success-when-already-mounted.patch \
           file://0004-usb-moded-Move-ifconfig-to-ip.patch \
           file://0006-android-Try-proc-bootconfig-for-serialno-before-fall.patch \
           file://0007-Keep-the-udev-watch-when-a-message-does-not-pass-the.patch \
           file://0008-Wait-longer-for-the-network-interface-of-a-network-m.patch \
           file://0009-android-Use-the-last-androidboot.serialno-on-the-comman.patch \
           file://0010-udev-Let-android_usb-tracking-only-report-a-connecti.patch \
           file://0011-appsync-Wait-for-pre-enumeration-units-to-be-up-not-.patch \
           file://0012-network-Drop-the-IPv4-address-when-a-network-mode-e.patch \
           file://usb-moded.service \
           file://usb-moded-gadget.service \
           file://asteroid-defaults.ini \
           file://50-usb-moded.conf \
           file://usb-moded-adbd.service \
           file://adbd-prepare.service \
           file://usb-moded-select \
           file://android \
           file://configfs \
           file://com.meego.usb_moded.service \
           file://udhcp-daemon.service \
           file://usb-moded \
           file://init_ffs \
           file://init_gfs"
SRCREV = "4b7da5afee06332ac175a5b2772a55e416756f74"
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
    # The configuration for both USB gadget stacks. usb-moded-select picks one at boot and
    # links it into /run/usb-moded; /etc/usb-moded points there.
    A=${D}/usr/share/usb-moded/asteroid
    for stack in android configfs; do
        install -d $A/$stack/dyn-modes $A/$stack/run
        install -m 644 ${UNPACKDIR}/$stack/dyn-modes/*.ini $A/$stack/dyn-modes/
        install -m 644 ${UNPACKDIR}/$stack/run/*.ini $A/$stack/run/
        install -m 644 ${UNPACKDIR}/$stack/stack.ini $A/$stack/stack.ini
    done
    install -d $A/common/run
    install -m 644 ${UNPACKDIR}/usb-moded/run/adb-prepare-developer.ini ${UNPACKDIR}/usb-moded/run/udhcpd-developer-mode.ini $A/common/run/

    install -d ${D}/etc/usb-moded
    # Defaults live outside usb-moded.ini: usb-moded deletes that file after migrating it.
    install -m 644 ${UNPACKDIR}/asteroid-defaults.ini ${D}/etc/usb-moded/10-asteroid-defaults.ini
    # Real directories, so a package upgrade from the old layout works; each file links to
    # what usb-moded-select put in /run (a mode the watch lacks stays a dangling link).
    install -d ${D}/etc/usb-moded/dyn-modes ${D}/etc/usb-moded/run
    for f in adb_mode developer_mode; do
        ln -s /run/usb-moded/dyn-modes/$f.ini ${D}/etc/usb-moded/dyn-modes/$f.ini
    done
    install -m 644 ${UNPACKDIR}/usb-moded/run/adb-prepare.ini ${D}/etc/usb-moded/run/
    for f in adb-prepare-developer udhcpd-developer-mode adb-startserver adb-startserver-developer; do
        ln -s /run/usb-moded/run/$f.ini ${D}/etc/usb-moded/run/$f.ini
    done
    ln -s /run/usb-moded/20-asteroid-stack.ini ${D}/etc/usb-moded/20-asteroid-stack.ini
    # Read by tools that need to know usb-moded owns the gadget, and which stack it found.
    ln -s /run/usb-moded/asteroid-usb.conf ${D}/etc/usb-moded/asteroid-usb.conf

    touch ${D}/etc/modprobe.d/g_ether.conf
    touch ${D}/etc/udhcpd.conf

    install -d ${D}${systemd_system_unitdir}/multi-user.target.wants/
    install -m 644 -D ${UNPACKDIR}/usb-moded.service ${D}${systemd_system_unitdir}/usb-moded.service
    ln -s ../usb-moded.service ${D}${systemd_system_unitdir}/multi-user.target.wants/usb-moded.service
    # Finds the stack and prepares the gadget, before adbd and usb-moded.
    install -m 644 ${UNPACKDIR}/usb-moded-gadget.service ${D}${systemd_system_unitdir}/
    install -d ${D}${systemd_system_unitdir}/sysinit.target.wants/
    ln -s ../usb-moded-gadget.service ${D}${systemd_system_unitdir}/sysinit.target.wants/usb-moded-gadget.service
    install -m 644 -D ${UNPACKDIR}/udhcp-daemon.service ${D}${systemd_system_unitdir}/udhcp-daemon.service

    install -d ${D}/usr/share/dbus-1/services/
    install -m 644 -D ${UNPACKDIR}/com.meego.usb_moded.service ${D}/usr/share/dbus-1/services/com.meego.usb_moded.service

    install -m 644 -D systemd/usb-moded.conf ${D}/etc/tmpfiles.d/usb-moded.conf

    install -m 755 -D systemd/adbd-functionfs.sh ${D}/usr/sbin/adbd-functionfs.sh
    install -m 644 ${UNPACKDIR}/adbd-prepare.service ${D}${systemd_system_unitdir}/adbd-prepare.service
    install -m 644 ${UNPACKDIR}/usb-moded-adbd.service ${D}${systemd_system_unitdir}/
    install -d ${D}${systemd_system_unitdir}/android-tools-adbd.service.d
    install -m 644 ${UNPACKDIR}/50-usb-moded.conf ${D}${systemd_system_unitdir}/android-tools-adbd.service.d/

    install -d ${D}/usr/bin/
    install -m 755 ${UNPACKDIR}/init_ffs ${D}/usr/bin/init_ffs
    install -m 755 ${UNPACKDIR}/init_gfs ${D}/usr/bin/init_gfs
    install -m 755 ${UNPACKDIR}/usb-moded-select ${D}/usr/bin/usb-moded-select

    install -d ${D}/var/lib/misc/
    touch ${D}/var/lib/misc/udhcpd.leases

    touch ${D}/etc/usb-debugging-enabled
}

FILES:${PN} += " ${systemd_system_unitdir} /usr/share/dbus-1/services/ /var/lib/misc/udhcpd.leases"

INSANE_SKIP:${PN} = "ldflags"
INSANE_SKIP:${PN}-dbg += "buildpaths"
