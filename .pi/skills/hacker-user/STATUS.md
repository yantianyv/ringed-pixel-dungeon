# 骇客新专精「用户」（大肥鱼）— 在办状态

设计文档：`design/hacker-user.md`（数值 v4）。本文件只跟踪实现进度与遗留。

## 已完成（编译通过，`:core:compileJava` exit 0）

- `actors/mobs/BigFatFish.java`：Mob 主体（5 回合节拍 / 英雄危急插入治愈 / 摸鱼小数账本 / 台词全局冷却 / 复活 CD 触发 / 存档字段）+ 内嵌 `BigFatFishSprite`（0.5 缩放 + 阴影补偿）；基类 `DirectableAlly`：默认跟随、自动开打、可指挥
- 技能安装三档（替换自水枪/飞踹/摆尾）：+1 工具调用（借武器附魔与伤害加成、用户近战时冻结一回合）、+2 创造模式（气体免疫/漂浮，按回合扣）、+3 数据蒸馏（处决线 50%×层数、距离计价、击杀返 10% 词元）
- 终端指挥：选空地→蹲守；选英雄→弹窗（跟随/超频）；选敌人→主动骇入锁定目标
- `PortableTerminal.java`：`tokens` 存档字段、`AC_TOPUP` 添饭（一碗/四碗/全部 + 按档位台词）、`payFishTokens`（一刀切本地推理）、复活 CD 计时（`TerminalCharger`）、`status()`/`info()` 附词元
- 召唤触发：`Talent.onAttackProc`（协同骇入）、`Char`（僵尸网络）、`BroadcastStorm`（广播风暴）
- 注册：`HeroSubClass.USER` / `HeroIcon.USER=1012` / `HeroClass.HACKER` 第三槽 / `Talent` 枚举 1244~1246 + `initSubclassTalents` / `Badges.BOSS_SLAIN_3_USER` + 注册表
- 图标：`talent_icons_ringed.png` 第 244/245/246 帧、`hero_icons_ringed.png` 第 12 帧（程序化绘制，预览 `tools/sprite_lab/_icons_preview.png`）
- 贴图：`assets/sprites/big_fat_fish.png`（64×64 单帧，来自 `tools/sprite_lab/_fish_64.png`）
- 文案：`actors_zh/actors`（专精 3 + 天赋 6 + 大肥鱼 50+ 条台词）、`items_zh/items`（添饭 9 条）、`misc_zh/misc`（徽章 2 条）

- 骇客基础机制·崩溃线（全专精）：皇帝的新全息匕首处决「剩余生命上限 < 力量」的敌人（无需已骇入）；判定在 `Char.attack` 伤害结算前，单一「崩溃」显示 + 火花迸散
- 皇帝的新全息匕首回归普通武器：删 ACC 1.5 / DLY 0.5 / 固定 1~2 伤害与精准成长覆写，快速武器路线：攻速 1.5 倍（DLY 0.667）、伤害 1+lvl ~ 5+2lvl（攻速与崩溃线占特效模）；每刀一次崩溃线/木马转层判定
## 遗留（按优先级）

1. **手动跑游戏验证**：选用户专精 → 添饭 → 协同骇入召唤 → 观察节拍/治疗/过热降级/复活 CD
2. **动画帧**：素材只有单帧，run/attack/die 全部复用第 0 帧；需补帧后改 `BigFatFishSprite` 的 frames()
3. **数值实测校准**：见设计文档「九、待定」——攻击模块倍率、复活 CD 50 回合、摸鱼推理探索升温、台词全局冷却 25 回合
4. 贴图打磨：鲸尾收腰、发色饱和度（`tools/sprite_lab/gen_big_fat_fish.py` 可重跑）

## 环境备注

- Gradle 8.14.3 发行包此前从未下载完整（`.part` 残留），官方源连接被重置；已通过腾讯镜像下载并放入官方 URL 对应的缓存目录，`gradle-wrapper.properties` 保持官方地址未动。

## 2026-12-07 上游解耦工程（分支 decouple/upstream-hygiene）

- 备份：`backup/pre-decouple-20261207`（已推远端）；工作分支 `decouple/upstream-hygiene`
- 盘点：fork 基点 v3.2.0（2025-08），上游已到 v4.0.3；名义冲突面 1299 文件中 79% 是版权章噪声，实质 620
- 版权头退场：790 个纯盖章文件恢复上游原样（分类器 bug 教训：HEAD 中被删除的文件 diff 无 `+++ b/` 锚点会被误判纯印章，诈尸 10 个原版戒指文件，已清除并验证编译）
- 翻译桶：`messages/ringed/ringed(_zh/_lang).properties` 注册进 prop_files 末位；1569 键行从 vanilla 文案文件迁出（en 550 / zh 544 / 18 语言 ×25）；孤儿 strings_zh.properties（空壳）删除
- 贴图迁出：RINGED_ITEMS 行 3 物品 + RINGS 区 4 戒指 → `items_ringed.png`（1000+ 索引，`ItemSprite.frame/pick` 分叉）；嵌套 Icons 14 个戒指图标 → `item_icons_ringed.png`（1000+，`ItemSlot` 分叉）；items.png / item_icons.png 迁移区已从上游版恢复（像素级验证）
- 待实机验证：终端/匕首/碎屏/特殊戒指的贴图显示（APK 已重打）；AGENTS.md 规范已更新但未提交（混有用户既有改动）

## 2026-12-08 上游合并实验（已 abort，数据留档）

- v4.0.3 全量 merge 实测：1022 文件自动合并成功，476 文件冲突共 803 个冲突块
- 其中 437 个是轻冲突（≤3 块，多数单块）；**重冲突（>3 块）只有 39 个**
- 重冲突 Top：Hero 28 块、Level 19、items_zh 16、Char 16、StatusPane 13、Mob 10、GameScene 10——深度魔改核心 + vanilla key 文案修改，与解耦盘点预判一致
- 结论：合并工作量集中在 39 个重文件（预计数天），轻冲突可脚本辅助批解；版权头/翻译/贴图三类噪声已在本分支清零，否则冲突面会再加约 1100
- 坑：bash 工具超 30s 转后台终端后，长跑 git merge 的终端会被环境杀死且留下 index.lock 尸体与孤儿进程；重试前先 `tasklist | grep git`、清 `.git/index.lock`

## 2026-12-08 v4.0.3 正式合并（decouple/upstream-hygiene）

- 合并提交 `76bdbd1c6`，后续修正 `b7523db62`、`1c14a81b6`；`core`、`SPD-classes`、Android Java 编译均通过
- 实质合并：深度魔改的 Hero / GameScene / StatusPane / Burning / Frost / Healing / Ghoul / Elemental / DwarfKing 等保留 Ringed 基座；上游小增量的文件取上游；190 个混合文件用 `git merge-file --ours` 保留 Ringed 冲突块并吸收非冲突增量
- 新接入：v4 DOT 缓存与 Buff.DOTbuff、链式 Item.level、潜行 AI 与存档、蜂群智能、外部文件夹 API、TargetedCell/CheckedCell、金库任务适配；原版 RingOfSharpshooting 的引用映射至 RingOfMagicshooting
- 贴图：items.png 换用上游新版布局；11 个额外自定义物品/半格戒指迁入 items_ringed.png（现 320×16、18 槽），ItemSpriteSheet 重建并保留全部 Ringed 1000+ 常量；骇客甲 emitter 的 film 直连已修
- 尚未逐项移植的上游表现/平衡增量：Hero 的 STR 预览与金库受伤警告、GameScene 的其他上游布局增量、元素魔改怪与 Burning/Frost/Healing 的上游数值重写；需试玩后决定是否逐项承接
- 验证状态：仅编译与资源完整性验证，未做实机回归；重点检查旧存档、金库潜行、元素怪、骇客/大肥鱼、目录页、戒指与自定义物品图标
- Windows 锁定标准 APK 输出目录时用 `.tmp/init-output.gradle` 把 `:android` 的 buildDir 指向 `output/android-merge`，不要为此提交构建配置改动

## MuMu 直接调试与 UI

- ADB：`C:\Program Files\Netease\MuMuPlayer\shell\adb.exe`，设备 `10.0.2.217:5555`；仓库 asdk 的 adb 初始未发现设备，MuMu 自带 adb 可直接连接
- 包名：`com.yantianyv.ringedpixeldungeon.debug`；入口：`com.shatteredpixel.shatteredpixeldungeon.android.AndroidLauncher`
- 已验证：`install -r`、`am force-stop/start`、`input tap`、`exec-out screencap -p`、`logcat`；可直接进行安装→操作→截图回归
- `6c33059cd`：紧凑 StatusPane 背景宽度从全屏改为 114 逻辑像素，避免透明九宫格的边框横穿屏幕；已在 MuMu 实际安装并截图对比

## 2026-12-08 MuMu 自主实机回归

- 测试前备份：`output/saves-before-merge-test.tar`；测试结束后已恢复 game3/game7，未保留测试击杀、位置或鱼状态
- 7 个排序槽对应的旧存档全部逐个冷启动加载通过；英雄信息、背包、终端详情、主动瞄准、日志/指南/物品目录、戒指详情、排行榜、徽章、设置、更新记录均通过，操作期间无未捕获异常
- 一级骇客：沿存档坐标找到老鼠；主动骇入升温 21→25℃，近战命中升温至 26℃并杀死目标；日志无异常
- 用户：沿 depth11 坐标路径找到蝙蝠，近战触发大肥鱼自动召唤；召唤/战斗台词正常，鱼参与击败蝙蝠；蹲守提示「大肥鱼前往指定位置蹲守」、跟随提示「大肥鱼开始跟随你」均实测；BigFatFish 写入 depth11.dat 并重新加载成功
- 添饭：0 金币时提示「金币不够添饭了」，无扣费或异常
- 实机发现并修复：全息匕首误显示青色实体帧（清空 items_ringed 槽1）、终端详情两处句号孤行（缩短 stats/user_stats）、饥饿数字 alpha 0.3→0.6；提交 `c251d46a7`，修正版已安装复验
- 尚未覆盖：各 BOSS、金库完整任务、鱼死亡/复活 CD、过热边界、创造模式与数据蒸馏的完整战斗循环、长时间稳定性

## 2026-12-08 受控边界回归（测试档已恢复）

- 在原始备份上生成独立测试状态，结束后再次恢复 game3/game7：英雄 pos343、gold0、无自定义 tier3 天赋、tokens0、CD0、fish_died_once=false、场上无鱼
- 鱼死亡：1HP 鱼与蝙蝠交战，确认死亡；`fish_died_once=true`，CD 两次行动后 50→48，场上鱼移除；继续 50 回合后 CD=0，英雄存活
- 过热：119℃ 主动骇入后触发「终端过热了」，再次使用直接拒绝，未进入瞄准，无异常
- +1 工具调用：台词与 buff 正常，tokens 10000→9989（技能 10 + 摸鱼维护 1），ToolCall left9 可存读档；鱼攻击伤害由 10 提升至 18。英雄攻击冻结的完整时序未得到决定性存档证据，不标为通过
- +2 创造模式：虚空旁获得 `CreativeFlight`，维护词元正常扣除，可存档
- +3 数据蒸馏：初次 20 层测试因子行动后目标 HP 回到 13，高于 10 阈值，正确不触发；改 40 层后确认落点顺移、消耗 7、吞噬 40 层、击杀与返还 4；另扣摸鱼 1，1000→996，账目一致
- 临时 RPD_DISTILL 日志已完全移除，干净 APK 重打并安装；工作区无源代码改动

