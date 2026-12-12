#!/usr/bin/env bash
# 设备回归：把「编译过了」变成「行为验过」
#
#   ./tools/regress.sh [槽位]     默认槽位 5
#
# 前置：模拟器已启动且 adb 可连（MuMu 重启后要手动开一次客户端，端口才会监听）；
#       已安装 debug 包（包名可用 RPD_PKG 覆盖）。
set -uo pipefail
export MSYS_NO_PATHCONV=1

ADB="${RPD_ADB:-/c/Program Files/Netease/MuMuPlayer/shell/adb.exe}"
PKG="${RPD_PKG:-com.yantianyv.ringedpixeldungeon.debug}"
ACT="$PKG/com.shatteredpixel.shatteredpixeldungeon.android.AndroidLauncher"
SLOT="${1:-5}"
PORT=8399
pass=0; fail=0

say() { printf '%s\n' "$*"; }
ok()  { pass=$((pass+1)); printf '  PASS %s\n' "$*"; }
ng()  { fail=$((fail+1)); printf '  FAIL %s\n' "$*"; }
cmd() { curl -s --max-time 12 -X POST -d "$1" "http://127.0.0.1:$PORT/cmd"; }

# 从 "level: tiles=1 terrain=1 walls=1 | scene: tiles=1 terrain=1 walls=1" 里取值
field_of() { grep -o "$1=[0-9-]*" <<<"$2" | head -1 | cut -d= -f2; }

dev=$("$ADB" devices | awk 'NR>1 && $2=="device"{print $1; exit}')
if [ -z "$dev" ]; then
  say "没有可用设备。MuMu 重启后需要手动打开客户端一次，端口才会监听。"
  exit 2
fi
D=(-s "$dev")
say "设备 $dev / 槽位 $SLOT"

"$ADB" "${D[@]}" forward tcp:$PORT tcp:$PORT >/dev/null
"$ADB" "${D[@]}" logcat -c
"$ADB" "${D[@]}" shell am force-stop "$PKG" >/dev/null
"$ADB" "${D[@]}" shell am start -n "$ACT" >/dev/null
sleep 11

# 1) 读档
r=$(cmd "loadslot $SLOT")
#测试档可能是一级角色：刷出来的怪一击就能打死，英雄一死 saveAll 直接跳过，存档文件留成 1 字节
cmd "hp 50000" >/dev/null
case "$r" in loading*) ok "读档 slot $SLOT";; *) ng "读档失败：$r"; exit 1;; esac
sleep 9
s=$(cmd state)
if grep -q '"depth"' <<<"$s"; then ok "state 可读"; else ng "state 异常：$s"; fi

# 2) 当前层：关卡侧与场景侧自定义层数量必须一致（不一致就是漏加/漏刷）
lay=$(cmd layers)
lv=${lay#*level: }; lv=${lv%% | *}
sc=${lay#*| scene: }
lt=$(field_of tiles "$lv"); lr=$(field_of terrain "$lv"); lw=$(field_of walls "$lv")
st=$(field_of tiles "$sc"); sr=$(field_of terrain "$sc"); sw=$(field_of walls "$sc")
say "  layers(当前层): $lay"
[ "$lt" = "$st" ] && ok "customTiles 两侧一致 ($lt)" || ng "customTiles 不一致 level=$lt scene=$st"
[ "$lr" = "$sr" ] && ok "customTerrain 两侧一致 ($lr)" || ng "customTerrain 不一致 level=$lr scene=$sr"
[ "$lw" = "$sw" ] && ok "customWalls 两侧一致 ($lw)" || ng "customWalls 不一致 level=$lw scene=$sw"

# 2b) 有装饰的 BOSS 层：数量必须 >0 且两侧一致
cmd "transition 20 0" >/dev/null; sleep 11
lay=$(cmd layers)
lv=${lay#*level: }; lv=${lv%% | *}
sc=${lay#*| scene: }
lt=$(field_of tiles "$lv"); lr=$(field_of terrain "$lv")
st=$(field_of tiles "$sc"); sr=$(field_of terrain "$sc")
say "  layers(20层):   $lay"
if [ "${lr:-0}" -gt 0 ] 2>/dev/null; then
  ok "BOSS 层确有 customTerrain ($lr)"
else
  ng "BOSS 层 customTerrain 为 0，装饰没进场景"
fi
[ "$lr" = "$sr" ] && ok "BOSS 层 terrain 两侧一致 ($lr)" || ng "BOSS 层 terrain 不一致 level=$lr scene=$sr"
[ "$lt" = "$st" ] && ok "BOSS 层 tiles 两侧一致 ($lt)" || ng "BOSS 层 tiles 不一致 level=$lt scene=$st"

# 回原层：重读槽位，别停在 BOSS 层影响后面的冒烟
cmd "loadslot $SLOT" >/dev/null; sleep 9

# 3) 标记格：建立 → 存档 → 重读，必须还在（TargetedCell 持久化）
cmd "cellmark" >/dev/null
c1=$(cmd "cells")
case "$c1" in count=0*) ng "cellmark 未生效：$c1";; *) ok "标记格已建立 ($c1)";; esac
cmd "save" >/dev/null; sleep 2
cmd "loadslot $SLOT" >/dev/null; sleep 9
c2=$(cmd "cells")
case "$c2" in count=0*) ng "存档往返后标记格丢失：$c2";; *) ok "存档往返后标记格仍在 ($c2)";; esac

