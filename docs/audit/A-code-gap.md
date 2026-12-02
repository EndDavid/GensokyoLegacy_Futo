# A. 代码级缺口审计（上游 Forge 1.20.1 backport → Fabric 1.20.1 移植）

> 审计人：code-gap（teammate）｜日期：2026-11-30｜基线：`_src201/GensokyoLegacy-backport`（上游源码，1244 java）+ 上游成品 jar `_ref+lib_mods/gensokyolegacy-1.0.7.2-1.20.1.jar`
> 本文件只读源码审计，**未运行 gradle**、未联网、未改动任何源码/资源。
> 约定：**已确认**＝我在源码/log/jar 里直接看到并引用 `file:line`；**推断**＝基于机制推理、未实测；**未知**＝无法核实，不写结论。
> 严重度：**P0 阻断**（服务端不可用/数据损坏）｜**P1 行为缺失**（功能少一块）｜**P2 仅外观/卫生**。
> 与服务端 log 相关的引用：`GensokyoLegacy_Futo/server-smoke.log`（Lead 跑的 `runServer`）、`runclient.log`（客户端对照）。

---

## 0. 结论摘要（数字）

| 维度 | 结果 | 证据/口径 |
|---|---|---|
| 上游 java 文件 | 1244 | `find _src201/.../src/main/java -name '*.java'` |
| 移植 java 文件 | 2152 = 1222 同名 + 930 新增 | 新增拆解见 §1.1 |
| 同相对路径文件 | 1222，其中 **1065 字节完全相同**、157 有差异 | `diff -q` 全量比对 |
| 真正的文件级缺失 | **19**（另 2 个仅换目录、1 个 package-info） | §1.2 |
| 注册表条目缺失 | **0 个注册 id 缺失**（全部注册文件 id 集合一致，仅 +2 个附属头模型道具） | §2，字符串集合 diff |
| 上游 mixin | 20 条**全覆盖**（除 `ItemAccessor` 由 shim 替代） | §3 |
| 内嵌 L2 栈 | 381 字节相同 / 73 改写 / 7 缺失（6 在 held-back、1 已替换） | §5 |
| 网络包 | 44 个收发项**完全一致**（文件字节相同） | §6 |
| 命令树 | `GLCommands.java` **字节相同** | §6 |
| **专用服务器** | **P0 存在系统性问题：22 个 common subscriber 只有 21 个注册成功，1 个连带丢失 commonSetup 整组初始化；另有 3 类 client 类加载失败** | §7（最重要） |
| 代码层完成度（推断） | 单机/客户端语义 ≈ **92–95%**；专用服务器可用性 ≈ **60–70%**（先修 §7 的 4 条） | §9 |

一句话：**内容与注册表是"高保真搬家"（0 条目缺失、1065/1222 文件字节相同），缺口集中在 Forge 语义层——尤其"Fabric 不剥离 `@OnlyIn(CLIENT)`"导致的专用服务器类加载失败，这是当前唯一的 P0 维度。**

---

## 1. 文件级缺口：22 个相对路径缺失的定性

### 1.1 930 个新增文件的构成（用于判断"多出来的代码"是什么）

| 类别 | 文件数 | 说明 |
|---|---|---|
| 内嵌 L2 栈（l2library/l2itemselector/l2damagetracker/danmaku_api/fast_projectile_api/l2serial/l2tabs/l2screentracker/l2modularblock） | 677 | 上游以 jar 依赖引入，移植改为源码内嵌 |
| Forge API 兼容层 `net/minecraftforge/**` | 139 | shim |
| Registrate `com/tterrag/**` | 61 | 上游是 jar 依赖，移植内置 |
| GL 自有新增（bridge/入口/修复） | 53 | `init/*Bridge*`、`SubscriberRegistry`、`GLBiomeSpawns`、`client/GLClient` 等 |

### 1.2 19 个真正缺失文件的逐个定性

> 口径：`comm -23` 得 22 条，其中 `client/model/StrangeGlassesRenderer.java`→`client/StrangeGlassesRenderer.java`、`init/GLClient.java`→`client/GLClient.java` 属**同 basename 换目录**（已存在），`compat/jei/package-info.java` 无代码意义 → 19 条如下。