## 2026-12-08 冻结、BOSS 与横竖屏补充回归

- 工具调用冻结取得对照证据：预置 ToolCall left10，英雄近战命中使终端温度增加约 1℃，left 保持 10 且 frozen 已复位；下一次普通等待才降到 9。冻结回合不倒数，机制通过
- Goo：见 BOSS 台词「会变大？我也想。」正常，鱼与英雄协同击败 Goo，章节结算无异常
- 强制横屏的主菜单、存档列表、游戏内布局均正常；取消强制横屏后重启恢复竖屏
- 测试结束后恢复 game3/game7，并额外恢复 badges.dat/rankings.dat，避免保留测试徽章或排行记录

## 2026-12-08 本机调试接口与 UI 修复（当前提交 8a441ec3b）

- 新增 `debug/DebugServer.java`：仅 `Game.version` 含 `-debug` 时监听 `127.0.0.1:8399`，命令经 ADB forward 调用；发布包无入口。脚本 `tools/adb_debug.sh`
- 常用：`state`、`install 3`、`spawn fish|king`、`fish`、`notice <id>`、`attack <id>`、`damage <id> <n>`、`hacked <id> [n]`、`tokens <n>`、`heat <n>`、`cd <n>`、`hp <n>`、`pos <n>`、`wait [n]`、`save`、`transition <depth> <branch>`
- 转场必须在 `Game.SceneChangeCallback.afterCreate()` 内 `Dungeon.switchLevel`，否则旧 Tilemap 尺寸会触发 WallBlockingTilemap 越界
- 修复 `Dungeon.newLevel()` 的 `branch==1` 金库映射、生成期 `Dungeon.level` 绑定与地图刷新防护；`Level.CUSTOM_TERRAIN` 读取判空。金库生成、激光/哨兵/食尸鬼与画面已通过，完整任务未通
- `StatusPane.java` 改为 v4.0.3 上游基座，保留 Ringed 生命/饥饿双条；`status_pane.png` 同步上游图集，小状态栏 HP 使用 y40、盾牌 y44、经验 y48，不可与旧坐标混用
- MuMu 截图复验：紧凑状态栏边框不再拉伸，HP 红色、饥饿橙色、经验/等级位置正确；背包、天赋页、存档页、横竖屏无新增错帧
- 矮人王：鱼召唤、见王台词「得加钱才打。」、战斗伤害及骇入层结算通过；Goo 已通过。Tengu、DM300、Yog 台词与战斗仍待覆盖
- 最新 APK：`output/ringed-spd4.0.3-debug.apk`；测试后已恢复 game3/game7、badges/rankings 和原始设置 XML

## 2026-12-08 状态栏与饱腹计重构（846e2ff6b）

- `StatusPane` 采用上游 v4.0.3 基座 + 上游 `status_pane.png` 图集，紧凑栏 HP 取 y40、盾牌 y44、经验 y48；旧坐标（y36/y40）会取到错的帧
- `MenuPane` 改上游固定 31×21 面板与版本号溢出底板；`DangerIndicator` 按左边界定位，面板拉宽时图标不会被推出屏幕
- 新增 `HungerGauge`：五格点亮表示饱食度占满腹比例，橙色正常、绿色超额、挨饿全灭闪红；溢出用格子下方细线，上限取 `STARVING + max(ShardOfHunger.extraHunger(), 2550)`，大胃王溢出转治疗前后皆落在该线内
- 大界面缩短血条（`HP_W_LARGE = 128 - HungerGauge.widthFor(true) - 6`）给饱腹计腾位；面板宽度不再扩张
- 调试接口新增 `satiety <n>`：直接写入饱食度，用于四种状态验收
- 验收：450 五格橙、250 三格、1000 五格绿+溢出线、0 全灭；大界面与全 UI 模式均正常

## 2026-12-08 上游 v4.0.3 机制补丁回填（冲突排查专项）

合并时 `Hero.java`/`GameScene.java` 基本走了「留我方」，排查发现并补齐以下上游机制（均已实机验证）：

- `Char.java`：补 `previousPos` 字段（存档字段名 `prev_pos`，读取有 contains 判空）+ `move()` 移动时更新——金库潜行方向侦测依赖它，此前恒 -1 导致方向锥判定永不生效；删除上游已移除的挑衅/BOSS 半伤块；`BruteRage` 改循环清除；`attack()` 末分支加 `Property.OBJECT` 排除；`Grim` 追踪器改从攻击方读、`Kinetic` 蓄伤改「命中盟友只耗不积」
- `Hero.java`：17 块回填，含 STR_BONUS 存档、石刻护甲必中、Combo 格挡空指针、WEAPON_RECHARGING 公式、HOLD_FAST 战士护盾限制、金库低血警告（`Statistics.vaultInjureWarned` + `SPDSettings.vault_injure_warns`，实机触发确认 counter=1）、OBJECT 追击/交互、HERO_LKD_DR 反锁门、分支楼层钥匙无效、骷髅钥匙分心（key_distracted）、`onRemove` 保留决斗充能
- `GameScene.java`：mob 可见性改 `visibleOutOfFFOV || heroFOV`（金库镜子/令牌门出视野后不再消失，旧 Mimic 分支删除）；`add(Mob, delay)` 补整回合顺延 `spendToWhole` 与 scene 判空；点自己提示改「取消」
- `Item.pickupDelay()`：`Item`/`Gold`/`DriedRose`/`TimekeepersHourglass`/`MissileWeapon` 六处统一（回旋镖回收中拾取 0 费时）；快捷栏回填改 `Belongings.bundleRestoring` 标志
- 有意保留的 Ringed 差异（不跟随上游）：`RingOfKungfu.armedDamageBonus(this)` 不加上游武器档位缩放、`RingOfDefender` 替代 `RingOfTenacity`、`WallBlockingTilemap` 旧遮挡（上游 v4 的 `WallOcclusionTilemap` 视觉机制未移植，如需跟随需整块替换并做视觉验收）、`INSET_LRG` 刘海 inset 未接
- ADB 还原踩坑：设备 toybox tar 解包失败，须本地解包后逐文件 `run-as <pkg> sh -c 'cat /data/local/tmp/x > files/...'`（重定向必须落在 sh -c 里面，否则被外层 shell 在 / 下执行）；还原后必须 md5 逐文件比对，`mkdir 失败 && cat` 短路会造成假还原
- 实机回归通过：洞穴场景骇入/攻击/召唤/存读档、金库转场与冷启动读档、金库怪移动、OBJECT 攻击、低血警告触发，全程无 FATAL

## 2026-12-08 金库完整任务链通关 + BOSS 台词收尾

- **修复金库必崩 bug**：Ringed 把尤格之戒加进金库奖励池成第 7 件，而上游 `VaultFinalRoom` 基座只有 6 位（7 坐标中 1 个给小鬼雕像），第 7 件落位 `treasureSpots.remove(0)` 越界，真实入口进金库必崩。修法：尤格之戒顶替普通随机戒指位（总数保持 6），paint 端加 `treasureSpots.isEmpty()` 防护兼容已存 7 件的旧档
- **金库全链路实机通过**：小鬼任务给予 → 进入弹窗（装备存入逃亡水晶、布甲、满血）→ 令牌门（10 令牌消耗、Terrain.DOOR）→ 最终房 processHeroStep 触发 BOSS（862HP 元素）→ 击杀 → unseal 双门开锁 → 离场回城（装备归还、HT 1677、Imp.Quest.complete）→ 金库内存档冷启动读档无崩溃
- 大肥鱼见 Tengu/DM300/Yog 台词：spawn+notice 冒烟无崩溃，台词键在 `messages/ringed/`（15×2 全在），接线与幽妹 sayBoss 同点，Goo/矮人王此前已实机验证
- 调试接口新增命令：`trans`（列转场格）、`imp given|complete`（反射设任务态）、`give <类名> [数量]`（反射造物品）、`use <类名>`（执行物品默认动作）、`interact <id>`、`enter <cell>`（触发转场弹窗）、`dooropen <id>`（复刻令牌门 onSelect）、`vaultenter`（复刻入口弹窗 onSelect：存装备→布甲→水晶→真转场）、`leavevault`（反射调 leaveVault 回城）、`rooms`（列最终房 rect/entryDoor/lockedDoor/连通门）；`pos` 命令补 `occupyCell` 让金库步进逻辑随传送触发
- MuMu 输入坑：游戏内 `adb input tap` 对部分弹窗不生效（标题界面正常），原因未明；涉及弹窗确认的流程一律走上述复刻命令，勿浪费时间像素猜按钮

## 2026-12-08 贴图适配专项（8257efaa4）

**结论：所有共享图集必须与上游 v4.0.3 像素级一致；Ringed 自有图标一律独立图集 + 1000+ 索引。** 合并期间出现过三类错位：

1. **图集与坐标混用**（角标错乱的根因）：`icons.png` 保留了旧 Ringed 图集内容，而 `Icons.java` 用了上游坐标。旧图集里 `(16,80)` 是睡眠 Z、`(7,88)` 是隐身标，上游坐标正好相反 → 睡眠显示成隐身、感叹号显示成睡眠且偏移 1px。已把 icons/buffs/large_buffs/item_icons 四张共享图集还原上游
2. **索引撞号**：`BuffIndicator.CHEAT = 84` 与上游 `SEAL_SHIELD = 84` 重号 → 封印护盾显示成作弊图标。Ringed 四个 buff 图标改为 `1000..1003`，落在 `buffs_ringed.png` / `large_buffs_ringed.png`
3. **资源被合并丢弃**：`sprites/red_sentry.png` 丢失，而 `SentryRoom`（常驻特殊房间池）的自定义哨兵贴图类读它 → 贴图构造失败、`Reflection.newInstance` 返回 null → `GameScene.addMobSprite` NPE，进层随机崩溃。已改为复用上游 `SentrySprite.Red`（走 `sentry.png`），删掉重复实现与资源

新增/改动图集：
- `interfaces/icons_ringed.png`（32×16）：INVI_ALERT `(0,0,8,8)`、RING_STRING `(8,0,10,10)`；`Icons.ringed()` 取独立贴图
- `interfaces/buffs_ringed.png`（28×7）/ `large_buffs_ringed.png`（64×16）：HACKED、OVERCLOCK、CHEAT、GNOSIS_EYE 依次占槽 0..3
- `BuffIcon.refresh` 按 `>=1000` 分流到 ringed 图集（槽位 = 索引 − 1000）

自查脚本口径（可复用）：
- 图集与上游一致性：逐文件比对 `v4.0.3` 与工作区像素
- 丢帧检查：按 16×16 统计 alpha，找「上游有内容、我方为空」
- 缺失资源：解析 `Assets.java` 常量 → 校验磁盘文件存在；再反查代码引用但未定义的常量
- 索引一致性：解析 `Icons`/`BuffIndicator`/`ItemSpriteSheet.Icons` 常量求值后比对上游

**已完成彻底拆分（6a21d86db）：共享图集与上游 v4.0.3 逐像素一致，18 张 ringed 图集独立。**

