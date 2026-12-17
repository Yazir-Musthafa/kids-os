#!/usr/bin/env python3
"""Generate colorful Kids OS bootanimation.zip with original Star-Buddy mascot (ZIP_STORED)."""

import math
from pathlib import Path
import tempfile
import zipfile
from PIL import Image, ImageDraw, ImageFont

WIDTH = 720
HEIGHT = 1280
FPS = 24

BG_COLOR = (255, 253, 246)     # Warm cream (#FFFDF6)
TEXT_DARK = (27, 36, 50)       # Deep ink (#1B2432)
TEXT_MUTED = (84, 98, 116)     # Muted ink (#546274)

SKY = (43, 154, 243)
MINT = (46, 184, 138)
SUN = (247, 183, 49)
CORAL = (255, 107, 107)
LAVENDER = (155, 123, 255)

BLOCKS = [
    ("K", CORAL, (255, 255, 255)),
    ("I", SUN, TEXT_DARK),
    ("D", SKY, (255, 255, 255)),
    ("S", MINT, (255, 255, 255)),
]


def load_font(preferred: Path, size: int) -> ImageFont.ImageFont:
    if preferred.exists():
        return ImageFont.truetype(str(preferred), size=size)
    return ImageFont.load_default()


def draw_star_mascot(draw: ImageDraw.ImageDraw, cx: int, cy: int, outer_r: int, bounce_y: int):
    cy = cy + bounce_y
    pts = []
    inner_r = int(outer_r * 0.62)
    for i in range(10):
        ang = math.radians(i * 36 - 90)
        r = outer_r if i % 2 == 0 else inner_r
        pts.append((cx + r * math.cos(ang), cy + r * math.sin(ang)))
    draw.polygon(pts, fill=SUN)
    # Soft rosy cheeks
    draw.ellipse([cx - 38, cy + 4, cx - 20, cy + 20], fill=(255, 145, 145))
    draw.ellipse([cx + 20, cy + 4, cx + 38, cy + 20], fill=(255, 145, 145))
    # Friendly eyes
    draw.ellipse([cx - 24, cy - 18, cx - 10, cy - 2], fill=TEXT_DARK)
    draw.ellipse([cx + 10, cy - 18, cx + 24, cy - 2], fill=TEXT_DARK)
    draw.ellipse([cx - 21, cy - 15, cx - 16, cy - 10], fill=(255, 255, 255))
    draw.ellipse([cx + 13, cy - 15, cx + 18, cy - 10], fill=(255, 255, 255))
    # Cheerful smile
    draw.arc([cx - 18, cy - 2, cx + 18, cy + 22], start=15, end=165, fill=TEXT_DARK, width=5)


