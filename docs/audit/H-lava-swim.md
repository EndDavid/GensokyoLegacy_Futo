# H. lava-swim 行为级实现（B 项）

> 任务：task-8 / `docs/08-remaining-work-plan.md` §2。日期：2026-12-01。
> 写范围：`util/LavaSwimHelper.java`、`mixin/{EntityMixin,LocalPlayerMixin,LivingEntityMixin}.java`、
> `client/dev/LavaSwimHarness.java`、本报告。未改 `GLClientFabric.java` / `build.gradle` /
> `gensokyolegacy.mixins.json`（无新 mixin 文件，json 不需要动）。
> 目标：在 Fabric 上以**行为级**方式复刻 Forge `canSwimInFluidType(LAVA_TYPE)` 的玩法语义：
> 带 `GLEffects.LAVA_AFFINITY` 或 `FIRE_RESISTANCE` 的生物（重点玩家、顺带 LivingEntity）能在岩浆里
> "游"（泳姿 + 跳跃上浮 + 下潜 + 冲刺游泳）；无效果/不在岩浆时行为与移植前**逐字节不变**。

## 0. 一页结论

| 项 | 结果 |
|---|---|
| Forge 补丁点定位 | 已用本机 `forge-1.20.1-47.4.10-client.jar` / `-universal.jar` + vineflower 1.10.1 反编译核实：`IForgeEntity#canSwimInFluidType` = `FluidType#canSwim(entity)`；`IForgeEntity#canStartSwimming` = 眼没入可游泳流体；`Entity#updateSwimming` 两分支、`Entity#isVisuallyCrawling`、`LocalPlayer#aiStep` 4 处 `isInWater`、`LivingEntity#aiStep` 的 `jumpInLiquid→jumpInFluid`、`IForgeLivingEntity#sinkInFluid` 均确认 |
| **关键发现** | Forge 的 `canSwimInFluidType(LAVA)` **不提供浮力**（`LivingEntity#travel` 的岩浆分支没被 Forge 改，水分支还专门排除 `LAVA_TYPE`）。它只改变四件事：①`isSwimming`/泳姿 ②按住跳的上浮冲量 ③潜行下潜冲量 ④冲刺/泳态不被清。**静止在岩浆里仍会下沉**（`docs/08` §2.3 里"y 保持在水面 ±0.1"是当时的猜测，不符合 Forge 参照行为，见 §1.3） |
| 实现 | 1 个 helper + 3 个既有 mixin 追加钩子（复用现注册，无新 mixin 文件）+ 1 个 dev harness |
| 行为规格 | §1（三组：none / affinity / fireres；四阶段：静止 / 按跳 / 潜行 / 前进+冲刺） |
| 验收 harness | §3：`-Dgl.lavaswim=none\|affinity\|fireres`，100 tick 单行日志 + 截图 + `client.stop()` |
| 自检 | 5 个改动文件在 `javac --release 17 -proc:none` 下零错误（全量源码 javac 自检的其余 121 个错误全部来自 REI/Iris/FD 等可选依赖不在旧 classpath 里，与本次改动无关）。**未运行 gradle、未启动客户端** → mixin refmap/目标匹配与实机行为需 Lead 编译+跑 harness 确认 |
| Lead 接线 | 一行 `LavaSwimHarness.register();` + `build.gradle` 一个 `-Pgllavaswim` 映射（§5） |
| 已知偏差 | §4.2：未复刻 Forge 的"可游泳流体表层取消冲刺"分支；未扩展 `DamageClampEntity.canSwimInFluidType`（isEffectImmune 的妖怪） |

## 1. 行为规格（Forge 参照）

### 1.1 Forge 到底改了什么（反编译证据）

反编译来源（本机、离线）：
`D:/MCHMCL/.minecraft/libraries/net/minecraftforge/forge/1.20.1-47.4.10/forge-1.20.1-47.4.10-client.jar`
与 `...-universal.jar`，vineflower `1.10.1`；移植版目标方法用 Loom 的 Mojang 命名
`minecraft-merged-f9a610dde1-…jar` 反编译核对。

