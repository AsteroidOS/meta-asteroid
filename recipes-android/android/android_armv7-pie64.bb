SUMMARY = "Downloads the Andrdoid armv7 Pie with 64-bit binder /usr/libexec/hal-droid and /usr/include/android folders and installs them for libhybris"
LICENSE = "CLOSED"

SRC_URI = "https://github.com/AsteroidOS/android_manifest/releases/download/hybris-20261230/hybris-p-armv7-binder64.tar.gz;downloadfilename=hybris-p-armv7-binder64-20261230.tar.gz"
SRC_URI[md5sum] = "a400d853b8288adeb723129ea3a95863"
SRC_URI[sha256sum] = "7c601c4535141a25110ec5d69af33786fb651aff3ee7254d999679697e9505b2"
PV = "armv7+pie64"

require android.inc