| # | 上游文件（行数） | 现状 | 定性与替代实现 | 证据 | 严重度 |
|---|---|---|---|---|---|
| 1 | `compat/datagen/GLDatapackProvider.java` (30) | held-back | **datagen 整体放弃**：2965 个生成 JSON 已提交进 jar；事件类保留仅为编译 | `compat/datagen/` 下仅剩 2 文件；`net/minecraftforge/data/event/GatherDataEvent.java:13-16`（注释"deliberately dropped datagen"）、`:33-49`（`getPackOutput/getLookupProvider` 直接抛异常）；`build.gradle` 无任何 datagen 任务（grep `datagen` 无命中） | P2 |
| 2 | `compat/jei/` 8 个类 | held-back/jei | **JEI→REI 全量替换**：6 个配方页（alchemy/trade/quest/gift/interaction/shelf_offer）同数据源重建；JEI 无稳定 Fabric 1.20.1 生态 | `compat/rei/GLReiPlugin.java:62-68`（6 类注册）、`:85-174`（6 类 display，数据源同上游 JEI `GLJEIPlugin.java:67-92`）、`ReiCategories.java:32-50`；`fabric.mod.json:32-34`（`rei_client` 入口）、`build.gradle:156-157`（REI compileOnly+localRuntime）；`GLJeiUtil.java` 的槽位/文本排版被 `ReiCategories` 的单一布局取代（**推断**：视觉等价，非像素级一致） | P2（功能等价） |
| 3-7 | `content/attachment/party/food/` `CuisineBoardFood`(157)/`DisplayFood`(65)/`PotFood`(96)/`SaucerFood`(27)/`SteamerRackFood`(143) | held-back/optional-compat | **第三方菜肴模组无 Fabric 版**（Youkaisfeasts 3 种 + Display Delight + 蒸笼架），宴会食物识别少这 5 类 | 上游 `BlockFoods.java:33-38`（YSF 段注册 Saucer/Pot/CuisineBoard/SteamerRack）被移植 `BlockFoods.java:28-31` 换成注释说明"stay in port/held-back/optional-compat"；移植版 `DSF/DD/SAR` 三个常量仍声明但**已无引用**（`BlockFoods.java:15-18`） | P1（仅当装对应模组；现实为零可装） |
| 8 | `party/food/SandwichFood.java` (49) | held-back/optional-compat | 同上（Some Assembly Required 无 Fabric 版） | 上游 `BlockFoods.java:49-51`；移植 `BlockFoods.java:28-31` | P1（同上） |
| 9 | `init/data/GLSlotGen.java` (23) | held-back/curios | **Curios→Trinkets**；该 datagen 的产物 JSON 已随资源提交 | 上游产物 `data/gensokyolegacy/curios/entities/player.json`；移植同名文件存在（内容 `head/charm/back`），另有 Trinkets 适配数据 `data/trinkets/entities/gensokyolegacy.json` + 4 个 `data/trinkets/tags/items/*.json` | P2 |
| 10 | `init/data/biome/GLBiomeModifierGen.java` (42) | held-back/worldgen | **Forge BiomeModifier→Fabric `BiomeModifications`**，两条 spawn 全部重建（plain_fairy 10/3/3、stray_ghost 10/1/1，生物类别 CREATURE 与上游一致） | 移植 `init/GLBiomeSpawns.java:21-30`；调用点 `init/GensokyoLegacy.java:151`；实体类别 `init/registrate/GLEntities.java:248,334`；上游两条 modifier JSON 仍在资源里（`data/gensokyolegacy/forge/biome_modifier/*.json`，**在 Fabric 上是死文件**，无害） | P2（已等价重建） |
| 11 | `init/data/loot/GLGLMProvider.java` (103) | held-back/datagen | **全局战利品修饰器数据已提交**，且序列化器已接到 Porting Lib | 产物 `data/gensokyolegacy/loot_modifiers/cirno_frozen_frog_{cold,warm,temperate}.json` + `data/forge/loot_modifiers/global_loot_modifiers.json` 均在；`compat/LootSerializers.java:23-33` 把 `add_item` codec 注册进 `PortingLibLoot.GLOBAL_LOOT_MODIFIER_SERIALIZERS` | P2 |
| 12 | `mixin/ItemAccessor.java` (15) | **真实缺失，无 held-back 副本** | 上游用 mixin 改 `Item.craftingRemainingItem`（`Items.POTION`/`DRAGON_BREATH`→玻璃瓶）；移植改为**旁路表** `net/minecraftforge/common/CraftingRemainingItems.java` | 上游 `init/GensokyoLegacy.java:144-145`；移植 `init/GensokyoLegacy.java:266-270`（扩到 POTION/SPLASH/LINGERING/HONEY/DRAGON_BREATH）；读取方只有 `AlchemyPotBlockEntity.java:138,179,330`、`FeedModule.java:79` | P1（低）：**原版工作台**不再退回玻璃瓶。已确认本 mod 的 7 个含药水配方都是自定义 `witch_merge` 类型（`data/gensokyolegacy/recipes/witch_hexbrew_*.json`），不吃原版工作台路径，故影响面仅限玩家自建原版配方 |
| 13 | `compat/jei/package-info.java` (7) | 无 | 无代码，可忽略 | — | — |

**结论**：19 条里 **15 条属"有意 held-back/等价替换"**，1 条（`ItemAccessor`）是唯一真正被删的行为，2 条为换目录，1 条 package-info。

---

## 2. 内容注册表：条目级覆盖（不是文件缺失）

**方法**：对 13 个注册文件做「字符串字面量集合 diff」（注册 id 就是字面量），并逐文件比对 `diff -q`。

| 注册文件 | 与上游关系 | id 集合差异 | 结论 |
|---|---|---|---|
| `GLBlocks` / `GLDecoBlocks` / `GLFurniture` / `GLNaturalBlocks` | 有 diff（model builder 换 Porting Lib import） | **完全一致** | 0 缺失 |
| `GLItems` | 有 diff | 上游集合 + `koishi_hat_head` + `strange_glasses_head` | 0 缺失（多 2 个附属模型道具，见 `GLItems.java:108,169` 字段与 `:687,798` 注册，2026-11-30 头部渲染修复的产物） |
| `GLEntities` | **字节相同** | — | 0 缺失（44 处注册调用、26 个 entity 类型） |
| `GLEffects` / `GLParticles` / `GLSounds` / `GLCriteriaTriggers` / `GLWorldGen` / `GLFluids` / `GLItemDataMaps` / `GLMeta` | 字节相同 / 仅 `GLMeta` 一行 `ForgeRegistries.FLUIDS`→`BuiltInRegistries.FLUID` | 一致 | 0 缺失 |
| `GLRecipes` | diff 2 处 | 一致 | 上游 `RecipeType.simple()`，1.20.1 无此 API，改匿名 `RecipeType`；注册 id 仍取自 registry key，**等价**（已确认） |
| `GLMisc` | -1 项 | 少 `RM/ADD_ITEM`（GLM serializer 注册） | **已迁移**：`compat/LootSerializers.java:23-33`（见 §1.2 #11）。等价 |
| 语言文件 `assets/gensokyolegacy/lang/en_us.json` | — | **1598 keys，键集与值 100% 相同**（0 diff） | item 90 / block 281 / entity 26 / effect 32 / fluid 13 / advancements 64 / biome 22 |