| Forge 位置 | Forge 行为 | 移植版对应实现 |
|---|---|---|
| `IForgeEntity#canSwimInFluidType(FluidType)` | `return type.canSwim(entity)`；上游 `LocalPlayerMixin` 再包成 `type == LAVA_TYPE && LavaEffectsHelper.canLavaSwim(instance)` | `LavaEffectsHelper.canLavaSwim` 已存在，`LavaSwimHelper.canLavaSwim` 直接委托 |
| `IForgeEntity#canStartSwimming()` | `!getEyeInFluidType().isAir() && canSwimInFluidType(getEyeInFluidType())`，即"眼睛没入可游泳流体" | `LavaSwimHelper.canStartSwimmingInLava`：`isInLava() && isEyeInFluid(LAVA) && canLavaSwim`（水由 vanilla `isUnderWater()` 覆盖，不改） |
| `Entity#updateSwimming` | `if (isSwimming()) setSwimming(isSprinting() && (isInWater() \|\| isInFluidType(canSwim)) && !isPassenger());`<br>`else setSwimming(isSprinting() && (isUnderWater() \|\| canStartSwimming()) && !isPassenger());` | `EntityMixin` `@Inject(HEAD, cancellable)`，仅当 `swimsInLava` 时复刻（见 §2.2） |
| `Entity#isVisuallyCrawling` | `isVisuallySwimming() && !isInWater() && !isInFluidType(canSwim)` | `EntityMixin` `@Inject(HEAD)`：岩浆+可游泳时返回 `false` |
| `LocalPlayer#aiStep` | 4 处 `isInWater()` 判定被扩展为 `isInWater() \|\| isInFluidType(canSwim)`：①冲刺启动 ②水面冲刺取消 ③泳态下"不在水里→停止冲刺" ④`shiftKeyDown` 判断；并把 `goDownInWater()` 换成 `sinkInFluid(水/流体)` | `LocalPlayerMixin`：删掉原来的死钩（`require=0` 的 `canSwimInFluidType` `@WrapOperation`，Fabric 上永远匹配不到）；按字节码序号包 ③、④两处 `isInWater`，并包 `goDownInWater()`（§2.3）。①/②有意不复刻，见 §4.2 |
| `LivingEntity#aiStep` | `jumpInLiquid(FluidTags.LAVA)` / `(WATER)` 被换成 `jumpInFluid(fluidType)`；`IForgeLivingEntity#jumpInFluid` = `delta.y += 0.04 * SWIM_SPEED`；`sinkInFluid` = `-0.04 * SWIM_SPEED` | `LivingEntityMixin`：`@WrapOperation` 包 `aiStep` 的两处 `jumpInLiquid(TagKey)`，LAVA 分支走 `LavaSwimHelper.jumpInLava`（= 0.04·SWIM_SPEED，再乘上游岩浆倍率），WATER 原样；既有 `jumpInFluid`/`sinkInFluid` 方法改为委托 helper |
| 上游额外倍率 | `LavaEffectsHelper.lavaSwim(le, v)`：仅 `LAVA_AFFINITY` 把 v ×2（跳跃、下潜、`travel` 水平 `moveRelative` 都乘） | 直接复用；`travel` 的 `moveRelative` 倍率钩子是移植版既有的，未改 |
| `LivingEntity#travel` 岩浆分支 | **Forge 没改**（水分支条件显式排除 `LAVA_TYPE`，岩浆仍走 vanilla 岩浆物理：`delta *= 0.5` + `-gravity/4`） | 不动 |

### 1.2 三组的行为规格（harness 断言口径）

场景：7 格深岩浆池（见 §3），玩家 creative（免岩浆伤害，避免基线组 5 tick 内被烧死），
输入由 key mapping 驱动。`affinity = LAVA_AFFINITY`，`fireres = FIRE_RESISTANCE`
（`LavaEffectsHelper.canLavaSwim` 两者都算"能游"；但只有 affinity 有 ×2 速度倍率）。

