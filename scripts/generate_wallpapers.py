#!/usr/bin/env python3
"""Generate 7 original, royalty-free kid-friendly wallpapers (1080x2400 PNG)."""

import math
from pathlib import Path
from PIL import Image, ImageDraw

W, H = 1080, 2400


def lerp_color(c1, c2, t):
    return tuple(int(c1[i] + (c2[i] - c1[i]) * t) for i in range(3))


def vertical_gradient(top_rgb, bottom_rgb) -> Image.Image:
    img = Image.new("RGB", (W, H))
    px = img.load()
    for y in range(H):
        t = y / (H - 1)
        col = lerp_color(top_rgb, bottom_rgb, t)
        for x in range(W):
            px[x, y] = col
    return img


def draw_cloud(draw: ImageDraw.ImageDraw, cx: int, cy: int, scale: float, color=(255, 255, 255)):
    circles = [(-60, 10, 52), (0, -16, 68), (64, 8, 50), (0, 20, 56)]
    for dx, dy, r in circles:
        x0 = cx + int((dx - r) * scale)
        y0 = cy + int((dy - r) * scale)
        x1 = cx + int((dx + r) * scale)
        y1 = cy + int((dy + r) * scale)
        draw.ellipse([x0, y0, x1, y1], fill=color)


def draw_star(draw: ImageDraw.ImageDraw, cx: int, cy: int, outer_r: int, color):
    pts = []
    inner_r = int(outer_r * 0.45)
    for i in range(10):
        ang = math.radians(i * 36 - 90)
        r = outer_r if i % 2 == 0 else inner_r
        pts.append((cx + r * math.cos(ang), cy + r * math.sin(ang)))
    draw.polygon(pts, fill=color)


def make_sunny_meadow() -> Image.Image:
    img = vertical_gradient((146, 213, 255), (236, 249, 255))
    d = ImageDraw.Draw(img)
    # Soft sun glow
    d.ellipse([760, 140, 1020, 400], fill=(255, 238, 173))
    d.ellipse([800, 180, 980, 360], fill=(255, 214, 92))
    # Fluffy clouds
    draw_cloud(d, 250, 360, 1.4, (255, 255, 255))
    draw_cloud(d, 800, 620, 1.1, (245, 251, 255))
    # Rolling hills
    d.ellipse([-260, 1680, 940, 2520], fill=(134, 224, 188))
    d.ellipse([220, 1760, 1380, 2600], fill=(94, 214, 172))
    d.ellipse([-140, 1940, 1220, 2720], fill=(64, 191, 146))
    return img


def make_clouds() -> Image.Image:
    img = vertical_gradient((176, 224, 255), (255, 245, 232))
    d = ImageDraw.Draw(img)
    draw_cloud(d, 220, 340, 1.5, (255, 255, 255))
    draw_cloud(d, 820, 520, 1.3, (255, 252, 248))
    draw_cloud(d, 380, 980, 1.7, (255, 255, 255))
    draw_cloud(d, 860, 1420, 1.4, (255, 250, 245))
    draw_cloud(d, 240, 1840, 1.8, (255, 255, 255))
    return img


def make_stars() -> Image.Image:
    img = vertical_gradient((14, 22, 41), (35, 51, 87))
    d = ImageDraw.Draw(img)
    # Crescent moon
    d.ellipse([760, 220, 960, 420], fill=(255, 224, 130))
    d.ellipse([815, 200, 1005, 390], fill=(17, 26, 48))
    # Twinkling stars
    stars = [
        (180, 310, 22, (255, 214, 102)), (460, 240, 14, (168, 218, 255)),
        (640, 480, 26, (255, 214, 102)), (260, 740, 18, (194, 174, 255)),
        (860, 820, 20, (109, 227, 184)), (510, 1120, 24, (255, 214, 102)),
        (190, 1360, 16, (168, 218, 255)), (780, 1580, 22, (255, 169, 107)),
        (360, 1820, 28, (255, 214, 102)), (880, 2020, 18, (194, 174, 255)),
    ]
    for sx, sy, sr, col in stars:
        draw_star(d, sx, sy, sr, col)
    return img


