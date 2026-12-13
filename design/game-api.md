# 游戏能力接口（game API）

给游戏内部脚本、自动化测试、以及以后的 agent 玩家提供统一入口。传输方式（HTTP、ADB、进程内直调）不在这一层的职责范围内。

## 分层

```
api/                       传输无关的核心
  Command    命令 = 名字 + 参数，纯数据，可记录可回放
  Action     命令实现（渲染线程上执行，返回载荷）
  Result     执行结果：成功带载荷，失败带原因
  Registry   命令表：注册期按权限上限把关，派发是唯一入口
  Api        统一入口：只负责线程归属与派发
  Access     权限级别 PLAYER / DEBUG

debug/                     越过游戏规则的具体能力 + 一个传输适配器
  DebugActions   调试级命令表（生成怪物、改状态、跨层跳转、图集核对）
  DebugServer    本机回环 HTTP 适配器，只做协议翻译
```

依赖方向只有 `debug → api`。`api` 里没有任何一条具体游戏命令，所以新增能力不会动到框架。

## 两级权限

`Access.PLAYER` 只做玩家做得到的事、只读玩家看得到的信息；`Access.DEBUG` 越过游戏规则。

把关在**注册期**：`Registry` 持有一个权限上限（`DeviceCompat.isDebug() ? DEBUG : PLAYER`），超限的命令不会被登记。正式包里调试级命令不是「调用时被拒绝」，是根本不存在——所以也没有绕过检查的路径。

两级都已实现。纪律：

- 每个动作只调用 UI 已经在用的那个入口，副作用（升温、词元、冷却、天赋）自然发生；
- 读走一个按玩家可见性过滤的视图（视野、已探索、已鉴定），原始层状态只给 DEBUG 级。

## 线程模型

- 命令一律在渲染线程上执行。
- 调用方已经在渲染线程（游戏内逻辑）→ 直接同步执行。
- 调用方在别的线程（HTTP 适配器）→ 切到渲染线程执行后等结果。
- 一批命令走 `Api.executeAll`，在同一个渲染帧内跑完，中间不插动画、不推进回合。

## 加一条命令

```java
// DebugActions.registerXxx() 里
hero("mycommand", (hero, command) -> {
    int value = command.intArg(0);
    return "value=" + value;   // 返回载荷，异常就是失败原因
});
```

`debug(...)` 用于不需要英雄在场的命令；`hero(...)` 自动处理「没有英雄」的情况。

## 现状

- PLAYER 级（`api/PlayerActions`，正式包与调试包都注册）：`state` 玩家可见视图（含已探索地图的字符画）；`go <x> <y>` 纯移动；`attack <x> <y>` 攻击该格敌人；`pickup [x y]` 拾取（缺省脚下）；`open <x> <y>` 开箱子/锁门；`descend [x y]` / `ascend [x y]` 上下楼（缺省脚下楼梯）；`rest` 休息到被打断、`wait` 空过、`search` 搜寻；`use <n>` 使用或装备、`throw <n> <x> <y>` 投掷、`drop <n>` 丢弃。语义命令与 `go` 共用 `Hero.handle` 分发，但先校验目标类型，攻击不会变成拾取。一条命令只推进一个回合段，动作完成判定靠 `Hero.ready`。
- DeepSeek 走思考模式：`thinking:{type:enabled}` + `reasoning_effort:low`，`max_tokens=2048`（思考链占输出额度，512 会被吃光导致 content 为空）。现行模型名 `deepseek-flash` / `deepseek-v4-pro`（2026-12 官方文档）。
- 视觉输入：`ai/ViewCapture` 抓当前帧缩到 768 宽，PNG base64 以 `image_url` 随 user 消息发送（仅 `deepseek-flash` 支持，图片 token 1024 封顶）。截图用于识别房间类型与物品图标，坐标仍以文字局面为准。请求被拒时自动降级为纯文本且不再重试（`Autoplay.vision`）。
- DEBUG 级：56 条命令，覆盖场景/存档/跨层、角色状态、战斗与怪物、骇客终端、物品背包、地图图层与任务。
- 外部通道：`127.0.0.1:8399`，`GET /state` 与 `POST /cmd`（每行一条命令），仅调试构建监听，未做鉴权——同机其它应用理论上可连，正式化之前需要 token。
- 游戏内的消费者是托管模式（`ai/Autoplay`），它只下发 PLAYER 级命令。
- 托管的每次请求带三段上下文：最近 10 条「命令 → 结果」（`history`）、最近 8 条游戏日志（`GLog.update` 监听，`events`）、`PlayerView` 当前局面。命令成功时结果里附上它引发的新事件，让模型看到因果而不是一个空的成功。
- 执行前本地预校验：物品编号越界、坐标出图直接回错不执行；`go` 到未探索/贴墙格不拦（探路是合法操作）。
- 重复判定只看「同一命令且原地不动」：连续 4 次交还操作，第 2 次起结果里附「位置没有变化」警告；追击同一敌人位置在变，不误判。解析失败、校验失败、执行失败共用 5 次连续失败上限。