**结论（已确认）**：注册**条目**层面未发现缺失；移植版是上游的严格超集（+2 头模型道具）。唯一"条目级"损失是 §1.2 的 6 个宴会食物处理器（非注册表项，是代码内的 handler 列表）。

> 注：`data/gensokyolegacy/curios/tags/items/{back,charm,head}.json` 与 `data/gensokyolegacy/forge/biome_modifier/*.json` 是 Fabric 上不会被读取的死数据（对应 Curios/BiomeModifier 已分别被 Trinkets/`GLBiomeSpawns` 取代）。无害，属 P2 卫生项。

---

## 3. Mixin 覆盖

### 3.1 配置对比

| | 上游 `gensokyolegacy.mixins.json` | 移植 |
|---|---|---|
| common | 14 | 30（上游 14 条全在，`ItemAccessor` 除外） |
| client | 6 | 8（上游 6 条全在） |
| 上游独有 | — | `ItemAccessor` |

逐文件核对：上游 20 个 mixin **全部存在**（除 `ItemAccessor`），其中 **15 个字节相同**，4 个有改动：

| mixin | 改动 | 影响 |
|---|---|---|
| `LocalPlayerMixin.java:16` | `@WrapOperation(... canSwimInFluidType(Lnet/minecraftforge/fluids/FluidType;)Z)` + `require = 0` | **疑似失效（P1）**：Porting Lib 2.3.8 全 jar 内无 `canSwimInFluidType` 方法（`grep -r` 35 个 `porting_lib_*.jar` 无命中），该目标方法在 Fabric 侧不存在 → 钩子静默不生效 → 客户端"岩浆可游泳"判定丢失。**推断**（未跑客户端实测），但目标缺失是已确认 |
| `LivingEntityMixin.java:68` | 同上 `require = 0`，目标 `AttributeInstance.getValue()D`（`travel`） | **已确认失效机制**：1.20.1 `travel` 不读重力属性；Porting Lib 用 `@ModifyVariable` 改局部常量实现重力（`libs/porting_lib_attributes-2.3.8+1.20.1.jar` 内 `.../attributes/mixin/LivingEntityMixin` 有 `port_lib$modifyGravity` + `@ModifyVariable`/STORE）。故 `MixinHookHandlers.getGravity`（`event/MixinHookHandlers.java:23-45`，FLOATING 效果的浮空/缓降）**永不执行** → `GLEffects.FLOATING` 只剩 `FloatingEffect.java:13` 的 `fallDistance=0`，浮游药水/妖精翅膀的飘浮手感缺失。P1 |
| `AbstractContainerScreenMixin.java:22-40` | **新增** 2 个 `ScreenEvent` 投递（MouseButtonPressed/Released） | 补 Forge 语义，正向 |
| `BrainAccessor.java:41-68` | **新增** 10 个 `@Accessor` | 供 `SmartBrain` 复刻 Forge brain 扩展，正向 |
| `ClientGlowMixin` | 从上游的 `client` 段移到 **common 段**（文件字节相同） | **安全（已确认）**：handler 体先判 `self.level().isClientSide()`（`mixin/ClientGlowMixin.java:20,28`）才触碰 `ClientGlowManager`，服务端短路不会加载 client 类；server log 无相关异常 |

### 3.2 `require = 0` 全量清单（静默失效风险面）

移植版共 30 处 `require = 0`（上游只有 1 处 `setPosToBed`）。已确认可解释的：
- L2 重写的 mixin（`l2damagetracker/mixin/*`、`l2library/mixin/*`、`l2screentracker/mixin/*`）用 `require = 0` 兜住"目标方法在本环境不存在"，多数是**无害的空钩子**；
- 但有 2 处属**功能真的丢了**：`LivingEntityMixin` 重力钩（上表）、`LocalPlayerMixin` 岩浆游泳（上表）；
- `l2damagetracker/mixin/LivingEntityMixin.java:20-24`：`checkTotemDeathProtection` 钩子体**已清空**（注释"lived in the Curios compat"）→ L2 的自定义图腾失效（见 §5）。

**建议**：把 `require = 0` 视为"声明式缺口"，每次升 Porting Lib / Fabric 版本后跑一次 `-Dmixin.debug.verbose` 确认这些钩子是否真的没打上。

---

## 4. Forge 兼容层现状：`docs/05-shim-status.md` C 级表复核（更新版）

> 只在本报告列新状态，不改旧文档。扫描方法：对 `net/minecraftforge/**`、`com/tterrag/**` 找空方法体/恒返回默认值，再逐个核对调用方。

