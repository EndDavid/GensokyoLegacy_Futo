# D. PortingLib 覆盖审计 & 运行时验证矩阵

> 审计员：portinglib-runtime（team task-4）
> 时间：2026-11-30 20:20（Asia/Shanghai）
> 范围：`GensokyoLegacy_Futo/`（Fabric 1.20.1 移植版）与 `_src201/GensokyoLegacy-backport/`（上游基准）
> 方法：读源码 / 读 jar 字节码清单 / 复跑 `port/audit-events.py` / 读现有日志（**未运行 gradle，未联网**）
> 标注约定：**[已确认]** = 本次直接读代码或读日志证据；**[推断]** = 由间接证据推得，未做运行时验证。

---

## 0. 一页结论

| 维度 | 结果 | 证据 |
|---|---|---|
| PortingLib 嵌入 | **35 个模块 + reach-entity-attributes，全部 36 个嵌套 jar 在成品 jar 内** | `build/libs/*.jar:META-INF/jars/`（36 项）；`port/embedded-repo.txt`（36 行） |
| PortingLib 代码真实使用 | **14 / 35 个模块被源码引用**（40 种 FQN、158 行 import）；**21 个模块零引用** | 本报告 §1.3 |
| 上游 Forge API 符号覆盖 | 上游 import 的 **111 种** Forge FQN 中，**81 种以同名 shim 存在**，**28 种改为 PortingLib / FCAP / Fabric API**，2 个通配 import | 脚本比对，§2.1 |
| 事件投递（复跑 audit-events.py） | 77 种监听事件中 **21 种"从未构造"** → 复核后：**真缺口 13 + 半缺口 1 + 误报 4 + 不适用/已替代 3** | §4 |
| 审计盲区（脚本漏报） | `BlockEvent.BreakEvent` 只有一处投递（锚的投掷路径），**常规挖掘无人投递** | §4.3 |
| 客户端 / 整合服 | **基本可用**：启动、进世界、22 个公共订阅类 + 17 个客户端订阅类注册、REI/Patchouli/Trinkets/眼镜/帽子全部有实测记录 | §5.1 |
| 专用服务端 | **❌ 未达生产可用**：能启动（`Done (1.865s)`）但有 4 类 server-only 缺陷 | §5.2，`server-smoke.log` |
| 数据层标签 | **`forge:` 命名空间未迁移**：82 条配方引用 `forge:dyes/*`（无人提供），`#forge:bosses` 缺失导致雨伞黑名单整表加载失败 | §2.3 |
| B1/B2/B3/B7/B8 | B1 ✅、B2 ⚠️未验证、B3 ⚠️部分、**B7 ❌未接线（0 注册点）**、B8 ✅接线（无端到端记录） | §5.3 |
| C5/C6/C7/C8 | C5 ✅已实现、C6 ⚠️无求值入口（当前 0 数据使用）、C7 ⚠️无消费者、C8 设计上空事件 | §5.3 |
| API 层完成度（估计） | **符号层 ~98%（109/111）；运行时语义层 ~75–80%** | §6 |

一句话：**PortingLib 该用的地方基本都用上了（流体/模型生成/多部位实体/战利品/ToolAction/菜单），没被用上的 21 个模块属于"内嵌但零引用"；真正拖后腿的不是 PortingLib，而是自研事件/能力/标签/`@OnlyIn` 语义四处。**

---

## 1. PortingLib 清单与真实使用率

### 1.1 模块清单（`libs/` 与 `libs-maven/` 各 35 个，逐字节相同）

`libs/porting_lib_*.jar` = 35 个，`libs-maven/gl/embedded/porting_lib_*/<ver>/*.jar` = 35 个；
逐字节比较：**34 个 hash 相同**，`porting_lib_tags` 仅文件名不同（`libs/...-2.3.8+1.20.1.jar` vs
`libs-maven/.../3.0/porting_lib_tags-3.0.jar`，内容 hash 相同，jar 内 `fabric.mod.json` 的 version 就是 `3.0`）。
共 **1116 个 class，3.3 MiB**（嵌进 jar 后成品 jar 10.7 MB）。

| 模块（`porting_lib_*`） | 类数 | 源码 import 行 |
|---|---:|---|
| `base` | 362 | ✅ 11 |
| `entity` | 174 | ✅ 11 |
| `accessors` | 65 | — |
| `extensions` | 51 | — |
| `models` | 49 | ✅ 2 |
| `transfer` | 49 | — |
| `tool_actions` | 35 | ✅ 8 |
| `model_generators` | 34 | ✅ 64 |
| `fluids` | 29 | ✅ 41 |
| `config` | 25 | — |
| `data` | 24 | ✅ 10 |
| `loot` | 21 | ✅ 4 |
| `gametest` | 17 | — |
| `model_loader` | 16 | — |
| `tags` | 16 | ✅ 4 |
| `chunk_loading` | 15 | — |
| `client_events` | 14 | — |
| `common` | 14 | ✅ 1 |
| `items` | 13 | ✅ 2 |
| `obj_loader` | 13 | — |
| `core` | 10 | — |
| `utility` | 9 | ✅ 1 |
| `brewing` | 8 | — |
| `registries` | 8 | ✅ 1 |
| `mixin_extensions` | 7 | — |
| `networking` | 7 | — |
| `gui_utils` | 6 | — |
| `attributes` | 5 | ✅ 3 |
| `level_events` | 4 | — |
| `asm` | 3 | — |
| `lazy_registration` | 3 | — |
| `model_materials` | 3 | — |
| `recipe_book_categories` | 3 | — |
| `blocks` | 2 | — |
| `model_builders` | 2 | — |

> 引用列 = 该模块被源码 import 的**行数**（同一文件多行算多次）；"—" = 0 引用。

### 1.2 坐标与 gradle include

- `port/embedded-repo.txt`：36 行，全部 `gl.embedded:<module>:<ver>`，`porting_lib_tags` 的版本是 **3.0**（与 jar 内版本一致，[已确认] §1.1）。
- `build.gradle:188-193`：逐行 `modImplementation line` + `include line` → 每个模块都嵌进成品 jar；`build.gradle:121-127` 声明 `libs-maven` 为 `gl.embedded` 组来源。
- **注释与实现不一致 [已确认]**：`build.gradle:175-176` 写"`porting_lib_config` is deliberately absent（避免与 FCAP 的 night-config 重复类）"，但 `embedded-repo.txt:10` 有 `porting_lib_config`，成品 jar 里也确有 `META-INF/jars/porting_lib_config-2.3.8+1.20.1.jar`，运行时 mod 列表里也有（`server-smoke.log:83`）。
  实测该 jar **不含 night-config 类**（`com/electronwill/*` = 0），night-config 只在 FCAP 里（160 个类），所以**当前没有重复类冲突**；但这句注释已过时，或应删 `porting_lib_config` 一行，二者取一。
- **重复副本 [已确认]**：`libs/porting_lib_*.jar` 与 `libs-maven/.../*.jar` 内容相同（34/35 同 hash，余 1 同内容不同名）。`build.gradle` 只对 `libs/` 里少数 jar 用 `files(...)`；`gl.embedded:*` 走 maven 坐标。两套 3.3 MiB 副本属仓库卫生问题（flatDir `libs` 声明在前、maven 在后，实际谁被 `modImplementation` 命中需跑 gradle 才能定论 → **[推断]** 大概率 flatDir 命中 `libs/`，`include` 必须走 maven）。

### 1.3 源码真实引用（按"引用模块 → 提供该 FQN 的 jar"映射）

`grep -roE 'io\.github\.fabricators_of_create\.porting_lib\.[\w.]+' src/main/java` 共 **178 处**，
去重后 **40 种 FQN、158 行 import**，落在 **14 个模块**：

