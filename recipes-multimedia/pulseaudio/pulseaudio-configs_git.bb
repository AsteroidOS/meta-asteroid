DESCRIPTION = "Provides the device specific configuration files used by pulseaudio."
SRC_URI = "file://droid-card.pa"
LICENSE = "LGPL-2.1-or-later"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/LGPL-2.1-or-later;md5=2a4f4fd2128ea2f65047ee63fbca9f68"
S = "${UNPACKDIR}"

PACKAGE_ARCH = "${MACHINE_ARCH}"

do_install() {
    install -d ${D}${sysconfdir}/pulse/default.pa.d/
    install -m 0644 ${UNPACKDIR}/droid-card.pa ${D}${sysconfdir}/pulse/default.pa.d/
}

RDEPENDS:${PN}:append:hybris-machine = " pulseaudio-modules-droid-jb2q "
