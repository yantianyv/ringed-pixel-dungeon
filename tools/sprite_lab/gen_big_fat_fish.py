"""大肥鱼（深海鲸鱼娘 / 吃白饭的大肥鱼）贴图落地脚本。

流程：扩散模型图生图产出原图 → 抠白底 → 去碎片 → 降到目标像素高度 → 二值 alpha
→ 去孤立像素 → 量化调色板 → 输出 64×64 单帧。

输入 `fish_src/source.png` 是 `draw_image` 带 `ref=fish_src/reference.png` 生成的原图，
本脚本只做「图像 → 可入包的 sprite」这一步，不做美术创作。

用法: python gen_big_fat_fish.py
"""
import os
from collections import deque
from PIL import Image

BASE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(BASE, "fish_src", "source.png")
OUT_H = 64          # 素材精度；游戏内按 0.5 缩放显示成 32
FRAME = 64          # 帧边长
COLORS = 12         # 自适应量化色数（随后再吸附到游戏调色板）
WATERMARK_CUT = 1.0   # 1.0 = 不裁切；水印靠「只保留最大连通块」过滤


def key_out_background(im, threshold=222, min_blob=40):
    w, h = im.size
    px = im.load()

    def is_bg(p):
        return p[0] > threshold and p[1] > threshold and p[2] > threshold

    bg = [[False] * w for _ in range(h)]
    q = deque()
    for x in range(w):
        for y in (0, h - 1):
            if is_bg(px[x, y]) and not bg[y][x]:
                bg[y][x] = True
                q.append((x, y))
    for y in range(h):
        for x in (0, w - 1):
            if is_bg(px[x, y]) and not bg[y][x]:
                bg[y][x] = True
                q.append((x, y))
    while q:
        x, y = q.popleft()
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = x + dx, y + dy
            if 0 <= nx < w and 0 <= ny < h and not bg[ny][nx] and is_bg(px[nx, ny]):
                bg[ny][nx] = True
                q.append((nx, ny))

    # 只保留最大的前景连通块：主角是最大的一块，水印文字与零星色点会被整块丢掉。
    # 之前按「面积 >= 40」过滤，水印字号够大就活下来了，只能靠裁底部躲开，结果把脚裁掉了。
    seen = [[False] * w for _ in range(h)]
    keep = [[False] * w for _ in range(h)]
    best = [0, None]
    for y0 in range(h):
        for x0 in range(w):
            if bg[y0][x0] or seen[y0][x0]:
                continue
            comp, dq = [], deque([(x0, y0)])
            seen[y0][x0] = True
            while dq:
                x, y = dq.popleft()
                comp.append((x, y))
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < w and 0 <= ny < h and not bg[ny][nx] and not seen[ny][nx]:
                        seen[ny][nx] = True
                        dq.append((nx, ny))
            if len(comp) > best[0]:
                best[0], best[1] = len(comp), comp

    if best[1]:
        for x, y in best[1]:
            keep[y][x] = True

    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = out.load()
    for y in range(h):
        for x in range(w):
            if keep[y][x]:
                d[x, y] = px[x, y] + (255,)
    return out


def to_frame(im, out_h=OUT_H, frame=FRAME):
    w, h = im.size
    sc = out_h / h
    small = im.resize((max(1, int(w * sc)), out_h), Image.LANCZOS)
    sw, sh = small.size
    px = small.load()
    for y in range(sh):
        for x in range(sw):
            if px[x, y][3] < 128:
                px[x, y] = (0, 0, 0, 0)
    # 去掉只有 0~1 个不透明邻居的孤点
    for y in range(sh):
        for x in range(sw):
            if px[x, y][3] == 0:
                continue
            n = 0
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < sw and 0 <= ny < sh and px[nx, ny][3] > 0:
                    n += 1
            if n < 2:
                px[x, y] = (0, 0, 0, 0)

    canvas = Image.new("RGBA", (frame, frame), (0, 0, 0, 0))
    canvas.paste(small, ((frame - sw) // 2, 0))
    return canvas


# 游戏调色板：量化后的图逐像素吸附到这几个颜色，避免出现灰紫杂色
PALETTE = [
    (20, 18, 46),     # 轮廓 / 最深
    (26, 35, 80),     # 裙深蓝
    (43, 60, 140),    # 头发暗部
    (58, 80, 200),    # 头发主色
    (143, 214, 248),  # 浅蓝（发梢 / 鲸尾）
    (255, 251, 240),  # 白（围裙 / 碗 / 头饰）
    (255, 223, 196),  # 肤
    (232, 176, 143),  # 肤影
    (247, 154, 154),  # 腮红
    (27, 34, 51),     # 眼
]


def boost_saturation(im, amount=1.35):
    """降采样前提高饱和度：生成的图偏灰紫，不推一把会变成一团灰色。"""
    rgb = im.convert("RGB")
    px = rgb.load()
    w, h = rgb.size
    for y in range(h):
        for x in range(w):
            r, g, b = px[x, y]
            avg = (r + g + b) / 3
            px[x, y] = tuple(max(0, min(255, int(avg + (c - avg) * amount))) for c in (r, g, b))
    return im


def snap_to_palette(im, palette=PALETTE):
    px = im.load()
    w, h = im.size
    for y in range(h):
        for x in range(w):
            p = px[x, y]
            if p[3] == 0:
                continue
            best, bd = None, 1 << 30
            for c in palette:
                d = (p[0] - c[0]) ** 2 * 2 + (p[1] - c[1]) ** 2 * 4 + (p[2] - c[2]) ** 2 * 3
                if d < bd:
                    bd, best = d, c
            px[x, y] = best + (255,)
    return im


def darken_edge(im, factor=0.72):
    """给剪影边缘压暗一圈，32px 下轮廓才立得住（官方贴图靠左下阴影区分层次）。"""
    w, h = im.size
    px = im.load()
    edge = []
    for y in range(h):
        for x in range(w):
            if px[x, y][3] == 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if not (0 <= nx < w and 0 <= ny < h) or px[nx, ny][3] == 0:
                    edge.append((x, y))
                    break
    for x, y in edge:
        r, g, b, a = px[x, y]
        px[x, y] = (int(r * factor), int(g * factor), int(b * factor), a)
    return im


def quantize(im, colors=COLORS):
    rgb = Image.new("RGB", im.size, (0, 0, 0))
    rgb.paste(im, (0, 0), im)
    q = rgb.quantize(colors=colors, method=Image.MEDIANCUT, dither=Image.NONE).convert("RGB")
    return Image.merge("RGBA", (*q.split(), im.getchannel("A")))


def main():
    im = Image.open(SRC).convert("RGB")
    cut = key_out_background(im)
    framed = quantize(to_frame(cut), colors=12)
    framed.save(os.path.join(BASE, "_fish_64.png"))

    scale = 14
    prev = Image.new("RGBA", (FRAME * scale, FRAME * scale), (52, 54, 62, 255))
    prev.paste(framed.resize((FRAME * scale, FRAME * scale), Image.NEAREST), (0, 0))
    out = os.path.join(BASE, "_preview_fish.png")
    prev.save(out)
    print("saved:", out)


if __name__ == "__main__":
    main()
