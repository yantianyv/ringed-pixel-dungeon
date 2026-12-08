"""把竖向饱腹计的图块追加进 status_pane.png 的空白区。

外框四边各 1px，与原版面板同一套调色板（外描边 7b8073、暗描边 555950、
内壁 242620），受光方向一致。内区 4x32 由填充条整块铺满。
超额进食时绿色填充叠在满格橙色之上，按对数曲线增长。

布局：
  外框      (0,152, 8,34)    内区 6x32，与回合指示器同宽
  橙填充    (10,152, 6,32)
  绿填充    (18,152, 6,32)
"""
from PIL import Image

SRC = 'core/src/main/assets/interfaces/status_pane.png'

OUTLINE = (0x7b, 0x80, 0x73, 255)
DARK = (0x55, 0x59, 0x50, 255)
WALL = (0x24, 0x26, 0x20, 255)


def ramp(top, bottom, n):
	return [tuple(int(round(top[i] + (bottom[i] - top[i]) * j / (n - 1))) for i in range(3)) + (255,)
	        for j in range(n)]


FRAME = (0, 152, 8, 34)
FILL_INNER = (6, 32)
ORANGE_BLOCK = (10, 152)
GREEN_BLOCK = (18, 152)

ORANGE = ramp((0xe8, 0xab, 0x45), (0x8a, 0x58, 0x22), FILL_INNER[1])
GREEN = ramp((0xbd, 0xe4, 0x76), (0x55, 0x77, 0x30), FILL_INNER[1])

BLOCKS = {
	'frame': FRAME,
	'orange': (ORANGE_BLOCK[0], ORANGE_BLOCK[1], FILL_INNER[0], FILL_INNER[1]),
	'green': (GREEN_BLOCK[0], GREEN_BLOCK[1], FILL_INNER[0], FILL_INNER[1]),
}

im = Image.open(SRC).convert('RGBA')
need_w, need_h = 128, 190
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


fx, fy, fw, fh = FRAME
# 四边各 1px：上左亮描边、下右暗描边
for x in range(fx, fx + fw):
	put(x, fy, OUTLINE)
	put(x, fy + fh - 1, DARK)
for y in range(fy + 1, fy + fh - 1):
	put(fx, y, OUTLINE)
	put(fx + fw - 1, y, DARK)
	for x in range(fx + 1, fx + fw - 1):
		put(x, y, WALL)

for (bx, by), colors in ((ORANGE_BLOCK, ORANGE), (GREEN_BLOCK, GREEN)):
	for i, c in enumerate(colors):
		for x in range(bx, bx + FILL_INNER[0]):
			put(x, by + i, c)

im.save(SRC)
print('status_pane.png ->', im.size)
