# Gensokyo Legacy → Fabric 1.20.1 可行性分析与迁移计划

> 目标：把 Forge 1.20.1 的 `gensokyolegacy`（1.0.7.2+1.20.1）全量移植到 Fabric 1.20.1，
> modid 不变（`gensokyolegacy`），显示名改为 `Gensokyo Legacy: Futo`（东方幻想绮谈：布都），
> 并为日后 1.18.2 向下移植留出接缝。
>
> 本文所有数字都来自本机实测（源码来自 `Signifier-Dollhouse/GensokyoLegacy` 的 `backport`
> 分支；jar 来自 `_ref+lib_mods/gensokyolegacy-1.0.7.2-1.20.1.jar`），不是估算。

---

## 0. 结论摘要

**结论：可行。但工作量的大头不在模组本体，而在它脚下那套 xkmc/L2 依赖栈。**

三条实测事实决定了整个计划：

1. **模组本体有 63% 是"纯原版代码"**：1244 个主源码文件里有 788 个没有 import 任何
   Forge / Registrate / L2 类，换映射后几乎可以直接编译；真正要动的是 456 个（37%）。
2. **L2 栈的 Forge 耦合比想象中浅**：704 个库源码文件里只有 157 个 import 了
   `net.minecraftforge.*`；而且模组只用到其中 **185 个符号**（l2serial 仅 11 个），
   不需要全量移植。
3. **ForgeConfigAPIPort 只解决配置**（`ForgeConfigSpec` / `ModConfig` / `IConfigSpec`，
   共 23 个类引用它）。它不含事件总线、注册表、能力、网络的移植接口——那些必须自己写兼容层。

因此本项目的真实形态是：**写一套 Fabric 上的 Forge 兼容层 + 把 L2 栈移植过来 + 模组源码
做少量定点修改**，而不是"逐文件重写 1244 个文件"。

> **2026-11-21 修订：第四份事实。** 引入 `porting_lib-2.3.8+1.20.1` 之后，模组用到的
> 106 个 Forge API 符号里有 **38 个可直接复用**（同日同构），并且它自带
> `RegistryDataLoader` mixin（自定义数据包注册表）、`FluidStack`/`FluidTank`（流体）、
> `LivingAttack/Hurt/Damage/DeathEvent`（伤害事件）、`IGlobalLootModifier`（战利品）、
> `SimpleChannel`（网络）。自研的 Forge 兼容层从 ~77 类降到 ~30 类，
> 原计划里风险最高的 R3/R5 被直接消掉，总工作量 33–43 WU → **28–36 WU**。
> 详见 `docs/01-porting-lib-assessment.md`。

关键提醒：`ForgeConfigAPIPort` 是"配置系统的移植"，不是"整套移植接口"。把事件、注册表、
能力系统也指望它，会在第一周就卡住。它在本计划中的位置是 P1 的一小块（配置模块）。

---

## 1. 事实基线

### 1.1 源码与产物

| 项 | 值 | 来源 |
|---|---|---|
| 上游仓库 | `Minecraft-LightLand/GensokyoLegacy`（fork: `Signifier-Dollhouse`） | GitHub |
| 分支对应关系 | `main` = NeoForge 1.21.1；**`backport` = Forge 1.20.1**（`mod_version=1.0.7.2+1.20.1`） | 实测 gradle.properties |
| Forge 版本 | 47.4.28（range `[47.1.28,)`） | gradle.properties / mods.toml |
| 依赖声明 | l2library ≥2.5.7、geckolib ≥4.4、terrablender [3.0,4)、patchouli、curios ≥5.10；可选 farmersdelight / youkaisfeasts / displaydelight / kaleidoscope / someassembly / jei | mods.toml |
| 内嵌 jarJar | l2damagetracker 0.4.4、fast_projectile_api 3.1.2、danmaku_api 3.0.6、TerraBlender-forge 3.0.1.10 | META-INF/jarjar |
| 许可 | LGPL-2.1 | mods.toml / LICENSE |

### 1.2 模组本体规模（backport 分支）

| 维度 | 数量 |
|---|---|
| `src/main/java` 文件 | 1244（content 1054 / init 97 / compat 45 / mixin 20 / event 13 / util 15） |
| `src/generated/resources` | 2965 个 JSON（**已提交进仓库，是本项目能省掉 datagen 的前提**） |
| `src/main/resources` | 703 png、240 json、73 nbt、7 ogg |
| Mixin | 20 个（14 common + 6 client） |
| AccessTransformer 条目 | 27 |
| 实体 / 方块 / 物品 | 由 `init/registrate/**` 集中登记（326 处被其他包引用） |

### 1.3 依赖耦合（按 import 统计的受影响文件数）

| 依赖 | 受影响文件 | 说明 |
|---|---|---|
| `net.minecraftforge.*` | 155 | 事件、能力、流体、网络、模型生成器 |
| `dev.xkmc.l2serial` | 188 | 序列化 + 网络包（**最大单项**） |
| `dev.xkmc.l2library` | 85 | 注册、菜单/界面、能力、配方、配置 |
| `dev.xkmc.danmakuapi` | 83 | 弹幕/符卡 |
| `com.tterrag.registrate` | 74 | 注册 DSL |
| `dev.xkmc.l2modularblock` | 52 | 模块化方块 |
| `dev.xkmc.l2itemselector` | 26 | 选择轮盘 |
| `dev.xkmc.fastprojectileapi` | 19 | 快速投射物 |
| `dev.xkmc.l2screentracker` | 14 | 界面追踪 |
| `dev.xkmc.l2damagetracker` | 9 | 伤害管线 |
| `dev.xkmc.l2tabs` | 3 | 物品栏页签 |
| `software.bernie.geckolib` | 44 | Fabric 版 API 基本一致 |
| `top.theillusivec4.curios` | 9 | Fabric 无对应，需 Trinkets 适配 |
| `mezz.jei` / `terrablender` / `farmersdelight` | 8 / 2 / 2 | 都有 Fabric 版 |

