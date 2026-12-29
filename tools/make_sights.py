#!/usr/bin/env python3
"""Generate only the first-person aiming models and texture atlases for three guns.

Run from the repository root: python tools/make_sights.py
The atlas is 512x512: sixteen 128px material tiles in a 4x4 grid.
"""
from __future__ import annotations

import json
import math
import random
from pathlib import Path
from typing import Iterable

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/zombieapocalypsepm"
MODELS = ASSETS / "models/item"
TEXTURES = ASSETS / "textures/item"
MOD_TEXTURE = "zombieapocalypsepm:item/"
ATLAS_SIZE = 512
TILE_SIZE = 128

# Every tile is a material swatch. UVs use Minecraft's 0..16 model space,
# therefore one 128px tile occupies exactly four UV units.
MATERIALS = {
    "glock_17": [
        (31, 33, 38),   # 0: matte slide steel
        (48, 50, 56),   # 1: slide bevel / satin steel
        (25, 27, 31),   # 2: deep metal and controls
        (226, 229, 225),# 3: pale sight paint
        (39, 42, 47),   # 4: polymer frame
        (56, 59, 64),   # 5: polymer grip panels
        (16, 18, 21),   # 6: shadowed recess
        (91, 96, 103),  # 7: steel pin edges
        (68, 71, 76),   # 8: fine edge highlights
        (22, 24, 28),   # 9: deep black
        (112, 117, 123),# 10: worn steel
        (34, 36, 41),   # 11: frame edge
        (43, 46, 51),   # 12: polymer side
        (73, 77, 83),   # 13: subtle metal accent
        (13, 15, 18),   # 14: shadow
        (52, 55, 60),   # 15: spare dark steel
    ],
    "aps": [
        (47, 57, 70),   # 0: blued steel
        (65, 77, 91),   # 1: cool steel bevel
        (27, 35, 47),   # 2: dark blued recess
        (174, 34, 29),  # 3: red front-sight point
        (112, 69, 43),  # 4: walnut grip
        (139, 88, 55),  # 5: warm walnut highlight
        (73, 43, 29),   # 6: dark wood edge
        (91, 105, 119), # 7: steel pins and edges
        (31, 40, 53),   # 8: deep blue shadow
        (155, 103, 66), # 9: wood grain accent
        (19, 25, 34),   # 10: black recess
        (76, 89, 103),  # 11: satin steel
        (105, 65, 43),  # 12: walnut side
        (39, 49, 62),   # 13: dark blue steel
        (185, 190, 191),# 14: tiny metal glints
        (56, 66, 78),   # 15: secondary blued steel
    ],
    "mp5": [
        (27, 29, 32),   # 0: matte receiver
        (43, 46, 50),   # 1: polymer buttpad
        (67, 71, 76),   # 2: parkerized steel rails
        (13, 15, 17),   # 3: aperture and recess
        (108, 112, 116),# 4: edge highlight
        (36, 39, 43),   # 5: handguard polymer
        (53, 57, 62),   # 6: satin metal
        (20, 22, 25),   # 7: shadowed body
        (80, 84, 88),   # 8: worn metal edge
        (15, 17, 20),   # 9: slot interior
        (95, 99, 102),  # 10: subdued rail highlight
        (32, 35, 39),   # 11: grip polymer
        (47, 50, 54),   # 12: stock structure
        (24, 26, 29),   # 13: dark steel
        (130, 132, 132),# 14: minimal sight glint
        (58, 61, 65),   # 15: second polymer tone
    ],
}


def _lerp(a: int, b: int, t: float) -> int:
    return int(round(a + (b - a) * t))