| 模块 | import 行 | 主要被引用的类（次数） |
|---|---:|---|
| model_generators | 64 | `models.generators.ModelFile`(35)、`ItemModelBuilder`(6)、`BlockModelBuilder`(5)、`ModelBuilder`(5)、`MultiPartBlockStateBuilder`(4)、`ConfiguredModel`(4) |
| fluids | 41 | `fluids.FluidStack`(27)、`FluidType`(12)、`BaseFlowingFluid`(5) |
| base | 11 | `util.NetworkHooks`(10)、`util.TierSortingRegistry`(1) |
| entity | 11 | `entity.PartEntity`(6)、`IEntityAdditionalSpawnData`(5)、`ITeleporter`(1) |
| data | 10 | `data.ExistingFileHelper`(10) |
| tool_actions | 8 | `tool.ToolAction`(4)、`tool.ToolActions`(4) |
| tags | 4 | `tags.Tags`(4) |
| loot | 4 | `loot.PortingLibLoot`(3)、`IGlobalLootModifier`(2)、`LootModifier`(1) |
| models | 2 | `models.util.RenderTypeUtil`、`models.util.TransformationHelper.TransformOrigin` |
| items | 2 | `item.api.client.IItemDecorator`、`ItemDecorationsCallback.EVENT` |
| attributes | 3 | `PortingLibAttributes.{ENTITY_GRAVITY,SWIM_SPEED,STEP_HEIGHT_ADDITION}` |
| common / registries / utility | 1 / 1 / 1 | `common.util.Lazy`、`registries.RegistryEvents`、`util.CraftingHelper` |

与 Lead 给的实测数（models 67 / fluids 48 / util 14 / entity 12 / data 10 / tool 8 / loot 7 / tags 4 / item 3 / attributes 3 / registries 1 / common 1）一致：那组是**含全限定引用的出现次数**，本表是 **import 行数**。

### 1.4 零引用模块（21 个）怎么看

| 分组 | 模块 | 判断 |
|---|---|---|
| 全部 21 个零引用模块 | `accessors`、`core`、`asm`、`mixin_extensions`、`extensions`、`obj_loader`、`model_loader`、`model_materials`、`model_builders`、`networking`、`transfer`、`config`、`client_events`、`gui_utils`、`recipe_book_categories`、`blocks`、`brewing`、`chunk_loading`、`gametest`、`level_events`、`lazy_registration` | PortingLib 各模块的 `fabric.mod.json` **不互相声明 depends**（实测 35 个模块的模块间依赖数为 0），所以无法静态证明可裁剪；其中多个模块通过 `loom:injected_interfaces` 往原版类挂接口（如 `extensions`/`fluids`），删了可能连带影响其它模块的注入。**全部内嵌是当前唯一安全策略**；要裁只能用"删掉后跑客户端+服务端"验证，成本大于收益，不建议 |
| 可裁候选（6 个，共 63 类） | `config`（与 FCAP 的 config API 重复，见 §1.2）、`gametest`、`recipe_book_categories`、`obj_loader`、`model_builders`、`model_materials` | [推断] 可裁，收益约数百 KB / 少 6 个嵌套 mod；不是正确性问题 |

### 1.5 运行时证据

`server-smoke.log:74-109` 一次性列出全部 36 个嵌套 mod 被 Fabric Loader 挂载（`porting_lib_config` 在列）；
专用服务端上 PortingLib 只产生 **4 条预期内的 client-target mixin 警告**（`server-smoke.log:117-124`：
BoatRenderer / CreateWorldScreen / FishingHookRenderer / CreativeModeInventoryScreen "was not found（SERVER 环境）"），客户端上全部正常（`runclient.log` 无此警告）。**PortingLib 本身在这份服务端日志里没有任何异常**——与 Lead 的判断一致。

---

## 2. 覆盖矩阵（上游 Forge API 功能簇 → 当前状态）

### 2.1 上游用量基数 [已确认]

- 上游 `_src201/GensokyoLegacy-backport/src/main/java`：**1244 个 java 文件**，import 的 `net.minecraftforge.*` **不同 FQN 111 种**（+2 个通配 import）。
- 移植版 `src/main/java`：**2152 个 java 文件**，其中 `net/minecraftforge/**` **139 个文件 / 6978 行**，`com/tterrag/registrate/**` **61 个文件 / 6467 行**。
- 监听器：**77 种事件类型**，来自 `SubscriberRegistry` 的 22 个公共订阅类（main 入口）+ 17 个客户端订阅类（client 入口）。
- 符号级对账（脚本比对上游 import 与 `src/main/java/net/minecraftforge/**` 的类名）：
  **81/111 同名同包 shim 存在；28 个改由其它库提供；2 个通配**。28 个的分类：

| 替换去向 | 数量 | 例子 |
|---|---:|---|
| PortingLib | 19 | `models.generators.*`(7)、`Tags`、`ToolAction(s)`、`IGlobalLootModifier`、`LootModifier`、`GlobalLootModifierProvider`、`ExistingFileHelper`、`DatapackBuiltinEntriesProvider`、`PartEntity`、`IEntityAdditionalSpawnData`、`ITeleporter`、`FluidStack`、`FluidType`、`ForgeFlowingFluid`→`BaseFlowingFluid`、`TierSortingRegistry`、`TransformationHelper` |
| ForgeConfigAPIPort（jar 自带同名类） | 2 | `ForgeConfigSpec`、`fml.config.ModConfig` |
| Fabric API（语义改写） | 2 | `BiomeModifier` / `ForgeBiomeModifiers` → `BiomeModifications`（`GLBiomeSpawns`） |
| 放弃 / 改名 / 未引用 | 5 | `ForgeHooksClient`(0 引用)、`StrictNBTIngredient`(→`NBTIngredient`)、`client/gui/overlay/*` 部分、`common/util/ITeleporter` |

### 2.2 功能簇矩阵

列定义：① PortingLib 提供且在用；② PortingLib 提供但移植版仍自研（可切换）；③ 两者都没有、自研实现；④ 两者都没有、占位桩/必须补。