四阶段（每 tick 位置增量，由 vanilla 岩浆分支 `delta' = 0.5·delta − 0.02` 推导）：

| 阶段（tick） | none（基线） | affinity | fireres |
|---|---|---|---|
| **静止 20t**（无输入） | 下沉 ≈ −0.04/tick，总 Δy ≈ **−0.8** | **与 none 完全相同**（`canSwimInFluidType` 不加浮力；不做冲刺/跳跃就没有泳态） | 与 none 相同 |
| **按跳 20t** | vanilla `jumpInLiquid(LAVA)` +0.04 → **+0.04/tick**，总 Δy ≈ **+0.8** | `jumpInFluid(LAVA)=0.04·SWIM_SPEED×2=0.08` → **+0.12/tick**，总 Δy ≈ **+2.4** | +0.04（不乘倍率）→ 与 none 相同 +0.8 |
| **潜行 15t** | 岩浆里没有 `goDownInWater` → 仅重力 **−0.04/tick**，总 Δy ≈ **−0.6** | `sinkInFluid(LAVA)=−0.08` → **−0.20/tick**，总 Δy ≈ **−3.0** | −0.04 → **−0.12/tick**，总 Δy ≈ **−1.8** |
| **前进+冲刺 45t** | 永不进入泳态（`isSwimming=false`，`isVisuallySwimming=false`，pose ≠ SWIMMING）；继续 −0.04/tick | 眼没入岩浆且冲刺 → `isSwimming=true`（≈40+ tick）、`isVisuallySwimming=true`、pose=SWIMMING；竖直速度被 `Player#travel` 泳态竖直控制拉向视线方向 → ≈ **−0.035/tick** | 同 affinity（泳态成立，但水平/跳跃/下潜速度不 ×2） |

一句话规格：

1. **无效果**：岩浆里行为与移植前完全一致（不能进泳态、不能潜行下潜、跳跃速度仍是 vanilla 常量 0.04）。
2. **抗火**：能"游"——眼没入岩浆+冲刺进入泳态（pose SWIMMING、`isSwimming`/`isVisuallySwimming` 为 true），
   跳跃/下潜冲量按 `0.04·SWIM_SPEED`（默认 = vanilla 数值），但**没有** ×2 倍率。
3. **LAVA_AFFINITY**：在抗火能力之上再把跳跃、下潜、岩浆水平移动速度 ×2（上游 helper 的既有语义），
   因此按住跳的实际上浮速度约为 none 的 3 倍（0.12/tick vs 0.04/tick）。
4. **浮力**：Forge 不提供。想要停在岩浆表面就是"按住跳"，与 Forge 一致；静止会缓慢下沉直到池底。
5. **不在岩浆 / 没有效果**：全部走原版逻辑（水泳、冲刺、下潜、`travel` 均不变）。

### 1.3 与 `docs/08-remaining-work-plan.md` §2.3 笔误的差异（重要）

`docs/08` §2.3 写的是"开启 LAVA_AFFINITY：同一位置 → y 保持在水面 ±0.1"。反编译显示
Forge 的 `LivingEntity#travel` 岩浆分支没有接受 `canSwimInFluidType`，也没有把岩浆映射到水泳分支
（水分支条件显式 `&& fluidState.getFluidType() != ForgeMod.LAVA_TYPE.get()`），所以
**Forge 玩家静止在深岩浆里同样下沉**。本实现按 Forge 参照行为落，spec 以本报告 §1.2 为准；
"水面 ±0.1 静止"若确实要，应作为**额外产品改动**（例如给 affinity 岩浆内加浮力/减重力），不属于
`canSwimInFluidType` 语义，未实现（避免把"近似上游"变成"自行发明物理"）。

## 2. 实现

### 2.1 文件清单