def _tile_texture(base: tuple[int, int, int], material: str, seed: int) -> Image.Image:
    """Create a clean 128px material tile with soft lighting and very restrained detail."""
    rng = random.Random(seed)
    im = Image.new("RGBA", (TILE_SIZE, TILE_SIZE), (*base, 255))
    px = im.load()
    # Smooth vertical illumination: equal-colour rows compress well and avoid pixel noise.
    for y in range(TILE_SIZE):
        ty = y / (TILE_SIZE - 1)
        light = 1.12 - 0.23 * ty
        row = tuple(max(0, min(255, int(c * light))) for c in base) + (255,)
        for x in range(TILE_SIZE):
            px[x, y] = row

    d = ImageDraw.Draw(im)
    if material == "metal":
        bright = tuple(min(255, int(c * 1.28 + 5)) for c in base) + (255,)
        shadow = tuple(max(0, int(c * 0.63)) for c in base) + (255,)
        # A few short machining marks, kept understated and irregular.
        for y in (31, 67, 96):
            x0 = rng.randint(17, 32)
            x1 = rng.randint(92, 111)
            d.line((x0, y, x1, y), fill=bright, width=1)
        for _ in range(2):
            x = rng.randint(24, 100)
            y = rng.randint(38, 104)
            d.line((x, y, x + rng.randint(5, 9), y), fill=shadow, width=1)
        # Soft edge shading gives the metal sample a shallow bevel.
        d.line((0, 119, 127, 119), fill=shadow, width=2)

    elif material == "polymer":
        # A small set of broad, low-contrast mold marks; no repeated speckle pattern.
        low = tuple(max(0, int(c * 0.78)) for c in base) + (255,)
        high = tuple(min(255, int(c * 1.12 + 2)) for c in base) + (255,)
        d.line((23, 35, 105, 35), fill=high, width=1)
        d.line((31, 91, 96, 91), fill=low, width=1)

    elif material == "wood":
        # Walnut grain is drawn as a handful of soft, long curves.
        dark = tuple(max(0, int(c * 0.68)) for c in base) + (255,)
        light = tuple(min(255, int(c * 1.16 + 5)) for c in base) + (255,)
        for i, y0 in enumerate((27, 61, 96)):
            points = []
            for x in range(0, 128, 4):
                y = y0 + math.sin(x / 25.0 + i * 1.5) * 2.0
                points.append((x, int(y)))
            d.line(points, fill=dark if i % 2 else light, width=1)
        d.arc((48, 38, 77, 68), 5, 335, fill=dark, width=1)

    elif material == "sight":
        # Sight enamel remains clean and uniform; sight dots/outlines are geometry.
        pass

    return im

