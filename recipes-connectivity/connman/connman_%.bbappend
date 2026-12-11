FILESEXTRAPATHS:prepend := "${THISDIR}/connman:"
SRC_URI += "file://settings \
            file://connman-dbus.conf \
            file://0001-iptables-Keep-the-xtables-options-on-the-heap.patch"

do_install:append() {
    install -d ${D}/var/lib/connman/
    install -m 644 ${UNPACKDIR}/settings ${D}/var/lib/connman/settings
    install -d ${D}/etc/dbus-1/system.d/
    install -m 644 ${UNPACKDIR}/connman-dbus.conf ${D}/etc/dbus-1/system.d/connman.conf
}
