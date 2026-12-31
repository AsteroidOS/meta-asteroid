SUMMARY = "Downloads the Android Nougat /usr/libexec/hal-droid and /usr/include/android folders for the Snapdragon Wear 2100 platform and installs them for libhybris"

SRC_URI = "https://github.com/AsteroidOS/android_manifest/releases/download/hybris-20261231/hybris-n-msm8909.tar.gz;downloadfilename=hybris-n-msm8909-20261231.tar.gz"
SRC_URI[md5sum] = "3f9d588b69ec5928a7572290f9681977"
SRC_URI[sha256sum] = "d240d4a4b2386cc3f70b982b43d6037b516c2a2473f673cd961d1fdfd0a3c86d"
PV = "msm8909+nougat"

require android.inc

INSANE_SKIP:android-system += "dev-so file-rdeps ldflags"
