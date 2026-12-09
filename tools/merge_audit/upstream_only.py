#!/usr/bin/env python3
"""合并审计：从「上游 vs 我方」的 diff 里提取上游独有的行为行，并检查我方同文件是否还有对应实现。

用法（在仓库根目录）：
    1) 先把上游源码树放到 .tmp/up_src（v4.0.3 的内容），
    2) 生成 diff：diff -u -w -B .tmp/up_src/<path> <path> > .tmp/diffs/<name>.diff
       批量版见同目录 gen_diffs.sh，
    3) python tools/merge_audit/upstream_only.py

输出：候选清单（文件 / 上游独有行）。**这是初筛，不是结论**：
- 我方把上游的一行式改写成多行块时会被判成「缺失」（行级匹配的固有误报）
- 我方有意魔改的整块（戒指体系、insets 适配、背包容量）同样会大量命中
因此候选必须逐条读源码确认；语义级判断交给模型按区域分批做（一轮一个区域效果最好）。
"""
import re, glob, os, sys

# 从 diff 里提取「上游独有」的行为行，并在我方同文件里找对应实现
INTEREST = re.compile(r'(=|\(|if\s|return|\.class\b)')
SKIP = re.compile(r'^\s*(//|\*|/\*|import |package |@Override|public class|private class|protected class|\})')

def norm(line):
    s = line.strip()
    # 去掉行尾注释与多余空格，便于跨缩进风格匹配
    s = re.sub(r'\s+', ' ', s)
    return s

rows = []
for dfile in sorted(glob.glob('.tmp/diffs/*.diff')):
    cur = None
    with open(dfile, encoding='utf-8', errors='ignore') as f:
        for raw in f:
            if raw.startswith('### '):
                cur = raw[4:].strip(); continue
            if raw.startswith('--- ') or raw.startswith('+++ ') or raw.startswith('@@'):
                continue
            if not raw.startswith('-') or raw.startswith('---'):
                continue
            body = raw[1:]
            if not INTEREST.search(body) or SKIP.match(body):
                continue
            txt = norm(body)
            if len(txt) < 8 or len(txt) > 200:
                continue
            rows.append((cur, txt))

# 我方文件里是否还存在这行（归一化后子串匹配）
missing = {}
for cur, txt in rows:
    if not cur:
        continue
    our = 'core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/' + cur
    if not os.path.exists(our):
        continue
    src = open(our, encoding='utf-8', errors='ignore').read()
    flat = re.sub(r'\s+', ' ', src)
    if txt in flat:
        continue
    missing.setdefault(cur, []).append(txt)

total = sum(len(v) for v in missing.values())
print('上游独有行为行候选 %d 条，分布在 %d 个文件\n' % (total, len(missing)))
for f, items in sorted(missing.items(), key=lambda kv: -len(kv[1]))[:18]:
    print('== %s (%d)' % (f, len(items)))
    for it in items[:6]:
        print('     ' + it[:110])