| 文件 | 类型 | 说明 |
|---|---|---|
| `src/main/java/dev/xkmc/gensokyolegacy/util/LavaSwimHelper.java` | 新增 | 岩浆游泳语义集中点：`canLavaSwim` / `swimsInLava` / `canStartSwimmingInLava` / `jumpInLava` / `sinkInLava`（冲量 = `0.04F·SWIM_SPEED`，再经 `LavaEffectsHelper.lavaSwim` 倍率） |
| `src/main/java/dev/xkmc/gensokyolegacy/mixin/EntityMixin.java` | 修改 | 追加 `updateSwimming`、`isVisuallyCrawling` 两个 HEAD 注入；`setRemoved` / `changeDimension` 钩子原样保留 |
| `src/main/java/dev/xkmc/gensokyolegacy/mixin/LocalPlayerMixin.java` | 修改 | **删除**死钩（`canSwimInFluidType` `require=0` `@WrapOperation` 及其 `ForgeMod`/`FluidType` import）；追加 `aiStep` 的 3 个 `@WrapOperation`；`sendPosition` 附身钩子原样保留 |
| `src/main/java/dev/xkmc/gensokyolegacy/mixin/LivingEntityMixin.java` | 修改 | 追加 `aiStep` 的 `jumpInLiquid(TagKey)` `@WrapOperation`；`jumpInFluid`/`sinkInFluid` 的 LAVA 分支改为委托 helper（水分支公式不变）；其余事件/loot/travel 钩子原样保留 |
| `src/main/java/dev/xkmc/gensokyolegacy/client/dev/LavaSwimHarness.java` | 新增 | dev harness，`public static void register()`；见 §3 |
| `docs/audit/H-lava-swim.md` | 新增 | 本报告 |

`gensokyolegacy.mixins.json` **不需要改**（三个 mixin 类都已在 `mixins` / `client` 列表里）。

### 2.2 mixin 注入点（method + descriptor + at）

| # | 目标 | 描述符 | 注入 | 语义 |
|---|---|---|---|---|
| 1 | `Entity#updateSwimming` | `()V` | `@Inject(at=@At("HEAD"), cancellable=true)` | 仅 `swimsInLava(le)`（岩浆 + `canLavaSwim`）时复刻 Forge 的两分支并 `ci.cancel()`；否则 vanilla |
| 2 | `Entity#isVisuallyCrawling` | `()Z` | `@Inject(at=@At("HEAD"), cancellable=true)` | 岩浆+可游泳 → `false`（Forge 同一补丁点） |
| 3 | `LocalPlayer#aiStep` | `()V` | `@WrapOperation(at=@At(value="INVOKE", target="Lnet/minecraft/client/player/LocalPlayer;isInWater()Z", ordinal=2))` | `isInWater() \|\| swimsInLava`；让 `if (isSwimming())` 里的 `!isInWater()` 不再清掉岩浆泳态的冲刺 |
| 4 | `LocalPlayer#aiStep` | `()V` | `@WrapOperation(... target="...LocalPlayer;isInWater()Z", ordinal=3)` | `isInWater() \|\| swimsInLava`；让 shift 下沉判定在岩浆里成立 |
| 5 | `LocalPlayer#aiStep` | `()V` | `@WrapOperation(at=@At(value="INVOKE", target="Lnet/minecraft/client/player/LocalPlayer;goDownInWater()V"))` | 岩浆里改调 `LavaSwimHelper.sinkInLava`（Forge `sinkInFluid(LAVA)`），水里原样 |
| 6 | `LivingEntity#aiStep` | `()V` | `@WrapOperation(at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/LivingEntity;jumpInLiquid(Lnet/minecraft/tags/TagKey;)V"))` | LAVA 的调用点改走 `jumpInLava`（`0.04·SWIM_SPEED` + 上游倍率），WATER 调用点 `original.call` 不变（两个调用点共用此 target，handler 里按 `TagKey` 分流） |

**字节码核对（Loom Mojang 命名 `minecraft-merged`，`javap -p -c -v`）**：

