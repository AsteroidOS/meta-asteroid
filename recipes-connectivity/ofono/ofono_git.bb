DESCRIPTION = "Sailfish Ofono fork with plugin API"
HOMEPAGE = "https://github.com/sailfishos/ofono"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://COPYING;md5=eb723b61539feef013de476e68b5c50a"

SRC_URI = "git://github.com/sailfishos/ofono.git;branch=master;protocol=https"
SRCREV = "3331ee9b89ffb732e5c6e0d0b3b8e1e2d2353927"
PV = "1.29+git"
S = "${UNPACKDIR}/${BP}/ofono"

# ofono's AM_CPPFLAGS omits -I$(srcdir)/include, so its static public headers aren't found in OE's out-of-tree build
CFLAGS:append = " -I${S}/include"

DEPENDS = "dbus dbus-glib glib-2.0 glib-2.0-native udev \
           mobile-broadband-provider-info \
           libglibutil"

inherit autotools pkgconfig systemd

SYSTEMD_SERVICE:${PN} = "ofono.service"

# Built-in modem support disabled, as it's handled by binder plugin
EXTRA_OECONF = "--disable-test \
                --enable-sailfish-bt \
                --disable-sailfish-debuglog \
                --enable-sailfish-provision \
                --disable-sailfish-pushforwarder \
                --disable-sailfish-access \
                --disable-add-remove-context \
                --disable-rilmodem \
                --disable-isimodem \
                --disable-qmimodem \
                --disable-static"

FILES:${PN} += "${systemd_unitdir} ${libdir}/ofono"
RDEPENDS:${PN} += "dbus mobile-broadband-provider-info"