# 4) 冒烟：刷怪 + 掉血 + 走回合
for m in Rat Bat; do cmd "spawn $m" >/dev/null; done
ids=$(cmd state | grep -o '"id":[0-9]*' | cut -d: -f2 | head -3)
for id in $ids; do cmd "damage $id 1" >/dev/null; done
cmd "wait 3" >/dev/null
sleep 1
fatal=$("$ADB" "${D[@]}" logcat -d | grep -c 'FATAL EXCEPTION')
npe=$("$ADB" "${D[@]}" logcat -d | grep -ci 'NullPointerException')
[ "${fatal:-0}" -eq 0 ] && ok "无 FATAL" || ng "出现 $fatal 次 FATAL"
[ "${npe:-0}" -eq 0 ] && ok "无 NPE" || ng "出现 $npe 次 NPE"

# 4b) Char.move 必须记下上一格（previousPos 半移植的回归）
st=$(cmd "step 2"); sleep 1
say "  step: $st"
case "$st" in
  *"previousPos=-1") ng "previousPos 没被赋值（Char.move 又漏了）";;
  *"moved=true"*)    ok "走动后 previousPos 已记录 ($st)";;
  *)                 ng "未能走动，无法判定：$st";;
esac

# 4c) 护盾破裂应触发「被激怒」天赋（ShieldBuff 钩子）
cmd "talent PROVOKED_ANGER 1" >/dev/null
cmd "shield 30" >/dev/null
# 直接走护盾吸收：免伤戒指叠满的角色，走完整伤害管线怎么打都只掉 1 点
hit=$(cmd "shieldhit 40"); sleep 1
say "  takehit: $hit"
case "$hit" in
  *"provoked=true"*)  ok "护盾破裂触发被激怒";;
  *)                  ng "护盾破裂未触发被激怒：$hit";;
esac

# 4d) 矮人濒死：同伴活着一律拉起，Boss 召唤物必死
g1=$(cmd "spawn ghoul"); sleep 1
g2=$(cmd "spawn ghoul"); sleep 1
id1=$(printf '%s' "$g1" | grep -o 'id=[0-9]*' | cut -d= -f2)
dmg=$(cmd "damage $id1 999"); sleep 2
gl=$(cmd ghouls)
say "  ghoul: $g1 / $g2 / $dmg"
case "$dmg" in
  *"alive=true"*)  ok "濒死的矮人不算真死";;
  *)               ng "矮人没有被拉起：$dmg";;
esac
case "$gl" in
  *"link[pos="*)   ok "同伴挂上了复活链";;
  *)               ng "复活链没挂上：$gl";;
esac

cmd "spawn ghoul" >/dev/null; sleep 1
bk=$(cmd "spawn dkghoul"); sleep 1
bid=$(printf '%s' "$bk" | grep -o 'id=[0-9]*' | cut -d= -f2)
bdmg=$(cmd "damage $bid 999"); sleep 2
case "$bdmg" in
  *"alive=true"*) ok "Boss 召唤的矮人也走濒死";;
  *)              ng "Boss 召唤物不再被拉起：$bdmg";;
esac

# 5) 快捷栏静态状态（reset 后 targetingSlot 必须是 -1）
q=$(cmd qs)
case "$q" in *"targetingSlot=-1"*) ok "快捷栏瞄准状态干净 ($q)";; *) ng "快捷栏残留状态：$q";; esac

# 6) 存盘后检查存档完整性
# 不在写盘前后 force-stop：那一下正好能把 game.dat 截成 1 字节
sv=$(cmd "save"); sleep 3
case "$sv" in
  *saved*) : ;;
  *) ng "存档命令没有返回成功：$sv" ;;
esac
if bash "$(dirname "$0")/adb_saves.sh" verify >/dev/null 2>&1; then
  ok "存档 gzip 完整性通过"
else
  ng "存档有损坏，用 tools/adb_saves.sh restore 回滚"
fi

say ""
say "结果：PASS $pass / FAIL $fail"
[ "$fail" -eq 0 ]
