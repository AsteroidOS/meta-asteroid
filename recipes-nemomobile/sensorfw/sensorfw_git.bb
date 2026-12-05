SUMMARY = "Nemomobile's sensorfw"
HOMEPAGE = "https://github.com/sailfishos/sensorfw"

require sensorfw.inc

# compasschain uses symbols of plugins sensord loads after it: keep lazy binding.
SECURITY_LDFLAGS = "${SECURITY_X_LDFLAGS}"

FILES:${PN} += "${systemd_system_unitdir} /usr/lib/sensord-qt6/"
FILES:${PN}-dbg += "/usr/lib/sensord-qt6/.debug/ /usr/lib/sensord-qt6/testing/.debug/"
FILES:${PN}-dev += "/usr/share/qt6/mkspecs/ /usr/lib/mkspecs/"
