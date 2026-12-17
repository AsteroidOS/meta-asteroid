SUMMARY = "Asteroid's heart rate monitor app"
HOMEPAGE = "https://github.com/AsteroidOS/asteroid-hrm.git"
LICENSE = "GPL-3.0-only"
LIC_FILES_CHKSUM = "file://LICENSE;md5=84dcc94da3adb52b53ae4fa38fe49e5d"

SRC_URI = "git://github.com/AsteroidOS/asteroid-hrm.git;protocol=https;branch=master"
SRCREV = "7ba165fccdb6a7abfb697e65f47154c8d8a4e929"
PV = "2.1+11+git"

require asteroid-app.inc

DEPENDS += "qtsensors"
