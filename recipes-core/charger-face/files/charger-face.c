/*
 * charger-face: draws the screen of the initramfs charge-only mode.
 *
 * The battery ring that the AsteroidOS watchfaces show on the charger: 48
 * dashes, as many lit as the battery is full, in red, yellow or green. The
 * level is in the middle, for example "54%". Against burn-in the picture
 * moves as a whole with each STEP, as the launcher moves the watchface on
 * the always-on display.
 *
 *   charger-face [-a angle]
 *       Reads lines "STATE PERCENT STEP" from standard input and draws each
 *       into /dev/fb0 (16, 24 or 32 bits per pixel), until end of file. It
 *       has to keep running: Qualcomm's mdss removes the picture of a
 *       process that closes the framebuffer.
 *   charger-face -o file.ppm [-s WxH] [-n step] STATE PERCENT
 *       Writes a PPM image instead, for previews.
 *
 * STATE is charging, full, failed (the text is red) or battery (no charger).
 *
 * SPDX-License-Identifier: MIT
 */

#include <fcntl.h>
#include <linux/fb.h>
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/ioctl.h>
#include <sys/mman.h>
#include <unistd.h>

#include "roboto-digits.h"

/* Adds the edge (x0, y0)-(x1, y1) to the coverage buffer. Every pixel gets
 * the change of the area to the right of the edge, which render() sums up
 * along the row. */
static void edge(float *cov, int w, int h, float x0, float y0, float x1, float y1)
{
    float sign = 1;
    if (y0 == y1)
        return;
    if (y0 > y1) {
        float t = x0; x0 = x1; x1 = t;
        t = y0; y0 = y1; y1 = t;
        sign = -1;
    }
    float slope = (x1 - x0) / (y1 - y0);
    for (int y = y0 < 0 ? 0 : (int)y0; y < h && y < y1; y++) {
        float top = y0 > y ? y0 : y, bottom = y1 < y + 1 ? y1 : y + 1;
        /* One sample per quarter of the row is exact enough here. */
        for (int k = 0; k < 4; k++) {
            float yy = top + (bottom - top) * (k + 0.5f) / 4;
            float x = x0 + (yy - y0) * slope, d = sign * (bottom - top) / 4;
            int i = (int)floorf(x);
            if (i < 0 || i >= w)
                continue;
            float *row = cov + (size_t)y * (w + 1);
            row[i] += d * (i + 1 - x);
            row[i + 1] += d * (x - i);
        }
    }
}

/* Draws the text centred at (cx, cy), with digits of the given height, into
 * a coverage buffer of h rows of w + 1 values. */
static void text(float *cov, int w, int h, const char *t, float cx, float cy,
                 float height)
{
    float s = height / ROBOTO_DIGIT_HEIGHT, x = 0;
    for (const char *p = t; *p; p++)
        x += roboto[*p == '%' ? 10 : *p - '0'].advance * s;
    x = cx - x / 2;
    cy += height / 2;
    for (; *t; t++) {
        int g = *t == '%' ? 10 : *t - '0';
        for (int i = 0; i < roboto[g].curves; i++) {
            const short *c = roboto[g].curve[i];
            float px = c[0], py = c[1];
            for (int k = 1; k <= 8; k++) {
                float u = k / 8.0f, v = 1 - u;
                float qx = v * v * c[0] + 2 * u * v * c[2] + u * u * c[4];
                float qy = v * v * c[1] + 2 * u * v * c[3] + u * u * c[5];
                edge(cov, w, h, x + px * s, cy - py * s, x + qx * s, cy - qy * s);
                px = qx;
                py = qy;
            }
        }
        x += roboto[g].advance * s;
    }
}

static float clamp01(float v)
{
    return v < 0 ? 0 : v > 1 ? 1 : v;
}

/* The ring of the watchfaces: segmentAmount, gap, arcStrokeWidth and radius
 * as in 003-alternative-digital-2.qml of asteroid-launcher. */
#define SEGMENTS 48
#define PITCH (360.0f / SEGMENTS)
#define DASH (PITCH - 6.0f)

/* How far the picture moves from the centre: as much as the watchfaces on the
 * charger (burnInProtectionManager.widthOffset 0.08), but in a circle, so
 * that the ring stays on a round screen. */
#define SHIFT 0.04f