- `LocalPlayer#aiStep()V` 内 `isInWater()Z` 共 4 处，字节码 offset 依次 **484 / 574 / 624 / 883**；
  ordinal 2 = offset 624（`if (this.isSprinting())` 内 `|| !isInWater()`），
  ordinal 3 = offset 883（`if (isInWater() && input.shiftKeyDown && isAffectedByFluids())`）；
  `goDownInWater()V` offset 907。常量池 owner 是 `LocalPlayer`（`#1151 = Methodref #2.#1150 // LocalPlayer.isInWater:()Z`，
  javac 对 `this.` 继承方法用接收者静态类型做 owner），所以 target 必须写 `LocalPlayer;` 而不是 `Entity;`。
- `LivingEntity#aiStep()V` 内 `jumpInLiquid(TagKey)V` 两处：offset **554（LAVA）/ 586（WATER）**，
  常量池 owner 是 `LivingEntity`。
- `Entity#updateSwimming()V`、`Entity#isVisuallyCrawling()Z` 在 vanilla/Forge 反编译中同名同描述符；
  `Player#updateSwimming` 的 override 仅在飞行时短路，否则 `super.updateSwimming()`（Forge 相同），所以
  注入 `Entity` 即可覆盖玩家/生物。
- 未新增任何 mixin 文件 → **json 不动**。

### 2.3 关键实现细节 / 为什么这样写

1. **为什么只包 `isInWater` 两处（ordinal 2/3），不包 ordinal 0/1**：
   - ordinal 2 是"泳态下不在水里就取消冲刺"，**必须**改：不改的话岩浆泳态每 tick 被 `setSprinting(false)`，
     下一 tick `updateSwimming` 立刻清掉泳态，泳姿根本不会持续。
   - ordinal 3 是 shift 下潜判定，**必须**改，否则岩浆里 `goDownInWater` 永远不会被调用。
   - ordinal 0（冲刺启动）在岩浆里 vanilla 条件 `!isInWater()` 本来就为 true，不需要改。
   - ordinal 1（水面冲刺取消）Forge 有补丁（`bl9` 追加"在可游泳流体里且不能开始游泳 → 取消冲刺"），
     本实现**有意**不复刻：它会让"有 affinity 但眼睛还在岩浆表面之上"的玩家被剥夺冲刺，属于限制而非增益；
     不复刻的后果是"有 affinity 时岩浆表层仍可冲刺"（比 Forge 宽松，无效果玩家不受影响），见 §4.2。
2. **`Entity#updateSwimming` 为什么可以整体 cancel**：只有"在岩浆里 + 可游泳"才进 cancel 分支，
   此时 Forge 的判定退化为 `isSprinting() && !isPassenger()`（已泳态）或
   `isSprinting() && canStartSwimmingInLava && !isPassenger()`（起泳），与实现一致；其余情况走 vanilla。
3. **`jumpInLiquid` 的 WATER 调用点**：`jumpInLava` 只对 `tag == FluidTags.LAVA` 生效，水仍 `original.call`，
   保证水泳的跳跃数值不变（Forge 水用 `0.04·SWIM_SPEED`，SWIM_SPEED base=1，数值相同；本实现不改水，
   避免把 `SWIM_SPEED` 属性的行为差异带进水泳）。
4. **无效果就是恒等变换**：`swimsInLava`/`canLavaSwim` 都要求效果存在；`jumpInLava` 对无 affinity 者
   也等于 vanilla 的 `0.04`（`SWIM_SPEED` 无 modifier 时 1.0）。所以"是否在岩浆"和"是否有/无效果"两个维度
   的 8 种组合里，无效果/不在岩浆的 7 种都与移植前一致。

## 3. 验收 harness

### 3.1 接线（Lead，一行 + 一个 gradle 属性）

`GLClientFabric.onInitializeClient()` 里加一行（建议放在 `SeparateTransformsModelLoader.register();`
后面，位置无要求）：

```java
dev.xkmc.gensokyolegacy.client.dev.LavaSwimHarness.register();
```

`build.gradle` 的 `runs.client` 块里加（与其它 `-Pgl*` 同款）：

```gradle
if (project.hasProperty('gllavaswim')) {
    vmArg "-Dgl.lavaswim=${project.property('gllavaswim')}"
}
```

