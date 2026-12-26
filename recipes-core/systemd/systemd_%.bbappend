FILESEXTRAPATHS:prepend := "${THISDIR}/${PN}:"
SRC_URI += "file://random-seed-credit.conf"

do_install:append() {
    # Enables auto-login for ceres
    install -d ${D}/var/lib/systemd/linger
    touch ${D}/var/lib/systemd/linger/ceres
    sed -i "s@agetty --noclear @agetty --autologin ceres @" ${D}${systemd_system_unitdir}/getty@.service

    install -d ${D}${systemd_system_unitdir}/systemd-random-seed.service.d
    install -m 0644 ${UNPACKDIR}/random-seed-credit.conf ${D}${systemd_system_unitdir}/systemd-random-seed.service.d/credit.conf
}

PACKAGECONFIG:append = " pam"

PACKAGECONFIG:append = " pstore"

PACKAGECONFIG:remove = "rfkill"

PACKAGECONFIG:remove = "timesyncd"

PACKAGECONFIG:remove = "networkd"

RRECOMMENDS:${PN}:remove = "udev-hwdb"

ALTERNATIVE:${PN} += "usrsbinhalt usrsbinreboot usrsbinshutdown usrsbinpoweroff"

ALTERNATIVE_TARGET[usrsbinhalt] = "${base_bindir}/systemctl"
ALTERNATIVE_LINK_NAME[usrsbinhalt] = "${sbindir}/halt"
ALTERNATIVE_PRIORITY[usrsbinhalt] ?= "300"

ALTERNATIVE_TARGET[usrsbinreboot] = "${base_bindir}/systemctl"
ALTERNATIVE_LINK_NAME[usrsbinreboot] = "${sbindir}/reboot"
ALTERNATIVE_PRIORITY[usrsbinreboot] ?= "300"

ALTERNATIVE_TARGET[usrsbinshutdown] = "${base_bindir}/systemctl"
ALTERNATIVE_LINK_NAME[usrsbinshutdown] = "${sbindir}/shutdown"
ALTERNATIVE_PRIORITY[usrsbinshutdown] ?= "300"

ALTERNATIVE_TARGET[usrsbinpoweroff] = "${base_bindir}/systemctl"
ALTERNATIVE_LINK_NAME[usrsbinpoweroff] = "${sbindir}/poweroff"
ALTERNATIVE_PRIORITY[usrsbinpoweroff] ?= "300"