def make_planets() -> Image.Image:
    img = vertical_gradient((24, 29, 64), (54, 46, 98))
    d = ImageDraw.Draw(img)
    # Coral ringed planet
    d.ellipse([180, 560, 540, 920], fill=(255, 134, 128))
    d.arc([80, 670, 640, 820], start=15, end=195, fill=(255, 214, 102), width=22)
    # Mint planet
    d.ellipse([690, 1180, 930, 1420], fill=(94, 214, 172))
    # Sky moon
    d.ellipse([220, 1620, 380, 1780], fill=(121, 198, 255))
    for sx, sy, sr in [(160, 280, 16), (760, 340, 22), (880, 760, 14), (420, 1280, 18), (680, 1880, 20)]:
        draw_star(d, sx, sy, sr, (255, 232, 160))
    return img


def make_hills() -> Image.Image:
    img = vertical_gradient((255, 243, 214), (255, 220, 204))
    d = ImageDraw.Draw(img)
    d.ellipse([390, 320, 690, 620], fill=(255, 194, 102))
    d.ellipse([-240, 1360, 920, 2240], fill=(177, 151, 252))
    d.ellipse([220, 1520, 1380, 2400], fill=(98, 182, 255))
    d.ellipse([-200, 1760, 1280, 2680], fill=(94, 214, 172))
    return img


def make_rainbow() -> Image.Image:
    img = vertical_gradient((165, 222, 255), (244, 250, 255))
    d = ImageDraw.Draw(img)
    bands = [
        (255, 134, 128),
        (255, 186, 107),
        (255, 220, 102),
        (110, 222, 176),
        (118, 194, 255),
        (177, 151, 252),
    ]
    cx, cy = W // 2, 1480
    for idx, col in enumerate(bands):
        r = 720 - idx * 54
        d.arc([cx - r, cy - r, cx + r, cy + r], start=180, end=360, fill=col, width=56)
    draw_cloud(d, 200, 1490, 1.8, (255, 255, 255))
    draw_cloud(d, 880, 1490, 1.8, (255, 255, 255))
    draw_cloud(d, 540, 420, 1.3, (255, 255, 255))
    return img


def make_underwater() -> Image.Image:
    img = vertical_gradient((92, 214, 229), (26, 114, 184))
    d = ImageDraw.Draw(img)
    # Bubbles
    for bx, by, br in [(220, 520, 34), (290, 420, 20), (820, 680, 44), (760, 560, 22), (460, 1240, 28)]:
        d.ellipse([bx - br, by - br, bx + br, by + br], outline=(210, 248, 255), width=6)
    # Friendly geometric fish (coral & sunny)
    d.ellipse([240, 900, 420, 1010], fill=(255, 134, 128))
    d.polygon([(245, 955), (185, 910), (185, 1000)], fill=(255, 134, 128))
    d.ellipse([640, 1420, 800, 1510], fill=(255, 209, 92))
    d.polygon([(795, 1465), (850, 1425), (850, 1505)], fill=(255, 209, 92))
    # Seafloor waves
    d.ellipse([-220, 1980, 1300, 2600], fill=(94, 214, 172))
    return img


def main() -> None:
    launcher_res = Path("/Users/yazir/Desktop/SRP2/kids-os/aosp-overlay/packages/apps/KidsLauncher/src/main/res/drawable-nodpi")
    settings_res = Path("/Users/yazir/Desktop/SRP2/kids-os/aosp-overlay/packages/apps/KidsSettings/src/main/res/drawable-nodpi")
    aosp_default = Path("/Users/yazir/Desktop/SRP2/kids-os/aosp-overlay/device/kids/kidsos_x86_64/overlay/frameworks/base/core/res/res/drawable-nodpi")
    for p in (launcher_res, settings_res, aosp_default):
        p.mkdir(parents=True, exist_ok=True)

    generators = {
        "wallpaper_sunny_meadow.png": make_sunny_meadow,
        "wallpaper_clouds.png": make_clouds,
        "wallpaper_stars.png": make_stars,
        "wallpaper_planets.png": make_planets,
        "wallpaper_hills.png": make_hills,
        "wallpaper_rainbow.png": make_rainbow,
        "wallpaper_underwater.png": make_underwater,
    }
    for name, fn in generators.items():
        img = fn()
        img.save(launcher_res / name, format="PNG")
        img.save(settings_res / name, format="PNG")
        if name == "wallpaper_sunny_meadow.png":
            img.save(aosp_default / "default_wallpaper.png", format="PNG")
    print(f"Generated {len(generators)} wallpapers + AOSP default_wallpaper.png")


if __name__ == "__main__":
    main()