三种跑法（都要带一个可 quickplay 的 dev 世界）：

```bash
./gradlew runClient -Pquickplay="<dev-world>" -Pgllavaswim=none
./gradlew runClient -Pquickplay="<dev-world>" -Pgllavaswim=affinity
./gradlew runClient -Pquickplay="<dev-world>" -Pgllavaswim=fireres
```

> ⚠️ harness 会在玩家位置**永久改造地形**：清出 13×13、7 格深的岩浆池（含石墙/石底）。
> 请用一次性 dev 世界跑；不要用正式存档。

### 3.2 harness 时间线（客户端 tick）

| tick | 动作 |
|---:|---|
| 20 | 服务端：建 13×13 岩浆池（石底 `y-2`、岩浆 `y-1..y+5`、上方空气、edging 石墙），`GameType.CREATIVE`、关飞行、清效果、满血、清火，传送到池中心 `y+2.5`（脚），yaw/pitch 0 |
| 24 | 服务端：按组给效果：`none`=无，`affinity`=`GLEffects.LAVA_AFFINITY` 60s，`fireres`=`MobEffects.FIRE_RESISTANCE` 60s |
| 28 | 清空 key mapping |
| 30–129 | **记录 100 tick**：每 tick 采样 `y / deltaMovement.y / isSwimming / isVisuallySwimming / isInLava` |
| 30–49 | 阶段 A 静止（无输入） |
| 50–69 | 阶段 B `keyJump` 按下 |
| 70–84 | 阶段 C `keyJump` 松开、`keyShift` 按下 |
| 85–129 | 阶段 D `keyShift` 松开、`keyUp`+`keySprint` 按下 |
| 110 | 截图（泳态中，第一人称；affinity 的岩浆视力 fog 桥也会体现） |
| 130 | 清空 key mapping，输出**单行 summary 日志** |
| 145 | `client.stop()` |

参数校验：`-Dgl.lavaswim` 未设置或值不是 `none|affinity|fireres` 时 `register()` 直接返回
（不注册 tick 回调），正常客户端/专服完全无影响。

### 3.3 日志格式与期望

每次运行会依次出现（`grep lavaswim`）：

```
lavaswim: harness armed, group=affinity
lavaswim: player placed at BlockPos{x=…, y=…, z=…} in a lava basin (group=affinity)
lavaswim: effect applied for group=affinity
lavaswim: screenshot captured for group=affinity
lavaswim: group=affinity recorded=100 phaseLen=20/20/15/45 inLava=100 y0=… yEnd=… yMin=… yMax=… static(yEnd-y0=…, dyAvg=…) jump(yEnd-y0=…, dyAvg=…) sneak(yEnd-y0=…, dyAvg=…) swim(yEnd-y0=…, dyAvg=…) isSwimming=… isVisuallySwimming=… firstSwimTick=… pose=SWIMMING hasAffinity=true hasFireRes=false helperSwims=true y=[100 个 y 值]
```

**三组对照期望**（数值见 §1.2，允许 ±0.1 级误差；`inLava` 应恒为 100）：

| 字段 | none | affinity | fireres |
|---|---|---|---|
| `hasAffinity` / `hasFireRes` | false / false | **true** / false | false / **true** |
| `helperSwims`（tick 130 时的 `LavaSwimHelper.swimsInLava`） | false（无效果永远 false） | true（仍在岩浆里） | true（仍在岩浆里） |
| `static(yEnd-y0)` | ≈ −0.8 | ≈ −0.8 | ≈ −0.8 |
| `jump(yEnd-y0)` | ≈ +0.8 | **≈ +2.4** | ≈ +0.8 |
| `sneak(yEnd-y0)` | ≈ −0.6 | **≈ −3.0** | **≈ −1.8** |
| `swim(yEnd-y0)` | ≈ −1.8 | ≈ −1.6（下沉变慢） | ≈ −1.6 |
| `isSwimming`（100 tick 内） | **0** | **≈ 40–45** | **≈ 40–45** |
| `isVisuallySwimming` | 0 | ≈ `isSwimming`（可能少 1 tick） | 同 affinity |
| `firstSwimTick` | −1 | ≈ 56–58 | ≈ 56–58 |
| `pose`（tick 130） | STANDING/CROUCHING/… | **SWIMMING**（若在底上可能被 pose 更新回 STANDING，以 `isSwimming` 为准） | SWIMMING |