**并集：456 个文件需要改动（36.7%）；788 个文件只换映射。**

### 1.4 依赖栈源码（仓库 `libs/` 里已带 sources jar，这是关键利好）

| 库 | java 文件 | 含 `net.minecraftforge` 的文件 | 模组实际用到的符号数 |
|---|---|---|---|
| l2library 2.5.7 | 190 | 51 | 35 |
| l2serial 1.2.8 | 57 | 8 | 11 |
| l2modularblock 1.2.1 | 61 | 5 | 27 |
| l2screentracker 0.1.6 | 84 | 17 | 5 |
| l2tabs 0.4.0 | 41 | 16 | 5 |
| l2itemselector 0.2.1 | 39 | 11 | 10 |
| l2damagetracker 0.4.4 | 73 | 22 | 8 |
| danmaku_api 3.0.6 | 121 | 23 | 42 |
| fast_projectile_api 3.1.2 | 38 | 4 | 12 |
| **合计** | **704（约 3.17 万行）** | **157** | **185** |
| Registrate MC1.20-1.3.11 | 外部依赖（不在 libs/） | 全 Forge | 30 |

> 推论：**按"可达子集"移植，而不是整库移植**。185 个符号决定了实际要处理的类图，
> 保守估计落在 250–350 个类，而不是 704 个。

### 1.5 工作区里已有的可复用资产

| 资产 | 位置 | 价值 |
|---|---|---|
| TLM Fabric 化工程（1.18.2，已完工） | `touhou_little_maid_futo/` | 35 个类的 `net.minecraftforge` 兼容层可直接搬（`DeferredRegister`/`RegistryObject`/`ForgeRegistries`/`IItemHandler`/`SimpleEventBus`/`ModList`/`DistExecutor`/`OnlyIn`/`RecipeMatcher`） |
| 该工程 README（3342 行移植笔记） | `touhou_little_maid_futo/README.md` §工程与 Forge 兼容层、§配置系统 | 已踩过的坑：AW 与 Loader 版本冲突、反射不能按方法名找、Patchouli/Fiber 的 JiJ 陷阱、night-config 的 JiJ 陷阱 |
| 1.20.1 Fabric 前置 jar 全集 | `GensokyoLegacy_Futo/_ref+lib_mods/dependences+optional/fabric+1.20.1/` | fabric-api 0.92.2、FCAP 8.0.3、Porting Lib 2.3.8、TerraBlender 3.0.1.11、GeckoLib 4.8.5、Patchouli 85、Trinkets 3.7.2、Cloth Config 11.1.136、Architectury 9.2.14（均已齐备） |
| 1.18.2 Fabric 前置 jar 全集 | 同目录 `__fabric+1.18.2/` | FCAP 3.2.4、GeckoLib 3.0.80、Patchouli 71.1、Trinkets 3.3.1、fabric-api 0.77.0、Porting Lib 1.2.1095-beta、TerraBlender 1.2.0.126（均已齐备） |
| 1.20.1 Forge 版原 jar | `_ref+lib_mods/gensokyolegacy-1.0.7.2-1.20.1.jar` | 行为对照基线 |

### 1.6 工具链

| 项 | 现状 |
|---|---|
| JDK | 17.0.16（Temurin）+ 工作区内 jdk-21.0.2 |
| Gradle / Loom | TLM 工程用 Gradle 9.3 + Loom 1.15.5（**那是 1.18.2 的组合**）；1.20.1 建议 Loom 1.6–1.9 + Loader 0.15.x/0.16.x，需重新定版 |
| 网络 | GitHub codeload ≈ 40–50 KB/s（9.6 MB 用了 263 s，需 `gh-proxy.com` 前缀）；maven 系（fabricmc / mojang / central）正常，可直接给 Gradle 用 |
| 映射 | 用 `officialMojangMappings()`：与上游 `official` 命名一致，AT 换成等价的 AccessWidener 即可，源码几乎原样编译（TLM 已验证） |

---

## 2. 依赖可用性矩阵

