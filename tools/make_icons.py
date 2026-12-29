from PIL import Image, ImageDraw, ImageFont
import os

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")
BLUE = (0, 102, 255)
CYAN = (0, 209, 255)
BG = (11, 20, 38)


def grad(w, h):
    img = Image.new("RGB", (w, h))
    d = ImageDraw.Draw(img)
    for x in range(w):
        t = x / max(1, w - 1)
        d.line([(x, 0), (x, h)], fill=tuple(int(BLUE[i] + (CYAN[i] - BLUE[i]) * t) for i in range(3)))
    return img


def icon(size):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    g = grad(size, size).convert("RGBA")
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, size - 1, size - 1], radius=int(size * 0.22), fill=255)
    img.paste(g, (0, 0), mask)
    d = ImageDraw.Draw(img)
    f = ImageFont.truetype(os.path.join(RES, "font", "anton_regular.ttf"), int(size * 0.42))
    d.text((size * 0.5, size * 0.52), "NTG", font=f, fill=(255, 255, 255, 255), anchor="mm")
    return img


for dpi, size in [("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)]:
    p = os.path.join(RES, "mipmap-" + dpi)
    os.makedirs(p, exist_ok=True)
    icon(size).save(os.path.join(p, "ic_launcher.png"))

banner = Image.new("RGBA", (320, 180), BG + (255,))
g = grad(320, 180).convert("RGBA")
m = Image.new("L", (320, 180), 0)
ImageDraw.Draw(m).rounded_rectangle([0, 0, 319, 179], radius=18, fill=255)
banner.paste(g, (0, 0), m)
d = ImageDraw.Draw(banner)
f = ImageFont.truetype(os.path.join(RES, "font", "anton_regular.ttf"), 84)
d.text((160, 92), "NTG", font=f, fill=(255, 255, 255, 255), anchor="mm")
p = os.path.join(RES, "drawable-nodpi")
os.makedirs(p, exist_ok=True)
banner.save(os.path.join(p, "tv_banner.png"))
print("icons ok")