| # | 项 | 旧文档状态 | **本次复核** | 证据 | 严重度 |
|---|---|---|---|---|---|
| C1 | `ClientRegistration.OVERLAYS` | 已接 | **已接**：HUD 由 Fabric `HudRenderCallback` 驱动，`ForgeGui` 只作为 `IGuiOverlay.render` 的入参对象（不是注册表） | `client/GLClientBridges.java:48-70` | — |
| C2-C4 | Color/ItemDecoration/ParticleProvider 注册事件 | 已接 | **已接**：shim 先把注册收进静态 map（`RegisterColorHandlersEvent.BLOCK_COLORS/ITEM_COLORS` 等），再由 bridge 灌进 Fabric/Porting Lib 注册表 | `client/GLClientBridges.java:106-166`（`ColorProviderRegistry` / Porting Lib `ItemDecorationsCallback` / `ParticleFactoryRegistry`，含 sprite-set 延迟工厂 `:160-166`） | — |
| C5 | `BuildCreativeModeTabContentsEvent.INSERTIONS` | 只记录 → 缺失 | **已接（修复）** | `net/minecraftforge/event/BuildCreativeModeTabContentsEvent.java:61-76`：遍历 `CREATIVE_MODE_TAB`、post 事件、再用 `ItemGroupEvents.modifyEntriesEvent(key)` 回填 | — |
| C6 | `ICondition` 无求值入口 | 未接 | **仍无运行时求值，但实际影响=0（已确认）**：全库只有 1 个配方带条件（`recipes/book.json` 的 `forge:mod_loaded:patchouli`），而移植版已把该条件字段**直接删掉**（Patchouli 是硬依赖，恒真）；`ICondition.test` 只在 datagen 侧（`L2Library/PatchouliHelper`）被调用 | `net/minecraftforge/common/crafting/conditions/ICondition.java:28`；`ConditionContext.getTag/getTagValues` 恒返回空（`:28-40`，**推断**：若将来引入带 tag 条件的数据包会判错） | P2 |
| C7 | `ModelData` 空实现 | 未接 | **已修复**：`ModelData` 现在是真正的不可变 map（`Builder.build()` 保留值，`ModelData.java:30-45`） | 调用方 `danmakuapi/content/render/ItemModelProjectileType.java`、`util/HeadBoneGeoModel.java` | — |
| C8 | `RegisterCapabilitiesEvent`/`Capabilities` 空表 | 未接 | **空但无害（已确认）**：`RegisterCapabilitiesEvent.register(Class)` 空体（`net/minecraftforge/common/capabilities/RegisterCapabilitiesEvent.java:15`），唯一调用方 `l2library/init/L2Library.java:78-83`；移植的 `CapabilityManager.get` 自带注册表（`CapabilityManager.java:23-38`），不依赖它。**副作用**：能力 id 变成合成的 `forge:a_b/c/1`，跨模组 interop 会不认（本 mod 无此需求） | P2 | 
| C9 | `ForgeGui.render` 空方法 | 未接 | **空但无害**：`ForgeGui` 只作为 `IGuiOverlay.render` 的入参对象使用（`AlchemyHintOverlay.java:39`、`DebugOverlay.java:17`、`DollGloveOverlay.java:25`、`l2itemselector/wheel/WheelOverlay.java`），HUD 实际由 Fabric 的 overlay 注册驱动 | P2 |
| C10 | `GatherDataEvent` 抛异常 | 有意 | **有意，且无害**（事件永不 fire）——但**它成了 §7 的 P0 触发点**（类型指纹把 `Minecraft` 拖进服务端） | `GatherDataEvent.java:21,38-49` | 见 §7 |
| 新 C12 | `SlotItemHandler` 空方法 | — | **不是桩（已澄清，避免误报）**：`set/setChanged/remove/mayPlace` 都有真实转发（`net/minecraftforge/items/SlotItemHandler.java:28-62`），空体只出现在内部 `EmptyContainer` 占位容器（`:74-121`） | 已确认 | — |
| 新 C13 | 其余空实现 | — | 均为**接口默认值/可覆写钩子**，非桩：`IItemDecorator`/`IClientItemExtensions` 默认 null、`ItemStackHandler.onContentsChanged/onLoad`、`RegistrateLangProvider.addTranslations`（datagen 关）、`EmptyHandler`（设计如此） | 已确认 | — |

**残余 C 级（必须补的）只有 1 类**：§7 的 server 类加载问题，其余 C 级要么已接，要么"空但无调用方/有等价替代"。

---

## 5. 内嵌 L2 栈完整性（`_l2src` vs `src/main/java/dev/xkmc/**`）

| 库 | 上游文件 | 字节相同 | 改写 | 缺失 | 缺失说明 |
|---|---|---|---|---|---|
| l2library-2.5.7 | 190 | 152 | 35 | 3 | `compat/jeed/JeedDataGenerator`（JEED 无 Fabric 版，held-back）；`init/events/BaseCapabilityEvents`（**已用 `init/events/CapabilityEvents.java:16` 重写**，非缺失）；`serial/recipe/BaseRecipeCategory`（JEI 基类，held-back） |
| l2itemselector-0.2.1 | 39 | 35 | 4 | 0 | — |
| l2damagetracker-0.4.4 | 73 | 52 | 18 | 3 | `contents/curios/L2Totem`、`contents/curios/TotemHelper`、`events/ArsEventCompat`（Curios/Ars 联动，held-back/damage-compat） |
| danmaku_api-3.0.6 | 121 | 109 | 11 | 1 | `compat/IrisCompat`（光影联动，held-back/optional-compat） |
| fast_projectile_api-3.1.2 | 38 | 33 | 5 | 0 | — |
| **合计** | **461** | **381 (82.6%)** | **73 (15.8%)** | **7 (1.5%)** | — |