| # | 功能簇 | 上游用量 | 状态 | 关键实现 / 证据 |
|---|---|---|---:|---|
| 1 | 流体（FluidStack/Type/FlowingFluid） | 30 import | ① | `porting_lib.fluids.*` 41 行 import；`GLHexFluid`、`AlchemyPot`、`FluidRendering` |
| 2 | 物品/流体库存与容器搬运 | items 14 + fluids 5 | ② | 自研 `net/minecraftforge/items/*`（`ItemStackHandler.java:16`、`SlotItemHandler.java:14`、`wrapper/InvWrapper.java:12`、`ItemHandlerHelper.java:14`）、`fluids/FluidUtil.java:24`、`fluids/capability/IFluidHandler.java:10`；PortingLib `transfer` 模块内嵌却零引用 |
| 3 | 能力系统（Capability/ICapabilityProvider/AttachCapabilities） | 45+ import | ③（含 1 个 ④） | `common/capabilities/CapabilityStore.java`、`CapabilityEntityMixin`、`ChunkSerializerMixin`、`LevelChunkMixin`；**`items/BlockEntityCaps.java:22` 注册表 0 调用点（B7，④）** |
| 4 | 事件总线（Event/SubscribeEvent/IEventBus/Priority） | 25 import | ③ | `eventbus/impl/SimpleEventBus.java`（163 行，反射派发）+ `SubscriberRegistry`（21/22 类在服务端注册成功） |
| 5 | 实体事件 / 战斗 / 药水（Living*/Player*/Tick*） | event.entity 22 + TickEvent 6 + client.event 11 | ③ 为主 | 自研事件类 + mixin/桥投递；PortingLib `entity.events.*` 提供同类事件但用的是 callback 风格（②未切换，理由：切换要重写 77 种监听器） |
| 6 | 注册（ForgeRegistries/DeferredRegister/RegistryObject/IForgeRegistry） | 6+3+2+2+1 | ② | 自研 `registries/*`（`DeferredRegister.java:1`、`RegistryObject.java`、`ForgeRegistries.java`、`SimpleForgeRegistry.java`）；PortingLib `lazy_registration`（`RegistryObject`/`LazyRegistrar`）内嵌零引用 |
| 7 | 数据包注册表 / 动态注册表 | 1 (`DataPackRegistryEvent`) | ①+③ | 自研 `registries/DataPackRegistryEvent` + `RegistryManager`；`porting_lib.registries.RegistryEvents` 亦被引用 1 处。实测 dynreg dialog 22 / starter 35 / quest 27 / trade 63（docs/06 §6） |
| 8 | 模型生成 / datagen 生成器 | client.model 54 + client.event 部分 | ① | `porting_lib.models.generators.*` 64 行 import；datagen 本身不运行（`GatherDataEvent` 明确抛异常） |
| 9 | 战利品修饰器 | common.loot 3 | ① | `loot.LootModifier`、`IGlobalLootModifier`、`PortingLibLoot`；实测 3 条 modifier 加载（docs/03 §63.3） |
| 10 | ToolAction / ToolActions | 4+2 | ① | `tool.ToolAction(s)` 8 行 import |
| 11 | 多部位实体 / 跨维度传送 / 额外生成数据 | entity 4 + ITeleporter 1 | ① | `entity.PartEntity`(6)、`IEntityAdditionalSpawnData`(5)、`ITeleporter`(1) |
| 12 | 网络（SimpleChannel/NetworkHooks/C2S/S2C） | 3+1 | ② | 自研 `l2serial/network/BasePacketHandler.java`（256 行，Fabric channel，wire 格式保持上游）；PortingLib `networking.SimpleChannel` 内嵌零引用；菜单打开改用 PortingLib `util.NetworkHooks.openScreen`（10 处） |
| 13 | 配置（ForgeConfigSpec / ModConfigEvent 挂接点） | 2 (`fml.config`) | ①（FCAP） | `fml/ModLoadingContext.java:48` 转发 `ForgeConfigRegistry.INSTANCE.register(...)`；6 处 `registerConfig` 调用（`DanmakuConfig.java:93` 等）；`setActiveModId` **无调用点**（默认 `gensokyolegacy`，当前单 modid 等价，[推断] 无影响） |
| 14 | 生物群系修改 | BiomeModifier | ③（Fabric API 改写） | `GLBiomeSpawns` → `BiomeModifications.addSpawn`；实测 19 个群系 plain_fairy + 1 个 stray_ghost（docs/03 §72.3） |
| 15 | 客户端扩展（IClientItemExtensions / IClientFluidTypeExtensions / IClientItemExtensions） | client.extensions 8 | ③ | 自研 shim；PortingLib `extensions` 内嵌零引用 |
| 16 | HUD / 按键 / 资源重载 / 粒子 / 颜色 / 装饰器（注册事件） | client.event 11 | ③（已接线） | `GLClientBridges`（`GLClientFabric.java:223-229`）；实测 OVERLAYS=7 / RELOAD=3 / decorations=185 / 粒子 provider 已注册（docs/06 §3.9） |
| 17 | 创造模式页签 | 1 | ③（已接线） | `BuildCreativeModeTabContentsEvent.bridgeToFabric()`（`GensokyoLegacy.java:162`）→ `ItemGroupEvents.modifyEntriesEvent`；运行时页签 3 个（`runclient.log:216`） |
| 18 | 配方条件（ICondition/CraftingHelper） | 上游 0 次 import（类型随 l2library 合并带入） | ④（类型齐全、无求值入口） | `common/crafting/conditions/ICondition.java:17`；`data/**/recipes` 中 `"conditions"` 出现 **0 次**（当前无数据受影响） |
| 19 | 模型数据袋（ModelData/ModelProperty） | 少量 | ④（无消费者） | `client/model/data/ModelData.java:13`（`EMPTY`），源码仅 1 处 import 且未使用实际值 |
| 20 | Dist / @OnlyIn / DistExecutor 语义 | distmarker 9 | ③（语义缺失） | `api/distmarker/{Dist,OnlyIn}.java` 只是标记；**Fabric 不剥离 client 成员** → 专用服务端 4 类缺陷（§5.2） |
| 21 | ForgeHooks / ForgeEventFactory | 2+3 | ③（部分桩） | `common/ForgeHooks.java:28-47`（伤害钩子已接）、`event/ForgeEventFactory.java:30-38`（`onExplosionDetonate` 空、`getMobGriefingEvent` 恒 true） |
| 22 | ForgeGui / IGuiOverlay | client.gui 7 | ③（半死代码） | `client/gui/overlay/ForgeGui.java:61` `render()` 空方法（HUD 桥直接调 overlay，无影响） |
| 23 | 数据生成提供器（LanguageProvider/Tags providers） | common.data 4 | ② | 自研 `common/data/LanguageProvider.java`（88 行）；PortingLib `data.*Provider` 内嵌未用 |

### 2.2.1 ③（纯自研）与 ④（占位桩）明细

**③ 两者都没有、仍是自研实现 —— 列出类与验证状态：**

| 自研簇 | 代表类 | 验证状态 |
|---|---|---|
| 事件总线 | `eventbus/impl/SimpleEventBus.java`、`SubscriberRegistry` | 部分验证：客户端 22/22、服务端 21/22 类注册成功；投递率见 §4.2（81%） |
| 能力系统 | `common/capabilities/{CapabilityStore,CapabilityManager,Capability}.java`、`CapabilityEntityMixin` | 未验证（B2）；方块实体侧未接线（B7） |
| 注册表门面 | `registries/{ForgeRegistries,DeferredRegister,RegistryObject,SimpleForgeRegistry,RegistryManager}.java` | 已验证：`fireRegistries()` 后物品表 370 条（`glasses-verify-run.log:271` `item ids (370)`）、实体/方块齐全；客户端日志除 29 条 `No data fixer registered`（原版对自定义实体的正常提示）外无注册异常 |
| 网络层 | `l2serial/network/BasePacketHandler.java`（256 行） | 已验证（间接触发）：对话（`options=2` + 点击回传）、配置同步包都在同一条通道上（docs/03 §62/§67） |
| 伤害/爆炸钩子 | `common/ForgeHooks.java`、`event/ForgeEventFactory.java` | B1 已验证；爆炸侧**未接**（§2.2 ④） |
| 群系修改 | `init/GLBiomeSpawns`（Fabric API 改写） | 已验证：19 个群系带 `plain_fairy` + 1 个群系带 `stray_ghost` |
| 客户端扩展/桥 | `GLClientBridges`、`client/extensions/*` | 已验证（HUD/按键/重载/颜色/装饰器/粒子） |
| 模型数据袋 / 条件 | `client/model/data/ModelData.java`、`common/crafting/conditions/ICondition.java` | 无消费者（C6/C7），当前 0 影响 |
| Dist 语义 | `api/distmarker/{Dist,OnlyIn}.java` | **语义缺失**：Fabric 不剥离 client 成员 → 专用服务端 4 类缺陷（§5.2） |

**④ 两者都没有、是占位桩（必须补）：**

| # | 桩 | 现状 | 后果 | 补法 |
|---|---|---|---|---|
| D1 | `items/BlockEntityCaps.register(...)` | 注册表存在，**0 个注册调用** | 漏斗/自动化读不到炼金锅（B7） | 1–3 行（BE 的 `getItemCap` 已在 `AlchemyPotBlockEntity.java:352`） |
| D2 | `event/ForgeEventFactory.onExplosionDetonate` + `ExplosionEvent.Detonate.affected` | 空方法 / 恒空表 | 爆炸实体过滤与爆炸药水联动失效 | 在 `Explosion#explode`/`finalizeExplosion` 处填充 affected 再 post |
| D3 | `common/ForgeHooks.onLivingUseTotem` | 空方法 | 自定义图腾逻辑（上游 Curios 兼容已移出）无效果 | 低优先级；或删除调用 |
| D4 | `client/gui/overlay/ForgeGui.render` | 空方法 | 无（HUD 桥直接调 overlay） | 删除死代码 |
| D5 | `@OnlyIn` / `Dist` 语义 | 只是标记，无剥离 | **专用服务端不可用**（`GensokyoLegacy` 订阅失败、`RayTraceUtil`/`EntityMixin`/`MenuLayoutConfig`） | 拆 client 类 + `DistExecutor` 守卫 + 客户端 mixin 配置（§5.2） |
| D6 | `GatherDataEvent` 的 provider 层 | datagen 不运行 | 无（JSON 已随包发布）；但它是 D5 在服务端的触发点 | 只要把 `GensokyoLegacy.gatherData` 移出公共订阅类即可 |
| D7 | `CraftingRemainingItems` 注册 | 只在 `commonSetup`（`:266-270`） | 专用服务端上因订阅失败而**不注册** → 药水瓶的"用后返还玻璃瓶"在服务端失效 | 随 D5 一起解决，或移到 `onInitialize` |

### 2.3 数据层缺口（不属于 Java API，但属于"移植覆盖"，必须写）

