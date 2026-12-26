FILESEXTRAPATHS:prepend := "${THISDIR}/qtbase:"
SRC_URI += " file://0001-libhybris-egl-server-Fix-build.patch "
SRC_URI += " file://0002-qplatforminputcontextfactory-Use-qtvirtualkeyboard-b.patch"
SRC_URI += " file://0003-EGL-only-query-graphics-reset-status-for-robust-cont.patch"

PACKAGECONFIG:append = " gles2 sql-sqlite glib fontconfig "

# Remove dependencies to mesa on hybris-based machines
PACKAGECONFIG:remove:hybris-machine = " tests widgets gl gbm kms "

PACKAGES =+ "${PN}-eglfs-kms"
FILES:${PN}-eglfs-kms = " \
    ${QT6_INSTALL_LIBDIR}/libQt6EglFsKms*${SOLIBS} \
    ${QT6_INSTALL_PLUGINSDIR}/egldeviceintegrations/libqeglfs-kms*.so \
"

QT_CONFIG_FLAGS += "--no-feature-getentropy"

QT_CONFIG_FLAGS += "-no-qpa-platform-guard ${@bb.utils.contains('DISTRO_FEATURES', 'ld-is-gold', '-use-gold-linker', '-no-use-gold-linker', d)}"
PACKAGECONFIG_X11 = "${@bb.utils.contains('DISTRO_FEATURES', 'x11', 'xcb xrender xinput2 glib xkb xkbcommon', 'xkbcommon', d)}"
OPENSSL_LINKING_MODE = "-linked"
