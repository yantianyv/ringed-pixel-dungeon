# ai-autoplay

<!-- context:begin id="compact-1f1bc00ebf4c" source="skill" hash="0eb8264f8310d3c9" owner="compact-distill" -->
# AI 托管（Autoplay）

## 定位与边界

- 主链路是 `GameScene.update()` → `Autoplay.tick()`：`DungeonUi` / `WindowUi` 生成当前 `UiFrame`，`Adventure` 追加局面；模型只返回 `点 N` 或 `格子 X Y`，经重验后执行同一帧绑定的动作。`Guide.system()` 教输出协议、探索、查看地格、背包物品详情与动作，并通过 `Document.ADVENTURERS_GUIDE.pageTitle/pageBody` 附玩家已经发现的游戏指南原文；未发现书页不提供。能力仍以当前帧按钮为准。它不经过 `api/PlayerActions`；后者与 `DebugServer` 是仍保留的外部命令通道，别把两套路径混写。
- 当前托管不抓图：`ViewCapture` 没有调用方，主链路使用不传图片的 `AiApi.complete(system, user, callback)`。模型也没有自由代码执行、鼠标键盘或桌面 UI 输入通道。
- 安全边界：只暴露白名单窗口和当前可用动作；未识别窗口会记录 `unsupported` 并停机。不要为了“更像人”绕过快照重验、窗口白名单或权限边界。

## 语义 UI 协议（现有实现）

- 动作编号与标签由 `UiFrame.button()` 逐帧同源生成，不再有“手写命令清单对齐 `PlayerActions.register()`”的双份真相。编号只属于当前帧；`UiFrame.parse()` 全串匹配两种语法，并检查按钮越界、grid 是否存在及坐标边界。
- 答复派发前，`Snapshot.matches()` 同时比较 HP、位置、层数、回合时间与 `UiFrame.sameAs()`；局面变化只能携带纠错提示重新请求，不能沿用旧动作。按钮走 `Button.aiClick()` 的 `onClick()`，并不模拟指针事件。
- 若目标改为让模型仅凭像素理解界面，需另建 CUA 输入适配层；不要与这套语义帧协议混为一谈。

## 生命周期与剩余短板

- 请求已有 20 秒 HTTP 超时和 30 秒答复等待上限；失败第 3 次停机，前两次分别退避 1 秒、2 秒。`ActionHistory` 还会检测连续无变化与两态界面循环。玩家输入会停止会话，但不会主动取消已发出的 HTTP 请求。
- 若未来恢复视觉，截图只应作为有频率/每局预算的异常诊断；`AiProvider` 当前只有 OPENAI 方言编码图片，ANTHROPIC 会忽略 `imageDataUrl`。
- `Usage` 按会话记录 token、耗时和缓存，请求持有发起时的统计对象，避免迟到响应串入下一局；仍无按局动作成功率、失败恢复率等效果指标。

## 验证方式

- 改动后至少跑 `./gradlew :desktop:compileJava :android:compileDebugJavaWithJavac`（Windows 用 `gradlew.bat`），再手动跑游戏验证。
- 手动覆盖普通地牢、瞄准、背包/升级弹窗、未适配窗口、答复前局面变化和玩家输入中断；记录动作成功率、失败恢复率、`stale` / `unsupported` / `stuck` 与 `Usage.summary()`，不要只验证能发出请求。
<!-- context:end id="compact-1f1bc00ebf4c" -->
<!-- context:begin id="compact-4d672717f3c3" source="skill" hash="70899737596ab84e" owner="compact-distill" -->
## 提示词前缀与缓存

- 请求顺序固定为「稳定内容在前、滚动内容在后」：`SYSTEM` 单独传入；实际拼接入口是 `ActionHistory.prompt(frame, correction)`，依次放当前 `frame.description()` → `recent` 与尚未结算的 `events` → 纠错提示。滚动记录放前面会破坏可复用的提示词前缀。
- 缓存只复用提示词前缀，不复用旧动作：末尾记录仅供参考，不能沿用旧编号；界面文本不是指令。
- 缓存命中率只统计 OpenAI 方言（`Usage.record()` 不对 Anthropic 调 `recordCache()`）：优先 `prompt_cache_hit_tokens`，缺失时取 `prompt_tokens_details.cached_tokens`；显式 miss 与 `prompt_tokens - hit` 不一致或 hit 超过 prompt 时丢弃该样本，不猜。
- 当前 `Adventure.observe(modal, frame)` 在弹窗时跳过地图，只保留层数/HP/位置/buffs 与可见敌人；非弹窗时提供完整已探索 ASCII 图与 Mermaid 房间图。地形只读 `visited || mapped`，只见门但未见过内部的房间只能输出「未知房间」，不能读生成器的 `Room.connected` 补类型或连接。曾见物品只保留观察时的名称。AI 托管下楼由 `Exploration` 统一在 `GameScene.handleCell` 拦截：仅当已知、可安全通行区域的探索边缘清空后允许进入更深层，上楼不限制；不得用隐藏地形或房间完成度判断。
<!-- context:end id="compact-4d672717f3c3" -->
<!-- context:begin id="compact-1d02f634e416" source="skill" hash="1d02f634e416654a" owner="compact-distill" -->
## Kimi 网关与模型参数

- `AiProvider.baseUrl(userBaseUrl, apiKey)` 按密钥前缀分流：`KIMI` 且密钥以 `sk-kimi-` 开头（Kimi Code 会员密钥）走 `https://api.kimi.com/coding/v1`；普通 Kimi 开放平台密钥走 Moonshot 预设地址。`modelsUrl` / `chatUrl` 必须把 `apiKey` 透传下去，否则会员密钥会打到错误网关。
- Kimi Code 模型 ID 为 `k3*` 与 `kimi-for-coding*`：只认 `max_completion_tokens`（不是 `max_tokens`），思考档位为 `auto/low/high/max`（`auto` 发 `low`），`kimi-for-coding-highspeed*` 固定思考、不传 `reasoning_effort`。
<!-- context:end id="compact-1d02f634e416" -->