| 共享（已还原上游） | Ringed 独立图集 | 使用点 |
|---|---|---|
| terrain_features.png | terrain_features_ringed.png | TerrainFeaturesTilemap、PrisonBossLevel |
| banners.png | banners_ringed.png | BannerSprites（标题 logo） |
| menu_button.png | menu_button_ringed.png | MenuPane ×3、KeyDisplay |
| status_pane.png | status_pane_ringed.png | StatusPane、HungerGauge |
| amulet.png | amulet_ringed.png | AmuletScene |
| avatars.png | avatars_ringed.png | SurfaceScene |
| duelist.png | duelist_ringed.png | HeroClass |
| shopkeeper.png | shopkeeper_ringed.png | ShopkeeperSprite |
| succubus.png | succubus_ringed.png | SuccubusSprite |
| yog.png | yog_ringed.png | YogSprite |

拆分时发现 `terrain_features.png` 只有 128 高（上游 256），上游 v4 的高草/耕地特性全在缺失的下半张，而地形特性代码与上游完全一致 → 索引 128+ 越界。合成时补入 81 帧。

**合成规则（复用于将来的拆分）**：以我方为底，仅补入「我方该帧全透明、上游有内容」的帧。
- 一般图集（怪物/地形）：补入＝救回丢失的动画帧，必须补
- 整块替换型（如标题 logo）：不补，否则两套 logo 叠在一起

## 2026-12-08 合并漏注册排查（22bd320e1）

症状：上游新增内容「类在、文案在、贴图在，但游戏里永远见不到」。根因是合并时取 Ringed 基座的文件里，注册数组是 Ringed 的旧版本。

已修：
- **骷髅钥匙**（v3.3 新增神器）不在 `Generator.ARTIFACT.classes` → 一局都见不到。补入并把旧档概率迁移改成上游写法（落位 9）
- **裂纹窥镜**（v4 新增饰品）同样漏注册；**遗忘碎片**按 `85b7380ba` 的设计保持被饥饿碎片替换，不回流
- **四张 v4 附魔**（剧毒/邪祟/斩首/结晶）与**两个诅咒**（加压/奇妙）：类与上游逐字节一致，但没进 `Weapon.Enchantment` 的 common/uncommon/rare/curses 数组
- **金库防护 4 处**（`Artifact.doEquip`、`Burning`、`Frost`、`HighGrass`、`DriedRose`）：金库内禁装神器/物品不烧/药剂不碎/禁装扮幽灵/草地种子降为三分之一
- **转屏保留物品选择**：`GameScene.saveWindows/restoreWindows` + `WndBag.getSelector` + `InventoryPane.getSelector`

自查口径（以后每次合并后跑一遍）：
1. `git diff --name-status --diff-filter=A v旧 v新` 列出上游新增文件，逐个确认已注册
2. 解析两侧所有 `X.classes = new Class<?>[]{...}`，键必须带前缀（只写 `classes` 会让所有类别撞成同一个键，漏报）
3. 反查「我方存在但全仓库无引用」的类（本轮 14 个，除 `WallOcclusionTilemap` 外上游同样未引用）
4. 对每个两侧都有的文件，比对「上游提到而我方同文件没提到的类名」，可发现被删掉的接线

## 2026-12-08 墙壁遮挡阴影接入（c896dad16）

`tiles/WallOcclusionTilemap.java` 一直存在但未接线，现已接入 `GameScene`：

- 图层顺序：`visualGrid` 之后、`terrainFeatures` 之前 —— 阴影压在地面/网格/自定义地毯之上，被植物与陷阱图标盖住
- 刷新点：`resetMap()`、`updateMap()`、`updateMap(cell)` 三处
- **帧数兜底**：图集 `environment/occlusion_shadows.png` 128×128 = 64 帧，但组合索引理论上能到 `WALL_ABOVE(40)+WALL_LEFT_BOTH(4)+WALL_RIGHT_BOTH(32)=76`；`TextureFilm.get()` 越界返回 `null`（不抛异常），会静默画出异常帧。已加 `FRAMES=64` 兜底并计数 `clampedCells`
- 实测 depth 1/2/5/6/10/11/15/16/19/20/21 越界格数全为 0，即上游的索引设计是安全的，兜底只作保险

调试命令：
- `occ 1` / `occ 0`：运行时开关该图层，用于 A/B 对比
- `occscan`：全图重算一遍，返回越界兜底格数

阴影带来的可见变化很轻（墙根一条渐深、门口一条渐变），差异像素集中在墙基一行的水平带上，属正常；不影响视野、记忆地图与怪物可见性。

## 2026-12-08 第二轮漏吃排查（e1086d795）

### 角标错位的真正根因（一半）
上一轮只修了图集坐标，锚点算法也是错的。`EmoIcon` 被改写成：
- 用 `origin` + 构造时算一次的 `x/y`，缩放动画（1~1.3 倍）绕 origin 展开、位置不重算
- 没有 `PixelScene.align(camera, ...)`，坐标是亚像素

结果角标会离开头顶并糊成半像素。已改用上游写法：每帧 `centerPoint()` 重算 + 像素对齐，各子类给锚点。Ringed 的 `inviAlert`（`Mob.notice()` 与 `DangerIndicator` 都会调用，附近有隐形敌人时挂英雄头顶）保留，锚点用 Sleep 那套（居中偏上）。

### 投掷武器缺整块 v4 逻辑
- 结晶附魔：`enchant()` 里标投掷专用 + 触发自动修复，`durabilityPerUse` 上限 30 次且用量减半；共享附魔天赋触发时结晶必须以弓为 owner
- 所有投掷物都钉在金库 BOSS 元素身上
- `UpgradedSetTracker.appliedEnchants`：记录最近一次附魔，拾取时清掉不符的（防刷），并写进存档（旧档 `bundle.contains` 迁移）

### 数值与文案不一致
- 矢石保养：文案 +50%/+75%，代码是 +33%/+50% → 按文案修
- 火焰法杖 2 充能伤害：补 `heroDamageIntRange` 与 v4 成长系数
- 矮人王被牧师法术打死：补 `ClericSpell` 分支，不再错误保住徽章资格
- 诅咒法杖变形术：被装备的物品先卸下，避免复制

### 本轮确认无需动的（Ringed 有意为之）
- `Holiday` 用 `CRAZY_4` 顶替上游 `PRIDE`，Pasty 四个 switch 都已同步
- `GnollGuard` 战利品改投石、`RingOfMagicshooting` 耐久加成两边都注释掉
- 戒指注册表整套替换、`遗忘碎片`→`饥饿碎片`
- `terrain`/`EmoIcon` 等文件行数少于上游多为布局与格式差异，非漏功能

### 已核对为干净的项
- 消息 key：上游独有的只剩被移除戒指的 25 条 + 一条我方已注释掉的 patreon 提示
- `Class<?>[]` 注册表：除戒指与遗忘碎片外无差异
- `public static final` 常量：除戒指图标与 `MissileWeapon` 存档键（已补）外无差异
- 无人引用的类 14 个：除 `WallOcclusionTilemap`（已接线）外上游同样未引用

## 2026-12-08 第三轮：按上游提交逐条核（0730a785a）

新方法：拿上游 `v3.2.0..v4.0.3` 的**每个提交**，取其新增行，只保留「仍存在于 v4.0.3 最终版、但我方同文件没有」的行。这样能区分「当时的中途状态」（过滤掉）与「最终上游内容我们没吃」（保留）。脚本 `.tmp/audit3.py`（注意 Windows 下路径要转 `/`，否则全量漏报）。

本轮补掉：
- **HealthBar 持续伤害暗色段**：怪物头顶血条与目标血条会显示「接下来要掉的血」。英雄血条不走这个类（`StatusPane` 里另有 `Dot` 实现，早已有）
- **Mob 潜行残影**：金库潜行玩法下隐形怪移动时留渐隐残影 + 6 格内点亮雾区。之前完全没有视觉线索
- **Toolbar 袋子快捷键**：`BAG_1~5` 没有任何处理器，F1~F5 按了没反应

## 仍需拍板（都是"上游设计换了、我方沿用旧设计"）

| 项 | 上游 v4 | 我方 | 影响 |
|---|---|---|---|
| 血杯献祭 | 伤害为区间 `minPrickDmg~maxPrickDmg`，警告里显示**死亡概率百分比** | 固定 `5+3*lvl²`，超过 75% 才警告 | 玩法差异大，属设计取舍 |
| 进化水晶之戒 | 每级 `1.175×` 充能 | `1.1×`（文案与代码一致） | Ringed 主动削弱，自洽 |
| 切割清单·刘海适配 | `GameScene` 按 cutout 矩形让位：英雄头像右移、菜单栏左移、血条限宽、buff 栏逐行缩短；`HeroSelectScene` 全套按 `getSafeInsets` 布局 | 均无 | 打孔/灵动岛设备上可能被遮挡；本机（居中打孔）实测不触发，MuMu 模拟器 insets=0 无法验证 |
| `SpiritBow.split()` | 有覆写 | 无 | 无人调用，暂不影响 |

其它确认过无需动的：`AlchemyScene` 的 inset 属同一族；`Badges` 新增徽章常量我方齐全；`RingOfEnergy` 的 `CHRG_FACTOR` 属 Ringed 削弱且文案同步。

## 2026-12-08 饥饿碎片专属图标（03e0b2319）

`ShardOfHunger` 的 `image` 一直复用了 `OBLIVION_SHARD`（黑色邪能碎片），与文案「炼金烹煮后变成烤肉」不符。现在 `items_ringed.png` 第 18 槽（索引 `RINGED_ITEMS+18` = `SHARD_OF_HUNGER`）有独立图标，`assignRingedItemRect(SHARD_OF_HUNGER, 7, 14)`，`rect` 高度与遗忘碎片一致。

- 生成脚本：`tools/sprite_lab/gen_hunger_shard.py`（写入前校验目标槽全透明，非空即 `SystemExit`）
- ringed 物品图集 320×16 = 20 槽，**19 号槽仍空闲**，下一个需要独立图标的物品可以直接用 `RINGED_ITEMS+19`

顺带核对：Ringed 独有物品类的 `image` 里还有两处借用上游图标，判断为可接受/待定
- `NanBeiLvDou`（南北绿豆，投掷豆）用 `SEED_SUNGRASS` —— 语义相符，可保留
- `GnosisEye`（灵知之眼）用 `ARTIFACT_BEACON`（劳埃德信标）—— 语义存疑，若要独立图标用 19 号槽

## 2026-12-08 找回 items.png / item_icons.png 的 Ringed 自画帧（4ad412974）

**上一轮的错误**：把 `items.png`、`item_icons.png` 整体还原成上游 v4.0.3，连带删掉 Ringed 亲手画的帧。玩家可见的后果是戒指与神器换了画风。

判定 Ringed 是否改过某帧的三方比对：`086baa5d4`（旧 Ringed）vs `v3.2.0`（分叉点）vs `v4.0.3`（上游）。旧 Ringed 与 v3.2.0 不同 = Ringed 亲手画过。

最终做法：**以 v4.0.3 为底，只盖回「Ringed 改过 且 上游同槽有内容」的帧**
- `items.png` 45 帧：戒指颜色帧 224-235、神器 242-259、法杖 211/213/220、金块 18、蜂蜜罐 53/54、酿造 400-402、药水 443/452/457/486 等
- `item_icons.png` 16 帧：药水/卷轴的变体角标
- 跳过 12 帧：上游 v4 已删的槽位（187/237-239/458/487/29-31），我方代码无引用
- 特别地 233/234/235（石英/玛瑙/钻石戒指）在旧 Ringed 里是**空的**，属 Ringed 主动删除，不要盖回

