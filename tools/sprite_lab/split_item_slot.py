"""把借用上游槽位的物品像素搬进 items_ringed.png 的独立槽位。

用法：改下面的 SLOTS 表（源常量名 -> ringed 槽位号），然后运行。
- 源索引按常量名从 ItemSpriteSheet.java 解析（索引会随上游版本整体平移，不能写死）
- 目标槽位必须全透明，否则拒绝覆盖（避免把别人的美术盖掉）
"""
import io
import re

from PIL import Image

SHEET_JAVA = 'core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/sprites/ItemSpriteSheet.java'
ATLAS = 'core/src/main/assets/sprites/items_ringed.png'
ITEMS = 'core/src/main/assets/sprites/items.png'

# 源常量名 -> items_ringed 槽位号
SLOTS = {
    'ARTIFACT_ROSE3': 20,   # 绽放玫瑰
    'SEED_SUNGRASS': 21,    # 南北绿豆
}

def resolve(src, name):
    m = re.search(r'\b' + name + r'\s*=\s*xy\((\d+)\s*,\s*(\d+)\)', src)
    if m:
        return int(m.group(1)) + int(m.group(2)) * 16
    m = re.search(r'\b' + name + r'\s*=\s*([A-Z_]+)\s*\+\s*(\d+)', src)
    if not m:
        raise SystemExit('找不到常量 ' + name)
    return resolve(src, m.group(1)) + int(m.group(2))

def cell(img, index):
    x, y = (index % 16) * 16, (index // 16) * 16
    return img.crop((x, y, x + 16, y + 16))

def main():
    src_java = open(SHEET_JAVA, encoding='utf-8').read()
    items = Image.open(ITEMS).convert('RGBA')
    atlas = Image.open(ATLAS).convert('RGBA')

    for name, slot in SLOTS.items():
        index = resolve(src_java, name)
        box = (slot * 16, 0, slot * 16 + 16, 16)
        if atlas.crop(box).getbbox() is not None:
            raise SystemExit('槽位 %d 非空，拒绝覆盖' % slot)
        tile = cell(items, index)
        if tile.getbbox() is None:
            raise SystemExit('%s（索引 %d）是空的' % (name, index))
        atlas.paste(tile, (slot * 16, 0))
        print('%s: items[%d] -> ringed[%d]' % (name, index, slot))

    atlas.save(ATLAS)
    print('已写回', ATLAS)

if __name__ == '__main__':
    main()
