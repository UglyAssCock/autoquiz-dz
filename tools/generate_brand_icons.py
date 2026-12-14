#!/usr/bin/env python3
"""
Generates Android launcher icons (legacy, round, adaptive foreground, in-app logo,
and Play Store 512x512 high-res icon) directly from the supplied AutoQUIZ DZ icon PNG.
"""
import os
import sys
from PIL import Image, ImageDraw

def rounded_rect_mask(size: int, radius: int) -> Image.Image:
    scale = 4
    big = Image.new("L", (size * scale, size * scale), 0)
    draw = ImageDraw.Draw(big)
    draw.rounded_rectangle(
        (0, 0, size * scale - 1, size * scale - 1),
        radius=radius * scale,
        fill=255,
    )
    return big.resize((size, size), Image.Resampling.LANCZOS)

def circle_mask(size: int) -> Image.Image:
    scale = 4
    big = Image.new("L", (size * scale, size * scale), 0)
    draw = ImageDraw.Draw(big)
    draw.ellipse((0, 0, size * scale - 1, size * scale - 1), fill=255)
    return big.resize((size, size), Image.Resampling.LANCZOS)

def main():
    if len(sys.argv) < 3:
        print("Usage: generate_brand_icons.py <icon_png_path> <project_root>")
        sys.exit(1)

    src_path = sys.argv[1]
    project_root = sys.argv[2]
    res_dir = os.path.join(project_root, "app", "src", "main", "res")
    playstore_dir = os.path.join(project_root, "playstore")
    os.makedirs(playstore_dir, exist_ok=True)

    src = Image.open(src_path).convert("RGBA")
    # Slightly crop outer 1.5% black border frame so full artwork fills edge-to-edge cleanly
    w, h = src.size
    inset = int(w * 0.015)
    core = src.crop((inset, inset, w - inset, h - inset)).resize((1024, 1024), Image.Resampling.LANCZOS)

    # 1. Play Store 512x512 full-bleed PNG (Google Play applies its own 20% corner radius automatically)
    playstore_512 = core.resize((512, 512), Image.Resampling.LANCZOS).convert("RGB")
    playstore_512.save(os.path.join(playstore_dir, "ic_launcher_playstore_512.png"), optimize=True)

    # 2. In-app rounded logo badge (384x384 RGBA)
    drawable_dir = os.path.join(res_dir, "drawable")
    os.makedirs(drawable_dir, exist_ok=True)
    badge_size = 384
    badge_img = core.resize((badge_size, badge_size), Image.Resampling.LANCZOS)
    badge_img.putalpha(rounded_rect_mask(badge_size, int(badge_size * 0.21)))
    badge_img.save(os.path.join(drawable_dir, "app_logo_badge.png"), optimize=True)

    # 3. Legacy + Round + Adaptive Foreground mipmaps across Android densities
    # Legacy launcher sizes (48dp base) and Adaptive foreground sizes (108dp base)
    densities = {
        "mipmap-mdpi": (48, 108),
        "mipmap-hdpi": (72, 162),
        "mipmap-xhdpi": (96, 216),
        "mipmap-xxhdpi": (144, 324),
        "mipmap-xxxhdpi": (192, 432),
    }

    for folder, (legacy_px, adaptive_px) in densities.items():
        out_dir = os.path.join(res_dir, folder)
        os.makedirs(out_dir, exist_ok=True)

        # Legacy rounded-square icon
        legacy = core.resize((legacy_px, legacy_px), Image.Resampling.LANCZOS)
        legacy.putalpha(rounded_rect_mask(legacy_px, int(legacy_px * 0.20)))
        legacy.save(os.path.join(out_dir, "ic_launcher.png"), optimize=True)

        # Round launcher icon
        rnd = core.resize((legacy_px, legacy_px), Image.Resampling.LANCZOS)
        rnd.putalpha(circle_mask(legacy_px))
        rnd.save(os.path.join(out_dir, "ic_launcher_round.png"), optimize=True)

        # Adaptive icon foreground (108dp canvas, artwork centered inside 72dp visible mask = 66.7% with smooth rounded badge)
        fg_canvas = Image.new("RGBA", (adaptive_px, adaptive_px), (0, 0, 0, 0))
        inner_px = int(adaptive_px * 0.68)
        fg_art = core.resize((inner_px, inner_px), Image.Resampling.LANCZOS)
        fg_art.putalpha(rounded_rect_mask(inner_px, int(inner_px * 0.20)))
        offset = (adaptive_px - inner_px) // 2
        fg_canvas.paste(fg_art, (offset, offset), fg_art)
        fg_canvas.save(os.path.join(out_dir, "ic_launcher_foreground.png"), optimize=True)

    print("Generated all launcher icons, adaptive foregrounds, in-app logo badge, and Play Store 512px artwork.")

if __name__ == "__main__":
    main()
