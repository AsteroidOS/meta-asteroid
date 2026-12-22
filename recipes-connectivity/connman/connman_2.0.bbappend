FILESEXTRAPATHS:prepend := "${THISDIR}/connman:"
SRC_URI += "file://0001-ofono-handle-ipv6-only-static-settings.patch \
            file://0002-rtnl-track-raw-ip-interfaces.patch \
            file://0003-ofono-use-supplied-ipv6-configuration.patch"