| 缺口 | 证据 | 影响 |
|---|---|---|
| **`forge:` 标签未迁移到 `c:`** | 82 条配方引用 `forge:dyes/<color>`（`grep -rl 'forge:dyes' src/main/resources/data/gensokyolegacy/recipes` = 82）；项目中 `data/forge/tags/**` **不存在**（只有 `data/forge/loot_modifiers/global_loot_modifiers.json`）；`libs/` 与 `_ref+lib_mods/` 全部 jar 里 `data/forge/tags/` = 0；PortingLib tags 3.0 只给 `data/c/tags/**` | 布垫/暖帘/纸箱等 82 条染色配方**无法合成**（空 tag → ingredient 不匹配） |
| `#forge:bosses` 缺失 | `data/gensokyolegacy/tags/entity_types/umbrella_capture_blacklist.json` 引用 `#forge:bosses`；每次启动报 `Couldn't load tag ... missing following references: #forge:bosses (from fabric)`（`runclient.log:246`、`genserver.log:177`、`server-smoke.log:207`、`glasses-verify-run.log:246`） | 雨伞捕获黑名单整表加载失败 → boss/warden 可能被伞捕获 |
| 遗留 Forge/NeoForge 路径 | `data/gensokyolegacy/forge/biome_modifier/{plain_fairy,stray_ghost}.json`（已由 `GLBiomeSpawns` 代码替代，JSON 成死数据）；`data/neoforge/tags/damage_type/is_magic.json`（1 个文件，无人读） | 无功能影响，属清理项 |

> 修法建议：把 82 条配方里的 `forge:dyes/<c>` 改成 Fabric 惯例 `c:dyes/<c>`（PortingLib tags 3.0 已提供），或补 16 个 `data/forge/tags/items/dyes/<c>.json` 转发到 `c:`；`#forge:bosses` 改成 `#c:bosses`（`porting_lib.tags.Tags.EntityTypes.BOSSES` 对应的就是 `c:bosses`）。两者都是纯 JSON 改动，成本极低、影响 82 条配方 + 伞。

---

## 3. 自研 shim 与 PortingLib 重复清单

范围：`src/main/java/net/minecraftforge/**` 中 PortingLib 有等价物的类。判定：**保留**（有硬理由）/ **可切换**（成本低可换）/ **建议切换**。

| # | 自研类（file:line） | PortingLib 等价物 | 判定 | 理由 / 成本 |
|---|---|---|---|---|
| 1 | `items/ItemStackHandler.java:16` | `transfer.item.ItemStackHandler` | **可删 / 可切换** | 全树 **0 个使用点**（`grep "ItemStackHandler"` 仅命中自身 3 个构造器）→ 死代码；真正在用的是手写的 `IItemHandlerModifiable` 实现（`DollLoadoutItemHandler.java:20`、`HakkeroHandler.java:19`、`TalismanPocketItemHandler.java:15`）与 `InvWrapper`。删掉或换成 PortingLib 版都不影响行为 |
| 2 | `items/SlotItemHandler.java:14` | `transfer.item.SlotItemHandler` | 保留 | 同上；6 处 |
| 3 | `items/wrapper/InvWrapper.java:12`、`PlayerInvWrapper` | `transfer.item.ItemStackHandlerContainer`（语义不同） | 保留 | PortingLib 用 `Storage`/`SlottedStackStorage`，不是 `Container` 适配器；10+5 处 |
| 4 | `items/ItemHandlerHelper.java:14` | `transfer.item.ItemHandlerHelper` | 可切换 | 函数级等价，14 处；切换成本低但收益也低 |
| 5 | `fluids/FluidUtil.java:24` | `transfer.util.FluidUtil`（PortingLib 版只有翻译工具，无容器步骤） | 保留 | 注释已说明；自研版含容器注册表（桶 3 个）+ SIMULATE/EXECUTE 两段式；11 处 |
| 6 | `fluids/capability/IFluidHandler.java:10` | Fabric `Storage<FluidVariant>`（PortingLib 用它） | 保留 | 35 处引用 + 上游 API 契约；默认桶/自定义罐（`BaseTank`）都实现它 |
| 7 | `registries/RegistryObject.java`（137 行） | `lazy_registration.util.RegistryObject` | 保留 | 84 处引用；Registrate（61 文件）依赖 Forge 的 `RegistryObject` API 形状 |
| 8 | `registries/DeferredRegister.java`（133 行） | `lazy_registration.util.LazyRegistrar` | 保留 | 23 处 + Registrate；`flush()` 语义已按 Forge 实现（含 `ORDER` 顺序） |
| 9 | `common/util/Lazy.java:9` | `common.util.Lazy` | **建议切换** | 仅 4 处引用，且项目已在 `GLProbe.java` 用 PortingLib Lazy（1 处）→ 两套并存，统一到 PortingLib 成本极低 |
| 10 | `network/NetworkHooks.java:13` | `base.util.NetworkHooks`（已在用） | 保留（收窄） | 只剩 `getEntitySpawningPacket` 一个方法（注解说明 Fabric 不需要），可删；`openScreen` 调用点已全部走 PortingLib（10 处） |
| 11 | `client/extensions/common/IClientItemExtensions.java` | PortingLib `extensions.ItemExtensions` | 保留 | 语义不同（Forge 的 client-only 扩展入口），且 PortingLib 的注入接口是另一种形状 |
| 12 | `client/gui/overlay/ForgeGui.java` | `gui_utils.GuiHooks`（部分） | 保留（死代码） | `render()` 空实现，仅 HUD 桥用 `ForgeGui` 包 `minecraft.gui`；无功能影响 |
| 13 | `event/entity/living/{LivingAttack,Hurt,Damage,Death}Event` 等 | `entity.events.*` 同名事件 | 保留 | 事件总线架构不同（注解总线 + 自研 `SimpleEventBus`），改 PortingLib 等于重写 77 种监听器 |
| 14 | `registries/DataPackRegistryEvent` | `registries.RegistryEvents`（已用 1 处） | 保留 | 两套并存：`DataPackRegistryEvent` 是 Forge 形状，`RegistryEvents` 只用于动态注册表 setup |
| 15 | `data/event/GatherDataEvent.java` | `data.*Provider` 家族 | 保留（死） | datagen 明确放弃；但它**正是专用服务端订阅失败的元凶**（§5.2 问题 1），建议把 `GensokyoLegacy.gatherData` 移出订阅类或改签名 |

---

## 4. 事件投递复核（`port/audit-events.py` 当前 21 种逐个判定）

复跑命令：`python port/audit-events.py`（当前输出 `listened event types: 77 / never posted: 21`；
`port/event-audit.txt` 是 2026-11-28 的旧输出 55 种，**已过期**，勿引用）。
脚本方法学缺陷：① 收集"posting site"时**排除了 `net/minecraftforge/**`**，于是 shim 内构造/投递的事件被误判；② 只认 `new X(...)`/`post(new X(...))`，不认 `bus.post(event)` 变量形式；③ 不看"构造了一次但常规路径没投递"。

### 4.1 判定表

