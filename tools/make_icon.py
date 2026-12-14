#!/usr/bin/env python3
"""TEFA CODE launcher icon generator (QR pattern + golden T)."""
import os, random, math
from PIL import Image, ImageDraw, ImageFont

S = 1024
NAVY_TOP = (18, 30, 56, 255)
NAVY_BOT = (6, 11, 24, 255)
GOLD = (212, 175, 55, 255)
GOLD_LT = (240, 213, 133, 255)
WHITE = (255, 255, 255, 255)

def rounded_mask(size, radius):
    m = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(m)
    d.rounded_rectangle([0, 0, size - 1, size - 1], radius=radius, fill=255)
    return m

def vgrad(size, top, bot):
    img = Image.new("RGBA", (size, size))
    d = ImageDraw.Draw(img)
    for y in range(size):
        t = y / (size - 1)
        c = tuple(int(top[i] + (bot[i] - top[i]) * t) for i in range(4))
        d.line([(0, y), (size, y)], fill=c)
    return img

def build():
    base = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    bg = vgrad(S, NAVY_TOP, NAVY_BOT)
    base.paste(bg, (0, 0), rounded_mask(S, 210))

    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)

    # ---- QR grid ----
    margin = 186
    modules = 25
    span = S - margin * 2
    step = span / modules

    def cell(x, y):
        return (margin + x * step, margin + y * step,
                margin + (x + 1) * step, margin + (y + 1) * step)

    def finder(cx, cy):
        # 7x7 finder: outer ring + inner 3x3
        x0, y0, x1, y1 = cell(cx, cy)
        w = step
        d.rounded_rectangle([x0, y0, x1 + step * 6, y1 + step * 6],
                            radius=step * 1.4, outline=GOLD_LT, width=int(step * 1.05))
        ix0 = x0 + step * 2
        iy0 = y0 + step * 2
        d.rounded_rectangle([ix0, iy0, ix0 + step * 3, iy0 + step * 3],
                            radius=step * 0.7, fill=GOLD_LT)

    # reserve areas around finders
    reserved = set()
    for (fx, fy) in [(0, 0), (18, 0), (0, 18)]:
        for dx in range(-1, 9):
            for dy in range(-1, 9):
                reserved.add((fx + dx, fy + dy))

    # deterministic pseudo-random data modules
    rnd = random.Random(20261214)
    dim = (255, 255, 255, 70)
    for y in range(modules):
        for x in range(modules):
            if (x, y) in reserved:
                continue
            # keep center area clear for the T badge
            cx = margin + (x + 0.5) * step
            cy = margin + (y + 0.5) * step
            if abs(cx - S / 2) < step * 5.2 and abs(cy - S / 2) < step * 5.2:
                continue
            if rnd.random() > 0.48:
                x0, y0, x1, y1 = cell(x, y)
                pad = step * 0.10
                d.rounded_rectangle([x0 + pad, y0 + pad, x1 - pad, y1 - pad],
                                    radius=step * 0.30, fill=dim)

    finder(0, 0)
    finder(18, 0)
    finder(0, 18)

    # ---- center badge with golden T ----
    bs = 330
    bx = (S - bs) // 2
    by = (S - bs) // 2
    badge = Image.new("RGBA", (bs, bs), (0, 0, 0, 0))
    bd = ImageDraw.Draw(badge)
    bd.rounded_rectangle([0, 0, bs - 1, bs - 1], radius=74, fill=(9, 16, 32, 255))
    bd.rounded_rectangle([3, 3, bs - 4, bs - 4], radius=72, outline=GOLD, width=9)
    layer.alpha_composite(badge, (bx, by))

    # letter T
    font_path = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
    try:
        f = ImageFont.truetype(font_path, 250)
    except Exception:
        f = ImageFont.load_default()
    txt = "T"
    tb = d.textbbox((0, 0), txt, font=f)
    tw, th = tb[2] - tb[0], tb[3] - tb[1]
    tx = S / 2 - tw / 2 - tb[0]
    ty = S / 2 - th / 2 - tb[1] - 4
    # gold gradient text
    tmask = Image.new("L", (S, S), 0)
    ImageDraw.Draw(tmask).text((tx, ty), txt, font=f, fill=255)
    gold_grad = vgrad(S, GOLD_LT, (198, 158, 40, 255))
    layer.paste(gold_grad, (0, 0), tmask)

    base.alpha_composite(layer, (0, 0))

    # outer gold ring
    ring = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(ring).rounded_rectangle([10, 10, S - 11, S - 11], radius=200,
                                           outline=(212, 175, 55, 150), width=7)
    base.alpha_composite(ring, (0, 0))
    return base

def main():
    out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "res")
    icon = build()
    sizes = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192,
    }
    for folder, px in sizes.items():
        p = os.path.join(out, folder)
        os.makedirs(p, exist_ok=True)
        icon.resize((px, px), Image.LANCZOS).save(os.path.join(p, "ic_launcher.png"))
        rnd = icon.resize((px, px), Image.LANCZOS)
        mask = Image.new("L", (px, px), 0)
        ImageDraw.Draw(mask).ellipse([0, 0, px - 1, px - 1], fill=255)
        rnd.putalpha(mask)
        rnd.save(os.path.join(p, "ic_launcher_round.png"))
    icon.resize((512, 512), Image.LANCZOS).save(os.path.join(out, "icon_512.png"))
    print("ICON_OK")

if __name__ == "__main__":
    main()
