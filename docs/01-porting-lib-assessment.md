# Porting Lib 与 TerraBlender 评估（对主计划的修订）

> 修订对象：`docs/00-feasibility-and-plan.md`
> 结论摘要：`porting_lib` 把 P1 的自研量从约 77 个类压到约 30 个类，并且**直接消灭了计划里
> 风险最高的 R3（自定义数据包注册表）和 R5（流体系统）**；TerraBlender 不是"可选"，而是
> **jarJar 自带**，必须保留。

---

## 一、Porting Lib 覆盖情况（实测 jar：`porting_lib-2.3.8+1.20.1.jar`，3.34 MB）

### 1.1 结构

外层是一个 bundle，`META-INF/jars/` 里嵌了 **36 个模块 jar**（每个模块自带
`fabric.mod.json` / `mixins.json` / `accesswidener`），另有 night-config 的
`core-3.6.6.jar`、`toml-3.6.6.jar` 和 `reach-entity-attributes-2.4.0.jar`。

### 1.2 对模组 106 个 Forge API 符号的命中率

| 结果 | 数量 | 说明 |
|---|---|---|
| **同名同构、可直接复用** | **38** | 见下表 |
| 语义等价但名字不同 | ~10 | 数据包注册表、物品/流体存储、客户端回调 |
| 仍需自研或改走 Fabric API | ~58 | 事件总线、能力系统、ForgeHooks、BiomeModifier 等 |

命中明细（左＝模组用到的 Forge 类，右＝porting_lib 模块）：

| Forge API | porting_lib 模块 |
|---|---|
| `FluidStack` / `FluidType` | `porting_lib_fluids` |
| `FluidUtil` / `ItemHandlerHelper` / `SlotItemHandler` | `porting_lib_transfer` |
| `IGlobalLootModifier` / `LootModifier` / `GlobalLootModifierProvider` | `porting_lib_loot` |
| `RegistryObject` | `porting_lib_lazy_registration` |
| `PartEntity` / `ITeleporter` / `IEntityAdditionalSpawnData` | `porting_lib_entity` |
| `LivingAttackEvent` / `LivingHurtEvent` / `LivingDamageEvent` / `LivingDeathEvent` / `ShieldBlockEvent` | `porting_lib_entity` |
| `ToolAction` / `ToolActions` | `porting_lib_tool_actions` |
| `Lazy` / `NonNullSupplier` / `NonNullFunction` / `NonNullConsumer` / `IPlantable` | `porting_lib_common` |
| `LazyOptional` / `NetworkHooks` / `TierSortingRegistry` / `TransformationHelper` | `porting_lib_base` / `porting_lib_models` |
| `Tags` | `porting_lib_tags` |
| `ModelBuilder` / `ModelFile` / `BlockModelProvider` / `BlockModelBuilder` / `ItemModelBuilder` / `ConfiguredModel` / `VariantBlockStateBuilder` | `porting_lib_model_generators` |
| `ExistingFileHelper` | `porting_lib_data` |

**注意最后两行**：Forge 的整条模型生成器（datagen）API 都有 Fabric 版。虽然本计划仍建议
"不做 datagen、直接用已提交的 2965 个 JSON"，但这条退路是存在的——将来要加内容时不必从零写
Fabric datagen。

### 1.3 三个"计划级"的好消息

1. **R3（自定义数据包注册表）直接解决。**
   `porting_lib_registries` 里就是 `RegistryDataLoaderMixin` + `RegistrySynchronizationMixin` +
   `RegistryEvents` + `DynamicRegistryHandler`——Porting Lib 已经替我们把 mixin 打进
   `RegistryDataLoader` 了，并且带网络同步。147 个 JSON（dialog 35 / starter 35 / quest 27 /
   trade 63… 实际 22+35+27+63）只需把 `DatapackReg` 的注册从
   `DataPackRegistryEvent.NewRegistry` 换成 `RegistryEvents.DYNAMIC_REGISTRY_SETUP`。
   风险从"高"降为"低（只需验证）"。