| # | 事件 | 判定 | 证据（构造/投递点） | 受影响玩法 |
|---|---|---|---|---|
| 1 | `AddReloadListenerEvent` | **不适用（已替代）** | 无投递；`ServerDataReloadBridge.register()`（`init/GensokyoLegacy.java:129`）→ `PacketHandlerWithConfig.fabricReloadListeners()`（`serial/config/PacketHandlerWithConfig.java:38`）。旧监听器仍在（`l2library/init/events/GeneralEventHandler.java:22`）但死 | 无（实测 `Registered 4 server data reload listeners`，`server-smoke.log:140`） |
| 2 | `BlockEvent.EntityPlaceEvent` | **真缺口** | 全树无 `new EntityPlaceEvent` | 眩晕不禁放方块（`StunEventHandlers.java:79`） |
| 3 | `ComputeFovModifierEvent` | **真缺口** | 无构造 | 锚蓄力 FOV 缩放失效（`GLClientEventHandlers.java:159`） |
| 4 | `EntityJoinLevelEvent` | **真缺口** | 无构造 | 娃娃 `onJoinLevelCheck()`（`DollEventHandlers.java:76`、`BaseDollEntity.java:464`）；弓箭暴击/强度加成（`l2damagetracker/.../AttackEventHandler.java:76`） |
| 5 | `EntityTravelToDimensionEvent` | **真缺口** | 无构造 | `IDimensionBoundEntity` 无法阻止跨维度（`MiscEventHandlers.java:126`） |
| 6 | `ExplosionEvent.Detonate` | **半缺口（误报 + 语义偏差）** | 构造+投递在 shim：`ForgeEventFactory.java:30`（由 `l2library/init/explosion/ExplosionHandler.java:13` 经 `onExplosionStart` 调用）→ 脚本因排除 shim 判"未构造"。但：(a) 仅 `BaseExplosion` 路径；(b) `Detonate.affected` 恒为空表（`ExplosionEvent.java:30`），`GeneralEventHandler.onDetonate` 的 `removeIf` 永远无效；(c) `onExplosionDetonate` 是空方法（`ForgeEventFactory.java:36`）→ **原版爆炸不投递** | 爆炸药水联动 / 实体伤害过滤（上游 `BaseExplosion.hurtEntity`） |
| 7 | `GatherDataEvent` | **不适用（datagen 放弃）** | 无人投递（`GensokyoLegacy.gatherData` 直接抛异常，`init/GensokyoLegacy.java:279-284`） | 无；**但它是服务端问题 1 的根因** |
| 8 | `InputEvent.InteractionKeyMappingTriggered` | **真缺口** | 无构造 | 附身头（`HeadPossession.onInteract` `:75`，左键退出/右键交互）全失效；`GLClientEventHandlers.onInteractKey:47` 死 |
| 9 | `InputEvent.MouseScrollingEvent` | **真缺口** | 无构造 | l2itemselector 滚轮切换（`ClientGeneralEventHandler.java:74`） |
| 10 | `LivingDamageEvent` | **误报（已投递）** | `ForgeHooks.onLivingDamage`（`common/ForgeHooks.java:35-38`）← `LivingEntityDamageMixin.java:50` + `l2damagetracker/mixin/LivingEntityMixin.java:29` | 无（已实测 `p2test ... hurtSeen=10`，docs/03 §74.2） |
| 11 | `LivingEntityUseItemEvent.Start` | **真缺口** | 无构造 | 眩晕不禁用物品（`StunEventHandlers.java:38`） |
| 12 | `LivingEntityUseItemEvent.Tick` | **真缺口** | 无构造 | 眩晕 + FOODIE 进食加速（`StunEventHandlers.java:43`、`MobEffectEventHandlers.java:27`） |
| 13 | `LivingEvent.LivingJumpEvent` | **真缺口** | 无构造 | 眩晕不禁跳（`StunEventHandlers.java:30`） |
| 14 | `LivingEvent.LivingTickEvent` | **真缺口** | 无构造 | 猫铃铛下马（`MiscEventHandlers.java:111`） |
| 15 | `LivingHurtEvent` | **误报（已投递）** | `ForgeHooks.onLivingHurt`（`ForgeHooks.java:28-32`）← `LivingEntityDamageMixin.java:45` | 无 |
| 16 | `RegisterCapabilitiesEvent` | **按设计空事件（C8）** | `common/capabilities/RegisterCapabilitiesEvent.java:15` `register()` 空体；能力走 `CapabilityManager.get(token)`（`:19`）惰性建 | 无（见 §5.3 C8） |
| 17 | `RegisterEvent` | **误报（已投递）** | shim 内 `RegisterEvent.all()`（`registries/RegisterEvent.java:67-89`）+ `FMLJavaModLoadingContext.fireRegistries()`（`:40-46`，`GensokyoLegacy.java:147` 调用） | 无；docs/06 §3.10 "自定义配方组件未注册" 的判断**已过时**（`L2Library.registerRecipeSerializers` 会收到事件） |
| 18 | `RenderBlockScreenEffectEvent` | **真缺口** | 无构造 | `LavaEffectsHelper.noFire` 的火焰 overlay 屏蔽失效（`GLClientEventHandlers.java:136`） |
| 19 | `RenderHandEvent` | **真缺口** | 无构造 | 附身头视角下第一人称手臂未隐藏（`HeadPossession.onRenderHand:90`、`GLClientEventHandlers.java:52`） |
| 20 | `ViewportEvent.RenderFog` | **真缺口** | 无构造 | 岩浆视力雾效失效（`GLClientEventHandlers.java:145`） |
| 21 | `Object` | **误报（脚本伪影）** | `SimpleEventBus` 的泛型 `listen(Class<E>)`/`post(Object)` 参数被脚本当成事件类型 | 无 |

### 4.2 汇总

| 判定 | 数量 | 清单 |
|---|---:|---|
| 真缺口（完全没有投递） | **13** | EntityPlace、ComputeFov、EntityJoinLevel、TravelToDimension、InteractionKeyMapping、MouseScrolling、UseItem.Start、UseItem.Tick、LivingJump、LivingTick、RenderBlockScreenEffect、RenderHand、RenderFog |
| 半缺口（有路径但不完整/语义错） | **1** | ExplosionEvent.Detonate |
| 误报（已投递） | **4** | LivingHurt、LivingDamage、RegisterEvent、`Object` |
| 不适用 / 已替代 | **3** | AddReloadListener（桥替代）、GatherData（datagen 放弃）、RegisterCapabilities（设计上空） |

即：77 种监听事件里**实际有效投递 60 种（78%）**，扣掉 3 种不适用后 **60/74 ≈ 81%**。

### 4.3 审计盲区（脚本查不到、但确实是缺口）

| 事件 | 现状 | 影响 |
|---|---|---|
| `BlockEvent.BreakEvent` | 全网只有 1 处构造：`content/entity/misc/anchor/AnchorHookEntity.java:444`（锚的左键路径）；常规挖掘没有 mixin/回调投递 | 眩晕**不阻止挖掘**（`StunEventHandlers.onBreakBlock:73`）；锚的 "破坏方块" 逻辑只在它自己那条路径生效 |
| `PlayerInteractEvent.LeftClickEmpty` | 客户端上升沿投递（`client/GLClientFabric.java:167` 的 `leftClickEmpty`），但脚本无法伪造按键 → 只有代码审查（docs/03 §72.2） | 锚左键投掷、娃娃空手左键——**未经运行时验证** |

---

## 5. 运行时验证矩阵

### 5.1 客户端 / 整合服（基本可用）

