FILESEXTRAPATHS:prepend := "${THISDIR}/android-tools:"

SRC_URI:append = " file://core/0001-adb_services-Use-syscall-for-reboot.patch;patchdir=system/core "
# usb-moded starts adbd for the modes that have adb; it does not start on its own at boot.
SYSTEMD_AUTO_ENABLE:${PN}-adbd = "disable"
