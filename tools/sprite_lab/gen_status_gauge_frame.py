"""把饱腹计的专用外框与填充色条扩展进 status_pane.png 的空白区。

外框与状态栏同族但独立成框，不改动原图任何既有像素：沿用原版调色板
（外描边 7b8073、暗描边 555950、内壁 242620）。所有新图块落在原图
完全透明的区域，画布向下扩展到 160 行。

两种尺寸对应两种状态栏：大界面 9px 高（与 9px 生命条同高），
紧凑界面 5px 高（贴合 4px 生命条的视觉分量）。

布局：
  宽框      (0,128, 44,9)   1px 描边，内区 7 行
  宽橙条    (46,128, 42,6)  饱食填充
  宽溢出线  (46,135, 42,1)  超出上限的部分
  宽绿条    (0,150, 42,6)   超额填充
  窄框      (0,138, 26,5)   1px 描边，内区 3 行
  窄橙条    (46,138, 24,2)
  窄溢出线  (46,141, 24,1)
  窄绿条    (0,157, 24,2)
  分界条    (90,128, 1,9)
"""
from PIL import Image

SRC = 'core/src/main/assets/interfaces/status_pane.png'

OUTLINE = (0x7b, 0x80, 0x73, 255)
DARK = (0x55, 0x59, 0x50, 255)
WALL = (0x24, 0x26, 0x20, 255)
DEEP = (0x1f, 0x21, 0x1b, 255)
OVF = (0x8c, 0xc2, 0x4d, 255)

FED_WIDE = (
	(0xe2, 0xa3, 0x3d, 255),
	(0xd4, 0x92, 0x3a, 255),
	(0xbb, 0x7d, 0x33, 255),
	(0xa3, 0x6b, 0x2c, 255),
	(0x8d, 0x5b, 0x25, 255),
	(0x79, 0x4e, 0x20, 255),
)
FED_NARROW = (
	(0xdd, 0x9f, 0x3d, 255),
	(0x9c, 0x6a, 0x2c, 255),
)
EXCESS_WIDE = (
	(0xb4, 0xdd, 0x6a, 255),
	(0xa0, 0xcb, 0x5a, 255),
	(0x8a, 0xb4, 0x4c, 255),
	(0x74, 0x9c, 0x40, 255),
	(0x60, 0x84, 0x36, 255),
	(0x4f, 0x6e, 0x2d, 255),
)
EXCESS_NARROW = (
	(0xa8, 0xd6, 0x60, 255),
	(0x63, 0x8c, 0x39, 255),
)

BLOCKS = {
	'wide_frame': (0, 128, 44, 9),
	'wide_fill': (46, 128, 42, 6),
	'wide_ovf': (46, 135, 42, 1),
	'wide_excess': (0, 150, 42, 6),
	'narrow_frame': (0, 138, 26, 5),
	'narrow_fill': (46, 138, 24, 2),
	'narrow_ovf': (46, 141, 24, 1),
	'narrow_excess': (0, 157, 24, 2),
	'divider': (90, 128, 1, 9),
}

im = Image.open(SRC).convert('RGBA')
need_w = 92
need_h = 160
if im.size[0] < need_w or im.size[1] < need_h:
	out = Image.new('RGBA', (max(im.size[0], need_w), max(im.size[1], need_h)), (0, 0, 0, 0))
	out.paste(im, (0, 0))
	im = out

for name, (x0, y0, w, h) in BLOCKS.items():
	for y in range(y0, y0 + h):
		for x in range(x0, x0 + w):
			if im.getpixel((x, y))[3] != 0:
				raise SystemExit('%s 区域非空 (%d,%d)，中止以避免破坏原图' % (name, x, y))


def put(x, y, c):
	im.putpixel((x, y), c)


def draw_frame(x0, y0, w, h):
	for x in range(x0, x0 + w):
		put(x, y0, OUTLINE)
		put(x, y0 + h - 1, DARK)
	for y in range(y0 + 1, y0 + h - 1):
		put(x0, y, OUTLINE)
		put(x0 + w - 1, y, DARK)
		for x in range(x0 + 1, x0 + w - 1):
			put(x, y, WALL)
	# 内区最下一行挖深，作为溢出轨的底
	for x in range(x0 + 1, x0 + w - 1):
		put(x, y0 + h - 2, DEEP)


def draw_strip(x0, y0, w, colors):
	for i, c in enumerate(colors):
		for x in range(x0, x0 + w):
			put(x, y0 + i, c)


fx, fy, fw, fh = BLOCKS['wide_frame']
draw_frame(fx, fy, fw, fh)
draw_strip(BLOCKS['wide_fill'][0], BLOCKS['wide_fill'][1], BLOCKS['wide_fill'][2], FED_WIDE)
draw_strip(BLOCKS['wide_excess'][0], BLOCKS['wide_excess'][1], BLOCKS['wide_excess'][2], EXCESS_WIDE)
for x in range(BLOCKS['wide_ovf'][0], BLOCKS['wide_ovf'][0] + BLOCKS['wide_ovf'][2]):
	put(x, BLOCKS['wide_ovf'][1], OVF)

nx, ny, nw, nh = BLOCKS['narrow_frame']
draw_frame(nx, ny, nw, nh)
draw_strip(BLOCKS['narrow_fill'][0], BLOCKS['narrow_fill'][1], BLOCKS['narrow_fill'][2], FED_NARROW)
draw_strip(BLOCKS['narrow_excess'][0], BLOCKS['narrow_excess'][1], BLOCKS['narrow_excess'][2], EXCESS_NARROW)
for x in range(BLOCKS['narrow_ovf'][0], BLOCKS['narrow_ovf'][0] + BLOCKS['narrow_ovf'][2]):
	put(x, BLOCKS['narrow_ovf'][1], OVF)

dx, dy, dw, dh = BLOCKS['divider']
for y in range(dy, dy + dh):
	put(dx, y, OUTLINE)

im.save(SRC)
print('status_pane.png ->', im.size)