/* Renders the screen as w x h RGB pixels. The caller frees the result. */
static unsigned char *render(int w, int h, const char *state, int pct,
                             unsigned step)
{
    static const unsigned char colors[3][3] = {
        { 0xff, 0x00, 0x00 }, { 0xff, 0xff, 0x00 }, { 0x49, 0xe6, 0x0c },
    };
    static const unsigned char white[3] = { 0xff, 0xff, 0xff };
    float m = w < h ? w : h;
    pct = pct < 0 ? 0 : pct > 100 ? 100 : pct;

    /* Centred first, then spread evenly over the circle (golden angle). */
    float n = step % 1000, at = SHIFT * m * sqrtf(fmodf(n * 0.618034f, 1.0f));
    float cx = w / 2.0f + at * cosf(n * 2.399963f);
    float cy = h / 2.0f + at * sinf(n * 2.399963f);
    float ring_w = m * 0.05f, ring_r = m * (0.46f - 0.025f);

    char buf[8];
    snprintf(buf, sizeof(buf), "%d%%", pct);
    float *cov = calloc((size_t)(w + 1) * h, sizeof(*cov));
    unsigned char *img = calloc((size_t)w * h, 3);
    if (!cov || !img) {
        free(cov);
        free(img);
        return NULL;
    }
    text(cov, w, h, buf, cx, cy, m * 0.17f);

    int color = (int)(pct / 33.35f);
    const unsigned char *ring_rgb = colors[color > 2 ? 2 : color];
    const unsigned char *text_rgb = strcmp(state, "failed") ? white : colors[0];

    for (int y = 0; y < h; y++) {
        float sum = 0;
        for (int x = 0; x < w; x++) {
            sum += cov[(size_t)y * (w + 1) + x];
            float px = x + 0.5f - cx, py = y + 0.5f - cy;
            float r = sqrtf(px * px + py * py), a = 0;
            const unsigned char *c = NULL;

            float ra = clamp01(ring_w / 2 + 0.5f - fabsf(r - ring_r));
            if (ra > 0) {
                /* degrees clockwise from the top, and the nearest dash */
                float deg = atan2f(px, -py) * 180 / (float)M_PI;
                float pos = (deg - DASH / 2) / PITCH;
                int near = (int)floorf(pos + 0.5f);
                float off = fabsf(pos - near) * PITCH;
                float da = clamp01((DASH / 2 - off) * (float)M_PI / 180 * r + 0.5f);
                int i = ((near % SEGMENTS) + SEGMENTS) % SEGMENTS;
                if (da > 0 && (i == 0 || i * 100 < pct * SEGMENTS)) {
                    c = ring_rgb;
                    a = ra * da;
                }
            } else if (r < ring_r) {
                a = clamp01(fabsf(sum));
                c = text_rgb;
            }
            if (c && a > 0)
                for (int k = 0; k < 3; k++)
                    img[((size_t)y * w + x) * 3 + k] = (unsigned char)(c[k] * a);
        }
    }
    free(cov);
    return img;
}

static int write_ppm(const char *path, const unsigned char *img, int w, int h)
{
    FILE *f = fopen(path, "wb");
    if (!f) {
        perror(path);
        return 1;
    }
    fprintf(f, "P6\n%d %d\n255\n", w, h);
    fwrite(img, 3, (size_t)w * h, f);
    return fclose(f) ? 1 : 0;
}

/* Copies the image into the visible part of the framebuffer, rotated. */
static void show(int fd, unsigned char *fb, struct fb_var_screeninfo *vi,
                 const struct fb_fix_screeninfo *fi, const unsigned char *img,
                 int angle)
{
    int w = vi->xres, h = vi->yres, bpp = vi->bits_per_pixel / 8;

    for (int y = 0; y < h; y++) {
        unsigned char *row = fb + (size_t)(y + vi->yoffset) * fi->line_length;
        for (int x = 0; x < w; x++) {
            int sx = x, sy = y;
            switch (angle) {
            case 90: sx = y; sy = w - 1 - x; break;
            case 180: sx = w - 1 - x; sy = h - 1 - y; break;
            case 270: sx = h - 1 - y; sy = x; break;
            }
            unsigned char px[3] = { 0, 0, 0 };
            if (sx >= 0 && sy >= 0 && sx < w && sy < h)
                memcpy(px, &img[((size_t)sy * w + sx) * 3], 3);
            unsigned int v =
                ((unsigned)(px[0] >> (8 - vi->red.length)) << vi->red.offset) |
                ((unsigned)(px[1] >> (8 - vi->green.length)) << vi->green.offset) |
                ((unsigned)(px[2] >> (8 - vi->blue.length)) << vi->blue.offset);
            memcpy(row + (size_t)x * bpp, &v, bpp > 4 ? 4 : bpp);
        }
    }
    /* Some drivers only show what was written after a pan. */
    if (ioctl(fd, FBIOPAN_DISPLAY, vi))
        perror("FBIOPAN_DISPLAY");
}

int main(int argc, char **argv)
{
    const char *out = NULL;
    int w = 416, h = 416, opt, angle = 0;
    unsigned step = 0;

    while ((opt = getopt(argc, argv, "o:s:a:n:")) != -1) {
        switch (opt) {
        case 'o': out = optarg; break;
        case 's':
            if (sscanf(optarg, "%dx%d", &w, &h) != 2 || w < 1 || h < 1 ||
                w > 4096 || h > 4096)
                return 2;
            break;
        case 'a': angle = atoi(optarg); break;
        case 'n': step = strtoul(optarg, NULL, 10); break;
        default: return 2;
        }
    }

    if (out) {
        if (argc - optind != 2) {
            fprintf(stderr, "usage: %s -o file.ppm [-s WxH] [-n step] "
                    "charging|full|failed|battery PERCENT\n", argv[0]);
            return 2;
        }
        unsigned char *img = render(w, h, argv[optind], atoi(argv[optind + 1]),
                                    step);
        int ret = img ? write_ppm(out, img, w, h) : 1;
        free(img);
        return ret;
    }

    struct fb_var_screeninfo vi;
    struct fb_fix_screeninfo fi;
    int fd = open("/dev/fb0", O_RDWR | O_CLOEXEC);
    if (fd < 0 || ioctl(fd, FBIOGET_VSCREENINFO, &vi) ||
        ioctl(fd, FBIOGET_FSCREENINFO, &fi)) {
        perror("/dev/fb0");
        return 1;
    }
    unsigned char *fb = mmap(NULL, fi.smem_len, PROT_READ | PROT_WRITE,
                             MAP_SHARED, fd, 0);
    if (fb == MAP_FAILED) {
        perror("mmap");
        return 1;
    }

    char line_buf[128], state[16];
    int pct;
    while (fgets(line_buf, sizeof(line_buf), stdin)) {
        step = 0;
        if (sscanf(line_buf, "%15s %d %u", state, &pct, &step) < 2)
            continue;
        unsigned char *img = render(vi.xres, vi.yres, state, pct, step);
        if (!img)
            continue;
        show(fd, fb, &vi, &fi, img, angle);
        free(img);
    }
    munmap(fb, fi.smem_len);
    close(fd);
    return 0;
}
