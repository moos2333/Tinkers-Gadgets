[English](Troubleshooting) | 中文

# 问题排查

## 如何确认文件已加载

启动游戏时留意日志，搜索来自 `TinkersGadgets` 的这些消息：

| 消息 | 含义 |
|---|---|
| `Applied <stat> stats from <file> to <material>` | 文件已加载，该材料现在可以使用此部件。 |
| `Deferring <stat> stats for <material> from <file>` | 材料当时还未注册，初始化阶段会重试。若之后仍看不到 `Applied`，说明材料不存在。 |
| `Skipping <file>: <material> already has <stat> stats`（debug 级，默认隐藏） | 材料已有该属性类型，文件被忽略。属性永远不会被覆盖。 |
| `Could not read material JSON <file>: <reason>` | JSON 无效、字段缺失或超出范围、或文件无法读取。该文件的属性未应用。 |
| `Invalid material id in file name: <file>` | 文件名不是有效的材料 ID。请使用小写的匠魂 ID，如 `manyullyn.json`（玛玉灵）。 |
| `Unknown trait id: <id>` | `traits` 数组中的特性 ID 未注册。属性仍然会被应用。 |
| `Material <id> from <file> is still unknown, skipping` | 材料 ID 与任何已注册材料都不匹配。 |

没有配置文件时，正常启动不会出现以上任何消息。

## 常见错误

**加了文件但没反应。** 重启游戏。文件只在启动时读取。

**该材料仍不能合成部件。** 确认文件放在正确的文件夹、文件名是准确的材料 ID，且日志显示 `Applied`。本模组已支持的材料会被按预期跳过。

**文件里的特性没生效。** 确认特性 ID 已注册且未被 `disabledTraits` 禁用。特性只会随新属性一起添加；因属性已存在而被跳过的文件也不会添加特性。

**强化覆盖层不显示。** 默认关闭。在 `tinkersgadgets.cfg` 的 `[client]` 段设置 `enableModifierOverlays = true` 并重启。这是纯客户端视觉选项。

**工具或强化缺失。** 检查 `tinkersgadgets.cfg` 的 `general` 段。禁用工具会同时移除其部件、配方和指南书条目。

## 反馈问题

请附上 Minecraft 版本、模组版本、相关的 `tinkersgadgets.cfg`、你添加的 JSON 文件，以及包含上述消息的完整启动日志。
