SUMMARY = "Asteroid's heart rate monitor app"
HOMEPAGE = "https://github.com/AsteroidOS/asteroid-hrm.git"
LICENSE = "GPL-3.0-only"
LIC_FILES_CHKSUM = "file://LICENSE;md5=84dcc94da3adb52b53ae4fa38fe49e5d"

SRC_URI = "git://github.com/AsteroidOS/asteroid-hrm.git;protocol=https;branch=master"
SRCREV = "cbf8d8c5316d819b46a03804a5c63c0fdfd2b2b0"
PV = "2.1+12+git"

require asteroid-app.inc

DEPENDS += "qtsensors"