截图：`run/screenshots/` 下默认命名的 png（运行结束时间戳），affinity 组应能看出岩浆内视野更清楚
（`FogRendererMixin` → `LAVA_AFFINITY` 岩浆视力桥），none 组是浓岩浆雾。截图文件名/内容不是断言项。

### 3.4 断言实现注意（harness 里已处理）

- 用 `Options.keyJump/keyShift/keyUp/keySprint#setDown(boolean)` 驱动：`KeyboardInput#tick` 每 tick 从
  key mapping 重算 `LocalPlayer#input`，直接改 `input.jumping` 会被覆盖，`setDown` 才是等效输入。
- 玩家一律 `CREATIVE`：基线组在生存下会被岩浆烧死，100 tick 采样不可能完成；creative 不改岩浆物理
  （飞行保持关闭，`Player#updateSwimming` 的飞行短路不会触发）。
- 池子四周有石墙、池深 7 格、开局脚在 `baseY+2.5`：保证眼没入岩浆（泳态判定需要）、
  阶段 D 前进不会游出池子、阶段 B 上浮 2.4 格也不会破出岩浆表面。
- 日志只在 tick 130 打一行（100 个 y 值以 `y=[…]` 附在同一行）；若 `client.player` 提前消失会打
  `lavaswim: harness aborted: …` 并 `client.stop()`。

## 4. 已知风险 / 未验证点

### 4.1 风险（需要 Lead 编译/实机确认）

1. **未运行 gradle / 未启动客户端**（分工约定）：mixin 目标匹配、`@WrapOperation` ordinal、refmap
   生成都只在运行时才算真正验证。若 ordinal 漂移，`mixins.json` 的 `injectors.defaultRequire=1` 会让
   启动直接报注入失败——把 `InvalidInjectionException` / `WrapOperation` target 日志回灌给我即可
   （备选实现：改 `@ModifyExpressionValue` 或把 ordinal 换成 `@At("INVOKE", …)` + `@Local` 上下文，
   代码里已有注释说明每处 ordinal 的含义）。
2. **ordinal 的脆弱性**：`LocalPlayer#aiStep` 的 4 处 `isInWater` 顺序是当前 vanilla 字节码顺序；
   PortingLib（entity 模块只注入 `LocalPlayer#hurt`）、Fabric API 目前都不改 `aiStep`，但没有逐一排查
   全部依赖 mod 的 mixin。若某个 mod 在 `aiStep` 里新增 `isInWater()` 调用并插在 ordinal 2/3 之前，
   ordinal 会错位（行为错而不是崩溃）。実机跑 harness 的三组数值能直接暴露错位。
3. **运行时行为未验证**：泳姿会改变玩家 hitbox（0.6 高）与 eye height，可能与床/附身/相机等既有钩子
   交互（现有钩子按 pose 判定的地方：附身 `HeadPossession`、`sendPosition`）。只在"岩浆+效果+冲刺+眼没入"
   时触发，理论影响面很小，但需实机体验一次岩浆游泳。
4. **客户端/服务端泳态一致性**：效果与冲刺状态都同步（`MobEffectInstance` / `ServerboundPlayerCommandPacket`），
   两端跑同一套 `updateSwimming` 逻辑，理论上一致；未实机验证是否出现拉回/卡顿。
5. **属性依赖**：`jumpInLava` 用 PortingLib 的 `SWIM_SPEED` 属性（`ForgeMod.SWIM_SPEED` shim 已存在、现有
   mixin 已在用）。若别的 mod 改这个属性，岩浆跳跃/下潜速度会跟着变（Forge 同语义）。