**这两张图集从此不再与上游逐像素一致**，合并上游时不要整体还原；要改就先跑三方比对脚本。

## 饥饿碎片从来就没有过贴图

`85b7380ba` 创建 `ShardOfHunger` 时就写的是 `image = OBLIVION_SHARD`，而那个槽在当时的 `items.png` 里是**空的**（v3.2.0 也没有，是上游 v4 才加的遗忘碎片美术）。也就是说这枚饰品一直是无图标的空槽。所以本轮新画的 18 槽图标是它的第一张图，不是覆盖了原图。

## 2026-12-08 图集盖回的最终口径（b7bc610ce）

上一版「旧 Ringed 与 v3.2.0 不同就盖回」错了两次：

1. **上游 v4 重排过饰物槽位**（TRINKETS 段），旧 Ringed 的饰物美术只有 8 个且顺序不同 → 按索引贴回把日晷变成一条竖条
2. **Ringed 把自己的物品画进了上游物品的槽位**：`GnosisEye` 直接复用 `ARTIFACT_BEACON`(247)，那槽的画是灵知之眼的紫色宝石 → 盖回后劳埃德信标长成宝石

**最终判据（三条同时成立才允许盖回）**：
1. 旧 Ringed 与 v3.2.0 不同（Ringed 确实画过）
2. 该槽在 v3.2.0 与 v4.0.3 完全一致（上游没动，槽位语义未变）
3. 该槽没有被 Ringed 自己的物品占用

结果：`items.png` 盖回 41 帧、`item_icons.png` 17 帧；跳过 10 帧（16/17/18/28 占位符与金块、247 信标、277/278 日晷与三叶草、400–402 酿造）。

**被借走的图标一律另开 ringed 槽位**，不要占用上游物品的槽：
- `GNOSIS_EYE = RINGED_ITEMS+19`，美术取自旧 Ringed 画在 247 槽的原始像素
- `items_ringed.png` 已从 320×16 扩到 **384×16（24 槽）**，20–23 仍空闲
- `BloomingRose` 用上游 `ARTIFACT_ROSE3`、`NanBeiLvDou` 用 `SEED_SUNGRASS`：这两个槽 Ringed 没改过，视觉一致，暂留

判定脚本口径：三方比对 + 上述三条，禁止只比「旧 Ringed vs 上游」。

## 2026-12-08 跨版本取图的铁律：按常量名，不按索引（dfd651829）

**这个坑犯了三次，记牢**：合并前后的 `ItemSpriteSheet` 基址整行错开，同一常量对应的索引不同。

| 基址 | 旧 Ringed（086baa5d4） | 合并后（v4.0.3） |
|---|---|---|
| TRINKETS | xy(9,17) = 264 | xy(1,18) = 272 |
| SCROLLS | 288 | 304 |
| STONES | 320 | 336 |
| POTIONS | 336 | 352 |
| SEEDS | 368 | 384 |
| BREWS | 384 | 400 |
| ELIXIRS | 392 | 408 |
| RINGS | 不存在（Ringed 自定） | 224 |

因此 `OBLIVION_SHARD` 在旧版是 **277**、在新版是 **285**。

**正确做法**：解析两个版本的 `ItemSpriteSheet`（以及 `Icons` 内部类）得到各自的「常量名 → 索引」表，按名字配对后取旧图集的对应格。禁止用当前索引直接去旧图集取图。

据此重做（本轮最终结果）：
- `items.png` 迁移 **30** 个 Ringed 亲手画过的物品（神器 242-259、法杖 211/213/220、金块、蜂蜜罐、碎罐、幻影肉、闪光药水、小瓶、水晶箱、灵能巨石、蜘蛛箭、混乱香炉 278→286 等）
- **饥饿碎片的原图一直存在**：旧版索引 277 那一格就是 Ringed 画的碎片（棕褐色带斜纹）。已搬进 `items_ringed.png` 第 18 槽，手绘版本删除
- `item_icons.png` 按名对齐后确认 Ringed 未改画 → 保留上游，之前的 17 帧盖回是误判（那些差异同样只是索引错位造成的）
- `ARTIFACT_BEACON` 仍让给上游（灵知之眼已独立到 `RINGED_ITEMS+19`）

取图脚本：`tools/sprite_lab/extract_hunger_shard.py`（按常量名取旧图，可复用为模板）。

## 2026-12-08 ringed 物品的帧键 bug（478bfb060）

**症状**：饥饿碎片在背包格里贴在左上角，看起来「位置歪了」。

**根因**：`assignRingedItemRect` / `assignRingedHalfRect` / `assignRingedIconRect` 用**完整索引**（如 1018）当 `TextureFilm` 的帧键，而查询端一律用 `image - 1000`（18）：

- `ItemSprite.frame()` → `film.get(image - 1000)`
- `ItemSpriteSheet.Icons.frameIcon()` → `ringedFilm.get(index - 1000)`
- `Armor.emitter()` → 先 `image - 1000` 再查

键对不上 → 自定矩形从未生效 → 全部退回 `TextureFilm` 自动生成的整格 16×16。`ItemSlot.layout()` 按 `sprite.width/height` 居中，7×14 的碎片被塞进 16 宽的画框，画在格内左半边 → 视觉上贴左上角。

**修法**：三个 assign 方法统一用槽位号当键。

**连带修正**：10 枚戒指原按 8×10 半格声明（含 +4/+3 偏移），实际图形是 12×12 / 12×13；帧一旦生效就会被裁。改为按实际图形尺寸声明，`assignRingedHalfRect` 删除。

**教训**：`TextureFilm` 的键必须与所有查询点一致；新增「带偏移的矩形」前先确认查询端传的是哪种索引。

## 2026-12-08 第四轮：按上游提交逐条核（627e5b6fc）

本轮补掉：
- **`GameScene.customTilemaps`**：自定义图块层创建后从不 updateMap/updateMapCell，地形变化（开门、地形被改）后不重绘。已按上游注册并在两处刷新循环里带上
- **`Rankings` 金库死亡**：死在金库时排名记录的是金库临时背包而非英雄真正家当。已用逃亡水晶换回再记录
- **`Mob.act()` 缺 `sprite.hideInvestigate()`**：怪物停止调查后角标一直挂着

## 仍未处理的候选（按影响排序）

| 项 | 上游 | 我方 | 影响 |
|---|---|---|---|
| `WndRanking` 金库物品查看 | 死因在金库时右上角给一个逃亡水晶按钮，可看金库里的东西 | 无 | 仅金库内死亡的展示，非数据问题 |
| `AlchemyScene` / `HeroSelectScene` inset | 全套按 `getSafeInsets` 布局 | 无 | 刘海/灵动岛设备可能被挡；本机不触发，模拟器无法验证 |
| `GameScene` cutout 让位（菜单栏/血条/buff 栏逐行缩短） | 有 | 无 | 同上 |
| `ChaliceOfBlood` 献祭 | 伤害区间 + 死亡概率百分比 | 固定 `5+3*lvl²` + >75% 才警告 | 设计取舍，等拍板 |
| `Healing` 血瓶限流 | 记录施放时血瓶等级（存档 `VIAL_LEVEL`） | 每次按当前血瓶等级 | 边角差异，Ringed 重写过，暂不动 |
| `WndRanking` 长译文自动缩字号 | 有 | 无 | 仅超长译文排版 |
| `SpiritBow.split()` | 有覆写 | 无 | 无调用点 |

## 2026-12-08 文案体检（83f657536）

### 吞行 bug（13 条）

`.properties` 里有 13 条中文条目把下一条的 key 混进了自己的值里，效果是那条 key 整个消失、游戏里显示原始 key 名：

- `actors_zh`：`heroclass.mage_desc`、`herosubclass.monk_desc`、`talent.provoked_anger.desc`
- `items_zh`：十字弩/拳套/手套/大盾/长剑/圆盾/长矛的 `ability_desc`、`missileweapon.uses_left`、`liquidmetal.desc`
- `misc_zh`：`catalog_one_equipment.title`

**自查口径**：扫描所有 `*.properties`，若某个值里匹配到 `[A-Za-z][\w.$]*\.[\w$.]+=`，说明下一行被吞了。全部拆行后复查为 0。

### 天赋数值与说明不一致

| 天赋 | 问题 | 处理 |
|---|---|---|
| 百步穿杨 POINT_BLANK | 代码 `0.5+0.2p`（-30/-10/+10%），中英文案都写 -25/正常/+25% | 改回 `0.25f`，与上游一致 |
| 钢铁胃口 IRON_STOMACH | 中文+代码 66%/99%，英文写 75%/100% | 英文对齐 |
| 丰盛一餐 HEARTY_MEAL | Ringed 改成「1+1% 已损生命」，英文还是上游「4 点固定」 | 英文对齐 |
| 受衅怒火 PROVOKED_ANGER | Ringed 改成「反击 1 点+流血」，英文还是上游「破盾后 +3 伤害」 | 英文对齐 |
| 液体敏捷 LIQUID_AGILITY | 代码 `evasion *= 3f`，中文写 4 倍 | 中文改 3 倍 |

**自查口径**：抽取天赋中文/英文 desc 里的数字集合比对；差异多半是格式（`1.15` vs `15%`、`two` vs `2`），要人工看一遍语义。另外 62 个天赋的两条文案键（title/desc）全齐（Ringed 独有天赋在 `messages/ringed/` 桶里）。

## 2026-12-09 文案体检第二批（26189ba81）

这轮把「文案内部结构」的几类错误全扫了一遍：

| 检查 | 方法 | 结果 |
|---|---|---|
| 重复 key（后者静默覆盖前者） | 逐文件统计 key 出现次数 | 0 |
| 中英占位符数量不一致 | 比对 `%s` / `%d` 个数 | 0 |
| 格式化会炸的裸 `%` | 同时含占位符又含单个 `%` | 0（仅 `%1$.0f` 这类合法浮点） |
| 斜体标记 `_` 不成对 | 去掉 `\_` 后计奇偶 | **1**：`talent.cache_hit.desc` 中文 `_45%` 少收尾下划线 → 已修 |
| 天赋 `_+N：_` 段号连续 | 提取段号比对 1..N | 仅 `fake_reality` 从 +0 起（有意，含 0 点基线） |
| 天赋 title/desc 是否齐全 | 62 个天赋逐个查 key | 全齐（Ringed 独有在 `messages/ringed/`） |
| 物品/怪物 `name`/`desc` | 类名 → key 映射 | 未见真缺口：金库怪继承 Golem/Ghoul/Rat 等父类文案；`pylon` 用 `desc_active/desc_inactive`；`sandalsofnature` 用 `name_1..3` 组合 |

**结论**：文案层在结构上已经干净，剩下的只是逐条核对语义（这轮修掉的 5 处天赋数值错配就是这一类）。

**后续可做**：物品 `stats`/`ability_desc` 里的数值 vs 代码（量比天赋大一个数量级，需要人工看）；怪物/BOSS 数值文案。

## 2026-12-09 夜间自主推进小结（68700b5d4）

### 已完成

