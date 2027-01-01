SUMMARY = "Screen of the initramfs charge-only mode"
DESCRIPTION = "Draws a ring that fills with the battery level and the level \
in the middle into the framebuffer, for /charger-mode in the initramfs."
# The digits are outlines from the Roboto font (Apache-2.0).
LICENSE = "MIT & Apache-2.0"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302 \
                    file://${COMMON_LICENSE_DIR}/Apache-2.0;md5=89aea4e17d99a7cacdbeed46a0096b10"

SRC_URI = "file://charger-face.c \
           file://roboto-digits.h"
S = "${UNPACKDIR}"

do_compile() {
    ${CC} ${CFLAGS} ${LDFLAGS} -o ${B}/charger-face ${S}/charger-face.c -lm
}

do_install() {
    install -Dm 0755 ${B}/charger-face ${D}${bindir}/charger-face
}
