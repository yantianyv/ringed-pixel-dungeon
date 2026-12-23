<!-- context:begin id="takeover-64cf8bfb4c4d" source="agents" hash="64cf8bfb4c4dc3fc" owner="context-init" -->
## 关于 AGENTS.md 自身

- **一个项目只有这一份 AGENTS.md**：子系统细节写进 `.pi/skills/`（目录名 `<前缀>-<主题>`，description 写明「何时该用」），不在子目录另建 AGENTS.md。
- **只写每轮都要用的**：相关时才用的进 skill；在办的进度与待办写进对应目录的 `STATUS.md`。
- **每条规则要能回答「不写会导致什么错误」**；口径类标注出处，拿不准标「待确认」，禁止凭推断写死。
- **会过期的不留在这里**：不写变更史、不写自我说明、不把临时状态留成本文件的一部分。
<!-- context:end id="takeover-64cf8bfb4c4d" -->
<!-- context:begin id="takeover-645f3a84df20" source="agents" hash="645f3a84df20efef" owner="context-init" -->
## 仓库与贡献策略

- 本仓库**不接受 Pull Requests**（沿用上游政策），bug 报告欢迎。
<!-- context:end id="takeover-645f3a84df20" -->
<!-- context:begin id="takeover-a9c31e5724b7" source="agents" hash="a9c31e5724b7ddcf" owner="context-init" -->
## 文案与更新日志规范

- 面向玩家的文案（`desc`、`stats`、`statsInfo` 等）**不写技术实现细节或公式**：成长公式、阈值、内部系数一律不写（放代码注释），但玩家做决策所需的**直接数值**可以写（「升温 5℃」「隐身 20 回合」）。用自然有代入感的语言。
- 更新日志是 `core/src/main/assets/UpdateLogs.md`（随游戏发布的资源，**不在仓库根目录**）。粒度是**版本**，只描述玩家从上个发布版本升级后能感知到的最终状态：开发周期内引入又修掉的问题不写入；新职业/新专精列全；只有**已发布版本中存在**的 bug 才写进「bug修复」（判断方法：`git show <上个版本tag>:<文件>`，tag 形如 `v0.1.6`）；已热修复发布过的内容不重复写入下个版本。
<!-- context:end id="takeover-a9c31e5724b7" -->
<!-- context:begin id="takeover-5c0d416bb937" source="agents" hash="5c0d416bb93711ea" owner="context-init" -->
## 与上游同步策略（Shattered Pixel Dungeon v4.x）

- **基点**：fork 自 v3.2.0，upstream 远端指向 `00-Evan/shattered-pixel-dungeon`；同步用 merge 不用 rebase，跟 release 节奏小步合并，不要攒版本。
- **版权头禁令**：不在源文件里盖 Ringed 版权章（上游每年 bump 版权年份，全量盖章 = 全量冲突）。fork 版权声明由 `README.md` 承担。
- **文案**：新键一律进 `messages/ringed/` 桶（见 i18n 条）；只有「改 vanilla 既有 key」才碰原文件。
- **代码**：新内容一律新文件、新包；必须修改 vanilla 文件时只留 ≤3 行的注册/钩子调用（参考 `Char.attack` 的崩溃线挂钩、`Messages.prop_files` 的桶注册），逻辑收在 Ringed 自己的类里。
- **贴图**：禁改 vanilla PNG。图标走 `_ringed.png` + 1000+ 索引机制；物品贴图走 `items_ringed.png` + 1000+ 索引（`ItemSpriteSheet`，机制同图标）；新怪/新英雄一律独立贴图文件。确需调整 vanilla 素材像素的，必须先在 `tools/sprite_lab/` 留下可对最新上游素材重跑的生成脚本。
- **实测基线**：2026-12 的盘点——名义差异 12884 文件中 79% 是版权章噪声，实质冲突面 620 个（深度魔改，merge 时人工三方解决）；翻译与图标类冲突已随桶与索引机制清零。
<!-- context:end id="takeover-5c0d416bb937" -->
<!-- context:begin id="takeover-e2ebc97e33e3" source="agents" hash="35cd7589b1ab874d" owner="context-init" -->
## 跨子系统约定（做错就会静默出 bug）