**随机开局功能补回**（68700b5d4）：上游 v3.3.0 的随机化入口整个缺失——
`GamesInProgress.randomizedClass` 字段在、文案 key 在、`Icons.SHUFFLE` 图标在，
就是没有按钮，导致「全随机通关」徽章永远拿不到。已补：
`Challenges.MAX_CHALS`（= MASKS 长度 12）、`activeChallenges(int)` 重载、
`HeroSelectScene` 的随机化按钮与 `WndRandomize` 窗口（可选随机职业/随机挑战数，
选择记忆）。

验证情况：编译通过；`Icons.SHUFFLE` 图标区确认有像素；竖屏职业选择界面
实测可正常选中职业并出现「开始」按钮。**随机化窗口本身未点到**（optionsPane
的齿轮按钮在竖屏下位置难命中），但它只是标准 Window（自动居中），不依赖
竖屏排版，风险低。**下次真机试玩请顺手点一下齿轮里的「随机化」。**

### 顺带确认的既有事实（不是 bug）

- 竖屏职业选择界面**故意**不显示职业描述与标题（`heroName`/`heroDesc` 注释标注
  "only on landscape"），未选职业时整屏只有底部英雄栏；选中后才会出现「开始」按钮
  （由 `updateHeroInfo()` 放置）。这与上游 v4.0.3 行为一致。
- 存档槽全满时列表底部没有「新游戏」入口，需要先腾出一个槽。测试时临时
  `mv files/game7 files/game7_tmp` 腾位，结束后已移回并按 md5 逐个核对（16/16）。

### 剩余待办（按优先级，均需人参与）

1. **随机化窗口实机确认**（见上）
2. **刘海/打孔适配**：`GameScene` cutout 让位、`HeroSelectScene`/`AlchemyScene`
   的 `getSafeInsets` 布局——本机居中打孔不触发，MuMu 模拟器 insets=0，
   只能在真机上看
3. **血杯献祭改版**（区间伤害 + 死亡概率提示）——设计取舍
4. **物品 `stats`/`ability_desc` 数值 vs 代码**——量最大，需逐条人工核
5. 低风险小件：`WndRanking` 金库物品查看按钮、`Healing` 血瓶限流按施放时等级、
   `SpiritBow.split()`（无调用点）

## 2026-12-09 调试包 isDebug 特权回归（0456a6745）

**根因**：`DeviceCompat.isDebug()` 只认上游 `INDEV` 版本号约定，本仓库调试包版本号是
`4.0.3-ringed-debug_MMddHHmm` → 调试包里所有「仅调试构建放开」的分支全部按正式包生效。
改成同时认同 `-debug` 后缀，release 不受影响。

受影响（此前全部在调试包里失效）：职业全解锁、图鉴书页默认已读、自定义种子/挑战/每日/
随机化的通关勋章门槛、过长标题长按直进职业选择、过场淡入为 0、故事字幕跳过、
调试深层起点预生成前置楼层、排行榜金库物品查看、BOSS 图标。

**口径**：新增「仅调试构建」的行为判断一律用 `DeviceCompat.isDebug()`，不要自己再判版本号。
`Updates.supportsUpdates()` 仍只认 INDEV（调试包不弹更新提示，这是要的，别顺手改）。

## 2026-12-09 版本号与 Ringed 日志入口修复（9726a76e2）

「类似问题」第二轮排查，两个实锤 + 一个待拍板：

1. **versionCode 停在 860**（上游 v4.0.3 是 932）：老玩家升级后
   `SPDSettings.version()==versionCode` → WelcomeScene 永久跳过，v4.0.3 更新
   引导和变更入口全看不到；新存档的版本戳也低于 v3_3_0/v4_0_0，后续任何
   按版本码迁移的判断会把新档当老档。已升到 **932**（与合并的上游内容一致，
   覆盖安装 932>860 不受阻）。实机验证：注入 860 冷启动 → 更新窗口出现、
   点继续后 version pref 写成 932。
2. **Ringed 更新日志入口被合并吃掉**：上游版 ChangesScene 没有 Ringed 页，
   `Ringed_Changes`（读 assets/UpdateLogs.md）成死代码。已补回 tab 9：
   - 挂在现代版本行末尾；竖屏行宽收窄 22×4/48/28 才放得下（216 虚拟宽）
   - langWarn 不套用在 Ringed 页（UpdateLogs.md 本来就是中文优先）
   - 实机 tab 逐一验证：0/1/3/4/9 全部可切，Ringed 页 908 亮行正文正常
3. **待拍板：release 包的更新/新闻服务指向上游仓库**（`githubUpdates` 硬编码
   `api.github.com/repos/00-Evan/...`，`shatteredNews` 同理）——老 Ringed 就
   这样，不是合并引入，但 release 玩家会被提示装上游版。选择：改指自己
   的仓库 / 直接砍掉更新提示（`Updates.supportsUpdates` 已因版本号不含
   INDEV 而返回 false，目前**实际不会弹**，只是死代码风险）。

**新增调试能力**：`DebugServer` 新增 `scene` 命令（返回场景类名，
ChangesScene 附 changesSelected）——盲点坐标验证 UI 的时代结束了。

**口径**：排查同类型问题的关键词是「上游约定 vs 本仓库实际」——版本号
字符串（INDEV/BETA/-debug）、版本码（versionCode）、构建类型接线
（debug/release 各挂哪个 service 模块）。新增任何依赖构建身份的判断，
先确认本仓库的构建产物里那个字段长什么样。

## 2026-12-09 状态图标换图集 + buff 文案补齐（c6114bd0e）

**现象**：点神之眼儿的元素能量图标，弹出的说明窗里没有图标，取而代之是一整块
4×5 的图标网格，标题和正文都是 NO TEXT。

**根因一（外观）**：`BuffIcon.refresh(int)` 的 1000+ 分流只换了 `TextureFilm`，
没换 `Image.texture`。`Image.frame(RectF)` 收的是 UV **比例**，按当前 texture 解析，
于是「ringed 图集第 4 格」的 UV 落到了 vanilla 图集的最后一列 —— 打成
64×128 像素的一块。修复：两个分支都显式 `texture(...)` 切换图集。

**根因二（文案）**：`GnosisEye.EnergyTracker`（内部类）没有任何 name/desc 键
→ `Messages.get(this,"name")` 落到 `...gnosiseye$energytracker.name` 缺失。
已补 `items.artifacts.gnosiseye$energytracker.name/desc`（元素能量）。
顺带补 `cheat.name/desc`、给 `BroadcastStorm.Storm` 补 `name()`（它只覆写了
`toString()`，而说明窗走的是 `name()`）。

**口径**：`BuffIndicator.NONE = 127`。`buffs` 命令里 icon=127 的 buff 不进状态栏，
其 NO TEXT 不可见，不必补文案；只有 icon != 127 的才需要。

**调试命令新增**（`tools/adb_debug.sh` 可扩展）：`scene`（场景类名，ChangesScene 带 tab）、
`windows`（场景成员类名）、`msg <类> <key>`（文案解析结果）、`buffs`（英雄身上每个
buff 的 icon/name/desc）、`infobuff <类>`（打开该 buff 说明窗）、`bufficon <类>`
（打印图标帧矩形与 texture 尺寸）——图标类问题直接看 rect 与 texture 是否匹配。

## 2026-12-09 存档事故复盘：adb shell 会改二进制

**事故**：给模拟器备份存档时用了 `adb shell "run-as $PKG cat 文件" > 本地`，还原时又把它写回。
结果 6 个存档全部 `ZipException: invalid distance too far back`，`GamesInProgress.check()`
吞掉异常返回 null，存档在选择列表里凭空消失（文件其实都在，大小也对）。

**根因**：`adb shell` 走 pty，会把二进制里的 `0x0A` 改写成 `0x0D 0x0A`。备份从第一步就是坏的，
还原时还把 md5 校验「通过」了——因为两边同样是坏文件。

**修法（已验证）**：`\r\n → \n` 逆向还原，108 个文件里 105 个修回、2 个本来就正常、
1 个（game7/game.dat 被 force-stop 截断成 1 字节）改从更早的快照恢复。设备端 7 个档全部
重新出现在选择列表，`ZipException` 归零。

**规矩（硬性）**：
- 二进制文件只走 `adb exec-out cat`（无 pty）或 `adb pull` / `adb push`，**禁止** `adb shell cat`
- 还原后必须做**内容级**校验（`gzip -t` 或本地 gzip 解压），md5 相等只证明两边一样坏
- `am force-stop` 可能截断正在写的存档：测试结束先 `save` 或走游戏内退出，再停进程

**追加（同日）**：这次事故里丢的不止「时间戳」。`game7` 原本装的是「战士」（20 层），
在我 10:36 前后反复 `am force-stop` 时被截断成 1 字节；等 10:39 备份时已经是坏档。
我用更早的快照（31 小时前的「骇客」）补进这个位置，所以选择列表现在是两个「骇客」、
没有「战士」。战士档的内容无从恢复——1 字节的文件里没有可逆信息。
其余 6 个档内容完好（gzip 逐文件校验通过，`ZipException` 归零）。

**推论（已写进规矩）**：`am force-stop` 落在写盘瞬间就会把存档截成 0~1 字节，而且是
静默的——文件还在、大小不对也不报错，直到下次读档才暴露。测试结束一律先 `save`
或走游戏内退出。

**工具**：`tools/adb_saves.sh backup | restore <tar> | verify`。备份/还原全程 `exec-out`
与 `push`，校验用 gzip 解压而不是 md5。测试机（MuMu）上的存档可以随便折腾，出事就
`restore .tmp/saves/<时间戳>.tar`。当前 109 个 .dat 全部校验通过。

## 2026-12-09 合并漏吃专项（34b9c36ef / eb3a38ba8 / a0ca6d77d）

用「上游 v4.0.3 源码树 vs 我方」的逐文件 diff 扫了一遍，**补回 9 处被吃掉的行为钩子**。
共同特征是：字段/存档/消费端都在，只缺中间那一行，编译和运行都不报错。

| 位置 | 丢的是什么 | 表现 |
|---|---|---|
| `Char.move` | `previousPos` 赋值 | 恒为 -1 → `Mob.detectionChance` 永远走「非相邻」分支，视野锥失效 |
| `CharHealthIndicator.target` | 判据被写坏（用了字段而非入参、条件取反） | 精灵复用后血条绑不回去；旧 target 为 null 时 NPE |
| `CharHealthIndicator.visible` | `incomingDOT() > 0` | 满血但正在燃烧/中毒的怪看不到血条 |
| `QuickSlotButton.reset` | `targetingSlot = -1` | 按钮销毁后残留旧槽位 |
| `QuickSlotButton.onClick` | `&& lastTarget != null` | 与上一条叠加 → NPE |
| `QuickSlotButton.autoAim` | hero/target 空判 | 同上 |
| `QuickSlotButton.set` | `Item.updateQuickslot()` 被换成 `refresh()` | 背包面板与能力指示器不跟着刷新 |
| `Toolbar` 快捷袋菜单 | `secondWep()` | 副手武器选不到 |
| `InventoryPane` ×2 | 右键子窗偏移、面板隐藏时点袋按钮重弹 | 子窗错位、面板弹不回来 |
| `AttackIndicator`/`DangerIndicator` | `onPointerDown/Up` | 按下无高亮（同族 Loot/Resume 都还在 → 孤立丢失） |
| `MobSpawner` | 决斗期不刷怪守卫 | 决斗能力进行中被新怪打断 1v1 |