2. **R5（流体）从"自建 15–20 个类"降为"改 18 个文件的 import"。**
   `porting_lib_fluids` 提供 `FluidStack`、`FluidType`、`BaseFlowingFluid`（Forge 的
   `ForgeFlowingFluid` 对应物）、`FluidInteractionRegistry`、`SoundActions`；
   `porting_lib_transfer` 提供 `FluidTank`、`FluidHandlerItemStack`、`FluidBucketWrapper`。
   炼金锅的 `BaseTank` + 六种 `HexBrew` 药水基本可以照搬。

3. **`SimpleChannel` 有 Fabric 版。**
   `porting_lib_networking` 里是 `me.pepperbell.simplenetworking.SimpleChannel` /
   `SimpleNetworking` / `C2SPacket` / `S2CPacket`——Forge 网络的同名移植。
   `l2serial` 的 `PacketHandlerWithConfig` 可以改到它上面，比直接用
   `ClientPlayNetworking` 改动小。

### 1.4 没能覆盖的（仍需自建）

| 缺口 | 说明 | 对策 |
|---|---|---|
| **事件总线**：`Event` / `SubscribeEvent` / `IEventBus` / `EventPriority` / `Cancelable` | porting_lib 用「按事件类型划分的 callback 类」，没有通用注解总线 | 沿用 TLM 的 `SimpleEventBus`（反射派发，6 个类） |
| **能力系统**：`ICapabilityProvider` / `Capability` / `CapabilityToken` / `AttachCapabilitiesEvent` | Fabric 侧是 Data Attachment，porting_lib 不提供 Forge 能力 | 按原计划把 L2 的 holder 改写成 Attachment 薄封装（71 个文件靠 `GLMeta` 免改） |
| `ForgeRegistries` / `IForgeRegistry` / `ForgeRegistries$Keys` | 无对应 | 自写薄封装，内部转 `BuiltinRegistries`（约 40 行） |
| `DeferredRegister` | porting_lib 提供的是 `LazyRegistrar`（API 相近，类名不同） | 二者都可：直接用 `LazyRegistrar`，或保留 `DeferredRegister` 外壳 |
| `Mod` / `ModList` / `ModLoadingContext` / `Dist` / `DistExecutor` / `OnlyIn` / `FMLEnvironment` | `porting_lib_utility` 的 `EnvExecutor` / `LogicalSidedProvider` 覆盖一部分 | 自写，约 6 个类 |
| `ForgeHooks` / `ForgeEventFactory` / `ForgeMod` / `MinecraftForge` / `ForgeGui` | 少量调用点 | 逐个降级为 vanilla 调用 |
| `BiomeModifier` / `ForgeBiomeModifiers` | Fabric 侧是 `BiomeModifications` API | 把 2 个生成 JSON 翻译成代码注册 |
| `IItemHandler` 系列（`InvWrapper` / `RangedWrapper` / `CombinedInvWrapper` / `PlayerInvWrapper` / 护甲与手部包装） | porting_lib 用 Fabric `Storage`/`SlottedStackStorage`，包装类名字不同 | 在 `net.minecraftforge.items` 垫片里做委托（约 10 个类） |
| `FakePlayer` / `BrainBuilder` / `StrictNBTIngredient` | 无对应 | 自写（前两个各约 30 行） |

### 1.5 使用 Porting Lib 的四个硬约束（必须先确认，否则会返工）