- **快捷栏目标锁定的坑**：`QuickSlotButton.onClick()` 在 `item.execute(hero)` 返回后，只要 `item.usesTargeting == true` 就无条件 `useTargeting()`。若物品在 `execute()` 里于打开 `GameScene.selectCell(...)` **之前**早退（过热、禁魔、充能不足等），瞄准器没开但槽位已被重新武装，下次点快捷栏会走 auto-aim 落到 `defaultCellListener`，变成英雄跑去追击/攻击敌人。**规则：`usesTargeting = true` 的物品，凡 `execute()` 中可能早退，就必须在早退分支把 `usesTargeting` 置回 `false`，真正进入瞄准流程时再置 `true`。** 参考 `items/PortableTerminal.java`、`items/artifacts/EtherealChains.java`。
- **新增 1000+ 索引资源**：`ui/HeroIcon`、`ui/TalentIcon`、`effects/FloatingText`、`sprites/ItemSpriteSheet`（含嵌套 `Icons`）统一走「索引 `< 1000` 用原始 PNG，`>= 1000` 用 `_ringed.png` 且使用前减 1000 定位帧」——渲染分叉点分别是各自组件的 `frame()`/`view()` 与 `ItemSlot` 的图标分支。新增 Ringed 物品贴图加在 `items_ringed.png`（常量从 `RINGED_ITEMS = 1000` 递增），新图标加在 `item_icons_ringed.png`（嵌套 `Icons` 从 1000 递增）。`items_ringed.png` 按横向 16×16 槽位寻址，容量不足时向右扩宽，不能套原版 16 列换行。新增 1000+ 常量前先确认目标 `_ringed.png` 还有空帧、且不与既有索引撞车。
- **特殊戒指默认已鉴定**：`items/rings/specialrings/` 下的 `SpecialRing` 子类覆写了鉴定/重置逻辑（`reset()` 不调 `super`），因此**不要在生成/掉落处依赖 `.identify()` 补鉴定**；新增特殊戒指只需继承 `SpecialRing`。
- **i18n**：文案目录 `core/src/main/assets/messages/` 下 9 个子目录（`actors` `items` `journal` `levels` `misc` `plants` `scenes` `ui` `windows`），由 `Assets.Messages` 与 `Messages.prop_files` 定义。key = 类全限定名去掉 `com.shatteredpixel.shatteredpixeldungeon.` 前缀后小写 + `.<key>`，嵌套类用 `$`，找不到沿父类回退；查找顺序「用户语言 → 中文 → 英文」，缺 key 不报错。**新增 Ringed 内容的文本：写入 `messages/ringed/ringed.properties` + `ringed_zh.properties`**（桶已注册进 `Messages.prop_files`，按「用户语言 → 中文 → 英文」回退，上游永不触碰这两个文件）；为其他语言补充翻译时写 `ringed_<lang>.properties`。**天赋文案按类所在包取 key，不按文件分目录。** `.properties` 按 key 字母序插入；无 codegen、无 key 校验。**修改 vanilla 既有 key**（平衡性调整波及的原版描述）仍需改对应子目录的原文件——这是与上游合并的已知冲突热点，能少改就少改。
<!-- context:end id="takeover-e2ebc97e33e3" -->
<!-- context:begin id="takeover-3031d7f90421" source="agents" hash="3031d7f9042105ab" owner="context-init" -->
## 架构要点

- **Actor 系统**：所有可行动实体继承 `Actor`，队列驱动 `act()`，用 `spend()` 消耗时间，`TICK` 为基本单位。
- **Char**：HP/防御/攻击基类，关键 `damage()` / `die()` / `act()`。
- **怪物 AI**：`State` 状态机（`SLEEPING` / `WANDERING` / `HUNTING` / `FLEEING`）。
- **Buff**：继承 `FlavourBuff`，`attachTo()` / `detach()` / `act()`。
- **地牢生成**：Builder-Painter 模式，`Level` → `Builder` 划分空间 → `Painter` 填内容 → `Room` 定规则。
- **物品**：`Item` 子类，`collect()` / `drop()` / `execute()`。
- **存档**：`storeInBundle(Bundle)` / `restoreFromBundle(Bundle)`；**新增字段必须用 `bundle.contains()` 判空**以保证旧档兼容。
<!-- context:end id="takeover-3031d7f90421" -->
<!-- context:begin id="takeover-21e9d28c0e99" source="agents" hash="21e9d28c0e991ec6" owner="context-init" -->
## 目录结构

