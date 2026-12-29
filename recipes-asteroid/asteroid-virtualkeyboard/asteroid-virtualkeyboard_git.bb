SUMMARY = "Asteroid's virtual keyboard"
HOMEPAGE = "https://github.com/AsteroidOS/asteroid-virtualkeyboard"
LICENSE = "GPL-3.0-only"
LIC_FILES_CHKSUM = "file://LICENSE;md5=1ebbd3e34237af26da5dc08a4e440464"

SRC_URI = "git://github.com/AsteroidOS/asteroid-virtualkeyboard.git;protocol=https;branch=main"
SRCREV = "666743fc42eaa02b9f82155ff3aff3a40e0d45ac"
PV = "1.0+git${SRCPV}"

inherit qt6-cmake

DEPENDS += "qml-asteroid qttools-native qtdeclarative-native"

RDEPENDS:${PN} += "qml-asteroid qtvirtualkeyboard-qmlplugins qtsvg-plugins"

FILES:${PN} += "/usr/lib/qml/QtQuick/VirtualKeyboard/Styles/watch/ ${datadir}/asteroid-virtualkeyboard"
