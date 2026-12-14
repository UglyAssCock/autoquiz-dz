#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Processes the user-supplied POV and Tests reference images plus the generated
Algerian traffic police officer and top-down road scene images into optimized
Android WebP drawables in app/src/main/res/drawable/.
"""
import os
from PIL import Image, ImageDraw, ImageFilter

ARTIFACT_DIR = "/home/antigravity/.gemini/jetski/brain/v1/default/jetski_remote_agents_3p_devbox/1865d778-c295-49a3-94c0-d8c65db58f49"
UPLOAD_DIR = "/home/antigravity/upload/7c944088-2fc0-43b5-b8aa-25ddec5e4954"
PROJECT_ROOT = "/home/antigravity/UglyAssCock/autoquiz-dz"
DRAWABLE_DIR = os.path.join(PROJECT_ROOT, "app", "src", "main", "res", "drawable")


def save_webp(img: Image.Image, name: str, max_dim: int = 720, quality: int = 86):
    w, h = img.size
    if max(w, h) > max_dim:
        scale = max_dim / float(max(w, h))
        img = img.resize((int(w * scale), int(h * scale)), Image.Resampling.LANCZOS)
    out_path = os.path.join(DRAWABLE_DIR, f"{name}.webp")
    img.save(out_path, "WEBP", quality=quality, method=6)
    print(f"Saved {out_path} ({img.size[0]}x{img.size[1]}, {os.path.getsize(out_path) // 1024} KB)")


def main():
    os.makedirs(DRAWABLE_DIR, exist_ok=True)

    # 1. Six Real Algerian Traffic Police Officer (Cop) Drawables
    cop_files = {
        "img_cop_arm_up": "cop_arm_vertical_1797229706314.jpg",
        "img_cop_front_stop": "cop_stop_front_1797229847191.jpg",
        "img_cop_profile_go": "cop_profile_pass_1797229704390.jpg",
        "img_cop_slow_down": "cop_slow_down_1797229877668.jpg",
        "img_cop_pull_over": "cop_pull_over_1797229881275.jpg",
        "img_cop_night_baton": "cop_night_baton_1797229702579.jpg",
    }
    for out_name, src_file in cop_files.items():
        p = os.path.join(ARTIFACT_DIR, src_file)
        im = Image.open(p).convert("RGB")
        save_webp(im, out_name, max_dim=512, quality=86)

    # 2. Three Photorealistic Top-Down Empty Road Canvases (for dynamic multi-car & sign overlays)
    road_files = {
        "img_topdown_cross": "topdown_cross_empty_1797229881178.jpg",
        "img_topdown_roundabout": "topdown_roundabout_empty_1797229909649.jpg",
        "img_topdown_straight": "topdown_straight_road_1797229882376.jpg",
    }
    for out_name, src_file in road_files.items():
        p = os.path.join(ARTIFACT_DIR, src_file)
        im = Image.open(p).convert("RGB")
        save_webp(im, out_name, max_dim=768, quality=85)

    # 3. Direct Visual Extracts from User's Uploaded Test Image (file_00000000308881f4978c550c90f2ae1a.png)
    test_ref = Image.open(os.path.join(UPLOAD_DIR, "file_00000000308881f4978c550c90f2ae1a.png")).convert("RGB")
    tw, th = test_ref.size  # 682 x 1024

    # Header glowing blue car badge (x=72..210, y=6..70)
    car_header = test_ref.crop((72, 6, 210, 70))
    save_webp(car_header, "img_tests_header_car", max_dim=320, quality=90)

    # Exact Scene 01 (2-car unmarked intersection: blue bottom, red right) -> x=30..652, y=189..374
    scene_01 = test_ref.crop((30, 189, tw - 30, 374))
    save_webp(scene_01, "img_ref_scene_cross_2cars", max_dim=768, quality=88)

    # Exact Scene 02 (roundabout yield: white car inside left, blue car bottom entry) -> x=30..652, y=815..998
    scene_02 = test_ref.crop((30, 815, tw - 30, 998))
    save_webp(scene_02, "img_ref_scene_roundabout_2cars", max_dim=768, quality=88)

    # 4. Direct Visual Extracts from User's Uploaded POV Image (Gemini_Generated_Image_asuy6zasuy6zasuy.jpeg)
    pov_ref = Image.open(os.path.join(UPLOAD_DIR, "Gemini_Generated_Image_asuy6zasuy6zasuy.jpeg")).convert("RGB")
    pw, ph = pov_ref.size  # 576 x 1024

    # Clean POV hero preview (windshield + steering wheel + dashboard, below English top box and above bottom labels)
    pov_hero = pov_ref.crop((0, 164, pw, 778))
    save_webp(pov_hero, "img_pov_hero_preview", max_dim=720, quality=86)

    # Clean lower cockpit console base (y=502..810: dashboard gauges housing, infotainment GPS, vents, climate knobs, shifter)
    pov_console = pov_ref.crop((0, 502, pw, 812))
    save_webp(pov_console, "img_pov_dashboard_console", max_dim=720, quality=86)


if __name__ == "__main__":
    main()
