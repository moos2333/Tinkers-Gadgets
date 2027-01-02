[English](Configuration) | 中文

# 配置说明

所有选项都在 `config/tinkersgadgets.cfg` 中，首次启动时生成。改动在启动时读取，编辑后请重启游戏。

## General（常规）

| 选项 | 默认值 | 作用 |
|---|---|---|
| `enableBoomerang` | `true` | 回力镖工具与扣环部件。 |
| `enableThrowingKnife` | `true` | 飞刀工具与裹柄部件。 |
| `enableHeatRayGun` | `true` | 热射线枪工具、燃料仓与热射线发射器部件。 |
| `enableChainBlade` | `true` | 链刃工具与链节部件。 |
| `enablePistolSword` | `true` | 枪刃工具与枪管部件。 |
| `enableCapacity` | `true` | 扩容强化。 |
| `enableRapid` | `true` | 迅捷强化。 |
| `enablePower` | `true` | 高热强化。 |
| `enableEfficiency` | `true` | 节约强化。 |
| `enableBouncy` | `true` | 弹力强化。 |

禁用工具或强化后，其部件与配方也会从指南书中移除——书籍由实时注册表生成。

## Materials（材料）

| 选项 | 默认值 | 作用 |
|---|---|---|
| `disabledMaterials` | 空 | 不注册的材料 ID。对本模组自有材料和对已有匠魂材料的补丁都生效。可填 `glass`、`cobalt`、`nether_quartz` 等材质注册 ID。 |

示例：

```
disabledMaterials = <
    glass,
    nether_quartz
>
```

## Traits（特性）

| 选项 | 默认值 | 作用 |
|---|---|---|
| `disabledTraits` | 空 | 不注册的特性 ID，任何材料都无法获得。完整特性 ID 列表见[材质 JSON](Material-JSON-zh)。 |

示例：

```
disabledTraits = <
    fracture_boomerang,
    bouncing_boomerang
>
```

## Client（客户端）

| 选项 | 默认值 | 作用 |
|---|---|---|
| `enableModifierOverlays` | `false` | 在工具上渲染原版强化覆盖层材质（钻石、锋利、耐久、绿宝石、急速、时运、炽热、斩首、生命窃取）。纯视觉效果，默认关闭，需要重启。 |

