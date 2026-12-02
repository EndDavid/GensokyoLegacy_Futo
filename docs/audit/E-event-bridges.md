# E. 事件桥补齐（D 报告 §4 的 13 个真缺口 + Explosion 半缺口 + 审计盲区 + gravity）

> 产出任务：task-5。写范围：`dev/xkmc/gensokyolegacy/event/**`、`dev/xkmc/gensokyolegacy/mixin/**`、
> `resources/gensokyolegacy.mixins.json`、`net/minecraftforge/event/**`。
> **本文所有目标方法签名均以本仓库 Loom 命名（Mojang 官方映射）的 `minecraft-merged` jar 反编译结果核对**；
> 本次未运行 gradle（按分工由 Lead 统一编译/冒烟），因此"编译通过"不在本报告结论内，见 §6。

## 0. 一页结论

| 项 | 数量 |
|---|---:|
| 真缺口事件已投递 | 13 / 13 |
| 半缺口 ExplosionEvent.Detonate | 已补（affected 填充 + 原版爆炸路径投递） |
| 审计盲区 `BlockEvent.BreakEvent` 常规挖掘 | 已补 |
| gravity 钩子 | 改为 `ENTITY_GRAVITY` ADDITION modifier，随 tick 维护 |
| lava-swim | **deferred**（见 §5） |
| 新增 common mixin | 4（BlockItem / Explosion / ServerLevel / ServerPlayerGameMode） |
| 新增 client mixin | 5（AbstractClientPlayer / FogRenderer / Minecraft / MouseHandler / ScreenEffectRenderer） |
| 修改既有 mixin | 3（LivingEntity / Entity / ItemInHandRenderer） |
| 新增 event 桥（无注册、仅被 mixin 调用） | 2（CommonEventBridges / ClientEventBridges） |

实现方式统一为"**mixin 只当观察点，事件构造/投递集中在 `event/*EventBridges`**"，且**不做任何
Fabric callback 注册**——注册点所在的 `init/GensokyoLegacy.java`、`init/SubscriberRegistry.java` 不在写范围，
mixin 方案同时保证专用服务器只加载 common 段，客户端事件全部走 `client` 段。

## 1. 服务端向（common mixin）

