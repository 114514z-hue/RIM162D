# RIM162D 配置

世界首次加载时生成文件。停服或退出世界后编辑，重新加载应用。examples 目录有实际生成的示例。1.x 的配置文件名已变更，旧文件不会覆盖 200 点的新默认值。

## 世界配置

单人游戏在 `saves/<存档名>/serverconfig/rim162d-server.toml`，专用服务器在 `<世界目录>/serverconfig/rim162d-server.toml`。多人游戏采用服务端数值。

| 键 | 默认 | 范围及用途 |
|---|---:|---|
| damage | 200.0 | 0–2048，中心区域的基础魔法伤害 |
| speed | 3.8 | 1–8，调节动画空中段时长，越大越快。离架段 2 刻，空中段取筒口到目标距离除以 min(7.6, 1.8 × speed) 向上取整，最短 4 刻 |
| coreRadius | 2.0 | 0–16，固定伤害半径，超过 radius 时按 radius 计算 |
| radius | 6.0 | 0.5–16，影响半径 |
| scanRadius | 256 | 8–320，三维扫描半径，单位为方块 |
| hostiles | true | 原版 Enemy 或 MONSTER 生物，末影人单独设置 |
| endermen | true | 是否选择末影人 |
| moddedMobs | true | 「全部」模式自动纳入其他命名空间的 LivingEntity 生物 |
| surfaceOnly | true | 仅对露天设备过滤地下目标。设备有顶时自动切换为检查同一空间内的可达目标。关闭后仍检查碰撞 |
| include | [] | 显式纳入实体 ID 或命名空间 |
| exclude | [] | 显式排除，优先级高于 include |

每个合格目标按包围盒中心计算距离。默认 2 格内 200 点、4 格处 100 点、6 格处零。落点与受影响生物之间也要畅通。内外半径相同则范围内均取固定伤害。伤害值不控制画面大小。

**保护顺序**为强制保护、exclude、include、末影人开关、普通类别和设备模式。玩家、盔甲架始终排除。跳过有主的 OwnableEntity、已驯服的 TamableAnimal、载具、骑乘者和放置者的盟友、队友。特别设计的模组宠物或阵营可能没有通用标记，建议用排除列表或实体类型标签保护。界面「原版」关闭非原版生物 的自动纳入，显式 include 仍生效。

```toml
include = ["minecraft:slime"]
exclude = ["examplemod:*", "minecraft:zombified_piglin"]
```

数据包也可提供 `data/rim162d/tags/entity_types/protected.json`。此保护优先于 include。

```json
{"replace":false,"values":[{"id":"examplemod:companion","required":false}]}
```

## 客户端配置

路径为 `config/rim162d-client.toml`。每个客户端独立选择。

```toml
particles = "MEDIUM"
```

LOW、MEDIUM、HIGH 分别限制每游戏刻最多 42、84、126 个附加烟雾和火花请求。80 格外降档。命中闪光由服务端落点触发。设备动件按 6、36 格分档，弹体按 36 格分档。客户端弹体绘制半径上限为 336 格，实际可见性也取决于服务端追踪距离、视距和区块是否已加载。声音使用「方块」分类，最多 4 个移动循环声，不额外产生飞行或爆炸字幕。
