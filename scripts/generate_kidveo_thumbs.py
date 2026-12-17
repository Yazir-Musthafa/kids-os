#!/usr/bin/env python3
"""Generate crisp KidVeo thumbnails (16:9 and 9:16) and offline catalog JSON."""

import json
import math
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

OUT_DIR = Path("/Users/yazir/Desktop/SRP2/kids-os/aosp-overlay/packages/apps/KidVeo/src/main/assets")
THUMBS = OUT_DIR / "thumbs"
FONTS_DIR = Path("/Users/yazir/Desktop/SRP2/kids-os/aosp-overlay/device/kids/kidsos_x86_64/fonts")


def load_font(size: int) -> ImageFont.ImageFont:
    p = FONTS_DIR / "Fredoka-Display.ttf"
    if p.exists():
        return ImageFont.truetype(str(p), size=size)
    return ImageFont.load_default()


def draw_thumb(filename: str, w: int, h: int, bg1, bg2, accent, title: str, badge: str) -> None:
    img = Image.new("RGB", (w, h))
    px = img.load()
    for y in range(h):
        t = y / max(1, h - 1)
        col = tuple(int(bg1[i] + (bg2[i] - bg1[i]) * t) for i in range(3))
        for x in range(w):
            px[x, y] = col

    d = ImageDraw.Draw(img)
    # Decorative circles/stars
    d.ellipse([int(w * 0.68), int(h * 0.1), int(w * 0.94), int(h * 0.56)], fill=accent)
    d.ellipse([int(w * 0.08), int(h * 0.55), int(w * 0.24), int(h * 0.82)], fill=(255, 255, 255))

    font = load_font(36 if w > h else 30)
    d.text((32, int(h * 0.22)), title, fill=(255, 255, 255), font=font)
    sub_font = load_font(22)
    d.rounded_rectangle([32, int(h * 0.44), 32 + 160, int(h * 0.44) + 42], radius=21, fill=(255, 255, 255))
    d.text((48, int(h * 0.44) + 8), badge, fill=(27, 36, 50), font=sub_font)
    img.save(THUMBS / filename, format="PNG")