| 事件 | 触发点 / mixin 位置 | 期望监听器 | 风险 / 未验证 |
|---|---|---|---|
| `LivingEntityUseItemEvent.Start` | `LivingEntity#startUsingItem(InteractionHand)` HEAD，`cancellable`；`mixin/LivingEntityMixin.java` → `CommonEventBridges.postUseItemStart` | `StunEventHandlers.onUseItemStart`（HIGHEST，cancel 禁物品） | 触发点与 Forge 相同；镜像了 vanilla 的 `stack.isEmpty() \|\| isUsingItem()` 前置守卫。**未验证**：监听器改 `setDuration` 不会改变充能时长（vanilla 直接读 `ItemStack#getUseDuration`；当前无监听器改时长） |
| `LivingEntityUseItemEvent.Tick` | `LivingEntity#updateUsingItem(ItemStack)` HEAD，`cancellable`；改 `@Shadow protected int useItemRemaining` | `StunEventHandlers.onUseItemTick`（cancel 停止使用）、`MobEffectEventHandlers.onUseTick`（FOODIE duration-1 加速进食） | cancel 时调 `stopUsingItem()` 后 `ci.cancel()`，对齐 Forge 取消语义。`useItemRemaining` 为 `@Shadow` 字段，若 Mixin AP/refmap 出问题请优先看这条 |
| `LivingEvent.LivingJumpEvent` | `LivingEntity#jumpFromGround()` **RETURN**；`LivingEntityMixin` → `postJump` | `StunEventHandlers.onJump`（HIGHEST，把 deltaMovement.y 清零） | **有意偏离 Forge 的 HEAD 位置**：监听器靠"读到事件后改速度"禁跳，HEAD 投递会被 vanilla 随后写入的跳跃冲量覆盖。若要求严格对齐 Forge 位置需同时改监听器，**未验证**（冒烟时建议测 stun 下跳跃） |
| `LivingEvent.LivingTickEvent` | `LivingEntity#tick()` HEAD；`LivingEntityMixin` → `postLivingTick` | `MiscEventHandlers.onLivingTick`（猫铃铛：骑乘玩家俯仰 < -45° 时下马） | 与 Forge 的 HEAD 一致；`Player#tick` 会 `super.tick()`，玩家也覆盖 |
| `EntityJoinLevelEvent` | `ServerLevel#addEntity(Entity)`（private）HEAD，`cancellable`；`mixin/ServerLevelMixin.java` → `postEntityJoin` | `DollEventHandlers.onEntityJoinLevel`（娃娃 `onJoinLevelCheck` 配对检查）、`l2damagetracker AttackEventHandler.onEntityJoin`（弓箭暴击/强度加成） | 覆盖 `addFreshEntity`/`addWithUUID`/`addDuringTeleport`/乘客 add。**未验证/已知缺口**：`loadedFromDisk` 恒为 `false`（chunk 恢复路径未包）；客户端侧不投递（现有监听器均服务端生效，Doll 侧自带 `ServerLevel` 判断） |
| `BlockEvent.EntityPlaceEvent` | `BlockItem#place(BlockPlaceContext)` HEAD，`cancellable`；`mixin/BlockItemMixin.java` → `postPlace` | `StunEventHandlers.onPlaceBlock`（HIGHEST，cancel 禁放方块） | 所有 `BlockItem` 子类最终都走 `BlockItem#place`，覆盖门/床/双高方块。**已知字段偏差**：事件带"点击位置 + 将被替换的方块态（放置前）"，Forge 报的是放置后的 placement state；取消发生在放置前，禁放语义正确。非玩家上下文（发射器）不投递 |
| `BlockEvent.BreakEvent` | `ServerPlayerGameMode#destroyBlock(BlockPos)` HEAD，`cancellable`；`mixin/ServerPlayerGameModeMixin.java`（`@Shadow level`/`@Shadow @Final player`） | `StunEventHandlers.onBreakBlock`（HIGHEST，cancel 禁挖掘） | 补齐 D §4.3 审计盲区：此前全树只有 `AnchorHookEntity` 自己投递；锚路径走 `Level#destroyBlock`，不会与本钩子重复。**已知字段偏差**：`getExpToDrop/setExpToDrop` 未回灌 vanilla 掉落（无监听器使用） |
| `EntityTravelToDimensionEvent` | `Entity#changeDimension(ServerLevel)` HEAD，`cancellable`，cancel → `setReturnValue(null)`；`mixin/EntityMixin.java` → `postTravelToDimension` | `MiscEventHandlers.onTravelToDimension`（`IDimensionBoundEntity` 阻止跨维度） | 与 Forge 同点；`ServerPlayer#changeDimension` 有独立 override，不会进入此 inject，和 Forge "仅非玩家实体" 的契约一致。返回 null 是 vanilla "无传送门" 的既有语义 |

## 2. 客户端向（`client` 段 mixin，专用服务器不加载）