> **2026-11-21 更新（已换版）：** 实际采用 `porting_lib-2.3.8+1.20.1`。
> 逐类比对 2.3.8 与 2.3.15：**768 vs 773 个类，公开 API 完全一致**，
> 2.3.15 多出的 5 个都是 mixin（`LootingEnchantFunctionMixin`、
> `LootItemRandomChanceWithLootingConditionMixin`、`PortingLibLootMixin`、
> `TooltipRenderUtilMixin`、`AbstractContainerScreenMixin`）。
> 本文 §1.2 的 38 项命中在新版全部仍然成立。
> 另外 2.3.8 的 bundle 里多了一个 `mixinextras-fabric-0.4.0-beta.2.jar`
> （若走"手动解包"路线，要把它一起解到 `libs/`，否则部分模块的 mixin 会缺类）。

1. **Loader ≥ 0.15.7**（2.3.8 各模块 `fabric.mod.json` 的 `depends` 写明），fabric-api ≥ 0.91.0+1.20.1（工作区的 0.92.2 满足）。
   这条已不再是风险项：0.15.7 低于常见 1.20.1 整合包的 Loader 基线。
2. **打包陷阱**：36 个模块是 JiJ 嵌套 jar，Loom **不展开 `files()` 依赖里的嵌套 jar**
   （和 TLM 踩过的 night-config / Fiber 完全同一个坑）。两条路：
   - 走 maven 坐标（`io.github.fabricators-of-create:porting_lib_xxx:2.3.8+1.20.1`），或
   - 把要用的模块从 `META-INF/jars/` 解到 `libs/` 再 `modImplementation files(...)`。
3. **night-config 冲突**：bundle 里嵌了 `core-3.6.6.jar` / `toml-3.6.6.jar`，而
   `ForgeConfigAPIPort 8.0.3` 把 `com.electronwill.nightconfig.*` 直接打进了自己本体。
   两者同时上 → 重复类。**对策：明确不引入 `porting_lib_config`**（配置只用 FCAP），
   这样那两份 night-config 也不会进 classpath。
4. **Mixin / AW / injected interface 重叠**：每个模块自带 `*.mixins.json` 和
   `*.accesswidener`，还会通过 `loom:injected_interfaces` 往原版类上挂接口
   （`class_1297` Entity、`class_1937` Level、`class_2680` BlockState…）。
   我们自己的 AW 若打开同一批成员，会冲突或重复；`mixin` 优先级也要复查
   （porting_lib 用 priority 1000 的量级，我们自己的 mixin 需避开）。

### 1.6 对 1.18.2 向下移植的影响（不能盲目乐观）

工作区里的 1.18.2 版是 `porting_lib-1.2.1095-beta+1.18.2.jar`：**单体结构**（588 个类，不分模块），
`depends` 为 `fabricloader ≥0.14.19` / `fabric ≥0.56.0+1.18.2`。
核心类大多同名仍在（`FluidStack`、`PartEntity`、`ItemStackHandler`、`RegistryObject`、
`SimpleChannel`、`FluidTank`、`LazyRegistrar`），但**事件层不同**——
没有 `LivingDamageEvent`（`LivingHurtEvent`/`LivingDeathEvent` 的覆盖要重新核）。
所以：**1.20.1 的移植成果不能整套搬到 1.18.2**，只能搬"我们自研的那 30 个壳"。
这反而强化了主计划的原则——把逻辑压在我们自己的门面里，而不是散落在 porting_lib 调用点上。

---

## 二、TerraBlender：不是"可选"，是 jarJar 自带

### 2.1 事实

- `META-INF/mods.toml` 里 `terrablender` 是 **mandatory=true**。
- 但它同时被打进了 `META-INF/jarjar/TerraBlender-forge-1.20.1-3.0.1.10.jar`
  ——所以 Forge 侧**从来不需要单独安装**，这就是"不装它也能启动"的原因。
- 代码里 **只有一处** 调用：`GensokyoLegacy.java:147`
  `Regions.register(new GLOverworldRegion(GLModConfig.COMMON.regionWeight.get()));`
  ——**没有** `ModList.isLoaded` 保护。真缺了它，启动阶段会 `NoClassDefFoundError`。

### 2.2 它到底做什么