**73 个改写的性质**（抽检）：集中在 Forge API 替换面——`DefaultDamageState`/`DamageTypeRoot`/`L2DamageTypes`（damage type 注册方式）、`Generic*Item`（构造器→属性）、`L2DamageTrackerConfig`/`L2ISConfig`/`L2DamageTracker`（config 注册）、`mixin/*`（注入点）、`ProjectileRenderHelper`/`ItemBulletRenderer`（渲染管线）。**未见"整块功能删除"**，除了：

| 缺口 | 证据 | 影响 | 严重度 |
|---|---|---|---|
| L2 自定义图腾（Curios 图腾生效于死亡保护） | `l2damagetracker/mixin/LivingEntityMixin.java:20-24` 钩子体清空；`contents/curios/ClientHandlers.java:18` 注释"Totem items were Curios-only and are not part of this port" | 移植版没有 L2 图腾判定（原版不死图腾不受影响） | P1（仅当上游有图腾物品时；本 mod 未注册图腾，推断影响=0） |
| Ars Nouveau 伤害联动 | `events/ArsEventCompat` held-back | 无 Fabric 版，等价于不存在 | P2 |
| Iris 光影联动 | `danmakuapi/compat/IrisCompat` held-back | 光影下弹幕渲染可能有差异（**未知**，未测） | P2 |
| JEED | `l2library/compat/jeed/JeedDataGenerator` held-back | 仅 datagen | P2 |

---

## 6. 网络包 / 命令 / 能力注册

| 项 | 上游 | 移植 | 结论 |
|---|---|---|---|
| 包注册表 | `init/GLPackets.java`（`PacketHandlerWithConfig` + 44 个 toClient/toServer） | **文件字节相同** | **0 缺失**（`GLPackets.java:44-103`，44 项）；底座 `l2serial` 的 `BasePacketHandler` 已在源码内 |
| 命令树 | `content/command/GLCommands.java` | **字节相同** | **0 缺失** |
| 能力声明 | 12 个 `CapabilityManager.get(new CapabilityToken<>(){})` | **18 个**（12 个上游同名 + L2 扩展 6） | **超集，0 缺失** |
| 能力挂载机制 | Forge `AttachCapabilitiesEvent` + vanilla 类补丁 | `CapabilityStore` 首次访问挂载 + `mixin/CapabilityEntityMixin.java:44,65,68,77`（实体 NBT 往返）+ `mixin/LevelChunkMixin`/`ChunkSerializerMixin`（区块/等级） | 自建（B 级），需运行时验证（已列入 05 文档 B2/B3） |
| 服务端数据重载 | Forge `AddReloadListenerEvent` | `init/ServerDataReloadBridge` → server log `server-smoke.log:140` "Registered 4 server data reload listeners" | 已接 |

---

## 7. 【Lead 指派·最高优先】专用服务器 client 类加载缺口

### 7.1 机制

Forge 会在**生产 jar** 里把 `@OnlyIn(Dist.CLIENT)` 的方法/字段整个剥离/改写，因此公共类里"客户端专用"的成员在服务端不存在，不会触发加载。Fabric 不做这一步：`@OnlyIn` 只是注解，**公共类的字节码仍引用 `net.minecraft.client.*`**；一旦该公共类在服务端被"完整加载"（类初始化 / 反射枚举成员 / 校验方法体），就会 `RuntimeException: Cannot load class net.minecraft.client.X in environment type SERVER`。三类高发机制：

- **M1 反射枚举成员**：`getDeclaredMethods()` / l2serial `ClassCache.getMethods()` 会解析**参数与返回类型**（`SimpleEventBus.registerAnnotated`、config 反序列化）。
- **M2 静态初始化**：`<clinit>` 里 new/调用触及 client 类型的公共类。
- **M3 公共 mixin 的 handler 被执行**：handler 与目标类合并，服务端运行到就会解析它引用的类（含其方法体）。

### 7.2 P0 已实测失败（4 条，全部可在 log 定位）