def draw_frame(
    alpha_progress: float,
    dot_phase: int,
    bounce_phase: float,
    title_font: ImageFont.ImageFont,
    sub_font: ImageFont.ImageFont,
    block_font: ImageFont.ImageFont,
) -> Image.Image:
    img = Image.new("RGB", (WIDTH, HEIGHT), BG_COLOR)
    draw = ImageDraw.Draw(img)

    # Top pastel 5-color rainbow ribbon
    ribbon = [CORAL, SUN, MINT, SKY, LAVENDER]
    bw = WIDTH // len(ribbon)
    for idx, col in enumerate(ribbon):
        draw.rectangle([idx * bw, 0, (idx + 1) * bw + 4, 18], fill=col)

    # Mascot above Kids OS blocks
    bounce_y = int(math.sin(bounce_phase) * 10)
    draw_star_mascot(draw, WIDTH // 2, HEIGHT // 2 - 310, 74, bounce_y)

    # 2x2 rounded squircle KIDS blocks
    tile_size = 104
    gap = 18
    grid_w = tile_size * 2 + gap
    start_x = (WIDTH - grid_w) // 2
    start_y = HEIGHT // 2 - 185

    for idx, (letter, bg, fg) in enumerate(BLOCKS):
        threshold = idx * 0.18
        local_p = max(0.0, min(1.0, (alpha_progress - threshold) / 0.35)) if alpha_progress < 1.0 else 1.0
        if local_p <= 0.0:
            continue
        row, col = divmod(idx, 2)
        scale = 0.65 + 0.35 * local_p
        cur_size = int(tile_size * scale)
        cx = start_x + col * (tile_size + gap) + tile_size // 2
        cy = start_y + row * (tile_size + gap) + tile_size // 2
        x0, y0 = cx - cur_size // 2, cy - cur_size // 2
        x1, y1 = cx + cur_size // 2, cy + cur_size // 2
        draw.rounded_rectangle([x0, y0, x1, y1], radius=30, fill=bg)
        bbox = draw.textbbox((0, 0), letter, font=block_font)
        tw, th = bbox[2] - bbox[0], bbox[3] - bbox[1]
        draw.text((cx - tw // 2, cy - th // 2 - 8), letter, fill=fg, font=block_font)

    title = "Kids OS"
    tb = draw.textbbox((0, 0), title, font=title_font)
    tw = tb[2] - tb[0]
    title_y = start_y + grid_w + 42
    draw.text(((WIDTH - tw) // 2, title_y), title, fill=TEXT_DARK, font=title_font)

    subtitle = "Learn • Play • Grow Safely"
    sb = draw.textbbox((0, 0), subtitle, font=sub_font)
    sw = sb[2] - sb[0]
    draw.text(((WIDTH - sw) // 2, title_y + 80), subtitle, fill=TEXT_MUTED, font=sub_font)

    dot_y = title_y + 158
    dot_spacing = 38
    dots_start_x = WIDTH // 2 - (4 * dot_spacing) // 2
    for idx, col in enumerate(ribbon):
        r = 12 if idx == (dot_phase % len(ribbon)) else 7
        cx = dots_start_x + idx * dot_spacing
        draw.ellipse([cx - r, dot_y - r, cx + r, dot_y + r], fill=col)

    return img


def main() -> None:
    out_dir = Path(__file__).resolve().parent
    zip_path = out_dir / "bootanimation.zip"
    fonts_dir = out_dir.parent / "fonts"

    title_font = load_font(fonts_dir / "Fredoka-Display.ttf", 66)
    sub_font = load_font(fonts_dir / "Nunito-Regular.ttf", 28)
    block_font = load_font(fonts_dir / "Fredoka-Display.ttf", 54)

    with tempfile.TemporaryDirectory() as tmp:
        tmp_path = Path(tmp)
        part0_dir = tmp_path / "part0"
        part1_dir = tmp_path / "part1"
        part0_dir.mkdir(parents=True, exist_ok=True)
        part1_dir.mkdir(parents=True, exist_ok=True)

        for i in range(24):
            frame = draw_frame(i / 23.0, i // 4, i * 0.25, title_font, sub_font, block_font)
            frame.save(part0_dir / f"frame_{i:04d}.png", format="PNG")

        for i in range(20):
            frame = draw_frame(1.0, i // 4, i * (2 * math.pi / 20), title_font, sub_font, block_font)
            frame.save(part1_dir / f"frame_{i:04d}.png", format="PNG")

        desc_path = tmp_path / "desc.txt"
        desc_path.write_text(f"{WIDTH} {HEIGHT} {FPS}\np 1 0 part0\np 0 0 part1\n", encoding="utf-8")

        with zipfile.ZipFile(zip_path, mode="w", compression=zipfile.ZIP_STORED) as zf:
            zf.write(desc_path, arcname="desc.txt")
            for folder in (part0_dir, part1_dir):
                for png in sorted(folder.glob("*.png")):
                    zf.write(png, arcname=f"{folder.name}/{png.name}")

    print(f"Generated {zip_path} ({zip_path.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