**方法固化**：`tools/merge_audit/gen_diffs.sh`（按目录批量出 diff）+
`tools/merge_audit/upstream_only.py`（提取上游独有行为行做初筛）。
**初筛不是结论**：行级匹配会把「我方改成多行块」误判成缺失（`Char.damage` 的 berserk/endure
就是误报），全仓机械扫出 920 条候选里大部分是改写噪声。真正有效的是**按区域让模型读 diff 做语义
判断**——UI 区域一轮就找出 12 处真实缺失。

**剩余热点**（上游独有行数量，按多到少）：`scenes/GameScene` 125、`HeroSelectScene` 71、
`levels/Level` 58、`actors/Char` 47、`ui/Toolbar` 39、`ChaliceOfBlood` 36、`AlchemyScene` 36、
`DriedRose` 31、`WndRanking` 28、`items/rings/Ring` 26。其中 insets 相关的一大批正好对应
「刘海适配」这个死角，可以合并处理。

## 2026-12-11 第二轮区域复核（97cfc6c2a / e886e8cb6 / caf53021c）

**方法升级**：逐行 diff 太脏（我方把上游一行式改写成多行块会全部误报）。改用
**标识符级**比对——抽取上游文件里的 `X.class` / `.method(` / 大写常量，看我方同名文件
是否完全没有该标识符（忽略缩进换行）。`Char.java` 从 Line 级 48 条误报降到 1 条真漏。
脚本：`.tmp/sym_diff.py`（单文件）、`.tmp/sym_global.py`（全库排序）。

**本轮补的**：

| 位置 | 丢的东西 | 后果 |
|---|---|---|
| `GameScene` | `customTerrain` 整层（组 + `addCustomTerrain` + 遍历） | 7 处关卡塞进去的装饰全不画（CityBoss 竞技场、MassGrave 石台、RitualSite 石桌、RatKing 雕像、VaultEntrance、AmbitiousImp、CavesBoss），查看窗口还报名字 |
| `GameScene` | `TargetedCell.cells.valueList()` 恢复循环 | 场景重建后旧标记格成孤儿：不 update、不 killAndErase、不出表；该格再预警时命中旧对象 → 落点高亮永久不可见 |
| `GameScene` | `checkedCells`/`targetedCells` 的 z 序 | 被放在地形区，比墙/怪物/雾都低 → 高亮被盖住 |
| `GameScene` | `add(Mob)` 的 `spendToWhole()` | 刷怪/召唤/镜像走单参入口时停在半回合，会立刻行动 |
| `GameScene` | `case RETURN:` 的坑格延迟特效 | 与坠落处理抢时序 |
| `Level` | `set()` 内联了 `updateCellFlags` 但漏 blob 通知 | 改地形后火/酸/蛛网收不到 `onUpdateCellFlags` |
| `Level` | `setCellToWater` 用旧语义（该格有无贴图）而非 `allowWater()` | 允许注水的地形被误挡 |
| `Level` | `tileName/tileDesc` 缺 `HERO_LKD_DR` | 英雄锁门落到默认文案 |
| `Level` | `TargetedCell` 完全没接（clear/save/restore） | 存档、换层后标记格残留或丢失 |
| `Char.die` | 死亡标记摘除 | 被其他原因杀死时标记结算与死亡抢状态 |
| `WndRanking` | 金库物品查看入口（+ 内联 `WndVaultItems`） | 携带逃亡水晶时无法查看被收走的家当 |
| `ShieldBuff.processDamage` | 护盾破时的 `ProvokedAngerTracker` | **「被激怒」天赋实际不生效**（消费点一直在等一个永远为 null 的 buff） |
| `Talent` | 感知类天赋升级后的 `checkVisibleMobs()` | 新视野内的怪要等下一回合才出现 |

**核实为误报/有意**：`visibleOutOfFFOV`、`emo.visible` 都在；`Ghoul` 是 Ringed 自写
partner 体系（非上游 GhoulLifeLink）；`ChaliceOfBlood` 是 charge/pray 重写；
`RingOfAccuracy/Evasion/Furor/Tenacity` 随戒指体系替换删除，功能由新戒指
（`RingOfAgility` 等）承接且已接线。

**仍未做**：
- `Healing` 缺 VialOfBlood 限流（`bloodVialLimitingLevel`）——我方 `Healing` 重写过，
  属待拍板项
- insets/刘海那一批（`StatusPane` 4 个静态断口恒为 0、`GameScene` 硬编码坐标）——
  需真机验证，模拟器 insets=0 测不出
- 全库标识符清单还剩 60+ 文件未逐条判断（多为有意魔改），热点：
  `HeroSelectScene`、`AlchemyScene`、`DriedRose`、`Golem`、`WandOfFireblast`、`WndHero`

**设备验证受阻**：本轮 MuMu 起不来（`vmmemNemu` 在跑但 adb 端口未监听），
上述改动只过了编译，**未做真机/模拟器回归**。

## 2026-12-11 设备回归（MuMu 端口恢复后）

**结论：编译 + 冒烟通过，关键修复用数据验证而非肉眼。**

- APK 安装启动正常，`FATAL EXCEPTION` 0、`NullPointerException` 0
- 读档：slot 3（骇客/11 层）、slot 5（旅行者/19 层）都能正常载入
- **`customTerrain` 修复的硬证据**：新增 `layers` 调试命令，在 20 层 CityBoss 返回
  `level: tiles=1 terrain=1 walls=1 | scene: tiles=1 terrain=1 walls=1`。
  修复前 scene 侧的 terrain 恒为 0（关卡塞进去的装饰永远不画）
- 冒烟：连刷 3 只怪 + 掉血 + 走 3 回合，无异常
- 存档：测试前拍快照 → 测完还原 → `verify` 110 个 .dat 全部可解压

**经验（写进工具）**：视觉验证常被战争迷雾挡住，改看数据更可靠——
`layers` 直接报 level 侧与 scene 侧各层节点数，两者不一致就是漏加。
另：模拟器偶尔会被转成横屏，导致按竖屏坐标点击全部落空；点击前先看截图实际尺寸。

## 2026-12-11 回归脚本（ba7d774df）

`tools/regress.sh [槽位]` 一条命令跑完 14 项检查，失败非零退出：

1. 读档 + `state` 可读
2. 自定义层两侧数量比对（当前层 + 主动跳到 20 层 CityBoss，要求 terrain>0 且两侧相等）
3. 标记格 `cellmark` → `save` → 重读，数量必须仍为 1（TargetedCell 持久化）
4. 刷 2 只怪 + 掉血 + 走 3 回合，`logcat` 里 FATAL/NPE 必须为 0
5. `qs` 报 QuickSlotButton.targetingSlot 必须为 -1
6. 存档 gzip 完整性

实测 14/14 PASS。新增诊断命令：`layers`、`cellmark`、`cells`、`qs`。

**写脚本踩到的坑**：多层 bash 单引号 + `sed` 反向引用在 Python patch 里被吃掉，导致
解析静默返回空值（数据明明 1/1 却判 FAIL）。改用 `grep -o | cut` 后正常——
**解析结果要打印出来自检**，别只看 PASS/FAIL。

**回归脚本扩到 16 项**（820c55881）：新增两项直接验证上轮的半移植修复——
`step <dir>` 回报 `previousPos`（实测 667→653，记录为 667 ✓）、
`takehit <dmg>` + `shield <n>` 验证 ShieldBuff 的「被激怒」钩子（provoked=true ✓）。

**踩到的坑**：`talent PROVOKED_ANGER 1` 一开始静默失败——旅行者身上没有战士的 T1 天赋，
命令只改不插。表现是「护盾破了也不触发」，看起来像功能坏了。命令已改为找不到就插到 T1。
**教训**：验证失败先怀疑测试手段，别急着改产品代码。

注意：回归脚本会污染被测存档（改天赋、加护盾、掉血），跑前 `adb_saves.sh backup`，
跑完 `restore`。这轮已按此流程执行，110 个 .dat 校验通过。

## 2026-12-11 第三批区域复核（5e7cdbe68）

- **`Golem`**：`Hunting.act` 被我方改写过（掉落武器→戒指，有意），但上游 v4 的三段不可达
  处理一起丢了：①不可见时先 `handleRecentAttackers()` 换目标 ②兜底从 `spend(TICK)` 改回
  `handleUnreachableTarget()` ③缺 `handleUnreachableTarget` 覆写（迷路时自我传送，潜行玩
  法除外、受 `selfTeleCooldown` 限制）。已按上游补回
- **`WndHero`**：buff 列表点击少了点击音效
- 核实为有意/干净的：`AlchemyScene` 零缺口；`HeroSelectScene` 只剩 insets（待办）；
  `WandOfFireblast` 是我方性能重写（只在锥形尖端施法、用 `heroDamageIntRange`），
  6 个"缺失"符号都是被替换掉的上游实现；`Pasty` 是节日表替换（PRIDE→CRAZY_4）；
  `DriedRose`/`MissileWeapon` 只剩常量名差异

回归仍 16/16 通过；测试前后按 backup → restore → verify 流程，110 个 .dat 完好。

## 2026-12-11 第四批区域复核（a49be876c）

| 位置 | 丢的 | 后果 |
|---|---|---|
| `Mob.fixTime` | 覆写（同步减 `timeSeenAt`） | 群体警觉「上次见到玩家」计时漂移 |
| `Mob` | 金库层 `exp==0` 时推进戒指鉴定 0.2/杀 | 随戒指槽位重做被整段删掉，**金库手动鉴定机制等于没有** |
| `Statue.random` | `push/popGenerator` 包裹 `createWeapon` | 雕像类型受鼠骨头饰影响、随机调用次数会变，混进主流会打乱关卡生成确定性 |
| `AscensionChallenge` | 每层把 `HERO_LKD_DR` 还原成普通门 | 可能把敌人锁在外面 |
| `WndHero` | buff 列表点击音效 | 无音效 |

**核实无缺口**：`Rankings` 那段金库家当统计在上游本身就是空循环（占位代码）；
`SacrificeRoom`/`TrapsRoom`/`SecretMazeRoom` 用的 `randomCurse`/`hasGoodEnchant`/
`hasCurseEnchant` 我方 `Weapon` 都有；`Ghoul`/`Chalice`/`WandOfFireblast`/`Pasty`/
`Generator`/`ItemSpriteSheet` 的差异均属有意魔改（戒指体系、charge 体系、性能重写、节日表）。

剩余未逐条判断的还有 ~60 文件，但从四批结果看都是同类有意魔改。

## 2026-12-11 第五批区域复核（03211e08c）

- `GnollGuard` 少了 `incomingDOT()` 覆写：它只吃 1/4 伤害（`damage` 里已缩），
  但血条上的持续伤害预估仍按全额算 → 与实际掉血对不上
- `TormentedSpirit` 只掉护甲是**有意**（`298427ec9 进一步降低武器爆率`），
  但注释还写着「50/50 武器或护甲、必然附魔」→ 已改成与实现一致（注释只写当前状态）

核实为有意/无缺口：`SupporterScene`（署名与赞助文案已本地化为 yantianyv、图标换 RING_STRING）、
`GnollGuard` 掉落改投石、`ItemSpriteSheet` 的 RING_ACCURACY/EVASION 等随戒指体系删除、
`SacrificeRoom`/`TrapsRoom`/`SecretMazeRoom` 用到的 API 我方都有。

