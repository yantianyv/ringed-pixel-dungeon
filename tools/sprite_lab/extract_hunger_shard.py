"""把合并前（086baa5d4）饥饿碎片的原始像素搬进 items_ringed.png 第 18 槽。

合并前的物品图集里，饰物整块基址是 xy(9,17)=264，所以那个版本的
OBLIVION_SHARD 落在索引 277；合并后基址变成 xy(1,18)=272、同一常量变成 285。
按常量名对齐才能取到正确的那一格，直接按合并后的索引去旧图集取会拿到别人的美术。
"""
import subprocess
import io

from PIL import Image

OLD_REV = "086baa5d4"
OLD_SHEET = "core/src/main/assets/sprites/items.png"
OLD_INDEX = 277          # 合并前的 ItemSpriteSheet.OBLIVION_SHARD
ATLAS = "core/src/main/assets/sprites/items_ringed.png"
SLOT = 18


def main():
    raw = subprocess.run(["git", "show", f"{OLD_REV}:{OLD_SHEET}"], capture_output=True, check=True).stdout
    src = Image.open(io.BytesIO(raw)).convert("RGBA")
    tx, ty = (OLD_INDEX % 16) * 16, (OLD_INDEX // 16) * 16
    tile = src.crop((tx, ty, tx + 16, ty + 16))

    atlas = Image.open(ATLAS).convert("RGBA")
    if atlas.width < (SLOT + 1) * 16:
        raise SystemExit(f"图集宽度不足：需要 {(SLOT + 1) * 16}px，实际 {atlas.width}px")
    atlas.paste(tile, (SLOT * 16, 0))
    atlas.save(ATLAS)
    print(f"已把 {OLD_REV} 索引 {OLD_INDEX} 的像素写入 {ATLAS} 第 {SLOT} 槽")


if __name__ == "__main__":
    main()