| 依赖 | Forge 1.20.1 | Fabric 1.20.1 | Fabric 1.18.2 | 处理方式 |
|---|---|---|---|---|
| Porting Lib（新增） | — | **有**（2.3.8，36 个模块，Loader ≥0.15.7） | 有（1.2.1095-beta，单体、事件层不同） | 直接用，见 `docs/01-porting-lib-assessment.md`；**不引 `porting_lib_config`** |
| GeckoLib | 有 | **有**（4.8.5，API 同构） | 有（3.0.80，API 有差异） | 直接依赖 |
| Patchouli | 有 | **有**（85） | 有（71.1） | 直接依赖；注意 Fiber 是 JiJ，Loom 不展开 |
| TerraBlender | 有 | **有**（1.20.1-3.x） | 有（需补 jar） | 直接依赖；上游本身是 jarJar 自带，见 §3.5 |
| Cloth Config | 有 | **有**（11.1.136） | 有（6.5.133） | FCAP 配置界面用 |
| ForgeConfigAPIPort | — | **有**（8.0.3） | 有（3.2.4） | 直接依赖，见 §3.1 |
| Curios | 有 | **无**（→ Trinkets） | 无（→ Trinkets 3.3.1） | 写 9 个类的适配层 |
| L2 Library | 有（2.5.7） | **无** | 无 | **自己移植**（本文最大项） |
| l2serial / l2modularblocks / l2itemselector / l2tabs / l2screentracker / l2damagetracker / danmaku_api / fast_projectile_api | 有（jarJar / libs） | **无** | 无 | 随 L2 栈一起移植 |
| Registrate | 有 | **无** | 无 | 写 Fabric 子集实现 |
| JEI / FarmersDelight | 有 | 有（可选） | 有 | 可选兼容，最后做 |

---

## 3. 关键技术点与对策

### 3.1 ForgeConfigAPIPort 到底覆盖什么

实测 `ForgeConfigAPIPort-v8.0.3-1.20.1-Fabric.jar` 的内容：

- 提供 `net.minecraftforge.common.ForgeConfigSpec`（含 `Builder`、`ConfigValue`、`IntValue`、
  `DoubleValue`、`BooleanValue`、`EnumValue`、`LongValue`、`Range`、`ValueSpec`）、
  `fml.config.ModConfig`、`ModConfig.Type`、`IConfigSpec`、`ConfigTracker`。
- **内嵌 night-config**（`com/electronwill/nightconfig/*` 直接打在本体里）——1.20.1 不需要像
  1.18.2 版那样把 `core.jar` / `toml.jar` 从 JiJ 里解出来单独依赖。
- 自带 `impl/network/config/ConfigSync`、`NetworkHooks`、`ConfigSyncClient`，即**服务端配置下发**已实现。
- **不含** `net.minecraftforge.fml.ModLoadingContext`（改用 `ForgeConfigRegistry`），
  **不含**事件总线 / 注册表 / 能力 / 网络。

对策：
1. 配置模块直接照搬上游 `GLModConfig`，只把 `ModLoadingContext.get().registerConfig(...)`
   换成 `ForgeConfigRegistry.INSTANCE.register(...)`（或者补一个 10 行的 `ModLoadingContext` 垫片）。
2. 上游用 `AUTO`/`SERVER` 两类配置：`SERVER` 的同步语义由 FCAP 的 `ConfigSync` 承担，
   但仍需实测"客户端能否在联机时读到服务端值"。
3. L2 的 `BaseConfig`/`ConfigInit` 这层封装要一起移植（配置的注册时序与热重载都压在这里）。

### 3.2 能力系统（57 个类引用 `ICapabilityProvider`）

上游用法不是"给物品挂能力"，而是**给 Player / Level / LevelChunk / Frog 挂持久化数据**
（`CharacterAttachment`、`QuestAttachment`、`TradeAttachment`、`DollAttachment`、
`ChunkAreaAttachment`、`LevelAreaAttachment`、`StructureAttachment`、`PartyAttachment`、
`FrogGodCapability`、`KoishiAttackCapability`、`GloveTargetAttachment` …）。

Fabric 1.20.1 有 `fabric-data-attachment-api-v1`（已含在 fabric-api 0.92.2 中），
支持 Entity / BlockEntity / Chunk / Level / World / ItemStack，并自带 NBT 持久化与 `syncWith`。

对策：把 L2 的 `PlayerCapabilityHolder` / `GeneralCapabilityHolder` 改写成
Attachment 的薄封装，**保持 `AttVal` / `AttType` 对外 API 不变**。这样 71 个使用 `GLMeta`
的文件一行都不用改。注意两个语义差：
- L2 的 player 能力有"登录时全量同步 + 变更时增量同步"，Attachment 只给"按需同步"，
  需要自己补 `PlayerCopyCallback`（跨维度/重生复制）与登录同步。
- Chunk/Level 附件在 Fabric 上的持久化路径与 Forge 不同，要单独验证存档往返。

### 3.3 自定义数据包注册表（147 个 JSON）

`data/gensokyolegacy/gensokyolegacy/{dialog 22, dialog_starter 35, quest 27, trade 63}`，
通过 `DataPackRegistryEvent.NewRegistry` 注册（`DatapackReg` 门面，36 行）。

Fabric 1.20.1 **没有**动态注册表 API。对策：一个 Mixin 修改
`RegistryDataLoader` 的注册表清单（vanilla 里是 `WORLDGEN_REGISTRIES` / `DIMENSION_REGISTRIES`
两个静态表，Forge 把它变成可追加的），把 `DatapackReg` 的 `(key, codec)` 塞进去。工作量小
（1 个 mixin + 1 个注册表清单），但**必须在 P4 之前验证**，因为 147 个 JSON 全靠它。

### 3.4 流体系统（18 个文件用 `FluidStack`）

上游用 Forge 的 `FluidStack` + `IFluidHandler` + `ForgeFlowingFluid`（炼金锅 `BaseTank`、
六种药水 `HexBrew`）。Fabric 没有流体堆栈对象，只有 `FluidState` + Transfer API。

对策（二选一，推荐 A）：
- A. 在兼容层里实现 `FluidStack` / `IFluidHandler` / `FluidType` 的最小语义（数量 + NBT +
  流体种类），底层用 `FluidState` 与自定义的 tank 数据结构。约 15–20 个类。
