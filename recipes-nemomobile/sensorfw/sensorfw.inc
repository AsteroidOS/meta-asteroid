SUMMARY = "Nemomobile's sensorfw"
HOMEPAGE = "https://github.com/sailfishos/sensorfw"
LICENSE = "LGPL-2.1-or-later"
LIC_FILES_CHKSUM = "file://COPYING;md5=2d5025d4aa3495befef8f17206a5b0a1"

SRC_URI = "git://github.com/sailfishos/sensorfw.git;protocol=https;branch=master \
           file://0001-Do-not-hide-stepcounter-by-default.patch \
           file://0002-Add-heart-rate-monitor-sensor-with-hybris-adaptor.patch \
           file://0003-Add-Wrist-gesture-sensor-via-libhybris-adaptor.patch \
           file://0004-Fix-compilation-when-autohybris-is-used.patch \
           file://0005-Fix-compilation-when-hybris-is-used.patch \
           file://0006-hybrisadaptor-Queue-erroneous-events-too.patch \
           file://0007-qt-api-Fix-synchronous-D-Bus-calls-on-Qt-6.patch \
           file://0008-Add-blood-oxygen-saturation-SpO2-sensor-with-hybris-.patch \
           file://0009-hybrisadaptor-Do-not-block-sensorfwd-exit-in-android.patch \
           file://sensorfwd.service"
SRCREV = "0.15.2"
PE = "1"
PV = "0.15.2+git${SRCPV}"
B = "${S}"

# Avoid potential renaming of the ipk.
DEBIANNAME:${PN} = "${PN}"
DEBIANNAME:${PN}-src = "${PN}-src"
DEBIANNAME:${PN}-dbg = "${PN}-dbg"
DEBIANNAME:${PN}-dev = "${PN}-dev"

inherit qt6-qmake pkgconfig

do_configure:prepend() {
    sed "s=@LIB@=lib/=g" "${S}/sensord-qt6.pc.in" > "${S}/sensord-qt6.pc"
    sed -i 's/$$\[QT_INSTALL_LIBS\]/\/usr\/lib/g' "${S}/core/core.pro"
    sed -i '/include( doc\/doc.pri )/d' "${S}/sensorfw.pro"
    sed -i 's/sensord-qt5/sensord-qt6/g' "${S}/sensorfw.pro"
    # We never ship the unit tests; don't build them (avoids buildpaths QA
    # warnings from TMPDIR references baked into the test binaries).
    sed -i '/^[[:space:]]*tests[[:space:]]*\\$/d' "${S}/sensorfw.pro"
}

do_configure:prepend:hybris-machine() {
    sed -i 's:-L/usr/lib ::' "${S}/core/hybris.pro"
}

do_install:append() {
    install -d ${D}/etc/sensorfw/ ${D}${systemd_system_unitdir}/multi-user.target.wants/
    install -m 644 ${UNPACKDIR}/sensorfwd.service ${D}${systemd_system_unitdir}/sensorfwd.service
    ln -s ../sensorfwd.service ${D}${systemd_system_unitdir}/multi-user.target.wants/
}

do_install:append:hybris-machine() {
    cp ${S}/config/sensord-hybris.conf ${D}/etc/sensorfw/primaryuse.conf
}

DEPENDS += "qtbase"
