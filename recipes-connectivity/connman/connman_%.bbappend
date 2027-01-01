FILESEXTRAPATHS:prepend := "${THISDIR}/connman:"
SRC_URI += "file://settings \
            file://connman-dbus.conf"
SRC_URI += "file://0002-service-Retry-Wi-Fi-services-that-failed-to-associat.patch"

do_install:append() {
    install -d ${D}/var/lib/connman/
    install -m 644 ${UNPACKDIR}/settings ${D}/var/lib/connman/settings
    install -d ${D}/etc/dbus-1/system.d/
    install -m 644 ${UNPACKDIR}/connman-dbus.conf ${D}/etc/dbus-1/system.d/connman.conf
}
