SUMMARY = "Nemomobile's sensorfw"
HOMEPAGE = "https://github.com/sailfishos/sensorfw"

require sensorfw.inc

SRC_URI += "file://10-iio.conf"

# compasschain uses symbols of plugins sensord loads after it: keep lazy binding.
SECURITY_LDFLAGS = "${SECURITY_X_LDFLAGS}"

do_install:append() {
    install -d ${D}${sysconfdir}/sensorfw/sensord.conf.d
    install -m 0644 ${UNPACKDIR}/10-iio.conf ${D}${sysconfdir}/sensorfw/sensord.conf.d/
}

FILES:${PN} += "${systemd_system_unitdir} /usr/lib/sensord-qt6/"
FILES:${PN}-dbg += "/usr/lib/sensord-qt6/.debug/ /usr/lib/sensord-qt6/testing/.debug/"
FILES:${PN}-dev += "/usr/share/qt6/mkspecs/ /usr/lib/mkspecs/"