| 事件 | 触发点 / mixin 位置 | 期望监听器 | 风险 / 未验证 |
|---|---|---|---|
| `InputEvent.InteractionKeyMappingTriggered` | `Minecraft#startAttack()`（boolean）/ `#startUseItem()` HEAD，`cancellable`；`mixin/MinecraftMixin.java` → `postInteractionKey` | `GLClientEventHandlers.onInteractKey` → `HeadPossession.onInteract`（左键退出附身、右键头交互） | 取消整个 vanilla 方法，同时吞掉手臂 swing（等价 `setSwingHand(false)`）。Forge 在 use-item 循环里逐手投递；此处仅 `MAIN_HAND` 一次——现有监听器只判断"相机是否在头里"，语义等价。**未验证**：`startAttack` 已通过 hitResult/handsBusy 的早退情形也会投递（比 Forge 略早） |
| `InputEvent.MouseScrollingEvent` | `MouseHandler#onScroll(long,double,double)` HEAD，`cancellable`；`mixin/MouseHandlerMixin.java` → `postScroll` | `l2itemselector ClientGeneralEventHandler.scrollEvent`（滚轮切换） | 在 mixin 内按 vanilla 公式复算 scroll delta（`discreteMouseScroll` × `mouseWheelSensitivity`），与 Forge 投递值一致；cancel 吞掉滚动，避免物品栏/旁观飞行也响应。**未验证**：`onScroll` 为 private，目标名核对过 |
| `RenderHandEvent` | `ItemInHandRenderer#renderArmWithItem(...)` HEAD，`cancellable`；`mixin/ItemInHandRendererMixin.java` → `postRenderHand`（既有文件新增） | `GLClientEventHandlers.onRenderHand` → `HeadPossession.onRenderHand`（附身头视角隐藏手臂） | 按手投递，与 Forge 语义一致；与既有 Dowser 分裂手的 HEAD inject 共存（互不冲突） |
| `ViewportEvent.RenderFog` | `FogRenderer#setupFog(Camera,FogMode,F,Z,F)` RETURN；`mixin/FogRendererMixin.java` → `postRenderFog` | `GLClientEventHandlers.onFogSetup`（岩浆视力：LAVA 雾 far=24，cancel） | 1.20.1 的 setupFog 已经把值写进 `RenderSystem`，故在 RETURN 读取 `getShaderFogEnd()` 作为默认 far，cancel 时回写 `setShaderFogEnd(event.getFarPlaneDistance())`。**已知缺口**：shim 无 near plane（监听器不用）；FOG_SKY/FOG_TERRAIN 两次调用都会投递（监听器按 FogType 过滤）。**未验证**：需进岩浆实测 |
| `RenderBlockScreenEffectEvent` | `ScreenEffectRenderer#renderFire` / `#renderWater` HEAD，`cancellable`；`mixin/ScreenEffectRendererMixin.java` → `postBlockScreenEffect` | `GLClientEventHandlers.renderFireOverlay`（岩浆免疫屏蔽火焰 overlay） | FIRE/WATER 已投递（state 用 `Blocks.FIRE/WATER.defaultBlockState()`，与 Forge 一致）。**未验证/已知缺口**：`BLOCK` overlay（头埋进方块）未投递——vanilla 在 `renderTex` 处已丢失 block state；当前无监听器使用该类型 |
| `ComputeFovModifierEvent` | `AbstractClientPlayer#getFieldOfViewModifier()` RETURN，`cancellable`；`mixin/AbstractClientPlayerMixin.java` → `postFov` | `GLClientEventHandlers.onComputeFov`（锚蓄力 FOV） | 与 Forge 同点（Forge 也是在该方法的 RETURN 改返回值）；**未验证**：需锚蓄力实测 |

## 3. ExplosionEvent.Detonate 半缺口

| 项 | 内容 |
|---|---|
| 目标 | D §4.1 #6：(a) 仅 `BaseExplosion` 路径；(b) `Detonate.affected` 恒空 → `GeneralEventHandler.onDetonate` 的 `removeIf` 永远无效；(c) `onExplosionDetonate` 空实现 → 原版爆炸不投递 |
| 投递点 | `mixin/ExplosionMixin.java`：`@WrapOperation` 包 `Explosion#explode()` 里唯一的 `Level#getEntities(Entity,AABB)` 调用（字节码已核对，全类仅 1 处）。在"实体已收集、尚未伤害"的时点投递，正是 Forge 的位置 |
| affected 填充 | `net/minecraftforge/event/ForgeEventFactory.java#onExplosionDetonate`：服务端把 vanilla 列表拷进 `affected` → post → 清空原列表并按 `affected` 回填（cancel 则清空=不伤害）。`l2library GeneralEventHandler.onDetonate` 的 `removeIf(e -> !exp.hurtEntity(e))` 因此真正生效 |
| Start 补全 | 同一个 shim 增加 `ExplosionEvent.Start`，`onExplosionStart` 现在投递 `Start`（原来误投 `Detonate`）。`Start` 仅由 `l2library ExplosionHandler` 的自定义爆炸路径调用（无监听器，行为不变）；原版爆炸的 `Start` 未投递（D 报告未列为缺口） |
| 风险 | `explode()` 的 `Level#getEntities` 调用点是 MixinExtras `@WrapOperation`（require 默认 1），若 Lead 编译/启动报 target 不匹配，请把 `Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;` 的目标回灌给我。`entities` 列表来自 `Lists.newArrayList()`（可变更），已核对 |

