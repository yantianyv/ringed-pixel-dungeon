"""把饱腹计的外框与填充图块追加进 status_pane.png 的空白区。

外框四边各 1px，上下左右完全对称；内区由填充色条铺满，不留空行。
溢出量用条内底部的一行高亮绿线表示，整条框的形状始终不变。
沿用原版调色板（外描边 7b8073、暗描边 555950、内壁 242620），
所有新图块落在原图完全透明的区域。

布局：
  宽外框    (0,128, 44,9)   内区 42x7
  宽橙渐变  (46,128, 42,7)
  宽绿渐变  (46,136, 42,7)
  宽溢出线  (46,144, 42,1)
  窄外框    (0,146, 26,5)   内区 24x3
  窄橙渐变  (46,146, 24,3)
  窄绿渐变  (72,146, 24,3)
  窄溢出线  (46,151, 24,1)
"""
from PIL import Image

SRC = 'core/src/main/assets/interfaces/status_pane.png'

OUTLINE = (0x7b, 0x80, 0x73, 255)
DARK = (0x55, 0x59, 0x50, 255)
WALL = (0x24, 0x26, 0x20, 255)


def ramp(top, bottom, n):
	return [tuple(int(round(top[i] + (bottom[i] - top[i]) * j / (n - 1))) for i in range(3)) + (255,)
	        for j in range(n)]


ORANGE_WIDE = ramp((0xe8, 0xab, 0x45), (0x8a, 0x58, 0x22), 7)
ORANGE_NARROW = ramp((0xe8, 0xab, 0x45), (0x8a, 0x58, 0x22), 3)
GREEN_WIDE = ramp((0xbd, 0xe4, 0x76), (0x55, 0x77, 0x30), 7)
GREEN_NARROW = ramp((0xbd, 0xe4, 0x76), (0x55, 0x77, 0x30), 3)
OVERFLOW = (0xe0, 0xf9, 0x9c, 255)

BLOCKS = {
	'wide_frame': (0, 128, 44, 9),
	'wide_orange': (46, 128, 42, 7),
	'wide_green': (46, 136, 42, 7),
	'wide_ovf': (46, 144, 42, 1),
	'narrow_frame': (0, 146, 26, 5),
	'narrow_orange': (28, 146, 24, 3),
	'narrow_green': (28, 150, 24, 3),
	'narrow_ovf': (54, 146, 24, 1),
}

im = Image.open(SRC).convert('RGBA')
need_w, need_h = 128, 156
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
	# 四边各 1px：上左亮描边、下右暗描边，与原版面板的受光方向一致
	for x in range(x0, x0 + w):
		put(x, y0, OUTLINE)
		put(x, y0 + h - 1, DARK)
	for y in range(y0 + 1, y0 + h - 1):
		put(x0, y, OUTLINE)
		put(x0 + w - 1, y, DARK)
		for x in range(x0 + 1, x0 + w - 1):
			put(x, y, WALL)


def draw_ramp(x0, y0, w, colors):
	for i, c in enumerate(colors):
		for x in range(x0, x0 + w):
			put(x, y0 + i, c)


draw_frame(*BLOCKS['wide_frame'])
draw_ramp(BLOCKS['wide_orange'][0], BLOCKS['wide_orange'][1], BLOCKS['wide_orange'][2], ORANGE_WIDE)
draw_ramp(BLOCKS['wide_green'][0], BLOCKS['wide_green'][1], BLOCKS['wide_green'][2], GREEN_WIDE)
for x in range(BLOCKS['wide_ovf'][0], BLOCKS['wide_ovf'][0] + BLOCKS['wide_ovf'][2]):
	put(x, BLOCKS['wide_ovf'][1], OVERFLOW)

draw_frame(*BLOCKS['narrow_frame'])
draw_ramp(BLOCKS['narrow_orange'][0], BLOCKS['narrow_orange'][1], BLOCKS['narrow_orange'][2], ORANGE_NARROW)
draw_ramp(BLOCKS['narrow_green'][0], BLOCKS['narrow_green'][1], BLOCKS['narrow_green'][2], GREEN_NARROW)
for x in range(BLOCKS['narrow_ovf'][0], BLOCKS['narrow_ovf'][0] + BLOCKS['narrow_ovf'][2]):
	put(x, BLOCKS['narrow_ovf'][1], OVERFLOW)

im.save(SRC)
print('status_pane.png ->', im.size)
