"""饥饿碎片图标：写入 items_ringed.png 的第 18 槽（索引 RINGED_ITEMS+18）。

形状沿用碎片的收窄轮廓，配色换成烤肉，呼应"邪能碎片在炼金釜里变成了烤肉"。
目标区域非空即中止，避免覆盖已有帧。
"""
from PIL import Image

ATLAS = "core/src/main/assets/sprites/items_ringed.png"
SLOT = 18
SIZE = 16
W, H = 7, 14

PALETTE = {
    '#': (0x3A, 0x24, 0x18, 255),  # 描边
    'D': (0x5A, 0x2A, 0x1C, 255),  # 暗部
    'M': (0x8B, 0x3F, 0x2A, 255),  # 肉
    'L': (0xB3, 0x57, 0x2F, 255),  # 亮部
    'F': (0xF0, 0xDC, 0xC0, 255),  # 脂肪/骨
    'K': (0xD9, 0x8A, 0x4E, 255),  # 焦边
}

ART = [
    "..#.#..",
    ".#FFF#.",
    "#FKKKF#",
    "#MLKLM#",
    "#MLKLM#",
    ".#MLM#.",
    ".#DMD#.",
    ".#DMD#.",
    "..#M#..",
    "..#M#..",
    "...#D..",
    "...#D..",
    "....#..",
    ".......",
]


def main():
    atlas = Image.open(ATLAS).convert("RGBA")
    ox, oy = SLOT * SIZE, 0
    if ox + SIZE > atlas.width:
        raise SystemExit(f"图集宽度不足：需要 {(SLOT + 1) * SIZE}px，实际 {atlas.width}px")

    region = atlas.crop((ox, oy, ox + SIZE, oy + SIZE))
    if any(p[3] > 0 for p in region.getdata()):
        raise SystemExit(f"槽 {SLOT} 已有像素，拒绝覆盖")

    # 居中放入 16×16 槽内
    dx = ox + (SIZE - W) // 2
    dy = oy + (SIZE - H) // 2
    px = atlas.load()
    for y, row in enumerate(ART):
        for x, ch in enumerate(row):
            if ch in PALETTE:
                px[dx + x, dy + y] = PALETTE[ch]

    atlas.save(ATLAS)
    print(f"已写入槽 {SLOT}（索引 {1000 + SLOT}），落点 ({dx},{dy}) 尺寸 {W}x{H}")


if __name__ == "__main__":
    main()
