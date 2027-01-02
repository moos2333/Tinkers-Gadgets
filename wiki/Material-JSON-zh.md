[English](Material-JSON) | 中文

# 材料 JSON

本模组的六种自定义部件通常只接受模组定义的材料。只要在配置文件夹放入一个 JSON 文件，就能让**任意已有的匠魂材料**使用其中一个或多个部件。不会创建新材料——已有材料只是获得新的属性类型。

没有文件时完全不产生任何变化。本模组自带的材料也可用此方式调整。文件只在启动时读取，新增、修改或删除后都需要重启。

## 文件夹结构

```
config/tinkersgadgets/materials/
├── clasp/<材料ID>.json
├── grip/<材料ID>.json
├── fuel_tank/<材料ID>.json
├── heat_ray_emitter/<材料ID>.json
├── chain/<材料ID>.json
└── barrel/<材料ID>.json
```

**文件夹名决定适配哪个部件**，**文件名（不含 `.json`）是材料 ID**，例如 `manyullyn.json`（玛玉灵）。只有 `.json` 文件会被读取，文件夹里的其它文件会被忽略。

只需要建立你想改动的部件文件夹和文件，不会自动生成或覆盖任何东西。

## 文件内容

每个文件只包含该部件的属性值，以及可选的 `traits` 列表。字段由文件夹决定，未写的字段沿用材料当前值（没有则取代码默认值）：

| 文件夹 | 部件 | 字段 |
|---|---|---|
| `clasp` | 扣环 | 无（用 `{}` 或只写 `traits`） |
| `grip` | 裹柄 | 无（用 `{}` 或只写 `traits`） |
| `fuel_tank` | 燃料仓 | `maxFuel`、`heatCapacity`、`efficiency` |
| `heat_ray_emitter` | 热射线发射器 | `chargeTime`、`power` |
| `chain` | 链节 | `maxBounces`、`bounceRange`、`ammoBonus`、`speedRate`、`comboBonus` |
| `barrel` | 枪管 | `ammoBonus`、`rangedDamage`、`durabilityBonus` |

数值会经过校验。未知字段被忽略；字段超出范围会导致该文件报错并输出日志警告，不会应用任何属性。所有字段均可省略。

| 文件夹 | 字段 | 有效范围 |
|---|---|---|
| `fuel_tank` | `maxFuel` | 1 到 1000000 |
| `fuel_tank` | `heatCapacity` | 1 到 100000 |
| `fuel_tank` | `efficiency` | 0.01 到 3.0 |
| `heat_ray_emitter` | `chargeTime` | 0.5 到 3600.0 |
| `heat_ray_emitter` | `power` | 0.001 到 100.0 |
| `chain` | `maxBounces` | 1 到 10 |
| `chain` | `bounceRange` | 1.0 到 6.0 |
| `chain` | `ammoBonus` | -999 到 999 |
| `chain` | `speedRate` | -0.99 到 1.0 |
| `chain` | `comboBonus` | -0.09 到 0.1 |
| `barrel` | `ammoBonus` | -5 到 10 |
| `barrel` | `rangedDamage` | 0.01 到 10.0 |
| `barrel` | `durabilityBonus` | 0 到 9999 |

落在范围内的数值一定会按你写的原样生效。

示例：

```json
// config/tinkersgadgets/materials/fuel_tank/manyullyn.json
{
  "maxFuel": 15000,
  "heatCapacity": 20,
  "efficiency": 1.4
}
```

对已有该属性的材料，只写要改的字段即可。下例只替换燃料效率，容量和热量上限保持当前值：

```json
// config/tinkersgadgets/materials/fuel_tank/iron.json
{
  "efficiency": 1.4
}
```

```json
// config/tinkersgadgets/materials/clasp/manyullyn.json
{
  "traits": ["inertia_throwingknife"]
}
```

```json
// config/tinkersgadgets/materials/grip/manyullyn.json
{}
```

每个文件夹都可在属性字段之外写可选的 `traits` 数组，填特性的注册 ID，例如本模组的 `inertia_throwingknife` 或匠魂的 `superheat`。指南书只显示特性名称而不显示 ID；本模组注册的全部特性 ID 见下表。写错只会在日志里警告，不影响属性：

```json
// config/tinkersgadgets/materials/chain/cobalt.json
{
  "maxBounces": 5,
  "traits": ["kinetic_boomerang", "superheat"]
}
```

未知 ID 会跳过并警告，重复项会去重，该部件类型上已有的特性不会重复添加。配置中禁用的特性会被忽略。只想加特性而不改属性时，写 `{}` 加 `traits` 数组即可；单独写 `{}` 则只让材料获得该部件。

本模组注册的特性 ID 一览（匠魂本体特性 ID 如 `superheat` 同样可用）：

| 特性 ID | 名称 |
|---|---|
| `boomerang_piercing` | 贯穿（Piercing） |
| `bouncing_boomerang` | 弹射（Bouncing） |
| `fracture_boomerang` | 断裂（Fracture） |
| `collection_boomerang` | 收集（Collection） |
| `interact_boomerang` | 交互（Interactive） |
| `deflect_boomerang` | 空击（Deflect） |
| `shatter_boomerang` | 粉碎（Shatter） |
| `kinetic_boomerang` | 动能（Kinetic） |
| `rebound_throwingknife` | 回弹（Rebound） |
| `echo_throwingknife` | 回响（Echo） |
| `pulse_throwingknife` | 脉冲（Pulse） |
| `guidance_throwingknife` | 制导（Guidance） |
| `trauma_throwingknife` | 创伤（Trauma） |
| `inertia_throwingknife` | 惯性（Inertia） |
| `sniping_throwingknife` | 狙击（Sniping） |
| `vortex_throwingknife` | 涡流（Vortex） |
| `ebb_chainblade` | 竭流（Ebb） |
| `swift_sweep_chainblade` | 顺转（Swift Sweep） |
| `execute_chainblade` | 处刑（Execute） |
| `reap_chainblade` | 收割（Reap） |
| `improved_pistol_sword` | 改良（Improved） |
| `pressurized_heatraygun` | 加压（Pressurized） |
| `temper_heatraygun` | 回火（Temper） |
| `condensation_heatraygun` | 冷凝（Condensation） |
| `focus_heatraygun` | 聚焦（Focus） |
| `burst_heatraygun` | 谐振（Resonance） |
| `refraction_heatraygun` | 折射（Refraction） |
| `scatter_heatraygun` | 散射（Scatter） |
| `wildfire_heatraygun` | 延烧（Wildfire） |
| `steady_heatraygun` | 稳压（Steady） |
| `converge_heatraygun` | 交汇（Converge） |
| `reclaim_heatraygun` | 余热（Reclaim） |
| `diffraction_heatraygun` | 衍射（Diffraction） |
| `recirculate_heatraygun` | 回流（Recirculate） |
| `conduction` | 导热（Conduction） |

## 规则

- **可覆盖**：材料已有该部件属性时，只有写出的字段被替换，未写的字段保留当前值；特性仍会按需补充。
- **材料必须已存在**：尚未注册的材料 ID 会在初始化阶段重试一次；若仍未知则跳过并警告。这照顾了较晚注册材料的附属模组。
- **配置优先**：`disabledMaterials` / `disabledTraits` 中列出的 ID 会被忽略。
- **无热重载**：新增或改动文件都需要重启游戏。

如何确认文件是否生效，见[问题排查](Troubleshooting-zh)。