| 系统 | 验证方式 | 结论 | 证据 |
|---|---|---|---|
| 客户端启动 / 进存档 | `runClient`（多次，最近 3 次 19:22 / 19:44 / 20:02） | ✅ 已验证 | `runclient.log:139` `Registered 22 event subscribers`；无崩溃、无 mixin 失败；仅 2 条非致命日志（可选 frex 类缺失、`#forge:bosses` 标签错误） |
| 内容注册（物品/方块/实体/模型） | 静态对账 | ✅ 已验证 | 369 物品、`models/item` 或 `blockstates` 369/369、贴图 702=702、客户端模型加载错误 0（docs/03 §46.1） |
| 实体渲染器 / 渲染层 / 饰品渲染器 | 启动日志 | ✅ 已验证 | `runclient.log:211` 28 entity renderers；`:217` 3 hat + 1 glasses trinket renderers；`:223` `Registered 188 block render layers from render_type` |
| 创造模式页签（C5） | 日志 + 代码 | ✅ 已接线 | `runclient.log:216` `creative tabs: [farmersdelight:main, geckolib:..., gensokyolegacy:{building_blocks,ingredients,natural_blocks}, ...]`；`GensokyoLegacy.java:162` |
| Tick 三事件 | `-Dgl.p0test` 计数 | ✅ 已验证 | 100 tick 内 server=104 player=181 client=158（docs/03 §72.1） |
| 交互簇（右键方块/物品/实体/左键方块） | `-Dgl.p0test` / 桥计数 | ✅ 已验证（`LeftClickEmpty` 仅代码审查） | rightBlock=2 rightItem=1 leftBlock=2 entity=2（docs/03 §72.2） |
| 玩家生命周期 / 追踪同步 | `-Dgl.p1test` | ✅ 已验证 | login=1 start=85/168 stop=1/85 respawn=1 clone=1；NPE=0（docs/03 §73.3） |
| 战斗簇（Attack/Crit/Shield） | `-Dgl.p2test` | ✅ 已验证 | attack=1 crit=1 shield=1 xpDrop=1 hurtSeen=10（docs/03 §74.2） |
| 伤害管线（B1） | mixin + 上条 | ✅ 已验证（有已知数值偏差） | `LivingEntityDamageMixin.java:30-59`（`:34` LivingAttack / `:44` onLivingHurt / `:49` onLivingDamage / `:54` LivingDeath）；`l2damagetracker/mixin/LivingEntityMixin.java:26-36` 把 `LivingDamage` 挪到护甲后；**`LivingHurt` 仍在护甲前**（偏差已在 `LivingEntityDamageMixin` 注释登记） |
| 药水/效果（Applicable/Expired） | `-Dgl.p2test` | ✅ 已验证 | applicable=1 expired=1（docs/03 §74.2） |
| 区块/世界事件（ChunkLoad/Watch/DatapackSync） | `-Dgl.p2test` | ✅ 已验证（unwatch/unload 场景未触发） | chunkLoad=841 watch=625 datapack=1（docs/03 §74.2） |
| 物品簇（拾取/铁砧/tooltip/经验） | `-Dgl.p2test` | ✅ 已验证 | pickup=19 anvil=5 tooltip=1392（docs/03 §74.2） |
| 对话系统（含分支/点击回传） | `-Dgl.dialogtest` | ✅ 已验证 | options=2、往返成功（docs/06 §6；§67.4） |
| 动态数据包注册表 | `dynreg` 计数 | ✅ 已验证 | dialog 22 / starter 35 / quest 27 / trade 63（docs/06 §6） |
| 战利品修正器 | `-Dgl.loottest` | ✅ 已验证 | `3 global loot modifiers loaded`（docs/03 §63.3，解码失败计数 0） |
| 自然生成 | `-Dgl.structtest`/计数 | ✅ 已验证 | `biomes with plain_fairy=19 stray_ghost=1`（docs/03 §72.3） |
| 结构 / 床链接 | `-Dgl.structtest` | ✅ 已验证 | locatedBlocks=2 linked=2 youkaiNearby=1（docs/06 §6） |
| 椅子 / 床（真实点击路径） | `-Dgl.chairtest`/`-Dgl.bedtest` | ✅ 已验证 | 客户端与服务端双侧回读一致（docs/03 §58.2/§60） |
| 铜币投掷与弹幕渲染队列 | `rendertrace`/`flushtrace` | ✅ 已验证 | 19 帧绘制、队列非零（docs/03 §70.4） |
| `/gensokyo` 全部子命令 | `-Dgl.cmdtest`（op 逐条） | ✅ 已验证 | 20 条通过（docs/03 §71.3） |
| 帕秋莉手册 | 加载日志 + 配方修 | ✅ 已验证 | 116/116 条目、`preloaded 116 jsons`（docs/03 §46.2） |
| REI 联动 | `-Dgl.reishot` | ✅ 已验证 | 6 categories / total=26、135 displays、页面截图（docs/03 §75.4） |
| Trinkets 饰品 | `-Dgl.trinkettest` | ✅ 已验证 | entitySlots=[head,chest,hand]、canInsert=true、equipped=true（docs/03 §76.4/76.5） |
| 属性页（含 15 行百分比属性） | `-Dgl.tabtest` + 截图 | ✅ 已验证 | 属性页 15 行与上游逐项一致（docs/03 §77.4/77.5） |
| 植物/裁剪渲染层 | 截图 | ✅ 已验证 | 188 个方块渲染层自动推导（docs/03 §78.4 + `runclient.log:223`） |
| 宴会第三方菜肴 | `-Dgl.foodtest` | ✅ 已验证（FD/KC；PlateFood 仅静态核对） | claimed=160、serves 数正确（docs/03 §79.5/79.6） |
| 奇怪眼镜（11-30 修复） | `-Dgl.glassestest` | ✅ 已验证 | `head slot: wearing=true`、`face slot: wearing=true`（`glasses-verify-run.log:354,358`） |
| koishi_hat 头部渲染（11-30 修复） | `-Dgl.hattest`/probe | ✅ 已验证 | `hat render koishi_hat: modeled=true clientModel=false`（`koishi-hat-verify-run.log:350`） |
| 炼金锅（UI/配方） | 手动 + 文档 | ✅ 界面可用；**漏斗/能力交互未验证** | docs/06 §4.3 |
| 流体渲染 | 日志/截图 | ✅ 基本可用 | `FluidRendering` + PortingLib `SimpleFluidRenderHandler`（docs/03 §32.2） |

### 5.2 专用服务端（❌ 未达生产可用）

`server-smoke.log`（2026-11-30 20:14，Lead 跑的 `./gradlew runServer --offline`，18845 行）：
**能启动** `Done (1.865s)!`（`:435`）、能加载世界，但有 4 类 server-only 缺陷：

| # | 缺陷 | 证据 | 影响 |
|---|---|---|---|
| 1 | **整个订阅类注册失败**：`Could not register event subscribers: dev.xkmc.gensokyolegacy.init.GensokyoLegacy`（`server-smoke.log:141`），异常 `Cannot load class net.minecraft.client.Minecraft in environment type SERVER`（`:142`），栈 `SimpleEventBus.registerAnnotated(SimpleEventBus.java:134)` → `Class.getDeclaredMethods0`。随后 `Registered 21 event subscribers`（`:164`，客户端是 22）。触发点定位到该类唯一的"数据生成"订阅方法 `gatherData(GatherDataEvent)`（`GensokyoLegacy.java:279-284`）：`GatherDataEvent` 字段类型是 PortingLib 的 `ExistingFileHelper`（`GatherDataEvent.java:21`），而该类**内部引用 `net.minecraft.client.Minecraft`**（jar 内常量 `net/minecraft/class_310`；`javap` 确认无接口、为方法体引用）→ [推断] 反射/类加载沿该类型链在服务端触发 client 类加载；确切 JVM 机制未做最小复现，但"把该方法移出公共订阅类"是可一步验证的修法（附录 B #7） | 该类的 `commonSetup(FMLCommonSetupEvent)`（`GensokyoLegacy.java:242`）与 `gatherData` 都不注册；`fireCommonSetup()` 照发但没人收 | BlockFoods / ProjectileDispenser / **CraftingRemainingItems**（`:266-270`）/ 菜单监听 / **TerraBlender 主世界区域**都不执行。实测：客户端 `Registered region gensokyolegacy:magical_forest`（`runclient.log:210`），服务端 **0 条**（只有 vanilla overworld/nether，`server-smoke.log:353-354`） |
| 2 | **`RayTraceUtil` 类初始化失败**：`Cannot load class net.minecraft.client.player.LocalPlayer`（`:419`），每 tick 刷 `error invoking ... GeneralEventHandler.serverTick`（`:436,467,498,...`），共 **575 次**，日志跨度 `20:14:14–20:14:42`（28 秒，约 20 次/秒） | `util/raytrace/RayTraceUtil.java:32` `new EnderEntityTarget()` → 该类引用 `Proxy.getClientPlayer()`（`l2library/util/Proxy.java:20-21`，返回 `LocalPlayer`，带 `@OnlyIn(Dist.CLIENT)`） | 服务端 L2 target 同步链路废掉 + 日志刷屏 |
| 3 | **加载带发光标记的实体 NBT 抛异常**：`net.minecraft.ReportedException: Loading entity NBT`（`:381`），根因 `Entity.handler$...$l2library_overrideClientGlow_isCurrentlyGlowing` → `LocalPlayer`（`:427-430`） | `dev/xkmc/l2library/mixin/EntityMixin.java:12-13` 的 `@Inject method="isCurrentlyGlowing"` 访问 `EntityTarget.LIST`（`util/raytrace/EntityTarget.java:17`，其 `tickRender` 标了 `@OnlyIn(Dist.CLIENT)` `:42`） | **实体丢失**（服务器无法加载发光实体） |
| 4 | **3 份 GUI 布局配置反序列化失败**：`data/gensokyolegacy/l2library_config/menu_layout/{doll_loadout,mini_hakkero,talisman_pocket}.json` 反序列化 → `MenuLayoutConfig` → `AbstractContainerScreen`（`server-smoke.log:263,300,337` 三条同构栈；旧日志 `genserver.log:201`） | `l2library/base/menu/base/MenuLayoutConfig.java` 标了 `@OnlyIn`（`grep @OnlyIn` 命中），其字段类型是 client 类 | 服务端缺 3 份菜单布局配置（GUI 数据不同步） |

**根因归类 [已确认]**：Forge 的 `@OnlyIn(Dist.CLIENT)` 会**剥离** client-only 成员；Fabric **没有剥离语义**，于是"公共类里的 client-only 成员/字段类型"在专用服务端一被类加载/反射就炸。这不是 PortingLib / FCAP 的问题（§1.5 已确认 PortingLib 只有 4 条预期警告）。
**推荐修法**（按性价比）：① 把 `GensokyoLegacy` 里 client 相关订阅方法（`gatherData` 的 `ExistingFileHelper` 字段链）拆到单独的 client 类 / 改成不同签名；② `RayTraceUtil`/`EntityTarget`/`Proxy` 的 client 成员拆到 `client/` 子包 + `DistExecutor` 守卫；③ `MenuLayoutConfig` 的 client 字段改成 `Object`/反射或在服务端跳过；④ 把 `EntityMixin` 的 glow 注入挪到 `client` mixin 配置（`gensokyolegacy.mixins.json` 的 `client` 段），服务端改用 `require=0` 的空实现。

