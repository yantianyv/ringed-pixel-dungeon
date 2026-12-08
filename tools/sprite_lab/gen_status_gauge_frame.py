"""把饱腹计的专用外框、分界条与填充色条扩展进 status_pane.png 的空白区。

外框与状态栏同族但独立成框，不改动原图任何既有像素：沿用原版调色板
（外描边 7b8073、暗描边 555950、内壁 242620）。区域取自原图完全透明处，
画布向下扩展到 164 行。

布局：
  宽版外框  (0,128, 44,9)   1px 描边，内区 42x7
  窄版外框  (0,138, 30,9)   1px 描边，内区 28x7
  宽橙条    (46,128, 42,6)  饱食填充，顶部三层渐变
  宽绿线    (46,134, 42,1)  溢出线
  窄橙条    (46,138, 28,6)
  窄绿线    (46,144, 28,1)
  宽绿条    (0,150, 42,6)   超额填充
  窄绿条    (0,158, 28,6)
  分界条    (90,128, 1,9)   与生命条之间的竖隔断
"""
from PIL import Image

SRC = 'core/src/main/assets/interfaces/status_pane.png'

OUTLINE = (0x7b, 0x80, 0x73, 255)
DARK = (0x55, 0x59, 0x50, 255)
WALL = (0x24, 0x26, 0x20, 255)
DEEP = (0x1f, 0x21, 0x1b, 255)

FED = (
	(0xe2, 0xa3, 0x3d, 255),
	(0xd4, 0x92, 0x3a, 255),
	(0xbb, 0x7d, 0x33, 255),
	(0xa3, 0x6b, 0x2c, 255),
	(0x8d, 0x5b, 0x25, 255),
	(0x79, 0x4e, 0x20, 255),
)
OVF = (0x8c, 0xc2, 0x4d, 255)

FED_GREEN = (
	(0xb4, 0xdd, 0x6a, 255),
	(0xa0, 0xcb, 0x5a, 255),
	(0x8a, 0xb4, 0x4c, 255),
	(0x74, 0x9c, 0x40, 255),
	(0x60, 0x84, 0x36, 255),
	(0x4f, 0x6e, 0x2d, 255),
)

FRAMES = {
	'wide': ((0, 128, 44, 9), (46, 128, 42), (46, 134, 42), (0, 150, 42)),
	'narrow': ((0, 138, 30, 9), (46, 138, 28), (46, 144, 28), (0, 158, 28)),
}
DIVIDER = (90, 128, 1, 9)

im = Image.open(SRC).convert('RGBA')

need_w = DIVIDER[0] + DIVIDER[2]
need_h = 164
if im.size[0] < need_w or im.size[1] < need_h:
	out = Image.new('RGBA', (max(im.size[0], need_w), max(im.size[1], need_h)), (0, 0, 0, 0))
	out.paste(im, (0, 0))
	im = out

regions = [DIVIDER]
for (fx, fy, fw, fh), fed, ovf, grn in FRAMES.values():
	regions += [(fx, fy, fw, fh), (fed[0], fed[1], fed[2], 6), (ovf[0], ovf[1], ovf[2], 1), (grn[0], grn[1], grn[2], 6)]
for x0, y0, w, h in regions:
	for y in range(y0, y0 + h):
		for x in range(x0, x0 + w):
			if im.getpixel((x, y))[3] != 0:
				raise SystemExit('目标区域非空 (%d,%d)，中止以避免破坏原图' % (x, y))


def put(x, y, c):
	im.putpixel((x, y), c)


def draw_frame(fx, fy, fw, fh):
	for x in range(fx, fx + fw):
		put(x, fy, OUTLINE)
		put(x, fy + fh - 1, DARK)
	for y in range(fy + 1, fy + fh - 1):
		put(fx, y, OUTLINE)
		put(fx + fw - 1, y, DARK)
		for x in range(fx + 1, fx + fw - 1):
			put(x, y, WALL)
	for x in range(fx + 1, fx + fw - 1):
		put(x, fy + fh - 2, DEEP)


def draw_fill(x0, y0, w, colors):
	for i in range(6):
		for x in range(x0, x0 + w):
			put(x, y0 + i, colors[i])


for (fx, fy, fw, fh), fed, ovf, grn in FRAMES.values():
	draw_frame(fx, fy, fw, fh)
	draw_fill(fed[0], fed[1], fed[2], FED)
	draw_fill(grn[0], grn[1], grn[2], FED_GREEN)
	for x in range(ovf[0], ovf[0] + ovf[2]):
		put(x, ovf[1], OVF)

dx, dy, dw, dh = DIVIDER
for y in range(dy, dy + dh):
	put(dx, y, OUTLINE)

im.save(SRC)
print('status_pane.png ->', im.size)
