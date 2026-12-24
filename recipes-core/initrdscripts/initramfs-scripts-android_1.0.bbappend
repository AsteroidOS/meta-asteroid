FILESEXTRAPATHS:prepend := "${THISDIR}/${PN}:"
S = "${UNPACKDIR}"
RDEPENDS:${PN} += "e2fsprogs-e2fsck psplash android-tools-adbd"

# Charge-only mode: a charger that switches the watch on does not start the
# system. Set to "1" in the machine configuration; exceptions go into
# /etc/charger-mode.conf (see charger-mode.sh).
CHARGER_MODE ??= "0"
SRC_URI += "file://charger-mode.sh"
RDEPENDS:${PN} += "${@'charger-face' if d.getVar('CHARGER_MODE') == '1' else ''}"

do_install:append() {
    if [ "${CHARGER_MODE}" = "1" ]; then
        install -m 0755 ${UNPACKDIR}/charger-mode.sh ${D}/charger-mode
        install -d ${D}${sysconfdir}
        [ -e ${D}${sysconfdir}/charger-mode.conf ] || touch ${D}${sysconfdir}/charger-mode.conf
    fi
}

FILES:${PN} += "/charger-mode ${sysconfdir}/charger-mode.conf"
