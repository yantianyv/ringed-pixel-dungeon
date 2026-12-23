# sprites

<!-- context:begin id="init-3f75ed480d02" source="skill" hash="3f75ed480d02b81e" owner="context-init" -->
# 像素图集与生成脚本

## 旧脚本不是安全入口

- **不要重跑 `tools/sprite_lab/gen_item_icons.py`**：它直接写 vanilla `items.png`，目标 `(1,26)` 当前是 `BREWS`，`(12,12)` 落在 `ARMOR` 保留区；便携终端与骇客甲已经迁到 `items_ringed.png`，原样执行会重新污染上游图集。
- `split_item_slot.py` 与 `extract_hunger_shard.py` 是固定来源、固定槽位的一次性迁移脚本，不是新增物品的通用生成器；它们使用仓库相对路径，重跑前必须重新核对当前常量、来源和目标空帧。其他脚本也应先读头部确认输入与输出，`process_splash.py` 要显式传输入文件，不能依赖脚本内的本机默认路径。
- `_*.png` 是被 `.gitignore` 排除的审查预览，不是交付物；真正的图集写入与 Java 常量/帧注册必须一起核对。

## 帧尺寸与矩形

- `items_ringed.png` 的物品格是 16×16，`item_icons_ringed.png` 的角标格是 8×8；角标统一走 `ItemSpriteSheet.Icons.frameIcon()`，不要按物品帧尺寸取图。
- `assignRingedItemRect()` 必须用 `item - 1000` 后的 slot 作帧键；自定义矩形用 offset/宽高贴合可见像素。把完整 1000+ 索引当键会查不到自定义帧，把透明边距留进矩形会造成错位并影响 `perspectiveRaise` 高度。
<!-- context:end id="init-3f75ed480d02" -->