### 5.3 B1 / B2 / B3 / B7 / B8 / C5–C8 真实状态（读代码判定）

| 编号 | 旧文档说法 | **当前真实状态** | 证据 |
|---|---|---|---|
| **B1 伤害管线** | `ForgeHooks` 无人调用（docs/04） | ✅ **已接线并已验证**（有数值偏差：`LivingHurt` 在护甲前 fired） | `LivingEntityDamageMixin.java:34`（LivingAttack）、`:44`（onLivingHurt）、`:49`（onLivingDamage）、`:54`（LivingDeath），mixin 已登记（`gensokyolegacy.mixins.json:21`）；`l2damagetracker` 的 `WrapOperation` 把 `LivingDamage` 挪到 `getDamageAfterMagicAbsorb` 之后（`l2damagetracker/mixin/LivingEntityMixin.java:26-36`）；实测 hurtSeen=10 |
| **B2 能力持久化** | 未真机验证（docs/04） | ⚠️ **代码就位、mixin 已登记、仍无存档往返验证** | `CapabilityEntityMixin`（`ForgeCaps`/`ForgeData` 写入 `saveWithoutId`/`load`）、`ChunkSerializerMixin`（write/read + `ChunkCaps` stash）、`LevelChunkMixin`（构造 TAIL 应用）；三者都在 `gensokyolegacy.mixins.json:10,13,20`。**没有任何日志/测试记录证明"存档→退出→重进"数据仍在** |
| **B3 玩家能力同步** | 依赖 PACKET_HANDLER（docs/04） | ⚠️ **部分接线**：4 个钩子已接（JOIN / COPY_FROM / START_TRACKING / END_WORLD_TICK），**缺 STOP_TRACKING**；无 `PlayerCapToClient` 被客户端消费的运行时证据 | `l2library/init/events/CapabilityEvents.java:28-45`；`init()` 在 `GensokyoLegacy` 静态块调用（`:71`）；`PlayerSyncBridge` 单独投递 Forge 侧 `PlayerEvent.*`（`init/PlayerSyncBridge.java:49-87`）。docs/03 §73.3 的 p1test 只证明玩家事件投递，**不含能力包** |
| **B7 方块实体能力** | 「按类型注册表，待注册各处 IItemHandler 提供者」 | ❌ **未接线（真缺口）**：`BlockEntityCaps.register(...)` **全树 0 个调用点** → `get()` 永远返回 null。**但方块实体侧的 getter 已经写好了**：`AlchemyPotBlockEntity.getItemCap(Direction)`（`AlchemyPotBlockEntity.java:352`）返回 `new InvWrapper(items)`（`:77`）→ 只差 1–3 行注册 | `items/BlockEntityCaps.java:22`（register）/`:29`（get）；消费方 `content/attachment/home/core/HomeSearchUtil.java:68`、`entity/behavior/task/marisa/MarisaTaskUtil.java:87`、`l2modularblock/impl/BlockEntityBlockMethodImpl.java:95` → **炼金锅漏斗/自动化、房屋容器搜索、Marisa 取容器全部拿到 null** |
| **B8 容器菜单** | 「需 ExtendedScreenHandlerFactory 适配」 | ✅ **已接线（PortingLib 等价替换）**，无端到端测试记录 | `NetworkHooks.openScreen` 调用 10 处（`MenuEntry.java:41/45`、`DollLoadoutProvider.java:30`、`TradeProvider.java:28` 等）全部 import `porting_lib.util.NetworkHooks`；`javap` 确认 PortingLib 三个重载与 Forge 一致（`openScreen(ServerPlayer, MenuProvider, Consumer<FriendlyByteBuf>)`），`l2screentracker/mixin/NetworkHooksMixin.java:16-23` 的注入目标签名匹配（`require=0`，[推断] 高置信生效） |
| **C5 创造页签 INSERTIONS** | 「只记录」（docs/05） | ✅ **已实现**（docs/05 已过时） | `BuildCreativeModeTabContentsEvent.INSERTIONS`（`:41`）+ `bridgeToFabric()`（`:61-77`）→ `ItemGroupEvents.modifyEntriesEvent`；`GensokyoLegacy.java:162` 调用；运行时 3 个 GL 页签存在（`runclient.log:216`）。**未量化验证页签内条目数** |
| **C6 ICondition** | 「没有求值入口」 | ⚠️ **仍无求值入口，但当前 0 数据使用** | `ICondition.test(...)` 只在接口/实现定义（`common/crafting/conditions/ICondition.java:37`），全树无配方加载器调用；`data/**/recipes` 中 `"conditions"` 出现 **0 次**（`grep -rl '"conditions"' .../recipes` = 0）→ 现在没有"永远生效/不生效"的实际后果；一旦数据包加条件配方即失效 |
| **C7 ModelData** | 「空实现」 | ⚠️ **半实现（可变不可用的数据袋），当前 0 消费者** | `client/model/data/ModelData.java:13` `EMPTY`；`Builder`/`get` 可用但**无任何生产者**（渲染桥未接）；全树仅 1 处 import（`ItemModelProjectileType.java:17`）且未读值 → 无功能影响 |
| **C8 RegisterCapabilitiesEvent** | 「空事件/空表，方块实体能力注册被忽略」 | ✅ **设计上就不需要**（不是缺口） | `RegisterCapabilitiesEvent.register()` 空体（`:15`）；能力走 `CapabilityManager.get(token)` 惰性建（`CapabilityManager.java:19-28`）；`L2Library.registerCaps`（`l2library/init/L2Library.java:78`）是死监听器但无影响。**真正缺的是 B7 的 BlockEntityCaps 注册表** |

### 5.4 统计

| 分区 | 系统行数 | ✅ 已验证 | ⚠️ 部分/未验证 | ❌ 已知坏 |
|---|---:|---:|---:|---:|
| §5.1 客户端 / 整合服 | 30 | 30（其中 3 条带"子项未验证"备注：`LeftClickEmpty`、炼金锅漏斗、流体渲染） | 0 | 0 |
| §5.2 专用服务端 | 1 | 0 | 0 | **1（4 类缺陷）** |
| §5.3 B1/B2/B3/B7/B8/C5–C8 | 9 | 4（B1、B8、C5、C8） | 4（B2、B3、C6、C7） | 1（B7） |
| §2.3 数据层 | 3 | 0 | 1（遗留 forge/neoforge 路径） | 2（82 配方 + 伞黑名单） |
| **合计** | **43** | **34（79%）** | **5（12%）** | **4（9%）** |

> 说明："带子项未验证"的 3 条不重复计入 ⚠️ 列（否则同一系统被双计）；§4.2 的 14 项事件缺口单列，不重复计入本表。

---

## 6. 结论与剩余清单

### 6.1 API 层完成度估计

| 层面 | 完成度 | 依据 |
|---|---:|---|
| 符号层（"上游代码能编译"） | **~98%** | 111 种 Forge FQN：81 同名 shim + 28 已替换（PortingLib 19 / FCAP 2 / Fabric 2 / 放弃或改名 5）；剩 2 个通配 import 无法静态比对 |
| 事件语义层 | **~81%** | 74 种有效监听事件中 60 种有真实投递（§4.2）；另有 `BlockEvent.BreakEvent` 审计盲区 |
| 能力语义层 | **~55%** | 数据能力（实体/区块）代码完整但未验证（B2），玩家同步部分（B3），方块实体能力 0%（B7） |
| 数据/标签层 | **~85%** | 333 配方、369 物品、116 手册条目、147 动态注册表条目都在；`forge:` 标签未迁移（82 配方 + 1 伞黑名单） |
| 专用服务端 | **~20%** | 能启动但 4 类缺陷（§5.2），`@OnlyIn` 语义整体缺失 |
| **综合（加权估计）** | **~78–82%** | 客户端玩法闭环基本可用；服务端与事件边角是主要扣分项 |

