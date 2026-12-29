import os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")
FONT = os.path.join(RES, "font", "inter_bold.ttf")

CYAN = (47, 127, 249)
MAGENTA = (94, 160, 255)
BG = (11, 17, 32)
S = 4  # supersample


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def gradient_rgb(w, h, c0=CYAN, c1=MAGENTA):
    chans = []
    for i in range(3):
        lut = bytes(int(c0[i] + (c1[i] - c0[i]) * t / 255) for t in range(256))
        row = Image.frombytes("L", (256, 1), lut).resize((w, 1), Image.BILINEAR)
        chans.append(row.resize((w, h), Image.NEAREST))
    return Image.merge("RGB", chans)


def colorize(mask, c0=CYAN, c1=MAGENTA):
    g = gradient_rgb(mask.width, mask.height, c0, c1)
    out = Image.new("RGBA", mask.size, (0, 0, 0, 0))
    out.paste(g, (0, 0), mask)
    return out


def glow(layer, radius, strength=0.9):
    a = layer.split()[3].filter(ImageFilter.GaussianBlur(radius))
    a = a.point(lambda v: int(v * strength))
    out = layer.copy()
    out.putalpha(a)
    return out


def neon_composite(base, layer, blur):
    base.alpha_composite(glow(layer, blur))
    base.alpha_composite(layer)


def make_icon(size=512):
    w = size * S
    img = Image.new("RGBA", (w, w), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    m = int(w * 0.04)
    r = int(w * 0.22)
    d.rounded_rectangle([m, m, w - m, w - m], radius=r, fill=(16, 25, 43, 255))
    border = Image.new("L", (w, w), 0)
    ImageDraw.Draw(border).rounded_rectangle(
        [m, m, w - m, w - m], radius=r, outline=255, width=int(w * 0.035)
    )
    neon_composite(img, colorize(border), int(w * 0.02))

    # fitas em N: dois anéis inclinados em tons de azul
    ring_w, ring_h = int(w * 0.30), int(w * 0.52)
    thick = int(w * 0.055)
    left = Image.new("L", (w, w), 0)
    ImageDraw.Draw(left).ellipse(
        [w * 0.24 - ring_w / 2, w * 0.5 - ring_h / 2, w * 0.24 + ring_w / 2, w * 0.5 + ring_h / 2],
        outline=255, width=thick,
    )
    left = left.rotate(18, center=(w * 0.30, w * 0.5), resample=Image.BICUBIC)
    right = Image.new("L", (w, w), 0)
    ImageDraw.Draw(right).ellipse(
        [w * 0.70 - ring_w / 2, w * 0.5 - ring_h / 2, w * 0.70 + ring_w / 2, w * 0.5 + ring_h / 2],
        outline=255, width=thick,
    )
    right = right.rotate(-18, center=(w * 0.70, w * 0.5), resample=Image.BICUBIC)
    neon_composite(img, colorize(left, MAGENTA, CYAN), int(w * 0.018))
    neon_composite(img, colorize(right, CYAN, MAGENTA), int(w * 0.018))

    tri = Image.new("L", (w, w), 0)
    cx, cy, ts = w * 0.5, w * 0.5, w * 0.13
    ImageDraw.Draw(tri).polygon(
        [(cx - ts * 0.55, cy - ts), (cx - ts * 0.55, cy + ts), (cx + ts * 0.85, cy)], fill=255
    )
    neon_composite(img, colorize(tri, (255, 255, 255), (225, 238, 255)), int(w * 0.02))
    return img.resize((size, size), Image.LANCZOS)


def make_wordmark(height=300):
    w = height * S * 4
    h = height * S
    mask = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(mask)
    font = ImageFont.truetype(FONT, int(h * 0.72))
    text = "NTG"
    bb = d.textbbox((0, 0), text, font=font)
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    d.text(((w - tw) / 2 - bb[0], (h - th) / 2 - bb[1]), text, font=font, fill=255)
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    img.paste((255, 255, 255, 255), (0, 0), mask)
    bbox = img.getbbox()
    img = img.crop(bbox)
    return img.resize((img.width // S, img.height // S), Image.LANCZOS)


def make_banner(icon, word):
    w, h = 320 * S, 180 * S
    img = Image.new("RGBA", (w, h), BG + (255,))
    d = ImageDraw.Draw(img)
    for i in range(0, w, 24 * S):
        d.line([(i, h * 0.75), (i - w * 0.2, h)], fill=(20, 40, 70, 120), width=S)
    for j in range(6):
        y = h * 0.75 + j * j * 4 * S
        d.line([(0, y), (w, y)], fill=(20, 40, 70, 120), width=S)
    ic = icon.resize((120 * S, 120 * S), Image.LANCZOS)
    img.alpha_composite(ic, (20 * S, 30 * S))
    wr = word.resize((int(word.width * (110 * S / word.height)), 110 * S), Image.LANCZOS)
    img.alpha_composite(wr, (160 * S, 35 * S))
    return img.resize((320, 180), Image.LANCZOS)


def main():
    icon = make_icon(512)
    word = make_wordmark(300)
    nodpi = os.path.join(RES, "drawable-nodpi")
    os.makedirs(nodpi, exist_ok=True)
    word.save(os.path.join(nodpi, "ntg_wordmark.png"))
    icon.save(os.path.join(nodpi, "ntg_icon.png"))
    make_banner(icon, word).save(os.path.join(nodpi, "tv_banner.png"))
    for dpi, px in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]:
        p = os.path.join(RES, f"mipmap-{dpi}")
        os.makedirs(p, exist_ok=True)
        icon.resize((px, px), Image.LANCZOS).save(os.path.join(p, "ic_launcher.png"))
    print("ok", word.size)


if __name__ == "__main__":
    main()