- B. 改用 Fabric Transfer API 重写 `BaseTank` 与炼金锅。会牵连配方与 JEI 展示。
选 A 可以让 18 个文件基本不动。

### 3.5 世界生成

- `GLOverworldRegion` 用 TerraBlender 的 `Regions.register`：Fabric 版 API 一致，可直接用。
  注意它**不是可选依赖**——上游 `mods.toml` 标 mandatory，只是因为 TerraBlender 被 jarJar 打进了
  jar（`META-INF/jarjar/TerraBlender-forge-...jar`），所以"不装也能启动"。它唯一的用途是把
  3 个群系（sakura_forest / magical_forest / myouren_temple_barrens）注入**主世界**；删掉它，
  两个自定义维度照常生成，但主世界再也见不到樱花林。涉及文件仅 2 个，保留成本极低，
  建议照样 JiJ 进 Fabric 版。详见 `docs/01-porting-lib-assessment.md` §二。
- 两个维度（`gap`、`gensokyo`）+ 自定义 `GensokyoChunkGenerator`（继承 `NoiseBasedChunkGenerator`，
  依赖 AT 打开 `globalFluidPicker`）+ 30 余个生物群系：这部分**代码可移植，数据要在 Fabric 上重验**，
  因为 multi-noise 参数点与 biome 源的拼接方式对加载器敏感。
- `data/forge/biome_modifier/*.json`（2 个）与 `data/forge/loot_modifiers/*`（3 个）是 **Forge 专有格式**，
  Fabric 不读。对策：改用 Fabric 的 `BiomeModifications`（代码注册 spawn）与
  `LootTableEvents.MODIFY`（代码注入），把 5 个 JSON 的语义翻译成 Java。
- 117 个生成 JSON 里含 `forge:` 命名空间（多为 `forge:ingots/...` 之类标签）。
  对策：批量映射到 Fabric 约定标签 `c:...`，或自建同名标签文件（后者更省事、更可控）。

### 3.6 事件与伤害管线

155 个文件用 Forge 事件。TLM 的 35 类垫片已覆盖 `Event`/`SubscribeEvent`/`IEventBus` 骨架，
但**语义**是难点：

| Forge 事件 | Fabric 现状 | 对策 |
|---|---|---|
| `TickEvent.*` | `ServerTickEvents` / `ClientTickEvents` | 垫片转发 |
| `PlayerInteractEvent.*`（左右键方块/实体/物品） | `UseBlockCallback` / `UseEntityCallback` / `AttackBlockCallback` | 语义差：Forge 的 `Result` 三态，要保留 |
| `LivingAttackEvent` / `LivingDamageEvent` / `LivingHurtEvent` / `LivingDeathEvent` | `ServerLivingEntityEvents`（只有 AFTER_DEATH / ALLOW_DAMAGE） | **必须 mixin** `LivingEntity#hurt`/`actuallyHurt` 才能复现 Forge 的伤害顺序 |
| `ShieldBlockEvent` / `LivingExperienceDropEvent` / `LivingJumpEvent` | 无 | mixin |
| `AttachCapabilitiesEvent` | 无（用 Attachment 注册替代） | 改写为 Attachment 的初始化回调 |
| `AnvilUpdateEvent` / `ItemTooltipEvent` / `RenderHandEvent` 等客户端 | 部分有 Fabric 对应 | 逐个映射 |

`l2damagetracker` 是**建立在 Forge 伤害事件之上**的伤害归因库（`AttackEventHandler`），
它的正确性完全取决于上面这条管线的还原度。9 个文件引用它，但它是战斗系统的地基。

### 3.7 网络

`l2serial` 的 `BasePacketHandler` / `RecordPacketBase` 走 Forge `SimpleChannel` +
`NetworkDirection`（3 个文件直接引用 `NetworkHooks`）。对策：把 `SimpleChannel` 换成
Fabric 的 `ClientPlayNetworking`/`ServerPlayNetworking`，包体序列化仍用 l2serial 的
`@Serialize` 反射编码（那部分是纯 NBT，可原样保留）。版本号握手（`create(5)`）要自己实现。

### 3.8 其他零散但必须处理的点

| 项 | 文件数 | 对策 |
|---|---|---|
| `PartEntity`（多部位碰撞箱） | 3 | 写垫片 + mixin 到 `Entity#getBoundingBox`/`isMultipartEntity` |
| `IEntityAdditionalSpawnData`（生成时附加数据） | 1 | 自定义 spawn 包 |
| `ITeleporter` | 1 | 改用 `Entity#changeDimension` |
| `TierSortingRegistry` | 1 | 用 Fabric `fabric-mining-level-api-v1` 或直接删 |
| `StrictNBTIngredient`（NBT 配方原料） | 1 | 自定义 `Ingredient` 子类 + mixin 让配方序列化器认它 |
| `IGlobalLootModifier` / `LootModifier` | 3 | `LootTableEvents.MODIFY` |
| `IClientItemExtensions`（自定义物品渲染） | 4 | mixin `ItemRenderer` 或 `BuiltinItemRendererRegistry` |
| `IGuiOverlay` / `ForgeGui` / `VanillaGuiOverlay` | 4 | `HudRenderCallback` + 自算层序 |
| `RenderLevelStageEvent` | 3 | `WorldRenderEvents` |
| `FakePlayer` | 1 | 垫片 |
| `BrainBuilder` | 2 | 垫片（Forge 对 `Brain` 的补丁） |
| AccessTransformer 27 条 | — | 转 `accesswidener`（Loom 直接支持；1.20.1 不存在 TLM 遇到的 classTweaker 表头冲突） |
| Mixin 20 个 | — | 去掉 `refmap`；Loom 会把 `@Inject(method=...)` 字符串重映射成 intermediary（TLM 已核对过） |

