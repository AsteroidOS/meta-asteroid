DESCRIPTION = "Helper library for communicating with Android's IRadio binder interface (HIDL + AIDL)."
LICENSE = "BSD-3-Clause"
LIC_FILES_CHKSUM = "file://LICENSE;md5=11fd710e50bd899453f380488715f133"

SRC_URI = "git://github.com/mer-hybris/libgbinder-radio.git;branch=master;protocol=https"
SRCREV = "1.6.3"
PV = "1.6.3+git"

DEPENDS = "glib-2.0 libglibutil libgbinder"

inherit pkgconfig

# Upstream Makefile hard-assigns CC; override via command-line make vars.
EXTRA_OEMAKE = "KEEP_SYMBOLS=1 CC='${CC}' LD='${CC}'"

do_install() {
    oe_runmake install DESTDIR=${D}
    oe_runmake install-dev DESTDIR=${D}
}
