DESCRIPTION = "AsteroidOS initramfs init script. Mounts the sdcard/system/vendor/firmware \
partitions (per machine.conf) and switches root into the AsteroidOS rootfs"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COREBASE}/meta/COPYING.MIT;md5=3da9cfbcb788c80a0384361b4de20420"

FILESEXTRAPATHS:prepend := "${THISDIR}/${PN}:"

PACKAGE_ARCH = "${MACHINE_ARCH}"
PACKAGES = "${PN}"

SRC_URI = " \
  file://init.sh \
  file://usb-gadget.sh \
  file://machine.conf \
  file://ld.config.28.txt"

# A device layer opts into the optional hooks simply by adding them to SRC_URI
# in its bbappend -- the do_install below installs whatever is present:
#   file://init.early.sh    -> /init.early    (pre-mount hook)
#   file://init.machine.sh  -> /init.machine  (post-mount hook)
#   file://modules.load     -> /etc/modules.load
FILES:${PN} = "/init /usb-gadget.sh /machine.conf /ld.config.28.txt \
  /init.early /init.machine /etc/modules.load"

RDEPENDS:${PN} = "e2fsprogs-e2fsck e2fsprogs-resize2fs"
RDEPENDS:${PN} += "psplash android-tools-adbd"

S = "${WORKDIR}/sources"
UNPACKDIR = "${S}"

do_install() {
    install -m 0755 ${UNPACKDIR}/init.sh ${D}/init
    install -m 0755 ${UNPACKDIR}/usb-gadget.sh ${D}/usb-gadget.sh
    install -m 0644 ${UNPACKDIR}/machine.conf ${D}/machine.conf
    install -m 0644 ${UNPACKDIR}/ld.config.28.txt ${D}/ld.config.28.txt

    # Optional per-machine hooks, installed only when the device ships them.
    if [ -e ${UNPACKDIR}/init.early.sh ]; then
        install -m 0755 ${UNPACKDIR}/init.early.sh ${D}/init.early
    fi
    if [ -e ${UNPACKDIR}/init.machine.sh ]; then
        install -m 0755 ${UNPACKDIR}/init.machine.sh ${D}/init.machine
    fi
    if [ -e ${UNPACKDIR}/modules.load ]; then
        install -m 0644 -D ${UNPACKDIR}/modules.load ${D}/etc/modules.load
    fi
}