---

## 4. 目标架构：四层结构

关键原则：**改动尽量压在 L1–L3，L4（模组源码）越接近零改动越好。**
这条原则同时是 1.18.2 复用率的保证——将来下移，只换 L0/L1 的实现，L4 不动。

```
┌──────────────────────────────────────────────────────────────┐
│ L4 模组源码  dev.xkmc.gensokyolegacy  (1244 文件，只做定点修改) │
├──────────────────────────────────────────────────────────────┤
│ L3 L2 栈移植  l2serial / l2library / l2modularblock /         │
│    l2itemselector / l2tabs / l2screentracker /                │
│    l2damagetracker / danmaku_api / fast_projectile_api        │
│    （按可达子集移植，非整库）                                   │
├──────────────────────────────────────────────────────────────┤
│ L2 Registrate 子集实现  com.tterrag.registrate                 │
│    （builders / entry types / CreativeModeTabModifier，          │
│      丢弃全部 datagen provider）                                │
├──────────────────────────────────────────────────────────────┤
│ L1 Forge 兼容层  net.minecraftforge.*                          │
│    L1a 自研薄壳（~30 类）：eventbus / capabilities / registries │
│        / fml / items 包装 / common.util / client 事件           │
│    L1b 复用 Porting Lib 2.3.8（38 类 + 注册表/流体/伤害/战利品  │
│        的 Fabric 侧 mixin）                                     │
│    + FCAP 8.0.3（配置）                                         │
├──────────────────────────────────────────────────────────────┤
│ L0 Fabric 原语  Loader ≥0.15.7 + Fabric API 0.92.2            │
│    attachment / networking / lifecycle / biome / loot /        │
│    item-group / transfer / rendering / data-generation         │
└──────────────────────────────────────────────────────────────┘
```

**datagen 决策：不做。** 上游 `src/generated/resources` 已提交 2965 个 JSON，直接当主资源打包。
这一步砍掉：71 个 `init/data/**` 文件、全部 `net.minecraftforge.client.model.generators`
（40 个类引用）、`ExistingFileHelper`、`GatherDataEvent`、Registrate 的 `providers` 包。
代价：以后想加内容要手工写 JSON（可接受；也可后续单独补一个 Fabric datagen 分支）。

---

## 5. 分阶段计划

工作量单位 WU ≈ 一次专注的 agent 会话。

### P0 环境与基线（1 WU）

- 在 `GensokyoLegacy_Futo/` 建 Loom 工程：Java 17、`officialMojangMappings()`、
  Loader **≥0.15.7**（Porting Lib 2.3.8 的 `depends` 硬要求，见 `01-porting-lib-assessment.md` §1.5）、
  fabric-api 0.92.2、FCAP 8.0.3、Porting Lib 2.3.8（按模块引入）、GeckoLib 4.8.5、Patchouli 85、
  Trinkets 3.7.2、Cloth Config 11.1.136、TerraBlender-fabric 1.20.1-3.x。
- 本地 jar 走 `libs/` + `modImplementation files(...)`；注意 Loom 不展开 `files()` 的 JiJ
  （Patchouli 的 Fiber、Porting Lib 的 36 个模块都要先解出来）。
- 写 `fabric.mod.json`（id `gensokyolegacy`，name `Gensokyo Legacy: Futo`）。
- **闸门**：`gradlew build` 通过；`runServer` 能起、`runClient` 到主菜单；空模组加载无崩溃。

### P0.5 Porting Lib 装配验证（0.5 WU，新增）

先确认三条再做 P1，失败就退回纯自研路线（总工作量回到 33–43 WU）：
1. 目标整合包的 Loader 是否 ≥ 0.15.7；
2. 按模块引入 `transfer` / `fluids` / `entity` / `loot` / `registries` / `lazy_registration` /
   `tags` / `tool_actions` / `common` / `base` / `model_generators`，**不引 `porting_lib_config`**
   （避免与 FCAP 内嵌的 night-config 撞车）；
3. 20 行探针：注册一个方块 + 造一个 `FluidStack` + 一个 `PartEntity` +
   一个 `RegistryEvents.DYNAMIC_REGISTRY_SETUP` 动态注册表，四者都通。

### P1 Forge 兼容层（1.5–2.5 WU）

**不再是"从零写 77 个类"**：其中 38 个直接复用 Porting Lib（同名同构），自研约 30 个。
按 TLM 的 35 类垫片为起点：
- **复用 Porting Lib**（改 import 或薄委托）：`FluidStack`/`FluidType`/`FluidUtil`/
  `ItemHandlerHelper`/`SlotItemHandler`/`RegistryObject`/`PartEntity`/`ITeleporter`/
  `IEntityAdditionalSpawnData`/`LivingAttack|Hurt|Damage|DeathEvent`/`ShieldBlockEvent`/
  `ToolAction`/`ToolActions`/`Tags`/`Lazy`/`NonNull*`/`IPlantable`/`LazyOptional`/
  `NetworkHooks`/`TierSortingRegistry`/`TransformationHelper`/模型生成器全家。
