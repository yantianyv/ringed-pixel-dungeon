"""在 item_icons_ringed.png 追加凝血戒指的 8x8 角标（第 15 格，索引 1014）。

图集按 8px 一格追加，不动既有像素；宽度不足时先向右扩空白。
画的是空心指环：深红环身，右下暗一档，左上两点高光当作血痂。

    python tools/sprite_lab/gen_clotting_ring_icon.py
"""

import os

from PIL import Image

SLOT = 14
CELL = 8
ATLAS = os.path.join(
    os.path.dirname(__file__), "..", "..",
    "core", "src", "main", "assets", "sprites", "item_icons_ringed.png")

BAND = (140, 26, 26, 255)
SHADE = (94, 16, 18, 255)
CLOT = (222, 92, 74, 255)

RING = [
    "..XX...",
    ".X..X..",
    "X....X.",
    "X....X.",
    "X....X.",
    ".X..X..",
    "..XX...",
]


def main():
    atlas = Image.open(ATLAS).convert("RGBA")
    need = (SLOT + 1) * CELL
    if atlas.width < need:
        wider = Image.new("RGBA", (need, atlas.height), (0, 0, 0, 0))
        wider.paste(atlas, (0, 0))
        atlas = wider

    for y, row in enumerate(RING):
        for x, ch in enumerate(row):
            if ch != "X":
                continue
            color = SHADE if (x > 3 or y > 4) else BAND
            atlas.putpixel((SLOT * CELL + x, y), color)

    atlas.putpixel((SLOT * CELL + 2, 1), CLOT)
    atlas.putpixel((SLOT * CELL + 4, 2), CLOT)

    atlas.save(ATLAS)
    print("wrote", ATLAS, atlas.size)


if __name__ == "__main__":
    main()