`GLOverworldRegion` 把 3 个群系（`sakura_forest`、`magical_forest`、
`myouren_temple_barrens`）按气候参数注入**主世界**的 multi-noise 网格，权重取自
`GLModConfig.COMMON.regionWeight`，并带一个 `DEFERRED_PLACEHOLDER` 兜底点。

与自定义维度无关：`dimension/gensokyo.json` 自带 `minecraft:multi_noise` 的 23 个群系，
`gap` 维度也不用它。**所以删掉 TerraBlender，两个东方维度照常生成，只是主世界里再也遇不到
樱花林/魔法森林/命莲寺荒野。**

### 2.3 结论：保留，且几乎零成本

- Fabric 有 TerraBlender 1.20.1（`Regions` / `RegionType` / `ParameterUtils` /
  `VanillaParameterOverlayBuilder` / `Region.DEFERRED_PLACEHOLDER` API 与 Forge 版同构）。
- 涉及文件只有 2 个（`GLOverworldRegion` + 调用点），`ParameterUtils` 的枚举常量命名
  在两版之间也一致。
- 唯一要决策的是打包方式：**JiJ 进去**（与上游一致，玩家无感）还是**声明 depends**
  （让玩家自己装）。建议前者，保持与 Forge 版一致的"装了就有"。

若将来确实想砍：必须同时删 `GLOverworldRegion`、删除调用、并在文档里登记"主世界无东方群系"
这条玩法差异——但它省不下多少工作量，不建议。

---

## 三、对主计划的具体修订

| 项 | 原计划 | 修订后 |
|---|---|---|
| P1 Forge 兼容层 | 3–4 WU，自研 ~77 类 | **1.5–2.5 WU，自研 ~30 类 + 直接复用 38 类** |
| P3 l2serial + 网络 | 3–4 WU（含自建 SimpleChannel） | **2–3 WU**（改用 porting_lib_networking 的 `SimpleChannel`） |
| P5 弹幕与伤害 | 2–3 WU（含自建伤害事件） | **1.5–2.5 WU**（`LivingAttack/Hurt/Damage/Death`、`ShieldBlock` 现成） |
| P7 数据与资源 | 3–4 WU（含自写 loot modifier 桥） | **2–3 WU**（`IGlobalLootModifier` 现成，3 个 loot_modifier JSON 可能连改都不用） |
| 风险 R3 数据包注册表 | 高 | **低**（porting_lib 已实现，只需验证 147 个 JSON 加载） |
| 风险 R5 流体 | 中 | **低**（改 import 即可） |
| ~~R11~~ | — | ~~porting_lib 要求 Loader ≥ 0.18.2~~ → 2.3.8 只要求 **≥0.15.7**，风险消除 |
| 新增 R12 | — | night-config 重复类、mixin/AW/injected-interface 重叠 |
| 新增 R13 | — | 1.18.2 的 porting_lib 是另一套 API，不可整体复用 |
| 总工作量 | 33–43 WU | **约 28–36 WU** |

### 修订后的第一步（替换主计划 §10 的第 2、3 步之间，插入一步）

**P0.5 依赖装配验证（0.5 WU，必须先做）**
1. ~~确认 Loader 版本~~（已确认：2.3.8 要求 ≥0.15.7，目标环境满足）。
2. 用 maven 坐标或解包方式，把 `porting_lib_transfer` / `_fluids` / `_entity` / `_loot` /
   `_registries` / `_lazy_registration` / `_tags` / `_tool_actions` / `_common` / `_base` /
   `_model_generators` 拉进工程（**不引 `porting_lib_config`**，避免 night-config 冲突）。
3. 先写一个 20 行的探针 mod：注册一个方块 + 一个 `FluidStack` + 一个 `PartEntity` +
   一个 `RegistryEvents.DYNAMIC_REGISTRY_SETUP` 动态注册表，确认四者都能跑。
   这一步跑通，P1 才有意义；跑不通就先退回"自研"路线，代价是回到 33–43 WU。