- **自研**（Porting Lib 无对应）：
  - `eventbus`（`Event`/`SubscribeEvent`/`IEventBus`/`EventPriority`/`Cancelable`/`SimpleEventBus` 反射派发）
  - `capabilities`（`ICapabilityProvider`/`Capability`/`CapabilityToken`/`CapabilityManager`）→ 内部接 Fabric Attachment
  - `registries`（`DeferredRegister`/`ForgeRegistries`/`IForgeRegistry`——`RegistryObject` 用 Porting Lib 的）
  - `fml`（`Mod`/`ModList`/`ModLoadingContext`/`DistExecutor`/`FMLEnvironment`/`Dist`/`OnlyIn`）
  - `items` 包装类（`InvWrapper`/`RangedWrapper`/`CombinedInvWrapper`/`PlayerInvWrapper`/护甲与手部）
    委托到 Porting Lib 的 `Storage`
  - `common.util`（`FakePlayer`/`BrainBuilder`）
  - `client`（`IGuiOverlay`/`ForgeGui`/`RenderLevelStageEvent`/`IClientItemExtensions` 等，
    底层接 Porting Lib 的 `OverlayRenderCallback`/`RenderHandCallback`/`FogEvents`/`FieldOfViewEvents`）
  - `ForgeHooks`/`ForgeEventFactory`/`ForgeMod` 少量调用点降级为 vanilla
- 事件桥接层：把 Fabric 回调转发成 Forge 事件对象；伤害管线优先（Porting Lib 已提供 Fabric 侧 mixin）。

**闸门**：一个自测 mod 里"注册一个方块 + 一个物品 + 收一次 Tick 事件 + 读写一次配置"跑通。

### P2 Registrate 子集（2–3 WU）

实现 `AbstractRegistrate` + builders（`Block`/`Item`/`Entity`/`BlockEntity`/`Menu`/`Fluid`/`NoConfig`）
+ entry 类型（`BlockEntry`/`ItemEntry`/`EntityEntry`/`BlockEntityEntry`/`MenuEntry`/`RegistryEntry`）
+ `CreativeModeTabModifier`/`DataIngredient`/nullness 类型。
datagen provider 全部做成空实现（接口保留，方法空转）。

**闸门**：模组 `init/registrate/**` 能编译；方块/物品/实体真的出现在游戏里。

### P3 l2serial + 网络（2–3 WU）

- `SerialClass` / `@Serialize` / `TagCodec` / `CodecAdaptor` / `ClassHandler` / `Handlers`：纯反射 + NBT，
  基本可原样移植。
- `BasePacketHandler` / `RecordPacketBase` / `PacketHandlerWithConfig`：接到 Porting Lib 的
  `SimpleChannel`（`me.pepperbell.simplenetworking`），比直接用 Fabric networking 改动小。
- 版本握手、`ConfigCollect` 的同步语义要单独测。

**闸门**：实体存档 → 退出 → 重进，`@Serialize` 字段完整还原；一个自定义包双向收发成功。

### P4 l2library 可达子集（4–6 WU）

重点：`base.tile`（`BaseBlockEntity`/`BaseContainer`/`BaseTank`）、`base.menu`（`BaseContainerMenu`/
`BaseContainerScreen`/`SpriteManager`）、`base.overlay`（`SideBar`/`InfoSideBar`/`TextBox`）、
`base.effects.EffectUtil`、`capability.*`（→ Attachment）、`serial.config`、`serial.recipe`、
`serial.advancements`、`util.Proxy`/`raytrace`/`math`、`compat.patchouli.PatchouliHelper`、
`base.L2Registrate`。
外加 `l2modularblock`(27 符号)、`l2itemselector`(10)、`l2tabs`(5)、`l2screentracker`(5)。

**闸门**：容器能打开、背包能同步、选择轮盘能弹、物品栏页签渲染正常。

### P5 弹幕与伤害（1.5–2.5 WU）

`fast_projectile_api`(12 符号) + `danmaku_api`(42 符号) + `l2damagetracker`(8 符号)。
这三者都建立在"实体 + 伤害事件"之上，必须在 P1 的伤害管线稳定之后做。
`LivingAttack/Hurt/Damage/DeathEvent`、`ShieldBlockEvent` 由 Porting Lib 直接提供，
省掉了自建伤害事件层。

**闸门**：一只妖精能发射弹幕、命中造成伤害、伤害归因正确（`AttackEventHandler` 回调触发）。

### P6 模组源码迁移（6–8 WU）

456 个文件，按包推进：
1. `init/`（97）+ `init/registrate/`（326 处引用）：注册骨架，最先做。
2. `content/attachment/**`（能力 → Attachment）。
3. `content/entity/**`（159+77+56 处引用，GeckoLib 模型/渲染/AI）。
4. `content/rpg/**`（62+61，自定义注册表）。
5. `content/ui/**`、`compat/**`、`event/**`、`util/**`、`mixin/**`。
6. 丢弃 `init/data/**`（71 个 datagen 文件）。

**闸门**：`gradlew build` 全绿。

### P7 数据与资源（2–3 WU）

- 27 条 AT → `accesswidener`（注意别与 Porting Lib 各模块自带的 AW 打架）。
- `data/forge/biome_modifier`(2) → 翻译成 Fabric `BiomeModifications` 代码注册；
  `loot_modifiers`(3) 由 Porting Lib 的 `IGlobalLootModifier` 承接，可能连改都不用。