## 4. gravity 钩子（重做）

| 项 | 内容 |
|---|---|
| 旧实现 | `LivingEntityMixin.gensokyoLegacy$gravity` 的 `WrapOperation(travel, AttributeInstance#getValue)` 目标在 1.20.1 不存在（require=0 静默失效），已删除 |
| 可行依据 | Porting Lib `porting_lib_attributes` 的 `LivingEntityMixin` 有 `port_lib$modifyGravity`（`@ModifyVariable(method="travel", at=STORE ordinal=0)`）：把 `travel` 里硬编码的 `0.08` 换成 `ENTITY_GRAVITY` 属性值（base 0.08，同步属性，已在 `ForgeMod` 映射） |
| 新实现 | `LivingEntityMixin` 在 `LivingEntity#tick()` HEAD 调 `CommonEventBridges.updateFloatingGravity`：有效重力 = `MixinHookHandlers.getGravity(entity, 0.08)`；差值写成**固定 UUID** 的 `ADDITION` transient modifier；无 FLOATING / 落地 / 潜行（即 `getGravity` 返回 0.08）时移除；同值不重加。**每 tick 不会泄漏 modifier**（固定 UUID 更新或移除，绝不累积） |
| 副作用 | 客户端也执行（FLOATING 是同步效果，两端算法一致 → 客户端移动预测正常）；modifier 随效果消失/落地在下一 tick 移除。属性 `ENTITY_GRAVITY` 是 syncable 的，阻尼项逐 tick 变化会让该属性进入 dirty 集合并产生属性同步包（正确性无影响；若在意带宽可对 amount 加 1e-3 级量化阈值） |
| 风险 | **未验证**（无运行）：建议冒烟项——FLOATING 空中悬浮高度、落地后立即恢复重力、潜行/取消效果后 modifier 数量为 0（可加临时日志或读 attribute modifiers 验证） |

## 5. lava-swim（deferred）

| 项 | 内容 |
|---|---|
| 现状 | `mixin/LocalPlayerMixin.gensokyolegacy$canSwim$lavaSwim` 以 `require=0` 包 `LocalPlayer#canSwimInFluidType(FluidType)`；该方法是 Forge 扩展接口方法，1.20.1 Fabric/Porting Lib 的 `LocalPlayer.aiStep` 没有此调用点 → **死钩子**（不会崩，也不会生效）。`LivingEntityMixin` 里 `jumpInFluid/sinkInFluid` 的 lava 覆盖仍在 |
| 决定 | **保留 require=0 钩子并在此登记 deferred**（删除会丢失"上游有该行为"的证据；保留无启动风险）。不硬造 Forge 流体物理：Porting Lib 的 `FluidType`/游泳逻辑与 Forge 的 `canSwimInFluidType` 补丁不是同一套调用链，硬塞需要改 Porting Lib/自己重写 `aiStep` 流体分支，超出事件桥任务范围且有移动回归风险 |
| 后续方案 | ① 若后续要恢复：在 Porting Lib 的 `FluidType` 扩展点或 `Entity#isInFluidType`/`canSwimInFluidType` 桥接层做一处统一判定（`ForgeMod.LAVA_TYPE` + `LavaEffectsHelper.canLavaSwim`），再决定是否改 `travel`；② 或确认上游岩浆游泳本就依赖 Forge 补丁，标为"平台差异，不恢复"。现在 `travel` 的 `moveRelative` lava 减速（`gensokyolegacy$travel$lavaSwim`）仍生效，只是"能在岩浆里游"这一项不生效 |

## 6. 未验证 / 需 Lead 编译与冒烟重点

