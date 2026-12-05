SUMMARY = "Nemomobile's sensorfw"
HOMEPAGE = "https://github.com/sailfishos/sensorfw"

require sensorfw.inc

# sensord loads its chains and filters as plugins, and a plugin may use
# symbols of the plugins it lists in Dependencies(), which the loader
# only loads after the plugin itself. compasschain does that with
# downsamplefilter, declinationfilter, avgaccfilter and
# magcalibrationchain, so with -z now it fails to load and there is no
# compass and no rotation sensor. Keep lazy binding, as oe-core does for
# the Xorg modules.
SECURITY_LDFLAGS = "${SECURITY_X_LDFLAGS}"

FILES:${PN} += "${systemd_system_unitdir} /usr/lib/sensord-qt6/"
FILES:${PN}-dbg += "/usr/lib/sensord-qt6/.debug/ /usr/lib/sensord-qt6/testing/.debug/"
FILES:${PN}-dev += "/usr/share/qt6/mkspecs/ /usr/lib/mkspecs/"