**遗留设计题**：`MirrorImage`/`PrismaticImage` 原先用 `RingOfAccuracy/Evasion` 的倍率
镜像英雄命中/闪避；这两个戒指随体系替换被删，镜像现在拿不到那部分加成。
我方 `RingOfAgility` 是概率型机制，不能直接套倍率——是否给镜像补等效换算需要拍板。

## 2026-12-12 拍板结果落地（e049e0faa / a6d0faf5d）

用户拍板的六项已全部落地（血杯保持我方版本，不动）：

1. **血瓶限流**：改为施放瞬间快照等级（`healingLimitedLevel`），与上游一致；旧档布尔字段兼容读取
2. **镜像灵巧**：`MirrorImage`/`PrismaticImage` 里 `agilityChance(this)` 传的是镜像自己（没戒指）
   → 恒 0，死代码。改为传英雄 + 系数 0.5（镜像弱于本体）
3. **饰品拆分**：`TRINKET.classes` 第 14 位恢复为 `ShardOfOblivion`（权重 0，不可获得），
   饥饿碎片独立成第 18 项。遗忘碎片的 20+ 处 `passiveIDDisabled()` 调用是**上游代码**，
   删掉反而制造合并冲突，故保持原样（效果恒不触发）
4. **槽位拆分**：绽放玫瑰借用 `ARTIFACT_ROSE3`(279)、南北绿豆借用 `SEED_SUNGRASS`(404)，
   像素已搬进 `items_ringed.png` 20/21 槽，新增 `BLOOMING_ROSE`/`NANBEI_LVDOU`。
   脚本 `tools/sprite_lab/split_item_slot.py`（按常量名解析源索引，目标槽先校验全透明）
5. **安全区接入**：`StatusPane` 四个断口字段（`heroPaneExtraWidth`/`hpBarMaxWidth`/
   `buffBarRowMaxWidths`/`buffBarRowAdjusts`）一直被读、从来没人赋值 → 现已由
   `GameScene` 计算赋值；菜单栏/状态栏/BOSS 血条/快捷栏/物品栏加 insets 偏移，
   底部安全区补半透明底+点击拦截；`HeroSelectScene` 竖屏按钮行/标题/开始/退出接入。
   **insets=0 时全部归零，模拟器行为不变**
6. **服务下线**：`githubUpdates`/`shatteredNews` 的 `supportsUpdates()`/`supportsNews()`
   返回 false；新闻页无服务时明确提示「本版本不联网取新闻」，不再谎报检查网络

**未做**：`AlchemyScene` 的安全区（22 处 `Camera.main` 全自定义布局，无真机无法验证，
做一半更不协调）。`AGENTS.md` 的两条硬规矩仍未写入（该文件有用户未提交改动）。

## 2026-12-12 戒指图标错位（08afc1637）

两个独立的坐标系错误，都已修：

1. **物品贴图 `items_ringed.png`**：Ringed 美术在 16x16 格内居中画（透明边 1~4px），
   但 `assignRingedItemRect` 的帧矩形从格子左上角起算 → 透明边把可见像素推偏。
   戒指最明显（左4/上3）。新增 `assignRingedItemRect(item, ox, oy, w, h)` 重载，
   13 处居中画的美术按实际像素声明。绽放玫瑰/南北绿豆沿用上游矩形（上游本就裁 1 像素）。
2. **背包角标 `item_icons_ringed.png`**：图集是 **8x8 一格**（14 格，正好对应
   `Icons.RING_*` 1000~1013），film 却按 16x16 切 → 每个角标既错位又取到隔壁图标。
   改为 8x8 整格切帧，删掉原先手写的 7 处角标矩形。

**新增调试命令**：`bag` —— 列出背包每件物品的 `image`/`icon` 索引，核对图集帧用。

**审计结论**：19 张 ringed 图集里只有 `items_ringed` 与 `item_icons_ringed` 是按尺寸
自动切帧的（现已对齐）；其余都用显式帧矩形，若要逐个核对属于另一轮工作。

## 2026-12-12 游戏能力接口抽象（54a7da30a）

命令不再绑在 HTTP 上，抽象成两层：

```
api/    Access / Command / Action / Result / Registry / Api    ← 传输无关，无具体命令
debug/  DebugActions(51 条) / DebugState(快照) / DebugServer(HTTP 适配器)
```

- **权限在注册期把关**：`Registry` 上限 = `DeviceCompat.isDebug() ? DEBUG : PLAYER`，
  超限不登记。正式包里调试级命令不存在，不是"调用时拒绝"。
- **线程**：渲染线程直跑；外部线程切过去等结果；批量走 `executeAll` 同帧跑完。
- `caps` 命令报告权限上限 + 已注册命令清单。

下一步（未做）：PLAYER 级命令（必须复用 UI 入口 + 走可见性过滤的视图）、
动作完成判定（等到 `!Actor.processing() && hero.ready()`）、外部通道鉴权
（loopback 对同机其它应用可见）。

## 2026-12-12 AI 模型设置入口

「网络设置」（`WndSettings.DataTab`）新增模型供应商 + API 密钥 + 费用提示。

- `ai/AiProvider`：三档 id（openai / deepseek / anthropic），不含调用地址与模型名
- `SPDSettings`：`KEY_AI_PROVIDER` / `KEY_AI_API_KEY`；密钥 512 字符上限，明文存 prefs
- 供应商弹窗用 `WndOptions`，密钥输入用 `WndTextInput`（负向按钮 = 删除）
- 文案在 `messages/ringed/`，键前缀 `windows.wndsettings$datatab.ai_*`

**未做**：真正的调用链（端点/模型/计费）、密钥掩码显示、竖屏验证（模拟器固定横屏）、
「自动检查新闻」开关在服务下线后仍显示（点了没用，待定是否隐藏）。

## 2026-12-12 AI 设置改二级菜单 + 模型拉取（f78097887）

「网络设置」只剩一个 **AI 设置** 入口，点开二级菜单：接口格式 / Base URL / API 密钥 /
模型 / 拉取模型列表。

- 接口格式：`OpenAI 兼容`、`Anthropic 兼容`（`ai/AiProvider`），两者都需用户填 Base URL，
  含义是接口根（到 `/v1` 为止），拉取请求 `{Base URL}/models`
- 鉴权头取自官方 SDK 源码（platform.openai.com 与 docs.anthropic.com 在本机被区域/CF 拦）：
  `GET /models` + `Authorization: Bearer <key>`；Anthropic 另带 `anthropic-version`
  （值取 anthropic-sdk-python `_constants.ANTHROPIC_API_VERSION`，2026-12 为 `2026-10-21`）
- `ai/AiModels`：Gdx.net 异步拉取，`data[].id` 排序，回调在渲染线程
- 模型选择是可滚动列表（ScrollPane + 自建行类，滚动容器不派发点击，行类开 public 触发口）
- prefs 键：`ai_provider` / `ai_base_url` / `ai_api_key` / `ai_model`

**已知引擎问题（未解决）**：窗口正文/居中标签里，本会话首次出现的汉字会丢开头 1~3 个字
（`重新拉取` 显示成 `新拉取`、`连不上服务商` 显示成 `服务商`），而同一字符串放进设置页
那段 6pt 提示语位置能完整显示。预量字形无效。因此错误细节只写 `GLog`，不铺在界面上。

**未做**：真正的对话调用链；明文 HTTP 被 targetSdk 34 拦（自建 Ollama 之类要开
`usesCleartextTraffic`，这次只为测试临时开过并已还原）；竖屏未验。

## 2026-12-12 AI 设置再改版（预设供应商 + 测试连接）

- 供应商：`DeepSeek`（预设 `https://api.deepseek.com`，OpenAI 格式，取自官方文档）、
  `OpenAI 兼容`、`Anthropic 兼容`；`AiProvider.needsBaseUrl()` 决定地址栏是否出现
- 「模型」按钮打开列表窗，`拉取模型列表` 在列表窗内；选完通过回调刷新上级标签
- 「测试连接」按 dialect 发最小对话：OpenAI `POST {base}/chat/completions`；
  Anthropic `POST {base}/messages`（`max_tokens` 必填，带 `anthropic-version`）
- 费用提示移入 AI 窗口；网络设置页不再给 AI 单独分区

**放弃内联输入框**：SPD 的 `TextInput` 构造时就请求软键盘，而 `PointerEvent` 在任意
指针按下后（`clearKeyboardThisPress` 为真）会关掉键盘，且不再自动弹出。实测
`mInputShown=false`、`adb input text` 无处落地。要用内联输入，需要改
`TextInput`（延迟请求键盘 + 暴露 focus）并让窗口在按下时置 `clearKeyboardThisPress=false`。

**未解决**：窗口里部分中文/拉丁字符串首字符被裁（`正常`→`常`、`mock-mini`→`ock-mini`），
同一字符串在别处显示正常。影响观感，不影响功能。

## 2026-12-12 文字漏字根因：网络回调不在渲染线程

**症状**：HTTP 回调里设置的文字漏字（`mock-large`→`ock-large`、`正常`→`常`），
同一字符串在渲染线程上创建的控件里显示正常。

**根因**：`Gdx.net` 的 `HttpResponseListener` 跑在非渲染线程。回调里新建/改写
`RenderedText` 会走 `PlatformSupport.getFont()` → 共享 `PixmapPacker` 打包字形、
上传贴图；在非 GL 线程上做这些，字形画不出来（占位但空白）。

**修法**：`ai/AiApi.onRender(...)` 把所有回调经 `ShatteredPixelDungeon.runOnRenderThread`
排回渲染线程。**新增任何网络回调（新闻、更新、以后的 AI 调用）都要照此处理。**

**旁证**：`services/news` 的回调也没切线程（`NewsScene` 里直接改 UI），
只是它改的是中文长句、字形早已打包，没暴露出来——同类隐患。

## 2026-12-12 AI 设置层级与密钥安全（7885f5630）

层级：AI 窗口只放配置（供应商 / Base URL / 密钥 / 模型）；「清除」是挂在密钥行右侧的
窄按钮；「测试连接」在模型子窗（测的是地址 + 密钥 + 选中模型）。

密钥：已存值不回填输入框，正文显示掩码（`sk-****5e88`）；输入框空着 + 6pt 灰字提示
「留空保持已保存的密钥」，有内容时隐藏。

**引擎限制记录**：libGDX 的 `TextField.setMessageText` 只在输入框**未聚焦**时绘制，
而 SPD 的 `TextInput` 构造时就抓焦点并弹键盘（不抓焦点则该输入框无法输入，已实测）。
所以自带占位文字永远不会显示 → 自己贴文本块 + `update()` 轮询清空状态。
另外 **直接 `new RenderedTextBlock` 必须自己设 `zoom`**，否则 `word.scale` 为 0、整块不可见
（`PixelScene.renderTextBlock` 里做的就是 `size*round(defaultZoom*scale)` + `zoom(1/...)`）。

## 2026-12-12 密钥弹窗只留标题与输入框（33dc5a450）

掩码本身就是输入框内的灰色提示，聚焦即消失；正文说明全删。为此改了三处引擎行为，
以后写任何 `WndTextInput` 都适用：

- libGDX 只在**未聚焦**时画 `messageText`（`TextField.java:344`）→ 要看见提示就必须
  打开时不抓焦点：`WndTextInput.deferFocus()`（内部 `TextInput.unfocus()`）。