- 117 个 `forge:` 标签引用 → 自建同名标签（或 `c:` 约定）。
- `curios/entities/player.json` → Trinkets 的 slot 注册。
- 20 个 Mixin 去 refmap、按 Mojang 名改写 target；复查与 Porting Lib mixin 的优先级冲突。

### P8 世界生成与维度（3–4 WU）

TerraBlender 区域、两个维度、30+ 生物群系、多噪声参数、结构（73 个 nbt）、
`GensokyoChunkGenerator` 的 fluid picker。
**闸门**：`runServer` 新建世界，用 `/execute in gensokyolegacy:gensokyo run tp` 落地不崩；
`tools/terrain.py` 的等价检查（Fabric 版可复用上游 python 工具）出图。

### P9 界面与手册（3–4 WU）

`l2screentracker` 的点击取物、4 个容器菜单、任务/对话 UI、帕秋莉手册（Fabric 版 85）、JEI 插件（可选）。

### P10 验收与收尾（3–5 WU）

- 功能清单逐项对照（见 §7）。
- 与 Forge 1.20.1 原 jar 并排跑同一存档场景，比对行为。
- RCON 断言脚本（照搬 TLM 的做法：`port/rcon.py` + `runServer`）。
- 静态守卫：`check-encoding.ps1`（U+FFFD）、`git diff --stat` 自查、mixin 目标存在性。

**总计约 28–36 WU**（引入 Porting Lib 后，从 33–43 下调）。现实口径：全职 3 周左右，业余 2 个月。

---

## 6. 里程碑（可交付、可回滚）

| 里程碑 | 判据 | 大约落在 |
|---|---|---|
| M0 空模组起得来 | `build` + `runClient` 主菜单 | P0 |
| M1 兼容层自测通过 | 自测 mod 跑通注册/事件/配置 | P1–P2 |
| M2 注册表齐全 | 方块/物品/实体/音效/菜单全部注册成功，无 missing | P6 前半 |
| M3 能进世界 | 新世界生成不崩，能 TP 到两个维度 | P8 |
| M4 实体活起来 | 妖精/女仆/商人能生成、寻路、战斗 | P5–P6 |
| M5 交互闭环 | 炼金锅/符纸/人偶/手套/隙间可用 | P6–P9 |
| M6 内容完整 | 手册（1 本 / 7 分类 / 102 条目）、JEI、任务/对话/交易、结构 | P9 |
| M7 可发布 | 与 Forge 版行为对齐，无崩溃日志 | P10 |

---

## 7. 功能对照清单（验收用）

按上游包结构归纳，验收时逐项打勾：

- **角色与实体**：`content/entity/characters/**` 9 类角色（fairy / magician / maiden / merchant /
  minamitsu / oni / rumia / sakuya / yuyuko）+ 共享 `youkai/` 基类（含 `impl/` 分面与 `renderer/`）。
- **AI**：brain/sensor/task/move/combat、拜访调度（`visit/`）、弹幕符卡（`content/spell/`）。
- **玩家数据**：`content/attachment/**` — character / home / party / area / gap / doll / glove / index / misc / storage。
- **RPG**：`content/rpg/**` — dialog / dialog_starter / quest / trade 四个数据包注册表。
- **方块与物品**：`init/registrate/**` — 家具（椅子/大桌/推拉门/墙）、炼金锅、封印锅、床、机关、符纸、人偶、手套、伞、锚、八卦炉。
- **世界生成**：两个维度、30+ 生物群系、结构（73 个 nbt）、结构战利品。
- **界面**：4 个容器菜单、任务页签、选择轮盘、结构编辑器、调试界面。
- **兼容**：Curios(→Trinkets)、JEI、Patchouli、FarmersDelight（可选）。

---

## 8. 为 1.18.2 预留的边界（现在就要守住）

| 约束 | 原因 |
|---|---|
| L4 模组源码不直接 import Fabric API | 下移时只换 L0–L3 |
| 不直接用 `AttachmentRegistry`，只经 `AttVal`/`AttType` 门面 | 1.18.2 无 Data Attachment API，要换 Cardinal Components 或自研 |
| 配置只经 `ForgeConfigSpec` + `ConfigInit` 门面 | 1.18.2 用 FCAP 3.2.4（API 差异小，但 night-config 要单独解 JiJ） |
| 世界生成只经 TerraBlender + 数据 | TerraBlender 1.18.2 存在，但 multi-noise 参数点不同 |
| 渲染只经 GeckoLib 4 的封装层 | 1.18.2 是 GeckoLib 3，`GeoModel`/动画控制器 API 有差异 |
| 不依赖 1.20.1 独有的原版 API（`ItemStack` 组件、`RegistryDataLoader` 新签名等） | 下移时这些全部不存在 |

已知 1.18.2 差异（提前登记）：
- Data Attachment → 无（Cardinal Components / 自研 NBT 附件）
- `RegistryDataLoader` 自定义注册表 → 需另一套 mixin
- L2 栈要再移植一版（1.18.2 的 l2library 版本不同，工作量约为 P3–P5 的 60%）
- Fabric API 0.77、Loader 0.14.25（TLM 记录的 AW 表头冲突会重现，届时按 TLM 的反射方案绕）
- 缺 TerraBlender 1.18.2 jar，需补
- `server1182` 那套服务端/客户端测试环境可直接复用