def build_atlas(name: str) -> None:
    atlas = Image.new("RGBA", (ATLAS_SIZE, ATLAS_SIZE), (0, 0, 0, 255))
    for index, color in enumerate(MATERIALS[name]):
        material = "metal"
        if name == "aps" and index in (4, 5, 6, 9, 12):
            material = "wood"
        elif name == "mp5" and index in (1, 5, 11, 12, 15):
            material = "polymer"
        elif index in (3,):
            material = "sight"
        elif name == "glock_17" and index in (4, 5, 12):
            material = "polymer"
        atlas.paste(_tile_texture(color, material, 701 + index * 17),
                    ((index % 4) * TILE_SIZE, (index // 4) * TILE_SIZE))
    # A compact palette keeps the atlas crisp while retaining smooth-looking gradients.
    # Every swatch is opaque, so converting to indexed PNG does not discard transparency.
    indexed = atlas.convert("RGB").quantize(
        colors=64, method=Image.Quantize.MEDIANCUT, dither=Image.Dither.NONE
    )
    indexed.save(TEXTURES / f"{name}_aim.png", format="PNG", optimize=True)


def uv_for(tile: int) -> list[float]:
    x = (tile % 4) * 4
    y = (tile // 4) * 4
    return [x, y, x + 4, y + 4]


def cube(elements: list[dict], f: Iterable[float], t: Iterable[float], tile: int,
         *, rotation: dict | None = None, name: str | None = None) -> None:
    uv = uv_for(tile)
    faces = {side: {"uv": uv, "texture": "#0"}
             for side in ("north", "south", "east", "west", "up", "down")}
    element = {"from": [round(v, 3) for v in f],
               "to": [round(v, 3) for v in t],
               "faces": faces}
    if rotation is not None:
        element["rotation"] = rotation
    if name:
        element["name"] = name
    elements.append(element)


def rotated_bar(elements: list[dict], cx: float, cy: float, z: float,
                length: float, thickness: float, depth: float,
                angle: float, tile: int, name: str) -> None:
    # Java item-model element rotations are limited to +/-45 degrees.
    # Swap the cuboid axes when the requested tangent is closer to vertical.
    angle = ((angle + 180.0) % 360.0) - 180.0
    if angle > 135.0:
        angle -= 180.0
    elif angle < -135.0:
        angle += 180.0
    if angle > 45.0:
        length, thickness = thickness, length
        angle -= 90.0
    elif angle < -45.0:
        length, thickness = thickness, length
        angle += 90.0
    if not -45.0 <= angle <= 45.0:
        raise ValueError(f"Unsupported model rotation angle: {angle}")
    angle = min((-45.0, -22.5, 0.0, 22.5, 45.0), key=lambda allowed: abs(allowed - angle))
    cube(elements,
         (cx - length / 2, cy - thickness / 2, z),
         (cx + length / 2, cy + thickness / 2, z + depth),
         tile,
         rotation={"origin": [round(cx, 3), round(cy, 3), round(z + depth / 2, 3)],
                   "axis": "z", "angle": round(angle, 3)},
         name=name)


def add_glock() -> list[dict]:
    e: list[dict] = []
    # The lower frame is broad, while the grip tapers slightly toward its heel.
    cube(e, (5.75, 4.9, 4.8), (10.25, 9.55, 17.75), 4, name="polymer_frame")
    cube(e, (6.05, 0.4, 13.0), (9.95, 5.5, 18.05), 5, name="wide_upper_grip")
    cube(e, (6.28, -3.35, 13.4), (9.72, 0.65, 18.05), 5, name="tapered_grip_heel")
    cube(e, (6.15, -3.78, 13.15), (9.85, -3.28, 18.22), 11, name="grip_base_plate")
    # Rear grip panels and subtle channels add texture without making a thin handle.
    cube(e, (6.38, -2.7, 18.08), (9.62, 3.95, 18.13), 12, name="grip_back_panel")
    # Trigger guard and trigger are visible in the rear silhouette.
    cube(e, (6.55, 4.15, 17.82), (6.88, 6.75, 18.02), 2, name="trigger_guard_left")
    cube(e, (9.12, 4.15, 17.82), (9.45, 6.75, 18.02), 2, name="trigger_guard_right")
    cube(e, (6.55, 4.15, 17.82), (9.45, 4.48, 18.02), 2, name="trigger_guard_base")
    cube(e, (7.86, 4.45, 18.04), (8.14, 6.0, 18.10), 7, name="trigger")
    # Angular, chamfered slide: layered shoulders retain the squared Glock profile.
    cube(e, (6.25, 8.8, 2.0), (9.75, 11.55, 17.25), 0, name="slide_core")
    cube(e, (6.55, 9.05, 2.05), (9.45, 11.72, 16.95), 1, name="slide_top_plane")
    cube(e, (6.05, 9.6, 3.0), (6.42, 11.18, 16.95), 2, name="left_slide_bevel")
    cube(e, (9.58, 9.6, 3.0), (9.95, 11.18, 16.95), 2, name="right_slide_bevel")
    cube(e, (6.42, 11.42, 3.2), (9.58, 11.60, 16.85), 8, name="upper_slide_edge")
    # Serrations and controls sit on the rear shoulders, not on the sight line.
    for z in (13.3, 14.0, 14.7, 15.4):
        cube(e, (6.28, 9.55, z), (6.43, 10.85, z + 0.25), 6, name="slide_serration_l")
        cube(e, (9.57, 9.55, z), (9.72, 10.85, z + 0.25), 6, name="slide_serration_r")
    cube(e, (6.10, 10.0, 16.4), (6.62, 10.65, 17.12), 7, name="left_rear_pin")
    cube(e, (9.38, 10.0, 16.4), (9.90, 10.65, 17.12), 7, name="right_rear_pin")
    # Rear notch is centered on x=8; white enamel forms a crisp squared U.
    cube(e, (6.75, 11.48, 16.9), (7.30, 12.72, 17.65), 2, name="rear_sight_left")
    cube(e, (8.70, 11.48, 16.9), (9.25, 12.72, 17.65), 2, name="rear_sight_right")
    cube(e, (7.08, 12.45, 16.9), (8.92, 12.68, 17.65), 2, name="rear_sight_top")
    cube(e, (6.94, 11.66, 17.66), (7.13, 12.55, 17.70), 3, name="white_u_left")
    cube(e, (8.87, 11.66, 17.66), (9.06, 12.55, 17.70), 3, name="white_u_right")
    cube(e, (7.06, 12.48, 17.66), (8.94, 12.63, 17.70), 3, name="white_u_top")
    # Front blade and white dot stay centered on the same x=8, y=12.2 axis.
    cube(e, (7.70, 11.35, -0.15), (8.30, 12.20, 0.45), 2, name="front_sight_base")
    cube(e, (7.84, 12.02, -0.18), (8.16, 12.36, 0.48), 1, name="front_sight_blade")
    cube(e, (7.91, 12.11, 0.49), (8.09, 12.29, 0.53), 3, name="front_sight_white_dot")
    for x in (6.45, 9.55):
        cube(e, (x, 7.8, 17.92), (x + 0.28, 8.08, 17.98), 7, name="frame_pin")
    return e


def add_aps() -> list[dict]:
    e: list[dict] = []
    # Wide but tapered frame and broad walnut grip; no narrow stick-like lower section.
    cube(e, (5.8, 4.8, 4.2), (10.2, 9.55, 17.8), 8, name="aps_frame")
    cube(e, (6.05, 0.7, 12.7), (9.95, 5.3, 18.0), 2, name="aps_grip_core_upper")
    cube(e, (6.30, -3.35, 13.0), (9.70, 1.0, 18.0), 2, name="aps_grip_core_heel")
    cube(e, (6.15, -3.9, 12.9), (9.85, -3.35, 18.2), 6, name="aps_grip_heel_plate")
    # Walnut rear panels are broad and visible from the strict rear view.
    cube(e, (6.35, -2.9, 18.05), (9.65, 4.65, 18.11), 4, name="walnut_back_panel")
    cube(e, (6.45, -2.75, 18.12), (9.55, 4.45, 18.16), 5, name="walnut_panel_highlight")
    # Curved steel slide is built from overlapping rounded shoulders and a crowned spine.
    cube(e, (6.15, 8.75, 2.2), (9.85, 11.42, 17.25), 0, name="rounded_blued_slide")
    cube(e, (6.48, 9.0, 2.1), (9.52, 11.62, 16.95), 1, name="slide_raised_spine")
    cube(e, (6.72, 11.45, 3.0), (9.28, 11.72, 16.9), 15, name="slide_top_round")
    cube(e, (6.20, 9.35, 4.0), (6.52, 10.95, 16.85), 13, name="left_slide_roll")
    cube(e, (9.48, 9.35, 4.0), (9.80, 10.95, 16.85), 13, name="right_slide_roll")
    cube(e, (6.38, 9.08, 5.0), (9.62, 9.26, 16.55), 11, name="lower_slide_edge")
    # Rear sight notch aligned to y=12.2, with a visible hammer and safety lever.
    cube(e, (6.88, 11.38, 16.7), (7.40, 12.55, 17.55), 2, name="aps_rear_sight_l")
    cube(e, (8.60, 11.38, 16.7), (9.12, 12.55, 17.55), 2, name="aps_rear_sight_r")
    cube(e, (7.22, 12.32, 16.72), (8.78, 12.52, 17.55), 2, name="aps_rear_sight_bridge")
    cube(e, (7.45, 11.2, 17.45), (8.55, 11.9, 18.05), 7, name="hammer_hinge")
    cube(e, (7.62, 11.78, 17.72), (8.38, 12.58, 18.35), 1,
         rotation={"origin": [8.0, 12.0, 18.0], "axis": "x", "angle": -22.5},
         name="curved_hammer")
    cube(e, (6.12, 10.0, 16.95), (6.70, 10.55, 17.50), 7, name="safety_selector")
    cube(e, (6.42, 10.35, 17.42), (7.05, 10.55, 17.52), 14, name="safety_lever_edge")
    # Tiny frame pins and safety markings remain subtle.
    for x in (6.45, 9.55):
        cube(e, (x, 7.6, 17.94), (x + 0.25, 7.88, 18.0), 7, name="aps_frame_pin")
    # Front sight red point stays centered at x=8, y=12.2.
    cube(e, (7.72, 11.55, -0.35), (8.28, 12.62, 0.42), 13, name="aps_front_sight_base")
    cube(e, (7.86, 12.04, -0.38), (8.14, 12.38, 0.45), 1, name="aps_front_sight_blade")
    cube(e, (7.91, 12.11, 0.46), (8.09, 12.29, 0.50), 3, name="red_front_sight_dot")
    return e


def add_mp5() -> list[dict]:
    e: list[dict] = []
    # Receiver and handgrip are broad, extending beyond the lower screen crop.
    cube(e, (5.5, 6.9, 2.0), (10.5, 11.25, 17.65), 0, name="mp5_receiver")
    cube(e, (5.85, 8.9, 2.4), (10.15, 11.55, 16.95), 5, name="upper_receiver_shell")
    cube(e, (5.25, 2.3, 10.8), (10.75, 8.4, 18.25), 11, name="wide_pistol_grip")
    cube(e, (5.05, -3.5, 13.2), (10.95, 3.1, 18.5), 12, name="lower_stock_body")
    cube(e, (5.35, -3.8, 17.7), (10.65, 5.9, 19.1), 1, name="buttpad")
    # Buttpad slots and steel guide rails; the dark slots are shallow insets on the face.
    for y in (-1.8, -0.35, 1.1, 2.55, 4.0):
        cube(e, (6.30, y, 19.12), (9.70, y + 0.28, 19.17), 9, name="buttpad_slot")
    cube(e, (5.15, -2.8, 18.85), (5.55, 5.5, 19.2), 2, name="left_stock_rail")
    cube(e, (10.45, -2.8, 18.85), (10.85, 5.5, 19.2), 2, name="right_stock_rail")
    cube(e, (5.55, -3.45, 18.65), (10.45, -3.20, 19.18), 6, name="buttpad_lower_bevel")
    # Clean upper receiver profile, top rail, and cocking tube.
    cube(e, (6.10, 10.8, 2.8), (9.90, 11.65, 16.7), 7, name="top_cover")
    cube(e, (6.75, 11.5, 3.2), (9.25, 11.86, 16.6), 2, name="top_rail")
    for z in range(6, 16, 4):
        cube(e, (7.05, 11.82, z), (8.95, 11.95, z + 0.75), 6, name="rail_notch")
    cube(e, (6.30, 8.15, 1.5), (9.70, 9.05, 6.0), 5, name="front_handguard")
    cube(e, (7.15, 8.4, -1.0), (8.85, 9.0, 5.8), 0, name="barrel_shroud")
    cube(e, (7.52, 8.6, -2.2), (8.48, 9.1, 0.2), 2, name="muzzle")
    # Rear aperture: rounded arch assembled from short tangential segments.
    # Its center is deliberately empty and aligned with the front post at (8, 12.2).
    radius = 0.76
    angles = tuple(range(0, 360, 45))
    for index, degrees in enumerate(angles):
        theta = math.radians(degrees)
        cx = 8.0 + radius * math.cos(theta)
        cy = 12.2 + radius * math.sin(theta)
        rotated_bar(e, cx, cy, 17.25, 0.52, 0.19, 0.55,
                    degrees + 90, 2, f"rear_aperture_arc_{index}")
    # Two sloped shoulders let the rounded aperture flow naturally into the receiver.
    rotated_bar(e, 7.36, 11.48, 17.18, 1.00, 0.20, 0.56, -48, 0, "rear_aperture_left_shoulder")
    rotated_bar(e, 8.64, 11.48, 17.18, 1.00, 0.20, 0.56, 48, 0, "rear_aperture_right_shoulder")
    cube(e, (7.30, 11.15, 16.9), (8.70, 11.42, 17.6), 7, name="rear_sight_mount")
    # Front ring sight: a full circular tunnel with a thin centered post inside.
    for index, degrees in enumerate(range(0, 360, 45)):
        theta = math.radians(degrees)
        r = 0.67
        cx = 8.0 + r * math.cos(theta)
        cy = 12.2 + r * math.sin(theta)
        rotated_bar(e, cx, cy, -0.45, 0.48, 0.14, 0.52,
                    degrees + 90, 2, f"front_ring_segment_{index}")
    cube(e, (7.92, 11.95, -0.55), (8.08, 12.45, 0.16), 6, name="front_post")
    cube(e, (7.95, 12.15, 0.18), (8.05, 12.25, 0.22), 14, name="front_post_glint")
    # Small pins and magazine-release details, kept inside the weapon silhouette.
    for x in (6.0, 10.0):
        cube(e, (x, 9.6, 17.68), (x + 0.28, 9.9, 17.75), 8, name="receiver_pin")
    cube(e, (7.55, 6.55, 16.95), (8.45, 6.85, 17.15), 2, name="magazine_release")
    # These aiming meshes are viewed strictly from the rear in first person.
    # Keep front/back surfaces and omit hidden side faces to reduce model complexity.
    for element in e:
        element["faces"] = {side: element["faces"][side] for side in ("north", "south")}
        element.pop("name", None)
    return e


MODEL_BUILDERS = {
    "glock_17": add_glock,
    "aps": add_aps,
    "mp5": add_mp5,
}

DEFAULT_DISPLAY = {
    "firstperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 1.5, 0], "scale": [0.75, 0.75, 0.75]},
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 1, -1], "scale": [0.5625, 0.5625, 0.5625]},
    "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 1, -1], "scale": [0.5625, 0.5625, 0.5625]},
    "gui": {"rotation": [0, 90, 0], "translation": [0, 1, 0], "scale": [0.75, 0.75, 0.75]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.4, 0.4, 0.4]},
    "fixed": {"rotation": [0, 90, 0], "translation": [0, 1, 0], "scale": [0.85, 0.85, 0.85]},
}


def write_model(name: str, elements: list[dict]) -> None:
    path = MODELS / f"{name}_aim.json"
    previous = json.loads(path.read_text(encoding="utf-8")) if path.exists() else {}
    display = dict(DEFAULT_DISPLAY)
    display.update(previous.get("display", {}))
    display["firstperson_righthand"] = {
        "rotation": [0, 0, 0],
        "translation": [-8.96, 5.17, 0],
        "scale": [0.75, 0.75, 0.75],
    }
    model = {
        "textures": {"0": MOD_TEXTURE + f"{name}_aim", "particle": MOD_TEXTURE + f"{name}_aim"},
        "elements": elements,
        "display": display,
    }
    path.write_text(json.dumps(model, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")


def main() -> None:
    MODELS.mkdir(parents=True, exist_ok=True)
    TEXTURES.mkdir(parents=True, exist_ok=True)
    for name, builder in MODEL_BUILDERS.items():
        build_atlas(name)
        write_model(name, builder())
        print(f"Generated {name}_aim.json and {name}_aim.png")
    print("Done: only Glock 17, APS and MP5 first-person aiming assets were written.")


if __name__ == "__main__":
    main()