> 口径说明：本表按"**语义可用面**"加权（缺一个事件即视为一条玩法链路失效）。同目录 `A-code-gap.md` §9 按"文件/注册表保真度 + 服务器可启动性"加权，得到"单机 92–95% / 专用服务器 60–70%"——两者的差异来自口径，不是事实冲突：**服务端能启动、注册表齐全（A 的 60–70%），但 4 类 client 类加载缺陷会让一组服务端玩法静默失效（本表的 ~20%）**。

### 6.2 剩余必须做（按 影响 / 成本 排序）

| 优先级 | 事项 | 影响 | 成本 | 证据/入口 |
|---|---|---|---|---|
| **P0** | 修专用服务端 4 类缺陷（拆 client 类 / DistExecutor 守卫 / 改 mixin 配置 / MenuLayoutConfig 反射化），恢复 TerraBlender 区域、CraftingRemainingItems、实体加载 | 专用服务器**不可用** | 中（1–2 天） | §5.2；`server-smoke.log:141,381,419` |
| **P0** | B7：给 `BlockEntityCaps.register(...)` 接上炼金锅等提供者（`AlchemyPotBlockEntity.getItemCap` 已存在） | 漏斗/自动化闭环（炼金核心玩法） | **极低（1–3 行 + 引用 BE 类型）** | `BlockEntityCaps.java:22` 0 调用点；`AlchemyPotBlockEntity.java:352` |
| **P0** | `forge:` 标签迁移（82 配方 `forge:dyes/*` → `c:dyes/*`；`#forge:bosses` → `#c:bosses`、或补 `data/forge/tags/**`） | 82 条配方 + 伞捕获 | 低（纯 JSON） | §2.3；`runclient.log:246` |
| **P1** | 13 项真缺口事件 + 1 项审计盲区：优先服务端向的 `UseItem.Start/Tick`、`LivingJump`、`LivingTick`、`EntityJoinLevel`、`EntityPlaceEvent`、`BreakEvent`、`EntityTravelToDimension`（眩晕/娃娃/弓箭/猫铃铛/跨维度）；客户端向的见下一行 | 眩晕、娃娃、弓箭、猫铃铛、跨维度清理 | 中（每个 10–40 行 bridge/mixin） | §4.1/§4.3 |
| **P1** | 客户端 5 项（`RenderHand`、`RenderFog`、`RenderBlockScreenEffect`、`ComputeFov`、`InputEvent.*`）——附身头控制、锚 FOV、岩浆视力、火焰 overlay | 附身头玩法半残 + 若干外观 | 中低 | §4.1 |
| **P1** | B2 能力持久化真机验证（存档→退出→重进，看 `ForgeCaps`） | 存档正确性（高风险低概率） | 低（1 次 runClient） | §5.3 |
| **P2** | B3 补 `STOP_TRACKING`，并验证 `PlayerCapToClient` 端到端 | 玩家数据同步 | 低 | `CapabilityEvents.java:28-45` |
| **P2** | ExplosionEvent.Detonate 语义补齐（`affected` 列表填充 + `onExplosionDetonate` 实装 + vanilla 爆炸挂载） | 爆炸药水联动、BaseExplosion 过滤 | 中 | `ExplosionEvent.java:30`、`ForgeEventFactory.java:36` |
| **P2** | B8 端到端验证（娃娃装备/交易界面打开、额外数据不丢） | 容器菜单 | 低 | `NetworkHooks.openScreen` 10 处 |
| **P3** | C6 条件求值入口（若将来数据包用条件配方）；C7 ModelData 生产者（若要用自定义模型数据） | 当前 0 影响 | 中 | §5.3 |
| **P3** | 仓库卫生：去掉 `libs/` 与 `libs-maven/` 的重复 PortingLib 副本之一；更新 `build.gradle:175-176` 关于 `porting_lib_config` 的过时注释；清理 `data/gensokyolegacy/forge/*.json`、`data/neoforge/**` | 体积/可维护性 | 低 | §1.2、§2.3 |

### 6.3 与旧文档不一致之处（避免后续误判）

| 旧文档 | 旧说法 | 本次实测 |
|---|---|---|
| `docs/01` §1.2 | 106 个符号命中 38 个 | 实测上游 111 个 FQN、81 个同名 shim、28 个替换（§2.1） |
| `docs/05` §4 C5 | `INSERTIONS` 只记录 | 已实现 `bridgeToFabric` + `ItemGroupEvents`（§5.3） |
| `docs/05` §4 C2/C3/C4/C11 | 已接 | 仍成立（§5.1） |
| `docs/06` §1/§3 | 77 种监听 55 种未投递 | 当前 21 种"未构造"，复核后真缺口 13+1（§4） |
| `docs/06` §3.10 | `RegisterEvent` 未投递 → 自定义配方组件未注册 | **已过时**：`fireRegistries()` 会投递，`L2Library.registerRecipeSerializers` 会执行（§4.1 #17） |
| `docs/06` §4.5 | 眩晕只剩减速生效 | 现状：攻击/交互/破方块已禁，**跳跃与物品使用仍缺**（§4.1 #11-13、§4.3） |
| `docs/06` §4.3 | 炼金锅漏斗交互未验证 | 更进一步：**B7 根本没接线**（0 注册点，§5.3） |
| `docs/03` §46.4 | `forge:` 标签未迁移 | 仍成立，本次量化为 82 条配方 + 1 个 tag 表（§2.3） |
| `port/event-audit.txt` | 55 种 | 文件已过期，复跑脚本为 21 种（§4） |
| `docs/readme_agents.md` Status | "compiles and boots on both client and dedicated server" | 客户端成立；**专用服务端"boots"但不可生产用**（§5.2） |

---

## 附录 A：本次用到的复现命令（只读，不跑 gradle）

```bash
PY='C:/Users/Exschwasion/.dsh/dsh-runtimes/dsh-primary-runtime/dependencies/python/python.exe'
# 1) 事件审计（当前输出 77/21）
"$PY" port/audit-events.py
# 2) 21 种事件的构造/投递点（含 shim）：逐个事件名搜，例：
grep -rn "new LivingHurtEvent(\|new LivingDamageEvent(" src/main/java --include=*.java
grep -rn "EntityJoinLevelEvent\|EntityPlaceEvent\|InteractionKeyMappingTriggered" src/main/java --include=*.java
# 3) PortingLib 模块真实引用（FQN → 提供模块）
grep -rhoE 'io\.github\.fabricators_of_create\.porting_lib\.[\w.]+' src/main/java --include=*.java | sort -u
# 4) 上游 Forge 符号量
grep -rhoE '^import (static )?net\.minecraftforge\.[\w.]+' _src201/GensokyoLegacy-backport/src/main/java | sort -u | wc -l
# 5) 成品 jar 内的嵌套模块
python -c "import zipfile;print([n for n in zipfile.ZipFile('build/libs/gensokyolegacy-fabric-1.20.1-futo-1.0.7.2-futo.1.jar').namelist() if n.startswith('META-INF/jars/')])"
# 6) 服务端缺陷证据
grep -n "Could not register event subscribers\|Loading entity NBT\|RayTraceUtil.<clinit>\|error invoking" server-smoke.log | head
```

## 附录 B：本次新增发现（旧文档未记）

1. **B7 真实状态 = 未接线**（`BlockEntityCaps.register` 0 调用点），不是"待验证"。
2. **82 条染色配方引用不存在的 `forge:dyes/*`**，与 `#forge:bosses` 缺失同属 `forge:` 标签未迁移。
3. **`BlockEvent.BreakEvent` 只在锚的投掷路径投递**，常规挖掘不触发 → 眩晕不防挖掘（审计盲区）。
4. **`porting_lib_config` 与 build.gradle 注释矛盾**（注释说"故意不引"，实际内嵌且确实不冲突）。
5. **`libs/` 与 `libs-maven/` 两套逐字节重复的 PortingLib**（各 3.3 MiB）。
6. **专用服务端订阅失败会连带禁用 `CraftingRemainingItems`/ProjectileDispenser/TerraBlender 区域**——影响面比日志单行所示更大。
7. **`GatherDataEvent` 是服务端订阅失败的直接触发点**（[推断] 反射解析 `gatherData` 方法签名时沿 `GatherDataEvent`→PortingLib `ExistingFileHelper`→`Minecraft` 链加载 client 类；移出该方法即可验证），因此"放弃 datagen"与"专用服务端可用"目前是冲突的：只要该类还在订阅类里，服务端就注册失败。
