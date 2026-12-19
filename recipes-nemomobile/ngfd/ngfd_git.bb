SUMMARY = "Nemomobile's non graphical feedback daemon"
HOMEPAGE = "https://github.com/sailfishos/ngfd"
LICENSE = "LGPL-2.1-or-later"
LIC_FILES_CHKSUM = "file://COPYING;md5=4fbd65380cdd255951079008b364516c"

SRC_URI = "gitsm://github.com/sailfishos/ngfd.git;protocol=https;branch=master \
           file://ngfd.ini \
           file://ngfd.service \
           file://events.d/ \
           file://50-ffmemless.ini \
           file://0001-ngf-Use-relative-path.patch \
           file://0002-ffmemless-Reserve-enough-space-for-sprintf.patch \
           file://0003-ffmemless-support-FF_PERIODIC-only-haptic-drivers.patch \
           file://0004-profile-source-vibration-gate-from-dconf.patch \
           file://0005-haptic-add-an-alarm-type-that-ignores-the-alert-setting.patch \
           "
SRCREV = "3372625b3a221fdbdcc3dbb225e93df34ac307c0"
PR = "r2"
PV = "+git${SRCPV}"

PACKAGE_ARCH = "${MACHINE_ARCH}"

inherit autotools pkgconfig

B = "${S}"

DEPENDS += "pulseaudio libsndfile1 json-c zlib dbus glib-2.0 libffi libcap gstreamer1.0 dbus-glib dconf mcedevel libcheck"

do_configure:prepend() {
    sed -i "s@src data doc tests@src data@" ${S}/Makefile.am
}

do_install:append() {
    install -m 0644 ${UNPACKDIR}/ngfd.ini ${D}/usr/share/ngfd/ngfd.ini

    install -d ${D}/usr/lib/systemd/user/
    install -d ${D}/usr/lib/systemd/user/default.target.wants/
    install -m 0644 ${UNPACKDIR}/ngfd.service ${D}/usr/lib/systemd/user/
    if [ ! -f ${D}/usr/lib/systemd/user/default.target.wants/ngfd.service ]; then
        ln -s /usr/lib/systemd/user/ngfd.service ${D}/usr/lib/systemd/user/default.target.wants/ngfd.service
    fi

    rm -r ${D}/usr/share/ngfd/events.d/
    cp -r ${UNPACKDIR}/events.d/ ${D}/usr/share/ngfd/events.d/

    install -m 0644 ${UNPACKDIR}/50-ffmemless.ini ${D}/usr/share/ngfd/plugins.d/

    install -d ${D}/usr/share/sounds/
}

FILES:${PN}-dbg += "/usr/lib/ngf/.debug/"
FILES:${PN} += "/usr/lib/ngf /usr/share/dbus-1 /usr/lib/systemd/ /usr/share/sounds/ /usr/lib/systemd/user/default.target.wants/"
