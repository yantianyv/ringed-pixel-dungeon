#!/usr/bin/env bash
# 模拟器存档快照：二进制安全（全程 exec-out / push，不用 adb shell cat）
#   ./tools/adb_saves.sh backup            备份到 .tmp/saves/<时间戳>.tar 并逐文件校验
#   ./tools/adb_saves.sh restore <tar>     从 tar 还原（源文件损坏的条目自动跳过）
#   ./tools/adb_saves.sh verify            校验设备上所有 .dat 的 gzip 完整性
set -euo pipefail
export MSYS_NO_PATHCONV=1

ADB="${RPD_ADB:-/c/Program Files/Netease/MuMuPlayer/shell/adb.exe}"
PKG="${RPD_PKG:-com.yantianyv.ringedpixeldungeon.debug}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
OUT="$ROOT/.tmp/saves"

cmd="${1:-backup}"

# 校验 tar 里每个 .dat 是否为完整 gzip；打印 "损坏 <名字>" 行，返回损坏数
check_tar() {
  python - "$1" <<'PY'
import gzip, sys, tarfile
bad = ok = 0
with tarfile.open(sys.argv[1]) as t:
    for m in t:
        if not m.isfile() or not m.name.endswith('.dat'):
            continue
        try:
            gzip.decompress(t.extractfile(m).read()); ok += 1
        except Exception:
            print('  损坏:', m.name); bad += 1
print('  校验：正常 %d，损坏 %d' % (ok, bad))
sys.exit(1 if bad else 0)
PY
}

case "$cmd" in
  backup)
    mkdir -p "$OUT"
    tar="$OUT/$(date +%Y%m%d-%H%M%S).tar"
    "$ADB" exec-out run-as "$PKG" tar -cf - -C /data/user/0/"$PKG" files > "$tar"
    echo "备份 -> $tar（$(stat -c %s "$tar") 字节）"
    check_tar "$(cygpath -w "$tar" 2>/dev/null || echo "$tar")"
    ;;

  restore)
    tar="${2:?用法: adb_saves.sh restore <tar>}"
    [ -f "$tar" ] || { echo "找不到 $tar"; exit 1; }
    rm -rf .tmp/restore_tmp && mkdir -p .tmp/restore_tmp
    python - "$(cygpath -w "$tar" 2>/dev/null || echo "$tar")" <<'PY'
import gzip, os, sys, tarfile
root = os.path.abspath('.tmp/restore_tmp')
with tarfile.open(sys.argv[1]) as t:
    for m in t:
        if not m.isfile():
            continue
        data = t.extractfile(m).read()
        if m.name.endswith('.dat'):
            try:
                gzip.decompress(data)
            except Exception:
                print('  跳过损坏条目:', m.name); continue
        dst = os.path.join(root, m.name)
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        open(dst, 'wb').write(data)
PY
    while IFS= read -r f; do
      rel="${f#.tmp/restore_tmp/}"
      "$ADB" push "$f" /data/local/tmp/rpd.bin >/dev/null
      "$ADB" shell "run-as $PKG sh -c 'cat /data/local/tmp/rpd.bin > $rel'"
    done < <(find .tmp/restore_tmp -type f)
    "$ADB" shell rm -f /data/local/tmp/rpd.bin
    echo "还原完成"
    ;;

  verify)
    bad=0; total=0
    while IFS= read -r f; do
      total=$((total+1))
      if ! "$ADB" exec-out run-as "$PKG" cat "$f" |
           python -c "import gzip,sys;gzip.decompress(sys.stdin.buffer.read())" 2>/dev/null; then
        echo "  损坏: $f"; bad=$((bad+1))
      fi
    done < <("$ADB" shell "run-as $PKG sh -c 'find files -name \"*.dat\"'" | tr -d '\r')
    echo "校验 $total 个文件，损坏 $bad 个"
    [ "$bad" -eq 0 ]
    ;;

  *)
    echo "用法: adb_saves.sh backup | restore <tar> | verify"; exit 1;;
esac