1. **编译**：本次未运行 gradle（分工约定）。补充自检：用 `build/javac-args.txt` 的完整 classpath（+ `build/javac-out`）对本次新增/修改的 16 个 java 文件单独跑了一次 `javac -proc:none --release 17`（输出 `/tmp/glcheck`，不写 build 目录、不占用 gradle），**exit 0、零错误**——这只能证明语法/类型正确，不能证明 mixin 目标与 refmap（需 Lead 的 gradle 编译+启动）。mixin 目标方法签名均已用反编译 jar 核对。
2. **mixin 应用**：`ServerLevel#addEntity`（private）、`ServerPlayerGameMode#destroyBlock`、`BlockItem#place`、`Explosion#explode` 的 `WrapOperation`、`LivingEntity#updateUsingItem` + `@Shadow useItemRemaining` 是风险最高的 5 条；若 `defaultRequire:1` 报 "target not found"，优先看它们。
3. **功能冒烟建议**（对应上游行为）：
   - STUN：禁攻击（已有）/禁跳（本次，`LivingJumpEvent`）/禁物品（Start/Tick）/禁放方块（EntityPlace）/禁挖掘（BreakEvent）/禁交互（已有）；
   - FOODIE：进食速度（UseItem.Tick duration-1）；
   - 猫铃铛：骑乘时抬头下马（LivingTick）；
   - 娃娃：`addFreshEntity` 后 `onJoinLevelCheck` 触发；弓箭：`EntityJoinLevel` 加成；
   - `IDimensionBoundEntity`：进传送门被阻止（`EntityTravelToDimension` cancel → changeDimension 返回 null）；
   - 附身头：`startAttack` 退出、`startUseItem` 头交互、第一人称手臂隐藏；
   - l2itemselector 滚轮切换；岩浆视力（雾）；岩浆免疫无火焰 overlay；锚蓄力 FOV；
   - 爆炸：`/summon tnt` + `ExplosionEvent.Detonate` 监听日志（affected 非空、BaseExplosion 过滤生效）；
   - gravity：见 §4 冒烟项。
4. **字段语义偏差**（已在表内逐条标注，均为无监听器使用的字段）：UseItem.Start duration 不回灌、BreakEvent exp 不回灌、EntityPlace 报放置前状态、EntityJoinLevel loadedFromDisk 恒 false、RenderFog 无 near plane、RenderBlockScreenEffect 缺 BLOCK overlay。

## 7. 文件清单

| 文件 | 状态 | 说明 |
|---|---|---|
| `event/CommonEventBridges.java` | 新增 | 服务端事件投递 + gravity modifier |
| `event/ClientEventBridges.java` | 新增 | 客户端事件投递（仅 client mixin 引用，专服不加载） |
| `mixin/LivingEntityMixin.java` | 修改 | +UseItem.Start/Tick、LivingJump、LivingTick、gravity tick；删旧失效 gravity 钩 |
| `mixin/EntityMixin.java` | 修改 | +`changeDimension` → EntityTravelToDimension |
| `mixin/ServerLevelMixin.java` | 新增 | `addEntity` → EntityJoinLevel |
| `mixin/ServerPlayerGameModeMixin.java` | 新增 | `destroyBlock` → BreakEvent |
| `mixin/BlockItemMixin.java` | 新增 | `place` → EntityPlaceEvent |
| `mixin/ExplosionMixin.java` | 新增 | `explode`/`getEntities` → Detonate |
| `mixin/MinecraftMixin.java` | 新增（client） | `startAttack`/`startUseItem` → InteractionKeyMappingTriggered |
| `mixin/MouseHandlerMixin.java` | 新增（client） | `onScroll` → MouseScrollingEvent |
| `mixin/FogRendererMixin.java` | 新增（client） | `setupFog` → RenderFog |
| `mixin/ScreenEffectRendererMixin.java` | 新增（client） | `renderFire`/`renderWater` → RenderBlockScreenEffect |
| `mixin/AbstractClientPlayerMixin.java` | 新增（client） | `getFieldOfViewModifier` → ComputeFovModifier |
| `mixin/ItemInHandRendererMixin.java` | 修改（client） | +`renderArmWithItem` → RenderHandEvent |
| `resources/gensokyolegacy.mixins.json` | 修改 | common +4、client +5，见 §0 |
| `net/minecraftforge/event/level/ExplosionEvent.java` | 修改 | +`Start`；`Detonate` 保留 |
| `net/minecraftforge/event/ForgeEventFactory.java` | 修改 | `onExplosionStart` 改投 `Start`；`onExplosionDetonate` 实现 affected 回填/过滤 |