| # | 失败面 | 根因（file:line） | 实测证据 | 后果 |
|---|---|---|---|---|
| **P0-1** | `SubscriberRegistry` 注册 `GensokyoLegacy` 失败 | `init/SubscriberRegistry.java:35` 把 `dev.xkmc.gensokyolegacy.init.GensokyoLegacy` 列入 common 名单 → `:77` `Class.forName(...)` → `:80` 捕获后只 warn；触发点是 `:280` `gatherData(GatherDataEvent)`，`net/minecraftforge/data/event/GatherDataEvent.java:21` 持有 Porting Lib 的 `ExistingFileHelper`，而 `ExistingFileHelper` 实现 `.../data/extensions/MinecraftExtension` 且自身引用 `net.minecraft.client.Minecraft`（jar 内已确认） | `server-smoke.log:141-143`（"Could not register event subscribers: ... Cannot load class net.minecraft.client.Minecraft"）→ `:164` **"Registered 21 event subscribers"**；客户端 `runclient.log:139` = **22** | `commonSetup(FMLCommonSetupEvent)`（`:243`）整组不执行：`BlockFoods.register()`、`CraftingRemainingItems.register()`（`:266-270`）、`ProjectileDispenser` 注册、菜单选择监听、`TerraBlenderCompat.registerRegions()`。**实测**：服务端缺 `Registered region gensokyolegacy:magical_forest`（`server-smoke.log:353-354` 只有 overworld/nether；`runclient.log:210` 有）→ 群系注册缺失 |
| **P0-2** | 带 GlowingTag 的实体 NBT 加载失败 → 实体丢失 | `l2library/mixin/EntityMixin.java:13-15` 每个实体调 `isCurrentlyGlowing` 都遍历 `EntityTarget.LIST`；`EntityTarget` 的方法体引用 `util/Proxy.java`，`Proxy.java:20-23` 返回 `LocalPlayer` | `server-smoke.log:380-419`：`ReportedException: Loading entity NBT` → `at Entity.handler$...l2library_overrideClientGlow_isCurrentlyGlowing` → `Cannot load class net.minecraft.client.player.LocalPlayer` | **服务端每读一个带发光 NBT 的实体就丢一个**（存档数据损坏风险） |
| **P0-3** | `GeneralEventHandler.serverTick` 每 tick 抛 `NoClassDefFoundError` | `l2library/util/raytrace/RayTraceUtil.java:32` `<clinit>` = `new EnderEntityTarget()`（`:86`），其父类/方法体经 `Proxy` 触 `LocalPlayer`；失败后类进入 `NoClassDefFoundError` 恒态 | `server-smoke.log:436-456`（首次 `ExceptionInInitializerError`）、`:484-518`（后续 `NoClassDefFoundError`）；统计 **575 次**（`grep -c "error invoking dev.xkmc.l2library.init.events.GeneralEventHandler.serverTick"`） | L2 的 target 同步/服务端 tick 全灭；日志刷屏 |
| **P0-4** | 3 个菜单布局配置反序列化失败 | `l2library/base/menu/base/MenuLayoutConfig.java:5-7` 导入 client GUI 类，且 `:63` `getRenderer(AbstractContainerScreen<?>)`、`:135` 字段 `Screen scr` 直接把 client 类型放进**成员签名**；l2serial `ClassCache` 反射枚举 → M1 | `server-smoke.log:242-243`、`279-280`、`316-317`（3 次 `(Wrappers) Throwing` → `Cannot load class net.minecraft.client.gui.screens.inventory.AbstractContainerScreen`）；对应数据 `data/gensokyolegacy/l2library_config/menu_layout/{doll_loadout,mini_hakkero,talisman_pocket}.json` | 3 个菜单布局在服务端为空 → 依赖布局的容器 UI 数据缺失（客户端仍能读到，**推断**：单机无影响，专服+客户端各自读自己那份时客户端正常，故表现为"配置加载日志报错"） |

### 7.3 系统扫描方法与结果

扫描范围：`src/main/java` 下所有"公共包"（`dev/xkmc/**`、`net/minecraftforge/**`、`com/tterrag/**`）。
1. 文本层面：**244 个文件** import/引用 `net.minecraft.client.*`。
2. 可达性：以"服务端真实入口"为根（`GensokyoLegacy`、`SubscriberRegistry` 的 22 个 common 类、6 个 mixin 配置的 common 段、`GLPackets`、13 个注册文件、`LootSerializers`、`DataProviderInitializer`、4 个 bridge）做 import 传递闭包 → 1082 个类可达，其中 **151 个"可达且脏"**。
3. **import 可达性是过近似**（多数 client 引用在 lambda/嵌套类/客户端分支里，服务端不会加载）。因此再用 3 条精确判据过滤，得到下表：
   - **判据 A（M1）**：`@SerialClass` 类（197 个，服务端序列化会反射枚举成员）中有 client 类型出现在**成员签名/字段**的 → 命中 **2 个**（`MenuLayoutConfig`＝P0-4；`DanmakuFriendlyToClient`＝见下）。
   - **判据 B（M2）**：common 入口/订阅者的 `<clinit>` 链。命中 `RayTraceUtil`（P0-3）。
   - **判据 C（M3）**：6 个 mixin 配置 common 段 handler 的 3 跳 import 追踪。命中 **2 个**：`l2library/mixin/EntityMixin`（P0-2）、`gensokyolegacy/mixin/ClientGlowMixin`（**安全**，先判 `isClientSide()`）。
4. 其余 148 个"可达且脏"类经抽样复核后归为 **可能安全**，理由集中为 4 类（下表）。

### 7.4 分级清单（按"已实测失败 / 高度可疑 / 可能安全"）

**① 已实测失败（4 条）**：P0-1…P0-4（见 §7.2）。

**② 高度可疑（同机制、尚未跑到或在等触发，建议先修）**