---

## 9. 风险登记册

| # | 风险 | 概率 | 影响 | 缓解 |
|---|---|---|---|---|
| R1 | L2 栈移植量被低估（可达子集比 185 符号大） | 高 | 高 | P3 开始时先做"符号 → 类图"闭包工具，量准再排期 |
| R2 | 能力 → Attachment 的持久化/同步语义对不齐，导致存档/联机数据丢失 | 中 | 高 | P4 单独立项做"存档往返 + 联机同步"测试；不通过不进 P6 |
| R3 | 自定义数据包注册表在 Fabric 无 API | ~~中~~→**低** | 高 | **已由 Porting Lib `registries` 解决**（`RegistryDataLoaderMixin`），只需验证 147 个 JSON 能加载 |
| R4 | Forge 伤害事件顺序还原不准，`l2damagetracker` 归因错乱 | 中 | 高 | Porting Lib 已提供 Fabric 侧伤害事件；用原 jar 并排跑同一战斗场景，逐事件打日志比对 |
| R5 | 流体垫片语义不足（NBT、容器交互、JEI 展示） | ~~中~~→**低** | 中 | `porting_lib_fluids` + `_transfer` 提供同构 `FluidStack`/`FluidTank`，改 import 即可 |
| R6 | 世界生成在 Fabric 上参数点不一致，地形变样 | 中 | 中 | 用上游 `tools/terrain.py`/`cave_bands.py` 出图对比 |
| R7 | Registrate 子集漏 API，`init/registrate/**` 编译不过 | 中 | 中 | P2 先用真实源码编译当测试用例，边编边补 |
| R8 | 客户端渲染类问题在服务端测不出来 | 高 | 中 | 每个渲染里程碑都要求 `runClient` 真机截图/日志 |
| R9 | 网络慢（GitHub 40 KB/s）拖慢依赖获取 | 高 | 低 | GitHub 一律走 `gh-proxy.com`；maven 直连 |
| R10 | 许可：上游 LGPL-2.1，衍生作品须同许可开源 | 确定 | 中 | 仓库带 LICENSE，发布时提供源码 |
| R11 | ~~Porting Lib 要求 Loader ≥0.18.2~~ | ~~中~~→**已消除** | ~~高~~ | 换 2.3.8 后降到 **≥0.15.7**，与目标整合包一致；公开 API 与 2.3.15 完全一致 |
| R12 | Porting Lib 与 FCAP 的 night-config 重复类、mixin/AW/injected-interface 重叠 | 中 | 中 | 不引 `porting_lib_config`；合并 AW 前先 diff；自研 mixin 避开 priority 1000 段 |
| R13 | 1.18.2 的 Porting Lib 是另一套 API（单体 1.2.x），成果不能整体下移 | 确定 | 中 | 逻辑压在自研门面里，porting_lib 调用点视为"可替换实现" |

---

## 10. 建议的下一步（按顺序，每步都有产物）

1. ~~补 TerraBlender Fabric 1.20.1 / 1.18.2 的 jar~~（已完成：3.0.1.11 / 1.2.0.126 都已就位）。
2. **确认目标整合包的 Fabric Loader ≥ 0.15.7**（Porting Lib 2.3.8 的硬要求，已满足），然后做 P0.5
   的 Porting Lib 装配探针——这一步决定走"复用"还是"自研"路线。
3. **建 P0 工程骨架**并跑通 M0（空模组进主菜单）——这一步会把 Loom/Loader/依赖版本全部钉死。
4. **写"符号闭包"脚本**：从 185 个 L2 符号出发，用 sources jar 反向求闭包，产出
   `docs/10-l2-closure.md`（要移植的类清单与顺序）。这是 P3–P5 排期的依据。
5. **验证剩下的一条高风险假设**：
   - Fabric Attachment 能否承载 Player/Chunk/Level 的持久化并跨维度复制。
   （原来另一条"`RegistryDataLoader` 能否注入"已由 Porting Lib 解决，只需验证 147 个 JSON 能加载。）
6. **把 `touhou_little_maid_futo` 的 35 类兼容层搬过来**，先让它在本工程编译通过，
   作为 P1 的起点。

---

## 附：常用命令与约定

```powershell
# 源码已在本地展开（分析用）
# _src201\GensokyoLegacy-backport   → Forge 1.20.1 上游源码
# _src\GensokyoLegacy-main          → NeoForge 1.21.1 上游源码（参考）
# _l2src\*                          → L2 栈各库源码（分析用）

# 依赖/源码下载一律加代理前缀
git clone --depth 1 https://gh-proxy.com/https://github.com/<owner>/<repo>.git
Invoke-WebRequest "https://gh-proxy.com/https://codeload.github.com/<owner>/<repo>/tar.gz/refs/heads/backport" -OutFile x.tar.gz

# 构建
./gradlew build
./gradlew runClient     # 客户端必须实测
./gradlew runServer     # 服务端 + RCON 断言
```

约定：
- 映射统一 `officialMojangMappings()`；AT 一律转 `accesswidener`。
- 编码守卫：写中文后立即扫 U+FFFD（沿用 `touhou_little_maid_futo/port/check-encoding.ps1`）。
- 大文件禁用批量插入式改写，改用精确替换 + `git diff --stat` 自查。
- 每个里程碑一个 commit，commit message 用短语（沿用上游风格）。
