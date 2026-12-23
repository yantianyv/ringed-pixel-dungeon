# device-regression

<!-- context:begin id="init-f10c24d11a9d" source="skill" hash="f10c24d11a9d34c2" owner="context-init" -->
# Android 调试与设备回归

## 入口与边界

- `DebugServer` 仅在 debug 构建启动，绑定 `127.0.0.1:8399`；脚本默认使用 debug 包名。模拟器已启动且 ADB 可连、目标槽位已有可读存档后才能回归；ADB 路径或包名不同用 `RPD_ADB` / `RPD_PKG` 覆盖。工具链需要 Bash、ADB、curl 和 Python。
- HTTP 线程会经 `Api` 切到渲染线程并等待结果，批量命令在同一渲染帧依次执行；新增调试命令可以触碰游戏/UI，但不能长时间阻塞，也不要另写一条非 UI 线程执行路径。

## 先备份，再回归

```bash
./tools/adb_saves.sh backup
./tools/regress.sh 5       # 5 是默认槽位，可换成专用测试槽位
./tools/adb_saves.sh verify
# 需要回滚时：
./tools/adb_saves.sh restore .tmp/saves/<时间戳>.tar
```

- `regress.sh` 会强停并重开应用、读档、跳到 20 层、改 HP/天赋/护盾、刷怪和写档；只跑专用测试档，跑前备份、跑后按需还原。它覆盖自定义层、TargetedCell 持久化、previousPos、护盾天赋、矮人濒死、快捷栏与 gzip 完整性等断言，具体以脚本为准，失败返回非零。

## 单条命令

```bash
./tools/adb_debug.sh state
./tools/adb_debug.sh save
./tools/adb_debug.sh "newgame 8 hacker"   # 新建指定槽位的干净测试局
```

- `state` 走 GET；其他命令直接作为参数 POST 到 `/cmd`。脚本不会剥离额外的 `cmd` 字样，所以不要按 usage 误写成 `adb_debug.sh cmd save`。
<!-- context:end id="init-f10c24d11a9d" -->