| 类 | 机制 | 风险描述 | 建议修法类别 |
|---|---|---|---|
| `danmakuapi/content/entity/DanmakuFriendlyToClient.java:6,27` | M1（`@SerialClass`）+ 包注册类 | client 类型只在 `handle()` **方法体**（签名干净），故类能加载；但它是 common 注册的 PLAY_TO_CLIENT 包，一旦有人从服务端调用 `handle` 就崩。当前 = 安全但脆 | 把 `Minecraft` 调用下沉到嵌套 `Client` 类（文件里第 27 行上移到新 class），或 `DistExecutor` |
| `gensokyolegacy/compat/l2lib/ParticleSupplier.java`（import `net.minecraft.client.particle.ParticleEngine`） | 延迟 supplier | `GLParticles.java:18-56` 在**注册期**构造 `() -> ParticleSupplier.spriteSet(...)`，真正取用只发生在客户端；今天服务端未崩。若哪天有人把 supplier 提前求值即 P0 | 保持"只由 client 事件求值"，并在类注释写死约束 |
| `dev/xkmc/l2library/util/Proxy.java:20-23` | M2/M3 共同根 | 它是 P0-2/P0-3 的**共同末端**：任何公共类只要引用 `Proxy` 的方法就会拖入 `LocalPlayer` | **拆分**：`Proxy` 只留 `getServer()`（`ServerHolder`），client 部分移到 `client/ClientProxy`，调用点改 `DistExecutor.unsafeRunWhenOn` |
| `dev/xkmc/l2library/util/raytrace/EntityTarget.java:43-79`（`@OnlyIn(CLIENT) tickRender`） | Forge 语义依赖 | Fabric 不剥离 → `tickRender` 的 `Proxy.getClientPlayer()` 永久留在公共类里。**去 @OnlyIn 依赖**：把 `tickRender` 整体搬到 `EnderEntityTarget` 的 client 子类，或改为 `IGlowingTarget` 的服务端 id 集合 | 拆分 client 类 |
| `dev/xkmc/gensokyolegacy/init/GensokyoLegacy.java:201` | 公共代码 post client 包事件 | 在服务端 `post(new net.minecraftforge.client.event.EntityAttributeCreationEvent())`。**今天能跑**（shim 自身不引用 client 类），但语义混淆、且一旦该 shim 补上 client 参数即成 P0 | 改 mixin 目标/拆 shim：把该事件换成中性名（如 `EntityAttributeCreationBridge`）或走 `DistExecutor` |
| 全部 `net/minecraftforge/client/event/*` shim 被 common 代码引用的地方 | 只要有一个参数类型是 client 类，任何 M1 反射（订阅者注册、config）都会炸 | 目前仅 `EntityAttributeCreationEvent`（干净）、`ScreenEvent`（只在 client mixin 里） | 拆分 client 类 |

**③ 可能安全（抽样复核过的代表，避免误报）**

| 类/组 | 为什么安全（证据） |
|---|---|
| `com/tterrag/registrate/**`（AbstractRegistrate、Block/Item/Entity/MenuBuilder 等，7 个文件 import client 类） | client 类型只出现在 `*.model()/.renderer()` 这类**回调参数**与 lambda 里；lambda 编译成独立合成类，服务端不加载。**实测反证**：服务端 13 个注册文件对应的方块/实体/道具全部注册成功（`server-smoke.log:139` 起逐条 `No data fixer registered for <entity>` = 实体类型已注册，且全程无 `Cannot load class` 于注册阶段） |
| `init/registrate/GLEntities.java`、`GLItems.java`、`GLBlocks/GLDecoBlocks/GLFurniture/GLNaturalBlocks` | 同上；且上游同样写法，客户端/服务端同路径 |
| 全部 Screen/Renderer/Model/Wheel/Particle/Layer 类（约 120 个） | 位于 client 包或纯客户端继承链，只由 `client` 入口（`fabric.mod.json:29-31` → `client/GLClientFabric`）加载 |
| `l2serial/network/RecordPacketBase.java:32-44` | `Client.get()` 在 `if (PLAY_TO_CLIENT && dist==CLIENT)` 之后才调用，服务端短路；`Client` 是独立嵌套类 |
| `rpg/network/QuestStatusToClient.java:34-43` | `Minecraft` 只在嵌套 `ClientHandler` 里，类加载不触及 |
| `mixin/ClientGlowMixin.java:18-31` | 先判 `isClientSide()`（见 §3.1） |
| `l2library/init/events/*`、`gensokyolegacy/event/*EventHandlers`（22 个 common subscriber） | 服务端已全部注册成功（`server-smoke.log:164`），handler 体不引 client 类（除 `GeneralEventHandler.serverTick` 经 `RayTraceUtil` 间接踩雷，已列 P0-3） |

### 7.5 修法类别汇总（给 Lead 排期用）

| 类别 | 适用 | 本仓库对应改动 |
|---|---|---|
| **① 拆分 client 类**（首选） | 公共类里"整个方法只是客户端逻辑" | `MenuLayoutConfig.getRenderer/ScreenRenderer` → 新 client 类；`EntityTarget.tickRender` → `EnderEntityTarget` 的 client 侧；`Proxy` 拆两半；`GensokyoLegacy.gatherData` → 移到不被订阅的类（datagen 已弃，直接删签名最省事） |
| **② DistExecutor / 反射按需** | 需要在公共路径"可能"调到客户端 | `EntityAttributeCreationEvent`、`DanmakuFriendlyToClient.handle` |
| **③ 去 `@OnlyIn` 依赖** | 上游用 `@OnlyIn` 声明"服务端不存在"的成员 | `EntityTarget`、`Proxy`、`MenuLayoutConfig`（Fabric 下这些注解是纯注释） |
| **④ 改 mixin 目标/移除钩子** | 公共 mixin handler 引用 client 类 | `l2library/mixin/EntityMixin`（改为读写服务端 id 集合，不碰 `EntityTarget`）、`LocalPlayerMixin`（目标不存在，直接删）+ `LivingEntityMixin` 重力钩（改为 `@ModifyVariable` 对齐 Porting Lib 的注入点，或直接改用 `ENTITY_GRAVITY` 属性） |
| **⑤ 验收** | — | 在 `runServer` 日志上加断言：`Registered 22 event subscribers`、含 `gensokyolegacy:magical_forest` region、无 `Cannot load class`、无 `NoClassDefFoundError`、无 `(Wrappers) Throwing` |

