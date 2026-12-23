FILESEXTRAPATHS:prepend := "${THISDIR}/${PN}:"

# usb-moded sets the address of the USB network interface with ifconfig.
SRC_URI += "file://ifconfig.cfg"

do_configure:append() {
    sed -i "/CONFIG_KLOGD/c\# CONFIG_KLOGD is not set" .config
}
