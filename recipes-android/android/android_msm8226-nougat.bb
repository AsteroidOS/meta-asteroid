SUMMARY = "Downloads the Android Nougat /usr/libexec/hal-droid and /usr/include/android folders for the Snapdragon 400 platform and installs them for libhybris"

SRC_URI = "https://github.com/AsteroidOS/android_manifest/releases/download/hybris-20261231/hybris-n-msm8226.tar.gz;downloadfilename=hybris-n-msm8226-20261231.tar.gz"
SRC_URI[md5sum] = "2ce5c1fb9670360f0ae174009716e366"
SRC_URI[sha256sum] = "d17327fc807890bfe3e207aa788f10b56a449a185c073a19a6559c56b79ceac7"
PV = "msm8226+nougat"

require android.inc

INSANE_SKIP:android-system += "dev-so file-rdeps ldflags"