---

## 8. 其它发现（非阻断，但建议进 backlog）

| # | 发现 | 证据 | 严重度 |
|---|---|---|---|
| 8.1 | **测试脚手架残留在生产源码**：43 处 `System.getProperty("gl.*")` 分散在 13 个文件（`GLClientFabric.java` 里就有 20+ 个 `gl.shot/gl.hattest/gl.structtest...`），`LocatedBlockEntity.java:29-46` 里还有 `gl.bedtick/gl.linktest` 的业务日志 | `grep -rc 'System.getProperty("gl\.'`；`init/GensokyoLegacy.java`/`build.gradle:19-120` 的 `-Pgl*` 开关 | P2（发布前建议剥离 @DevOnly 或集中到一个 `GLProbe`） |
| 8.2 | **唯一失效的 tag 引用**：`#forge:bosses`（Forge 命名空间）在 Fabric 上不存在 → 伞捕获黑名单实际只有 `minecraft:warden` | 资源 `data/gensokyolegacy/tags/entity_types/umbrella_capture_blacklist.json:3`；生成代码 `init/data/GLTagGen.java:212`（`Tags.EntityTypes.BOSSES`）；全库仅此 1 处 `#forge:` 引用；`server-smoke.log:207` 报 missing reference | P1（低）：装"boss"类模组时伞可能捕获 boss。修法：改成 `#c:bosses`，或由本 mod 补一个 `forge:bosses` 空/别名 tag |
| 8.3 | **held-back 里有 4 个过期副本**（不是缺口，是误导）：`optional-compat/` 的 `FeastFood/PieFood` 在 `src` 里已有正式版；`curios/` 的 `StrangeGlassesRenderer/GLClient` 已移到 `client/` | `src/main/java/.../party/food/{FeastFood,PieFood}.java`、`client/{GLClient,StrangeGlassesRenderer}.java` 均存在 | P2（下次恢复任一文件前先 diff，别把旧件覆盖回去） |
| 8.4 | `fabric.mod.json` 的 `suggests` 仍列 `jei`（已无 JEI 插件）、`youkaisfeasts/displaydelight/someassemblyrequired`（对应类已 held-back） | `fabric.mod.json:48-56` | P2 |
| 8.5 | `data/curios/tags/**`、`data/gensokyolegacy/forge/biome_modifier/*.json` 在 Fabric 上无人读取 | 见 §2 注 | P2 |
| 8.6 | `MobCategory.CREATURE` 用于 stray_ghost/plain_fairy 的自然生成（与上游一致，但 Fabric 下 CREATURE 的 spawn 上限/时间与 Forge modifier 行为**推断**一致，未实测） | `init/registrate/GLEntities.java:248,334`、`init/GLBiomeSpawns.java:23-29` | P2（未知） |

---

## 9. 代码层完成度估计（**推断**，非实测）

| 维度 | 估计 | 依据 |
|---|---|---|
| 文件搬运 | **98.5%** | 1244 上游文件 → 19 缺失（15 held-back/等价替换、1 真删、3 换目录/无意义） |
| 注册表/数据 id | **100%** | 语言 1598 keys 全等、注册 id 集合全等（仅 +2） |
| Mixin 行为 | **~90%** | 20/20 覆盖，但 2 个钩子确认失效（重力/岩浆游），1 个图腾空桩 |
| L2 栈 | **~95%** | 82.6% 字节相同，改写集中在 API 替换，7 缺失均有解释 |
| 网络/命令/能力 | **~100%** | 包与命令字节相同，能力超集 |
| **专用服务器可运行性** | **~60–70%** | 4 条 P0；其中 P0-2 会丢实体（数据层风险），P0-1 丢 1/22 订阅者整组初始化 |
| **单机/客户端语义** | **~92–95%** | 客户端 log 无 `Cannot load class`；上述 P0 在客户端不触发（client 类可加载） |
| **综合（代码层）** | **≈ 85% ± 5%** | 记账：内容层几乎收口，缺口全在"Fabric 无 Forge 语义"这一层 |

> 我刻意不给"更高"：代码层真正的未知是**运行时行为验证**（伤害管线、能力存档往返、B 级自建实现的语义），这不在本次只读审计能证明的范围内。

---

## 10. 未核实 / 未知（明确不写结论）

1. `LocalPlayerMixin` 岩浆游泳是否真的完全失效——目标方法缺失是已确认，但"客户端岩浆游泳手感"未在游戏内观测。
2. P0-4 的**玩家可见后果**：专服上 3 个布局 JSON 加载失败后，客户端 UI 是否仍正常（客户端自己也会加载同一份数据且能成功）——需要专服+客户端联调确认。
3. `#forge:bosses` 失效的实际可捕获后果（需要装一个带 boss 的 Fabric 模组实测）。
4. 上游成品 jar `gensokyolegacy-1.0.7.2-1.20.1.jar` 未做字节级反编译对拍（仅用于交叉参考）；若 Lead 需要"jar 里是否存在但源码里没有的条目"，需单独一轮 vineflower 比对。
5. 575 次 tick 异常修复后，L2 target 同步是否还有其他服务端路径依赖（`serverTick` 里除 `RayTraceUtil` 外的逻辑未逐个验证）。
