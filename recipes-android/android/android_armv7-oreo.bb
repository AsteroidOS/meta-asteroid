SUMMARY = "Downloads the Andrdoid armv7 Oreo with hwcomposer patches for the Snapdragon Wear 2100/3100 platform /usr/libexec/hal-droid and /usr/include/android folders and installs them for libhybris"
LICENSE = "CLOSED"

SRC_URI = "https://github.com/AsteroidOS/android_manifest/releases/download/hybris-20261230/hybris-o-msm8909.tar.gz;downloadfilename=hybris-o-msm8909-20261230.tar.gz"
SRC_URI[md5sum] = "cf52d5de3ecdc76b9dd0880a5b3b0958"
SRC_URI[sha256sum] = "f49b1aa827ef162c0437fbaaf4a2e5e2f1a3eff62850daaef11e094b4d2c4d3c"
PV = "armv7+oreo"

require android.inc
