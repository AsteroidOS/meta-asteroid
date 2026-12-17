FILESEXTRAPATHS:prepend := "${THISDIR}/${PN}:"

do_install:append() {
    sed -i 's/,ptmxmode=0666//' ${D}${sysconfdir}/fstab
}
