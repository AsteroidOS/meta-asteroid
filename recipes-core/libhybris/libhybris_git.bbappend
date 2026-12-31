FILESEXTRAPATHS:prepend := "${THISDIR}/libhybris:"

SRCREV = "9f61f26c44d9a3bf62efb67d4c32a7a0c89c21ca"
SRC_URI = "git://github.com/libhybris/libhybris;branch=master;protocol=https \
    file://0001-Remove-references-to-host-path-in-package-config-fil.patch;patchdir=.. \
    file://0002-tests-workaround-Wimplicit-function-declaration-in-s.patch;patchdir=.. \
    file://0003-common-Keep-libhybris-common-loaded-until-exit.patch;patchdir=.. \
"

DEPENDS:append = " wayland libglvnd "
PROVIDES = "${PN}"
# --enable-property-cache answers Android property lookups from a
# per-process cache, each value reused for up to 10 s, instead of asking init
# over its socket each time. Android 8.0 and older use it.
EXTRA_OECONF = "--with-android-headers=${STAGING_INCDIR}/android --enable-wayland --enable-glvnd --with-default-egl-platform=wayland --with-default-hybris-ld-library-path=/usr/libexec/hal-droid/system/lib:/vendor/lib:/system/lib --enable-property-cache"

TARGET_CC_ARCH:remove = "-D_LARGEFILE_SOURCE -D_FILE_OFFSET_BITS=64 -D_TIME_BITS=64"
INSANE_SKIP:append:pn-${PN} = "32bit-time"

# native_handle_clone is not declared on the android-headers providers and
# some HAL callbacks (e.g. gps_callback) cast between incompatible pointer
# types, so libhybris trips -Werror=implicit-function-declaration /
# int-conversion / incompatible-pointer-types with modern toolchains. This
# affects most machine, so suppress it here rather than per-device.
CFLAGS:append = " -Wno-implicit-function-declaration -Wno-int-conversion -Wno-incompatible-pointer-types"

COMPATIBLE_MACHINE = ""

do_install:append() {
    rm -rf ${D}${includedir}/GLES ${D}${includedir}/GLES2 ${D}${includedir}/GLES3 ${D}${includedir}/KHR
    rm -f ${D}${includedir}/EGL/eglmesaext.h ${D}${includedir}/EGL/egl.h ${D}${includedir}/EGL/eglext.h ${D}${includedir}/EGL/eglplatform.h
}

FILES:${PN} += "${datadir}/glvnd"

do_configure:prepend() {
    sed -i "s@=\`\$PKG_CONFIG@=\$\{PKG_CONFIG_SYSROOT_DIR\}\`\$PKG_CONFIG@" ${S}/configure.ac
}
