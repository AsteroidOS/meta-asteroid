SUMMARY = "Downloads the Android Marshmallow /usr/libexec/hal-droid and /usr/include/android folders for the Snapdragon 400 platform and installs them for libhybris"

SRC_URI = "https://github.com/AsteroidOS/android_manifest/releases/download/hybris-20261230/hybris-m-msm8226.tar.gz;downloadfilename=hybris-m-msm8226-20261230.tar.gz"
SRC_URI[md5sum] = "1716e2a04ea8bea9fdb1f5b587c16da6"
SRC_URI[sha256sum] = "052a59f5c0ccaabbafd372b21f356bf211afef4c809577cc6fbb4e37d117dd0d"
PV = "msm8226+marshmallow"

require android.inc

INSANE_SKIP:android-system += "dev-so file-rdeps ldflags"
