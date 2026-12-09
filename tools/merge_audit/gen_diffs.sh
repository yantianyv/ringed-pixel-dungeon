#!/usr/bin/env bash
# 生成「上游 v4.0.3 vs 我方」按目录的 diff，供 upstream_only.py 与人工审计使用
# 前置：上游源码树在 .tmp/up_src（git show v4.0.3 展开）
set -euo pipefail
UP=".tmp/up_src/core/src/main/java/com/shatteredpixel/shatteredpixeldungeon"
OUR="core/src/main/java/com/shatteredpixel/shatteredpixeldungeon"
mkdir -p .tmp/diffs

gen() { # $1=子目录  $2=输出名
  local out=".tmp/diffs/$2.diff"; : > "$out"
  for f in $(cd "$UP/$1" && ls *.java 2>/dev/null); do
    if ! diff -q -w -B "$UP/$1/$f" "$OUR/$1/$f" >/dev/null 2>&1; then
      echo "### $1/$f" >> "$out"
      diff -u -w -B "$UP/$1/$f" "$OUR/$1/$f" >> "$out" 2>/dev/null || true
    fi
  done
  echo "$out  $(wc -l < "$out") 行"
}

for d in scenes ui windows tiles levels actors; do gen "$d" "$d"; done
for d in items/weapon items/armor items/wands items/rings items/artifacts; do
  gen "$d" "$(echo "$d" | tr '/' '_')"
done
for f in items/Generator.java plants/Plant.java actors/mobs/MobSpawner.java \
         Badges.java Statistics.java Rankings.java journal/Catalog.java; do
  echo "### $f" > ".tmp/diffs/$(echo "$f" | tr '/' '_').diff"
  diff -u -w -B "$UP/$f" "$OUR/$f" >> ".tmp/diffs/$(echo "$f" | tr '/' '_').diff" 2>/dev/null || true
done
