SUMMARY = "Downloads the Andrdoid armv7 Pie with 32-bit binder /usr/libexec/hal-droid and /usr/include/android folders and installs them for libhybris"
LICENSE = "CLOSED"

SRC_URI = "https://github.com/AsteroidOS/android_manifest/releases/download/hybris-20261230/hybris-p-armv7-binder32.tar.gz;downloadfilename=hybris-p-armv7-binder32-20261230.tar.gz"
SRC_URI[md5sum] = "0f66d4de8df4e03f9fca4a15561f1655"
SRC_URI[sha256sum] = "52a1ebfa98e26bbd73712270ffe03667382f9b1060277dd3a09a698ca62ec58b"
PV = "armv7+pie32"

require android.inc
