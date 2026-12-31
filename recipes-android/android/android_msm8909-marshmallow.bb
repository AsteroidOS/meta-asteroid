SUMMARY = "Downloads the Android Marshmallow /usr/libexec/hal-droid and /usr/include/android folders for the Snapdragon Wear 2100 platform and installs them for libhybris"

SRC_URI = "https://github.com/AsteroidOS/android_manifest/releases/download/hybris-20261231/hybris-m-msm8909.tar.gz;downloadfilename=hybris-m-msm8909-20261231.tar.gz"
SRC_URI[md5sum] = "6b630a4925fa63d4f6f6b31a706b6ee9"
SRC_URI[sha256sum] = "1c1feec69d8e7105a50cefb7447ed644ff8cba2b6f370e44f588af6463158e95"
PV = "msm8909+marshmallow"

require android.inc

INSANE_SKIP:android-system += "dev-so file-rdeps ldflags"
