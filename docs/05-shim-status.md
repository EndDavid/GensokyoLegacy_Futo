# 垫片状态台账

> 目的：把"为了编译通过而写的东西"按**语义可靠度**分级，避免编译归零被误读成"移植完成"。
> 与 `docs/03-error-wall.md`（编译进度）、`docs/04-compat-registry.md`（联动）配套。

---

## 0. 一句话结论

编译归零是**闸门**，不是目标。当前工作是把 Forge 语义翻译成 Fabric 语义，
其中一部分是等价替换，一部分是自建实现（需要运行时验证），还有一部分是**占位桩**（必须补）。

---

## 1. 分级定义

| 级别 | 含义 | 处置 |
|---|---|---|
| **A 等价替换** | Porting Lib / Fabric API 提供同构实现，只改 import 或薄委托 | 低风险，抽样验证即可 |
| **B 自建实现** | 自己写的 Fabric 实现，设计已明确 | **必须运行时验证**，登记在 `04-compat-registry.md` |
| **C 占位桩** | 只为编译存在，行为未接 | **上线前必须补**，否则表现为"静默失效" |

---

## 2. A 级（等价替换，已大量使用）

| 原 Forge | 替换为 | 说明 |
|---|---|---|
| `FluidStack` / `FluidType` / `ForgeFlowingFluid` | `porting_lib.fluids.*` | 结构性同构，连 `Properties`/`Source`/`Flowing` 都对得上 |
| `ItemHandlerHelper` / `SlotItemHandler` / `NetworkHooks` | Porting Lib 同名类 | `openScreen` 三个重载一致 |
| `ExistingFileHelper` / `ModelBuilder` / `BlockStateProvider` 等 | `porting_lib.models.generators.*` / `porting_lib.data.*` | datagen 模型生成同构 |
| `IGlobalLootModifier` / `LootModifier` | `porting_lib.loot.*` | 战利品修饰器 |
| `PartEntity` / `IEntityAdditionalSpawnData` | `porting_lib.entity.*` | 多部位实体 |
| `ToolAction` / `Tags` | `porting_lib.tool.*` / `porting_lib.tags.*` | — |
| `LiveOptional` / `Lazy` / `NonNull*` | Porting Lib 或自写薄壳 | 纯工具 |
| `Dist` / `OnlyIn` / `DistExecutor` | 自写薄壳（读 `FabricLoader`） | 语义简单 |

---

## 3. B 级（自建实现，需运行时验证）

| 模块 | 实现 | 验证点（对应登记册条目） |
|---|---|---|
| 能力系统 | `CapabilityStore` + 惰性 attach + 实体/区块 `ForgeCaps` 持久化 mixin | B2：存档往返、跨维度复制 |
| 玩家能力同步 | `CapabilityEvents`（JOIN / COPY_FROM / START_TRACKING / tick） | B3：客户端收到 `PlayerCapToClient` |
| 网络传输 | `BasePacketHandler`（varint id + Fabric 单 channel） | 双向收发、版本握手 |
| 伤害管线 | `LivingEntityDamageMixin` + `ForgeHooks` | B1：三事件顺序与数值 |
| 流体容器搬运 | `FluidUtil`（桶/瓶 + SIMULATE/EXECUTE 两段式） | 炼金锅交互 |
| 物品库存 | `ItemStackHandler`（Forge NBT 形状）、`InvWrapper`、`PlayerInvWrapper` | 存档兼容、漏斗交互 |
| HUD / 按键 / 资源重载 | `GLClientBridges`（三条桥） | B4–B6 |
| 配方/条件 | `ICondition` 家族 | 尚未被任何加载器调用（见 C） |

---

## 4. C 级（占位桩：编译需要、行为未接）**必须补**

| # | 桩 | 现状 | 后果 | 补法 |
|---|---|---|---|---|
| C1 | `ClientRegistration.OVERLAYS` 之外的注册表 | **已接**（HUD/按键/重载）| — | — |
| C2 | ~~`RegisterColorHandlersEvent`~~ | ✅ **已接**：`GLClientBridges.registerColorProviders()` → `ColorProviderRegistry` | — | — |
| C3 | ~~`RegisterItemDecorationsEvent`~~ | ✅ **已接**：→ Porting Lib `ItemDecorationsCallback` | — | — |
| C4 | ~~`RegisterParticleProvidersEvent`~~ | ✅ **已接**：→ `ParticleFactoryRegistry`（含 sprite-set 延迟工厂） | — | — |
| C5 | `BuildCreativeModeTabContentsEvent.INSERTIONS` | 只记录 | 创造模式页签内容缺失 | 接 Fabric `ItemGroupEvents` |
| C6 | `ICondition` 家族 | 类型齐全，**没有求值入口** | 条件配方永远不生效/永远生效 | 视 Fabric 侧条件方案决定（或转换 JSON） |
| C11 | `ScreenEvent`（init/背景/鼠标） | ✅ **已接**：`ScreenEventsMixin` 投递 | — | — |
| C7 | `ModelData` / `ModelProperty` | 空实现 | 自定义模型数据恒空 | 接 Fabric `ModelData`? 1.20.1 无对应，需自建缓存 |
| C8 | `RegisterCapabilitiesEvent` / `Capabilities` | 空事件/空表 | 方块实体能力注册被忽略 | 与 B7 一起处理 |
| C9 | `ForgeGui.render` | 空方法 | 无影响（HUD 桥直接调 overlay），但属死代码 | 保留或删除 |
| C10 | `GatherDataEvent.getPackOutput/getLookupProvider` | 抛异常 | datagen 永不运行（**有意**） | 不需要补，除非要恢复 datagen |

---

## 5. 使用约定

1. 新增任何"为了编译"的类型，先判断它属于 A/B/C 哪一级，并在本表登记；
2. **C 级不得进入发布**；B 级必须在 `04-compat-registry.md` 有对应验证条目；
3. 每轮编译修复结束后，检查本表是否需要更新——尤其是新出现的空实现与空事件。
