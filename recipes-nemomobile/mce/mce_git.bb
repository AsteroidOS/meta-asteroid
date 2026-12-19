SUMMARY = "Nemomobile's MCE."
HOMEPAGE = "https://github.com/sailfishos/mce"
LICENSE = "LGPL-2.1-or-later"
LIC_FILES_CHKSUM = "file://COPYING;md5=4fbd65380cdd255951079008b364516c"

SRC_URI = "gitsm://github.com/sailfishos/mce.git;protocol=https;branch=master \
    file://0001-Double-tap-emulation-Adapts-the-state-machine-to-a-s.patch \
    file://0002-tilt-to-wake-Wake-screen-when-wrist-gesture-arrives.patch \
    file://0003-inactivity-Allow-activities-in-lockscreen-mode.-aste.patch \
    file://0004-Ambient-mode-Adapt-low-power-mode-to-allow-for-actua.patch \
    file://0005-Ambient-Mode-Wait-for-compositor-when-sending-enable.patch \
    file://0006-Ambient-Mode-Exit-ambient-mode-when-touch-is-detecte.patch \
    file://0007-powerkey-Also-suspend-on-palm-reports.patch \
    file://0008-display-Make-the-always-on-brightness-a-setting.patch \
    file://builtin-gconf.values \
    file://mce.service"
SRCREV = "51135ea73ae162ec7708415801505e10a6f3fe5f"
PR = "r2"
PV = "+git${SRCPV}"

PACKAGE_ARCH = "${MACHINE_ARCH}"

inherit pkgconfig

# As in SailfishOS release builds: developer lines need notice verbosity.
EXTRA_OEMAKE += "ENABLE_DEVEL_LOGGING=n"

DEPENDS += "glib-2.0 libdsme libiphb systemd dbus-glib dbus libngf usb-moded"

do_install() {
    oe_runmake install _UNITDIR=${systemd_system_unitdir} DESTDIR=${D}
    install -d ${D}${systemd_system_unitdir}
    install -m 0644 ${UNPACKDIR}/mce.service ${D}${systemd_system_unitdir}
    rm -r ${D}/var/run/

    install -d ${D}${localstatedir}/lib/mce/
    install -m 0644 ${UNPACKDIR}/builtin-gconf.values ${D}${localstatedir}/lib/mce/
}

FILES:${PN} += " /run/mce ${systemd_system_unitdir} /var/lib/mce"
FILES:${PN}-dbg += "/usr/lib/mce/modules/.debug"
