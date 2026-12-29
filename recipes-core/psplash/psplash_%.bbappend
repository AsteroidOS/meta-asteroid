FILESEXTRAPATHS:prepend := "${THISDIR}/${PN}:"
DEPENDS += "gdk-pixbuf-native"
SRC_URI += "file://psplash-colors.h \
            file://psplash-bar-img.png \
            file://psplash-config.h \
            file://psplash-img-280-154.gif \
            file://psplash-img-320-176.gif \
            file://psplash-img-400-220.gif \
            file://psplash-img-280.png \
            file://psplash-img-320.png \
            file://0001-Add-alive-animated-GIF-support.patch \
            file://0002-psplash-Allow-for-moving-the-named-pipe.patch \
            file://0003-alive-fit-the-animation-to-the-panel.patch"

SRCREV = "53ae74a36bf17675228552abb927d2f981940a6a"
SPLASH_IMAGES = "file://psplash-img-320.png;outsuffix=default"

PACKAGE_ARCH = "${MACHINE_ARCH}"

PACKAGECONFIG:remove = " systemd"

PACKAGECONFIG:append = " animated-gif"
PACKAGECONFIG:append = " disable-progress-bar"
PACKAGECONFIG[animated-gif] = "--enable-animated-gif,,"
PACKAGECONFIG[disable-progress-bar] = ",--disable-progress-bar,"

do_configure:append () {
    cd ${S}
    install -m 0644 ${UNPACKDIR}/psplash-config.h ${S}/psplash-config.h
    install -m 0644 ${UNPACKDIR}/psplash-colors.h ${S}/psplash-colors.h
    install -m 0644 ${UNPACKDIR}/psplash-bar-img.png ${S}/psplash-bar.png
    ./make-image-header.sh ./psplash-bar.png BAR
}

# MACHINE_DISPLAY_PANELS lists, as WIDTHxHEIGHT, every panel the machine image
# runs on, the main one first. Each gets a boot GIF made at build time from
# asteroid-media's lossless frames, with the logo at 0.55 of the panel width as
# in the launcher's splash: psplash.gif for the first panel, and
# psplash-WIDTHxHEIGHT.gif for the others, which psplash picks from the
# framebuffer size. Without panels the 280 px GIF is installed.
MACHINE_DISPLAY_PANELS ??= ""
# The launcher's splash is centred on the full round face, so a flat tire moves
# it down by half the cut-off height; the boot animation follows.
CFLAGS:append = " -DPSPLASH_ALIVE_Y_OFFSET=${@int(d.getVar('MACHINE_DISPLAY_FLAT_TIRE') or 0) // 2}"
ASTEROID_MEDIA_URI = "git://github.com/AsteroidOS/asteroid-media.git;protocol=https;branch=main;name=media;destsuffix=asteroid-media"
SRC_URI += "${@d.getVar('ASTEROID_MEDIA_URI') if d.getVar('MACHINE_DISPLAY_PANELS') else ''}"
SRCREV_media = "19dde2a203f6dd590c54bc9377d2f6ecb65eb9e8"
SRCREV_FORMAT = "default_media"
inherit ${@'python3native' if d.getVar('MACHINE_DISPLAY_PANELS') else ''}
DEPENDS += "${@'python3-pillow-native' if d.getVar('MACHINE_DISPLAY_PANELS') else ''}"

do_install:append() {
    if ${@bb.utils.contains('PACKAGECONFIG', 'animated-gif', 'true', 'false', d)}; then
        install -d ${D}/usr/share/
        if [ -n "${MACHINE_DISPLAY_PANELS}" ]; then
            name=psplash.gif
            for panel in ${MACHINE_DISPLAY_PANELS}; do
                ${PYTHON} ${UNPACKDIR}/asteroid-media/bootsplash/shutter-animation/make-psplash-gif.py \
                    ${UNPACKDIR}/asteroid-media/bootsplash/shutter-animation/400px-lossless-frames \
                    $(expr \( ${panel%x*} \* 55 + 50 \) / 100) ${D}/usr/share/${name:-psplash-$panel.gif}
                name=
            done
        else
            install -m 0755 ${UNPACKDIR}/psplash-img-280-154.gif ${D}/usr/share/psplash.gif
        fi
    fi
}

FILES:${PN} += "${systemd_system_unitdir}"
FILES:${PN} += "${@bb.utils.contains('PACKAGECONFIG', 'animated-gif', '/usr/share/psplash*.gif', '', d)}"
