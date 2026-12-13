"""在 item_icons_ringed.png 追加血魔之戒的 8x8 角标（第 15 格，索引 1014）。

图集按 8px 一格追加，不动既有像素；宽度不足时先向右扩空白。
画的是盾牌轮廓里嵌一枚血滴——比再画一个戒指更容易和其余十三个戒指角标区分。

    python tools/sprite_lab/gen_bloodmagic_ring_icon.py
"""

import os

from PIL import Image

SLOT = 14
CELL = 8
ATLAS = os.path.join(
    os.path.dirname(__file__), "..", "..",
    "core", "src", "main", "assets", "sprites", "item_icons_ringed.png")

RIM = (230, 72, 56, 255)
RIM_SHADE = (156, 34, 28, 255)
DROP = (255, 198, 176, 255)

ICON = [
    "..XXX..",
    ".X...X.",
    "X..D..X",
    "X.DDD.X",
    ".X.D.X.",
    "..X.X..",
    "...X...",
]


def main():
    atlas = Image.open(ATLAS).convert("RGBA")
    need = (SLOT + 1) * CELL
    if atlas.width < need:
        wider = Image.new("RGBA", (need, atlas.height), (0, 0, 0, 0))
        wider.paste(atlas, (0, 0))
        atlas = wider

    for y, row in enumerate(ICON):
        for x, ch in enumerate(row):
            if ch == ".":
                continue
            if ch == "D":
                color = DROP
            else:
                color = RIM_SHADE if (x > 3 and y > 3) else RIM
            atlas.putpixel((SLOT * CELL + x, y), color)

    atlas.save(ATLAS)
    print("wrote", ATLAS, atlas.size)


if __name__ == "__main__":
    main()
