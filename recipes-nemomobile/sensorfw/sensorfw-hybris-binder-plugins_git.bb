SUMMARY = "Nemomobile's sensorfw hybris binder only plugins"
HOMEPAGE = "https://github.com/sailfishos/sensorfw"
PACKAGE_ARCH = "${MACHINE_ARCH}"

require sensorfw.inc

EXTRA_QMAKEVARS_PRE = "CONFIG+=hybris CONFIG+=binder"

do_install:append() {
    # Remove sensorfw core elements.
    find ${D} ! -name "usr" -type d -mindepth 1 -maxdepth 1 -exec rm -rf '{}' +
    find ${D}/usr ! -name "lib" -type d -mindepth 1 -maxdepth 1 -exec rm -rf '{}' +
    find ${D}/usr/lib ! -name "sensord-qt6" ! -name "libhybris*" -mindepth 1 -maxdepth 1 -exec rm -rf '{}' +
    find ${D}/usr/lib/sensord-qt6 ! -name "libhybris*" -mindepth 1 -maxdepth 1 -exec rm -rf '{}' +

    install -d ${D}${sysconfdir}/sensorfw/sensord.conf.d
    install -m 0644 ${S}/config/sensord-hybris.conf ${D}${sysconfdir}/sensorfw/sensord.conf.d/50-hybris.conf
}

DEPENDS += "sensorfw libhybris libgbinder glib-2.0 libglibutil"

FILES:${PN} += "/usr/lib/sensord-qt6/"
