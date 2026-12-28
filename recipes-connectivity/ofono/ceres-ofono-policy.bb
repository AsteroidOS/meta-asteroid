SUMMARY = "Allow ceres to enumerate oFono modems and read modem properties"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

SRC_URI = "file://ceres-ofono.conf"

inherit allarch

do_install() {
    install -Dm0644 ${UNPACKDIR}/ceres-ofono.conf \
        ${D}${sysconfdir}/dbus-1/system.d/ceres-ofono.conf
}
