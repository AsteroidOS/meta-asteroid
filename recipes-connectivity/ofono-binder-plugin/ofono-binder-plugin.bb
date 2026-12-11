DESCRIPTION = "Android binder ofono plugin for IRadio HAL, HIDL/AIDL"
LICENSE = "BSD-3-Clause"
LIC_FILES_CHKSUM = "file://LICENSE;md5=37fe900f9ece53e2621d89780f2031be"

SRC_URI = "git://github.com/mer-hybris/ofono-binder-plugin.git;branch=master;protocol=https"
SRCREV = "2c441469c4e3e6aef5416f557998ca343ceabd47"
PV = "1.1.27+git"

DEPENDS = "ofono libgbinder libgbinder-radio libglibutil libmce-glib glib-2.0"

inherit pkgconfig

# Upstream Makefile hard-assigns CC; override via command-line make vars.
EXTRA_OEMAKE = "KEEP_SYMBOLS=1 CC='${CC}' LD='${CC}'"

do_install() {
    oe_runmake install DESTDIR=${D}
    # The Makefile's only installs the plugin .so; package libofonobinderpluginext independently
    install -d ${D}${libdir}
    install -m 0755 ${S}/lib/build/release/libofonobinderpluginext.so.1.1.27 ${D}${libdir}/
    ln -sf libofonobinderpluginext.so.1.1.27 ${D}${libdir}/libofonobinderpluginext.so.1
}

FILES:${PN} += "${libdir}/ofono/plugins/*.so ${libdir}/libofonobinderpluginext.so.*"
