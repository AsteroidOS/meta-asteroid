DESCRIPTION = "Provides the device specific configuration files used by bluez5."
SRC_URI = "file://device.conf"
LICENSE = "LGPL-2.1-or-later"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/LGPL-2.1-or-later;md5=2a4f4fd2128ea2f65047ee63fbca9f68"
S = "${UNPACKDIR}"

PACKAGE_ARCH = "${MACHINE_ARCH}"

do_install() {
    install -d ${D}${sysconfdir}/bluetooth/
    install -m 0644 ${UNPACKDIR}/device.conf ${D}${sysconfdir}/bluetooth/
}