- 点输入框本身会把键盘收掉（`PointerEvent` 每次按下先置 `clearKeyboardThisPress = true`，
  派发完再收键盘）→ `TextInput` 内挂 `PointerArea`（`NEVER_BLOCK`，**必须置 visible=true**
  否则 `isActive()` 为假不触发），按下时把它置回 false 并主动 `focus()`。
- 提示色由 `textfield.json` 的 `TextFieldStyle.messageFontColor` 决定（缺省 0.7 灰，偏深），
  现为 0.8 灰（`Color.hint`）。
- 提示字体在 `TextInput` 构造时按空文本选定（ASCII），**提示串别放中文**，否则变问号。
- MuMu 声明了硬件键盘（`mu-virtual-keys`），`hasHardKeyboard()` 为真 → 模拟器上软键盘
  永远不弹出，键盘可见性只能真机验；`adb input text` 不依赖 IME，仍可验输入链路。

## 2026-12-12 第七批区域复核：67 文件全清单收尾（32d3760c1）

把「上游 v4.0.3 有、我方无」的 67 个文件按包分 8 批交给子代理判读，**结论必须自己复核**——
子代理给的多是「待验证」，真正能落地的是贴了两边代码的那些。

**补回 8 处**：

| 位置 | 丢的 | 后果 |
|---|---|---|
| `Golem.act` | 传送前 `PinCushion.detach()` | 插在身上的飞镖跟着一起被传走 |
| `Golem.createLoot` | 戒指分支返回护甲 | 两个分支同体，「掉戒指」实际掉护甲 |
| `Mob.getCloser` | `!insideMap(target)` 守卫 | 越界目标进 `PathFinder.find` 建非法距离表 |
| `ArmoredStatue.die` | 腐化标记判断 | 复制体已带走护甲，原体再掉一份 |
| `Slime.createLoot` | `w.level(0)` | 史莱姆掉落的武器带随机等级 |
| `ArmoryRoom` | 1 号奖品 `randomWeapon()` | 与 2 号同是护甲 |
| `Elemental` | `Badges.validateDeathFromEnemyMagic()` | 电击波及打死英雄不记徽章 |
| `QuickSlotButton.target` | `!Char.hasProp(target, Property.OBJECT)` | 不可攻击对象被锁成目标并挂血条 |

**Barkskin 是「吃掉上游改动、留下旧语义」的典型**：上游 v4.0.0 删掉了「站在
FURROWED_GRASS 上就叠」的 `Hero.act` 钩子（改为踩草时给、数值 lvl/3），合并时我方旧钩子
（lvl/2）留着、新的踩草钩子没进来。已按上游恢复：删 `Hero.act` 那段、
`HighGrass.trample` 里踩草时 `conditionallyAppend(..., lvl*points/3, 1)`。

**当时的状态**：`Ghoul` 的 `GhoulLifeLink` 没有挂载点（`die()` 两个分支完全相同），
`beingLifeLinked` 只写不读。已在同日「矮人复活机制恢复」一节接回，见下文。

**这八处的性质**：绝大部分是合并丢失的行为钩子；`Golem.createLoot` 的戒指分支属于
我方把 `WEAPON` 改成 `RING` 时忘改生成函数，是那次改编自身的 bug；`Ghoul` 的复活挂载点
不是合并吃的，是我方早前主动重做掉的（后续按用户决定单独恢复）。

**方法教训**：全库标识符清单的噪声比想象的多——`RingOfForce`→`RingOfKungfu`、
`ITEM_ICONS`→`Icons.frameIcon`、`mobsToChampion` 改类型这类都是**改名/替代**，
符号级 diff 一定会报，只有贴两边代码才能分辨。子代理若没贴代码，它的「待验证」
等于没结论，必须自己 grep 一遍。

## 2026-12-12 矮人复活机制恢复（b3e927b4d）

**结论：可以恢复，且不必推翻 partner 体系**——`GhoulLifeLink` 类、消费端
（`GameScene.afterObserve`、`Multiplicity`）、`beingLifeLinked`/`isAlive`/`isActive`/
`onRemove` 一直都在，缺的只是 `die()` 里的挂载点。复活（死亡路径）与配对（行动路径）
互不冲突。

**历史 bug 的根因（对照提交）**：
| 现象 | 根因 | 现在的处理 |
|---|---|---|
| 早期崩溃 | `GhoulLifeLink.act()` 用 `ghoul.pos` 直接索引 `fieldOfView`/`pit`，坐标来自别的层 | 先 `insideMap`，另存 `depth` 比对 |
| 无限复活（f0a5b7cfe） | Boss 召唤的 DKGhoul 也走濒死 | `BOSS_MINION` 不进濒死 |
| 崩溃（7416bf065） | `detach()` → `die()` → 再挂链的递归 | `cause == GhoulLifeLink.class` 真死 |
| 坠崖不死（ff6174b4f） | 用位置判据而非 cause | `cause == Chasm.class` 真死 |
| 与隐身逃跑打架 | 濒死时仍跑 `beFound()`/逃跑状态机 | 濒死不跑，复活清 `ESCAPING` |
| 链式增殖 | 被召唤的伙伴也能配对 | 伙伴 `canCreatePartner = false` |

**平衡口径（用户拍板，两轮纠正后定稿）**：
- 复活次数**不加限制**（上游没有，加了会让尸群比上游弱）。
- 要拦的是**逃跑**，不是自愈：残血隐身遁走 → 回血 → 再被打倒又被拉起，这一串才无解。
  自愈保持原样；`Mob` 加 `canEscape()` 钩子，`Ghoul` 覆盖成「没被拉起过才逃跑」。
- 矮人接回逃跑机制（`num_of_escape = 1`，随其它怪按 `0.10 + 0.03*depth` 抽签），
  比上游多一层保命；Boss 层 `locked` 时仍不逃。
- 当年「无限复活」的实际含义是**一倒下就立刻站起**：现在倒计时 `Math.max(5, turns)`，
  第二、三次分别是 10、15 回合。
- **已拍板**：`BOSS_MINION` 取消排除（cb84d9837），矮人王召唤的矮人同样可被拉起，
  与上游一致。历史 bug（f0a5b7cfe「Boss 战无限增援」）不再靠排除处理。

## 2026-12-12 测试种子存档的戒指等级（口径纠正）

测试种子的存档里塞了大量高等级戒指（+100 这种），实际游戏里 **+6 已算高、+12 大致是上限**。
极端叠加（7 枚同类进同一个指数）只出现在测试存档，不作为问题处理——真有玩家凑到那一步，
无敌也是他该拿的。**合并审计只看「合并没有吃错东西」，不评价原有数值设计。**

对测试的实际影响：`regress.sh` 的「护盾破裂触发被激怒」不能走 `takehit`（免伤戒指叠满后
任何伤害 `ceil` 都是 1，护盾永远破不了），改用 `shieldhit` 直接调 `ShieldBuff.processDamage`。

## 2026-12-12 测试档改成可自建（4d34538e7）

模拟器上的存档都是测试数据，随时可删可重建，重建方式：

```
tools/adb_debug.sh "newgame 8 hacker"    # 指定槽位 + 职业，走正式开局流程（定种子 → DESCEND）
tools/adb_debug.sh save                   # 落盘到该槽位
```

**slot 8 = 干净测试档**（1 级骇客，`defenderMul=1.0`，无高等级戒指）。
回归就用它，跑完 `adb_saves.sh restore` 回滚。

**两个踩过的坑**（都已写进 `regress.sh`）：

| 现象 | 原因 |
|---|---|
| 收尾的「存档完整性」报损坏，`files/gameN/game.dat` 只有 1 字节 | 英雄被打死时 `Dungeon.saveAll()` 直接跳过；1 级角色在 20 层被刷出来的矮人一击致命。→ 读档后先 `hp 50000` |
| 同上 | `am force-stop` 落在写盘瞬间也能截断文件 → 写盘流程里不再 force-stop，改为检查 `save` 的返回值 |

**教训**：测试失败先确认测试档的可玩性（等级、戒指等级、血量），别急着改产品代码；
这一轮连续两次「存档损坏」都是低等级测试档被打死导致的，与存档系统无关。

## 2026-12-13 图集帧位全量核对（a58ee666b）

**bug 类别**：图集里美术只占格子左上几个像素，而代码按「整格」取帧时，
凡是要按帧宽/高做对齐的地方（`ItemSlot` 的角标右对齐、纵向居中）都会整体偏移。
`item_icons_ringed` 就是这种：8x8 格子里美术只有 5~7 像素，`RING_FORCE` 偏 3px。

**核对方法**（可复用）：
1. 用 PIL 扫每张 `_ringed` 图集的每格包围盒，得到「美术实际矩形」；
2. 与代码里的声明对比：`assignItemRect/assignIconRect/assignRinged*` 的矩形、
   或 `new Image(asset,x,y,w,h)`/`uvRect(...)` 的手写矩形；
3. 与上游同名文件逐条 diff（手写矩形类），新增的文件单独看；
4. 断言式检查：所有 `icon = Icons.X` 都要落到已声明的帧上（否则退回整格）。

**本轮结果**：
| 项 | 结论 |
|---|---|
| `item_icons_ringed` 角标 | **错，已改**（逐格按美术像素声明） |
| `items_ringed` 22 槽 | 与美术一致（空帧、2 处沿用上游裁剪） |
| `assignItemRect` | 240 项与上游 1:1 完全相同 |
| `assignIconRect` | 我方 48 = 上游 60 − 12 个 `RING_*`（已搬到 1000+），其余全同 |
| 手写 UV 矩形（7 文件） | 除 helper 签名外逐条相同 |
| `buffs/large_buffs/hero/talent/text_icons/terrain_features` | 格子尺寸与消费方常量一致 |
| `status_pane_ringed` 128x190 | 无越界矩形；内容行段 0-38/40-52/64-128/152-186 |

**顺带确认**：`item_icons.png` 的 0~11 格（上游的戒指图标位）在我方已无消费者——
戒指图标走 1000+，这些像素是死区，不必清理（图集要与上游保持一致）。

## 2026-12-13 并入 main（ff）+ 版本升 0.1.8

- `decouple/upstream-hygiene` 以 fast-forward 并入 `main`（`086baa5d4` → `3223e3f82`），
  main 当时没有独有提交，943 个提交原样快进；分支保留未删。
- **发布前验证**：用一次性自签密钥跑通 `android:assembleRelease`（R8 `fullMode=false` +
  `shrinkResources`，AGP 9.3.3），31.4 MB APK，`mapping.txt` 里 `api/Api`、`ai/AiApi`、
  `debug/DebugServer`、`PortableTerminal`、`BigFatFish`、`SpecialRing` 都在。
  验完即删临时 `android/key/key.jks` 与 release APK。
- **版本号**：v0.1.7 早已按 `0.1.7_spd3.2.0` / code 860 发布，本分支内容全是新的，
  故升到 `0.1.8_spd4.0.3` / code 933。
- **更新日志**：`UpdateLogs.md` 写入 v0.1.8 段（用户专精、上游 v4.0.0–4.0.3 同步、
  镜像继承灵巧戒指、刘海安全区、更新与新闻下线）。角标错位与 i18n 吞行都是本分支
  引入、从未随版本发布，按口径不写进「bug修复」。
- 待办（发布闸门）：release keystore 密码走 `build.bat`；明文 HTTP 的 Base URL 是否放行；
  刘海/竖屏/软键盘仍需真机验收（MuMu 当前已关闭）。

