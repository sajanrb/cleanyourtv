#!/usr/bin/env python3
"""Draw the noir wallpaper: a near-black field with two soft cool light pools.

Deliberately dark and almost flat. The point is not a picture but something for the
frosted dock and the glass clock to refract, so the glass reads as glass instead of as
a grey rectangle on pure black. Written as 1920x1080 JPEG; the launcher scales it.

    tools/venv/bin/python work/theme-noir/make_wallpaper.py
"""
import math
import pathlib

from PIL import Image

W, H = 1920, 1080

# Base: not pure black, so the panel shows gradation instead of banding to nothing.
BASE = (5, 7, 10)
# Two pools of light, deep indigo and a colder slate, placed off-centre so the dock
# at the bottom and the clock at the top left each sit over some light.
POOLS = [
    # (centre x, centre y, radius, colour, peak strength)
    (0.26, 0.22, 0.62, (58, 68, 112), 0.55),   # top left, behind the clock
    (0.74, 0.86, 0.70, (38, 58, 84), 0.42),    # bottom right, under the dock
]
# A faint vignette keeps the corners dark so the tiles stay the brightest thing.
VIGNETTE = 0.55


def main() -> None:
    img = Image.new("RGB", (W, H))
    px = img.load()
    aspect = W / H
    for y in range(H):
        ny = y / H
        for x in range(W):
            nx = x / W
            r, g, b = BASE
            for cx, cy, radius, colour, strength in POOLS:
                dx = (nx - cx) * aspect
                dy = ny - cy
                d = math.hypot(dx, dy) / radius
                if d >= 1.0:
                    continue
                # smoothstep falloff: no hard edge where the pool ends
                t = 1.0 - d
                falloff = t * t * (3.0 - 2.0 * t) * strength
                r += colour[0] * falloff
                g += colour[1] * falloff
                b += colour[2] * falloff
            # vignette
            vx = (nx - 0.5) * aspect
            vy = ny - 0.5
            v = 1.0 - VIGNETTE * min(1.0, math.hypot(vx, vy) / 0.78) ** 2
            px[x, y] = (
                max(0, min(255, int(r * v))),
                max(0, min(255, int(g * v))),
                max(0, min(255, int(b * v))),
            )
    out = pathlib.Path(__file__).with_name("wallpaper.jpg")
    img.save(out, "JPEG", quality=92, optimize=True)
    print(f"{out} {out.stat().st_size} bytes")


if __name__ == "__main__":
    main()