def main() -> None:
    THUMBS.mkdir(parents=True, exist_ok=True)
    thumbs = [
        ("thumb_solar.png", 640, 360, (20, 35, 72), (43, 86, 158), (247, 183, 49), "Solar System", "Science"),
        ("thumb_fractions.png", 640, 360, (43, 154, 243), (98, 182, 255), (255, 107, 107), "Pizza Fractions", "Learn"),
        ("thumb_water.png", 640, 360, (46, 184, 138), (94, 214, 172), (255, 235, 168), "Raindrop Trip", "Science"),
        ("thumb_alphabet.png", 640, 360, (155, 123, 255), (194, 174, 255), (255, 209, 92), "ABC Rhyme Song", "Songs"),
        ("thumb_owl.png", 640, 360, (255, 134, 128), (255, 169, 107), (255, 235, 168), "Curious Owl", "Stories"),
        ("thumb_paper_craft.png", 640, 360, (92, 214, 229), (43, 154, 243), (255, 209, 92), "Origami Rocket", "Art"),
        ("thumb_dolphins.png", 640, 360, (26, 114, 184), (92, 214, 229), (255, 134, 128), "Happy Dolphins", "Animals"),
        ("thumb_coding.png", 640, 360, (27, 36, 50), (65, 90, 130), (94, 214, 172), "Robot Steps", "Learn"),
        ("short_stars.png", 360, 640, (24, 29, 64), (80, 56, 138), (255, 209, 92), "Star Fact!", "Quick Fun"),
        ("short_frog.png", 360, 640, (46, 184, 138), (28, 130, 96), (255, 209, 92), "Tree Frog Jump", "Animals"),
        ("short_colors.png", 360, 640, (255, 107, 107), (255, 169, 107), (98, 182, 255), "Mix Colors!", "Art"),
        ("short_count.png", 360, 640, (43, 154, 243), (155, 123, 255), (94, 214, 172), "Count to 10", "Songs"),
    ]
    for args in thumbs:
        draw_thumb(*args)

    catalog = [
        {
            "id": "kv_solar",
            "title": "Exploring the Solar System: Meet All 8 Planets",
            "channelName": "Sky Science Kids",
            "channelBadge": "SS",
            "channelColor": "#2B9AF3",
            "category": "Science",
            "durationLabel": "0:06",
            "viewsLabel": "1.2K watches • Learning Pick",
            "description": "Fly past the Sun, rocky Mercury, bright Venus, home Earth, red Mars, and giant Jupiter in this offline science clip.",
            "thumbnailAsset": "thumbs/thumb_solar.png",
            "rawResName": "vid_solar_system",
            "isShort": False,
            "captions": [
                "Welcome aboard! Today we visit the Sun and eight planets.",
                "Mercury orbits fastest, while Jupiter is the largest planet!"
            ]
        },
        {
            "id": "kv_fractions",
            "title": "Pizza Fractions Made Easy — Halves & Quarters",
            "channelName": "Number Buddies",
            "channelBadge": "NB",
            "channelColor": "#FF6B6B",
            "category": "Learn",
            "durationLabel": "0:06",
            "viewsLabel": "980 watches • Math Helper",
            "description": "Slice a giant sunny pizza into equal halves, thirds, and quarters to understand numerators and denominators.",
            "thumbnailAsset": "thumbs/thumb_fractions.png",
            "rawResName": "vid_pizza_fractions",
            "isShort": False,
            "captions": [
                "Cut one whole pizza into four equal slices.",
                "Two quarters make one half!"
            ]
        },
        {
            "id": "kv_water",
            "title": "Journey of a Raindrop: Clouds to Rivers",
            "channelName": "Earth Explorers",
            "channelBadge": "EE",
            "channelColor": "#2EB88A",
            "category": "Science",
            "durationLabel": "0:06",
            "viewsLabel": "840 watches • Nature",
            "description": "Follow a cheerful raindrop through evaporation, fluffy cloud condensation, and gentle rainfall.",
            "thumbnailAsset": "thumbs/thumb_water.png",
            "rawResName": "vid_water_cycle",
            "isShort": False,
            "captions": [
                "Warm sunshine lifts water vapor into the sky.",
                "Cooling vapor forms fluffy clouds!"
            ]
        },
        {
            "id": "kv_alphabet",
            "title": "Sunny Morning Alphabet & Phonics Sing-Along",
            "channelName": "Melody Meadow",
            "channelBadge": "MM",
            "channelColor": "#9B7BFF",
            "category": "Songs",
            "durationLabel": "0:06",
            "viewsLabel": "2.4K watches • Music",
            "description": "Clap along with friendly phonics sounds and playful letter rhythms for early readers.",
            "thumbnailAsset": "thumbs/thumb_alphabet.png",
            "rawResName": "vid_pizza_fractions",
            "isShort": False,
            "captions": [
                "A is for Apple, B is for Bear!",
                "Sing every letter loud and clear!"
            ]
        },
        {
            "id": "kv_owl",
            "title": "The Curious Little Owl and the Hidden Stars",
            "channelName": "Storybook Corner",
            "channelBadge": "SC",
            "channelColor": "#F7B731",
            "category": "Stories",
            "durationLabel": "0:06",
            "viewsLabel": "1.5K watches • Bedtime Story",
            "description": "Pip the Owl learns that stars keep shining even above cloudy skies.",
            "thumbnailAsset": "thumbs/thumb_owl.png",
            "rawResName": "vid_solar_system",
            "isShort": False,
            "captions": [
                "Pip looked past the clouds and smiled.",
                "Curiosity lights up every night!"
            ]
        },
        {
            "id": "kv_origami",
            "title": "Fold an Origami Paper Rocket in 5 Easy Steps",
            "channelName": "Crafty Hands",
            "channelBadge": "CH",
            "channelColor": "#5CD6E5",
            "category": "Art",
            "durationLabel": "0:06",
            "viewsLabel": "760 watches • Creative",
            "description": "Grab colorful paper and fold crisp triangles to build your own rocket ship.",
            "thumbnailAsset": "thumbs/thumb_paper_craft.png",
            "rawResName": "vid_water_cycle",
            "isShort": False,
            "captions": [
                "Fold both corners cleanly toward the center line.",
                "Ready for paper rocket liftoff!"
            ]
        },
        {
            "id": "kv_dolphins",
            "title": "Meet Playful Dolphins in the Coral Lagoon",
            "channelName": "Ocean Friends",
            "channelBadge": "OF",
            "channelColor": "#2B9AF3",
            "category": "Animals",
            "durationLabel": "0:06",
            "viewsLabel": "1.9K watches • Wildlife",
            "description": "Discover how dolphins communicate with gentle clicks and whistles under the waves.",
            "thumbnailAsset": "thumbs/thumb_dolphins.png",
            "rawResName": "vid_water_cycle",
            "isShort": False,
            "captions": [
                "Dolphins live and play in friendly family pods.",
                "They breathe air at the ocean surface!"
            ]
        },
        {
            "id": "kv_coding",
            "title": "Think Like a Robot: Fun Step-by-Step Algorithms",
            "channelName": "Kids Code Club",
            "channelBadge": "KC",
            "channelColor": "#2EB88A",
            "category": "Learn",
            "durationLabel": "0:06",
            "viewsLabel": "1.1K watches • Coding",
            "description": "Learn how ordered instructions help robots solve puzzles cleanly.",
            "thumbnailAsset": "thumbs/thumb_coding.png",
            "rawResName": "vid_solar_system",
            "isShort": False,
            "captions": [
                "An algorithm is a clear list of steps.",
                "Step 1, Step 2, Debug & Celebrate!"
            ]
        },
        {
            "id": "kv_short_stars",
            "title": "Why Do Stars Twinkle? Quick Science!",
            "channelName": "Sky Science Kids",
            "channelBadge": "SS",
            "channelColor": "#9B7BFF",
            "category": "Science",
            "durationLabel": "0:06",
            "viewsLabel": "3.1K watches",
            "description": "Starlight bends gently through moving air in Earth's sky!",
            "thumbnailAsset": "thumbs/short_stars.png",
            "rawResName": "vid_quick_fun",
            "isShort": True,
            "captions": ["Air layers bend starlight so stars twinkle!"]
        },
        {
            "id": "kv_short_frog",
            "title": "How Far Can a Tree Frog Jump?",
            "channelName": "Ocean Friends",
            "channelBadge": "OF",
            "channelColor": "#2EB88A",
            "category": "Animals",
            "durationLabel": "0:06",
            "viewsLabel": "2.2K watches",
            "description": "Tiny tree frogs jump up to 20 times their own length!",
            "thumbnailAsset": "thumbs/short_frog.png",
            "rawResName": "vid_quick_fun",
            "isShort": True,
            "captions": ["Boing! Twenty times its body length!"]
        },
        {
            "id": "kv_short_colors",
            "title": "Blue + Yellow = Minty Green Magic!",
            "channelName": "Crafty Hands",
            "channelBadge": "CH",
            "channelColor": "#FF6B6B",
            "category": "Art",
            "durationLabel": "0:06",
            "viewsLabel": "1.7K watches",
            "description": "Mix primary colors to unlock bright new paint shades.",
            "thumbnailAsset": "thumbs/short_colors.png",
            "rawResName": "vid_quick_fun",
            "isShort": True,
            "captions": ["Mix sky blue and sunny yellow for green!"]
        },
        {
            "id": "kv_short_count",
            "title": "Clap & Count to 10 Groove",
            "channelName": "Melody Meadow",
            "channelBadge": "MM",
            "channelColor": "#2B9AF3",
            "category": "Songs",
            "durationLabel": "0:06",
            "viewsLabel": "4.0K watches",
            "description": "Count 1 to 10 in rhythm with musical chimes.",
            "thumbnailAsset": "thumbs/short_count.png",
            "rawResName": "vid_quick_fun",
            "isShort": True,
            "captions": ["1, 2, 3, 4, 5 — clap along!"]
        }
    ]
    (OUT_DIR / "kidveo_catalog.json").write_text(json.dumps(catalog, indent=2), encoding="utf-8")
    print(f"Generated {len(thumbs)} thumbnails and kidveo_catalog.json")


if __name__ == "__main__":
    main()