- `SPD-classes/`：引擎抽象层（libGDX 之上的 OpenGL/输入/音频/2D 场景图）。
- `core/`：全部游戏逻辑与资源。Java 根包 `com.shatteredpixel.shatteredpixeldungeon`；资源在 `core/src/main/assets/`（`messages/` 本地化、`sprites/` `interfaces/` `effects/` 贴图）。
- `android/` `desktop/`：平台入口与打包配置。`ios/` 存在但 `settings.gradle` 中被注释，不参与构建。
- `services/`：`updates`（debugUpdates/githubUpdates）与 `news`（debugNews/shatteredNews）服务接口及实现。
- `tools/sprite_lab/`：程序化像素图标生成脚本（耗时步骤与文件清单见对应 skill）。
- `docs/`：上游的编译指南与推荐改动（英文，来自 Shattered 上游）。
- `asdk/`：**已提交进仓库**的 Android SDK（`build.bat` 依赖，勿删勿误改）。
- `.tmp/`：临时文件；`output/`：可再生的产物（非必要不新建其他临时目录）。
<!-- context:end id="takeover-21e9d28c0e99" -->
<!-- context:begin id="takeover-3251f813b71c" source="agents" hash="3251f813b71ceb35" owner="context-init" -->
## 构建配置里不能随意改的项

- `gradle.properties` 三项：`android.enableR8.fullMode=false`（否则 Shattered 崩溃）、`android.overridePathCheck=true`（路径含中文/非 ASCII）、`android.useAndroidX=true`（libGDX 1.14 依赖）。
- `gdxVersion` **不得降回 ≤1.12.1**：旧版 `GLSurfaceView20.onCreateInputConnection()` 上报 `inputType=144`，命中 Flyme「密码保护」判定，魅族手机无法截屏。libGDX ≥1.14.0 + `appAndroidMinSDK = 21` + `android.useAndroidX=true` 是一组，调整时不要拆散。
- 版本号、包名、SDK 版本等元数据以 `build.gradle` / `gradle.properties` 为准，改动前读源文件。
- **版本号只在 release 时改**（`appVersionCode` / `appVersionName`）：开发期间一直沿用上一个已发布版本的号，不管期间合进了多少内容；改动本身归入下一个版本（如开发期仍用 `0.1.7_spd4.0.3`、代码升到 `0.1.8`）。升号由用户拍板，不要因为「合并了上游」「内容变多了」自行改；开发期提前升号会让未定稿的内容顶掉已发布版本。
- **更新日志按「改动归属的下一个版本」写**：开发期的 `UpdateLogs.md` 段标题就是那个尚未发布的版本号（如 `## v0.1.8`），与 `build.gradle` 里仍在沿用的旧版本号不一致是正常的。
<!-- context:end id="takeover-3251f813b71c" -->
<!-- context:begin id="takeover-1af944e27fe6" source="agents" hash="bccd4b94115ca70f" owner="context-init" -->
## 常用命令

Windows 用 `gradlew.bat` 替代 `./gradlew`。

```bash
./gradlew desktop:debug            # 桌面调试运行
./gradlew desktop:release          # 桌面 fat-jar → desktop/build/libs
./gradlew desktop:jpackageImage   # 平台可执行文件（org.beryx.runtime；下载 Temurin JDK 17，产物在 desktop/build/jpackage）
./gradlew android:assembleDebug    # 调试 APK
./gradlew android:assembleRelease  # 发布 APK（R8 压缩，签名密码取环境变量 PASSWORD）
./gradlew build | clean | tasks --all
```

**无单测、无 CI**：仓库内不存在 `src/test` / `src/androidTest` 源码集，也没有 CI 配置或自建静态检查插件；但 Android 构建使用 AGP 自带的 lint 任务，不能当成完全无静态检查。常规验证靠编译 + 手动跑游戏；连接 Android debug 设备后，还可用 `tools/regress.sh` 做脚本化回归（会修改测试存档，前置与备份见 `.pi/skills/ringed-pixel-dungeon-dev/references/device-regression.md`）。Android release 的代码压缩仍走 R8（规则 `android/proguard-rules.pro`）。

`build.bat` 会先 `clean`、停止 daemon 并设置 `ANDROID_HOME`；交互输入的 keystore 密码留空时只跑 `assembleDebug`，输入密码后才按需解密/生成签名密钥并跑 **`gradlew build`（全模块）**，成功构建后删除明文 `key.jks`。只想验证桌面端时不要用它。
<!-- context:end id="takeover-1af944e27fe6" -->
<!-- context:begin id="takeover-5a8b93b8c1a4" source="agents" hash="5a8b93b8c1a46e23" owner="context-init" -->
# AGENTS.md

Ringed Pixel Dungeon：基于 Shattered Pixel Dungeon 的 mod，Java + libGDX 的 roguelike 地牢游戏，支持 Android / Desktop（iOS 模块未启用）。中文优先的魔改版，新增了骇客职业、法师「旅行者」专精等自定义内容。

本仓库只有这一份 AGENTS.md。子系统细节见 `.pi/skills/<前缀>-<主题>/`，在办状态见对应目录的 `STATUS.md`；动手前先看这两处的相关条目。
<!-- context:end id="takeover-5a8b93b8c1a4" -->
