FILESEXTRAPATHS:prepend := "${THISDIR}/${PN}:"
SRC_URI:append = " file://powerkey.conf"
SRC_URI:append:hybris-machine = " file://50-hybris-video.rules file://65-hybris-android.rules"

do_install:append() {
    install -d ${D}/etc/systemd/logind.conf.d/
    install -m 0644 ${UNPACKDIR}/powerkey.conf ${D}/etc/systemd/logind.conf.d/10-powerkey.conf
}

do_install:append:hybris-machine() {
    install -d ${D}${sysconfdir}/udev/rules.d/
    install -m 0644 ${UNPACKDIR}/50-hybris-video.rules ${UNPACKDIR}/65-hybris-android.rules ${D}${sysconfdir}/udev/rules.d/
}

FILES:${PN} += "/etc/systemd/logind.conf.d/ ${sysconfdir}/udev/rules.d/"
