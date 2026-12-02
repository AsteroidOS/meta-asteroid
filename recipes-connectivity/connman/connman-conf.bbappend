FILESEXTRAPATHS:prepend := "${THISDIR}/connman-conf:"

# oe-core only installs main.conf on qemu machines. Install it everywhere, so
# connman leaves usb-moded's USB network interface alone on every watch.
do_install() {
    install -d ${D}${sysconfdir}/connman
    install -m 0644 ${UNPACKDIR}/main.conf ${D}${sysconfdir}/connman/main.conf
}

# Keep oe-core's qemu entries: there the kernel configures the wired interface.
do_install:append:qemuall() {
    sed -i 's/^NetworkInterfaceBlacklist=.*/&,eth,en/' ${D}${sysconfdir}/connman/main.conf
}
