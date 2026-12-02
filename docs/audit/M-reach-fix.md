# Bugfix：攻击距离异常增加（reach 被翻倍）

> 日期：2026-12-01｜状态：**已修复并实测**
> 证据：`h-reach.log`、`h-reach2.log`（`reachtest: blockBase=0.0 attackBase=0.0 pickBase6=6.0 attackBase3=3.0`）

## 1. 现象

玩家反馈"攻击距离异常增加"：能打到明显超过原版距离的目标。

## 2. 根因

移植版用 Fabric 的 **reach-entity-attributes (REA 2.4.0)** 承担 Forge 的 `ForgeMod.BLOCK_REACH` / `ENTITY_REACH`（`ForgeMod` shim 直接映射到 `ReachEntityAttributes.REACH/ATTACK_RANGE`）。

REA 的语义是 **"在原版硬编码距离之上加属性值"**（反编译自 `libs/reach-entity-attributes-2.4.0.jar`）：

- `getReachDistance(entity, base) = base + attributeValue`
- `getAttackRange(entity, base) = base + attributeValue`
- 客户端 `GameRenderer.updateTargetedEntity` 把原版常量 `6.0`、`3.0`、`9.0` 换成 `6+attr`、`3+attr`、`(3+attr)²`；
- 服务端 `ServerPlayNetworkHandler` 把 `MAX_BREAK_SQUARED_DISTANCE`(=36, 即 6²) 与 `64.0` 换成 `(6+attr)²`、`(8+attr)²`。

所以 REA 属性的正确默认值是 **0**（= 原版距离）。但移植版的 `PlayerSyncBridge` 把 Forge 的默认值当成了 REA 的 base 写进去：

```java
// 错误代码（已删）
setIfZero(player, ForgeMod.BLOCK_REACH.value(), 4.5);
setIfZero(player, ForgeMod.ENTITY_REACH.value(), 3.0);
```

于是实际距离变成：

| 项 | 正确/原版 | bug 状态 |
|---|---|---|
| 客户端选取距离（pick） | `6.0 + 0` = 6.0 | `6.0 + 4.5` = **10.5** |
| 攻击距离（attack range） | `3.0 + 0` = 3.0 | `3.0 + 3.0` = **6.0** |
| 服务端攻击校验（8² 基准） | `(8+0)²` | `(8+3)²` = **11 格** |
| 服务端方块交互（6² 基准） | `(6+0)²` | `(6+4.5)²` = **10.5 格** |

这正好对应"攻击距离异常增加"（3→6 格），方块交互也一并变大。

## 3. 修复

1. **不再写 base 值**：删除 `attributeDefaults`，REA 属性保持 0（= 原版距离）。
2. **老存档迁移**：旧版本已把 4.5/3.0 写进玩家存档的 attribute base，所以 join / respawn 时把"恰好等于旧默认 4.5 / 3.0"的 base 归零；并**补发一次 `ClientboundUpdateAttributesPacket`**，避免客户端仍按旧值选取（否则会出现"客户端能选到但服务端拒绝"的错位）。
3. **UI 显示补偿**：Forge 版属性页显示 reach 4.5 / attack 3.0，而 REA 的真实 base 是 0。用 l2tabs 的 **intrinsic（固有值，仅显示）** 机制把这两个数补回：
   - `data/l2tabs/l2tabs_config/attribute_entry/vanilla.json`：`reach.intrinsic=4.5`、`attack_range.intrinsic=3.0`；
   - `AttributeConfigGen`（datagen 源）同步，避免将来重跑 datagen 覆盖。
   - 属性页汇总值 = `attributeValue + intrinsic`，所以带"神德"加成时显示 `4.5+1=5.5`，与实际行为一致；tooltip 里会额外显示 "Intrinsic Value: 4.5"。

## 4. 实测

新增 dev harness `-Pglreach=true`：

```
reachtest: blockBase=0.0 attackBase=0.0 pickBase6=6.0 attackBase3=3.0
EXITCODE=0
```

- `blockBase=0 / attackBase=0`：存档里的旧 4.5/3.0 已被迁移为 0；
- `pickBase6=6.0`：REA 在 6.0 原版基准上不再加 4.5；
- `attackBase3=3.0`：攻击距离回到原版 3.0。

对旧世界（带旧 base 的存档）自动迁移；新世界从 0 开始。`./gradlew build --offline` 通过。

## 5. 改动文件

| 文件 | 改动 |
|---|---|
| `init/PlayerSyncBridge.java` | 删除写 base 的 `attributeDefaults`；新增 `fixReachAttributes`（迁移旧值 + 补发属性包） |
| `data/l2tabs/l2tabs_config/attribute_entry/vanilla.json` | reach/attack_range 的显示用 intrinsic 4.5 / 3.0 |
| `l2tabs/init/data/AttributeConfigGen.java` | datagen 源同步 intrinsic |
| `client/GLClientFabric.java` | `-Pglreach` 验证 harness |
| `build.gradle` | `glreach` 属性 |