6. **`LavaEffectsHelper.canLavaSwim` 只看 LAVA_AFFINITY / FIRE_RESISTANCE**：上游 `DamageClampEntity`
   还 override 了 `canSwimInFluidType`（`return isEffectImmune()`，即 `effectImmune` 的妖怪在 Forge 里能游
   任意流体）。本实现**未**把这一类实体算进"能游岩浆"——任务验收口径只要求效果/抗火；若 Lead 认为妖怪
   也应能在岩浆里游，加一行 `le instanceof DamageClampEntity e && e.canSwimInFluidType(ForgeMod.LAVA_TYPE.get())`
   到 `LavaSwimHelper.canLavaSwim` 即可（会改变妖怪 gameplay，建议单独评估）。
7. **`-Dgl.lavaswim` 需要 Lead 在 `build.gradle` 加 `-Pgllavaswim` 映射**（§3.1），否则 vmArg 传不进
   dev client；harness 本身对属性缺失是安静 no-op。

### 4.2 有意的偏离（与 Forge 不完全一致，已评估）

| 偏离 | 详情 | 影响 |
|---|---|---|
| 未复刻 `bl9`（可游泳流体表层取消冲刺） | Forge 在"在可游泳流体里但眼睛未没入"时取消冲刺（`LocalPlayer#aiStep` 的 sprint-stop 分支追加项） | 有 affinity/fireres 的玩家在岩浆表层仍可冲刺：比 Forge **更宽松**，无效果玩家完全不受影响 |
| 未复刻通用流体高度系统 | 没有 `getMaxHeightFluidType` / `isInFluidType(任意流体)` / `FluidType#canSwim` 通用语义，只覆盖岩浆 | 与任务"行为级而非 Forge 流体 API"的约定一致；其它 mod 自定义流体不获得游泳能力 |
| 水泳未接 `SWIM_SPEED`/`jumpInFluid` | 水的 `jumpInLiquid(WATER)` 保持 vanilla 常量 | 水泳行为与移植前逐字节一致（回归安全优先）；Forge 里水用 `0.04·SWIM_SPEED`，base=1 时数值相同 |
| 岩浆无浮力 | Forge 亦无（§1.3） | 静止会沉底，属正确参照行为 |

## 5. Lead 待办（接线 + 验证）

1. 新增一行（`GLClientFabric.onInitializeClient()` 内）：
   ```java
   dev.xkmc.gensokyolegacy.client.dev.LavaSwimHarness.register();
   ```
2. `build.gradle` `runs.client` 块加：
   ```gradle
   if (project.hasProperty('gllavaswim')) {
       vmArg "-Dgl.lavaswim=${project.property('gllavaswim')}"
   }
   ```
3. 编译（Lead 统一）：`./gradlew build` 或 `./gradlew compileJava`；重点看 5 个文件 + 三个 mixin 的
   refmap 生成有没有报 `InvalidInjectionException` / `require` 失败。
4. 跑三组 harness（一次性 dev 世界）：
   ```bash
   ./gradlew runClient -Pquickplay="<dev-world>" -Pgllavaswim=none
   ./gradlew runClient -Pquickplay="<dev-world>" -Pgllavaswim=affinity
   ./gradlew runClient -Pquickplay="<dev-world>" -Pgllavaswim=fireres
   ```
   验收：日志 `lavaswim:` 行三组齐全，`recorded=100`、`inLava=100`；§3.3 表格各字段对得上
   （尤其 `none: isSwimming=0`，`affinity/fireres: isSwimming≥40`，`affinity: jump≈+2.4 / sneak≈−3.0`
   明显大于 `fireres: +0.8 / −1.8`），截图落盘。
5. 回归（不需要 `-Pgllavaswim`）：普通 `runClient` 进世界游一次水、潜行、冲刺，确认水泳/岩浆
   无效果行为不变；另可跑一个既有 harness（如 `-Pglglassestest`）确认 mixin 列表未受影响。
6. 若 harness 三组数值异常，按 §4.1 把 `lavaswim:` 日志行 + 启动期 mixin 报错贴回 task-8。
