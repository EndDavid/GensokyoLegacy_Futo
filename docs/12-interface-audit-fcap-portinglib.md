# 12：FCAP / Porting Lib 接口审计与实现检查表

> 目的：确保移植不是“能编译”而是**逐接口有对应实现**。本文件记录：
> 1. 运行时依赖的 FCAP / Porting Lib 版本与用途；
> 2. 本模组直接使用的接口 → 移植实现方式 → 验证状态；
> 3. 已知暂缓/不可用的接口（没有 Fabric 构建的 mod 兼容）。
>
> 验证状态：✅ 已自动/实机验证；🧪 需要手动；⚠ 已知限制。

## 0. 依赖版本

| 依赖 | 版本 | 说明 |
|---|---|---|
| ForgeConfigAPIPort (FCAP) | 8.0.3-1.20.1-Fabric | Forge `ForgeConfigSpec` / `ModConfig` / 配置同步 |
| Porting Lib | 2.3.8+1.20.1 | 35 个内嵌模块 + MixinExtras + reach-entity-attributes 2.4.0 |
| Fabric API | 0.92.2+1.20.1 | 基础 API；物品流体用 `fabric-transfer-api-v1` |
| GeckoLib / TerraBlender / Trinkets | 见 `build.gradle` | 角色动画 / 群系区域 / 饰品槽替代 Curios |

`porting_lib_config` **有意不引入**：FCAP 已包含同包配置实现，避免 split package。

## 1. FCAP 接口

| 接口/类 | 本移植用途 | 实现/接线 | 状态 |
|---|---|---|---|
| `net.minecraftforge.common.ForgeConfigSpec` | `GLModConfig`（Common/Server）定义所有配置项 | `ConfigInit` 构建 `ForgeConfigSpec` | ✅ |
| `ForgeConfigSpec.Builder` / `IntValue` / `DoubleValue` / `BooleanValue` | 新 4 个配置键 | `GLModConfig.Server` | ✅ |
| `net.minecraftforge.fml.config.ModConfig.Type` | COMMON / SERVER 配置类型 | `ConfigInit.register` → `ModLoadingContext.registerConfig` | ✅ |
| `ModLoadingContext.registerConfig` | 向 FCAP 注册配置 | 端口 shim 转发 FCAP | ✅ |
| `ConfigTracker` / `IConfigSpec` | L2 库读取配置 | shim + FCAP | ✅ |
| 配置同步到客户端 | 服务端配置值 | FCAP 自动同步 | 🧪 见 §4 |

**1.0.8.3 新增的 4 个键（必须出现在 `config/l2configs/gensokyolegacy-server.toml`（开发环境为 `run/config/l2configs/…`））：**
```toml
[blocks]
  treasureBasketRadius = 7
  treasureBasketExpirySpeed = 10
  donationEffectDuration = 3600
  donationRegenDuration = 200
```
如果旧配置没有这些键：FCAP 启动日志会提示 `corrected from null`，一般会用默认值；测试时建议删除配置文件后重启，确认键被写出。

## 2. Porting Lib 35 个模块与本模组使用情况

`porting_lib-2.3.8+1.20.1.jar` 内嵌模块：

| 模块 | 本模组用途 | 状态 |
|---|---|---|
| `porting_lib_accessors` | 访问器 mixin（部分 L2/Gensokyo 代码依赖） | ✅ |
| `porting_lib_asm` | ASM 基础（PL 内部） | ✅ |
| `porting_lib_attributes` | 实体属性事件/扩展 | ✅ |
| `porting_lib_base` | 基础事件/网络/工具 | ✅ |
| `porting_lib_blocks` | 方块扩展 | ✅ |
| `porting_lib_brewing` | 酿造兼容 | ✅ |
| `porting_lib_chunk_loading` | chunk 加载事件 | ✅ |
| `porting_lib_client_events` | 客户端事件 | ✅ |
| `porting_lib_common` | 通用工具（Lazy 等） | ✅ |
| `porting_lib_config` | **不引入**（FCAP 已提供） | ⚠ 设计选择 |
| `porting_lib_core` | 核心 | ✅ |
| `porting_lib_data` | `ExistingFileHelper` 等 datagen 工具 | ✅ |
| `porting_lib_entity` | `PartEntity`、`IEntityAdditionalSpawnData`、`ITeleporter` | ✅ |
| `porting_lib_extensions` | 扩展接口 | ✅ |
| `porting_lib_fluids` | `FluidStack`、`FluidType`、`BaseFlowingFluid` | ✅ |
| `porting_lib_gametest` | 测试支持 | ✅ |
| `porting_lib_gui_utils` | GUI 工具 | ✅ |
| `porting_lib_items` | 物品扩展/客户端 item 扩展 | ✅ |
| `porting_lib_lazy_registration` | 延迟注册 | ✅ |
| `porting_lib_level_events` | 世界事件 | ✅ |
| `porting_lib_loot` | `LootModifier` / `IGlobalLootModifier` / `LootModifierManager` | ✅ |
| `porting_lib_mixin_extensions` | MixinExtras | ✅ |
| `porting_lib_model_builders` | 模型构建器 | ✅ |
| `porting_lib_model_generators` | 模型生成器（datagen） | ✅ |
| `porting_lib_model_loader` | 自定义模型加载 | ✅ |
| `porting_lib_model_materials` | 模型材质 | ✅ |
| `porting_lib_models` | `ModelFile`/`ModelBuilder` 等 | ✅ |
| `porting_lib_networking` | 网络兼容 | ✅ |
| `porting_lib_obj_loader` | OBJ 模型（如使用） | ✅ |
| `porting_lib_recipe_book_categories` | REI/配方书分类 | ✅ |
| `porting_lib_registries` | `RegistryEvents` | ✅ |
| `porting_lib_tags` | `Tags` 工具 | ✅ |
| `porting_lib_tool_actions` | `ToolAction`/`ToolActions`（Nitori Wrench 等） | ✅ |
| `porting_lib_transfer` | Fabric Transfer / 容器适配 | ✅ |
| `porting_lib_utility` | `NetworkHooks`/`TierSortingRegistry` | ✅ |
| `reach-entity-attributes` | reach 属性（安装为独立嵌套 jar） | ✅ |

> 说明：上表是“模块存在且被整体打包”的状态；个别接口的具体行为由下方测试确认。

## 2b. 内嵌库与上游版本对齐

| 内嵌库 | 上游版本 | 状态 |
|---|---|---|
| danmaku_api | 3.0.6.2 | 已同步缺失文件与功能；剩余差异仅为 Fabric/PL 适配 |
| fast_projectile_api | 3.1.2 | 文件一致；5 个差异均为适配 |
| l2damagetracker | 0.4.4 | 缺 Curios/Ars 兼容文件属预期；其余为适配 |
| l2library / l2serial / l2itemselector | 上游同版本 | 以适配为主，逐接口审计 |

danmaku_api 的 graze/target 事件、`GrazeHandler`、`MoverOwner`、`DanmakuUseEvent.hand`、`sendErasure` 已按 3.0.6.2 接回；这些是 3.0.6 到 3.0.6.2 的真实功能变化。

## 3. 本模组直接使用的 Porting Lib 接口 → 本移植落点

| PL 接口/类 | 用途 | 移植实现 | 状态 |
|---|---|---|---|
| `models.generators.*`（`ModelFile`/`ItemModelBuilder`/`BlockModelBuilder`/`ConfiguredModel`） | 资源/datagen 模型生成 | 直接使用 PL 生成器；`SeparateTransformsModelBuilder` 自定义 shim | ✅ |
| `fluids.FluidStack` / `FluidType` / `BaseFlowingFluid` | 炼药锅、水枪、液体渲染 | 直接使用 PL fluids；`net.minecraftforge.fluids` shim 转发 | ✅ |
| `entity.PartEntity` | 多部分实体（Boss 等） | 直接使用 | ✅ |
| `entity.IEntityAdditionalSpawnData` | 实体 spawn 额外数据 | 直接使用 | ✅ |
| `entity.ITeleporter` | 传送 | 直接使用 | ✅ |
| `tool.ToolAction/ToolActions` | 工具动作（扳手等） | 直接使用 | ✅ |
| `loot.LootModifier/IGlobalLootModifier` | 全局掉落修改 | 直接使用 | ✅ |
| `util.NetworkHooks` | 打开扩展菜单 | 直接使用（Trade/Doll/TreasureBasket） | ✅ |
| `util.TierSortingRegistry` | 工具等级 | 直接使用 | ✅ |
| `util.Lazy` | 延迟值 | 直接使用 | ✅ |
| `item.api.client` | 客户端 item 扩展 | 直接使用 | ✅ |
| `tags.Tags` | 标签工具 | 直接使用 | ✅ |
| `registries.RegistryEvents` | 注册事件 | 直接使用 | ✅ |
| `data.ExistingFileHelper` | datagen | 直接使用；port datagen 关闭，编译期使用 | ✅ |
| `common.util.Lazy` | 延迟值 | 直接使用 | ✅ |
| Fabric `FluidStorage.ITEM` | Water Pistol 物品流体互操作 | `WaterPistolItem.registerFluidStorage()` | ✅ |
| Fabric `ExtendedScreenHandlerType` + PL `NetworkHooks` | 带数据菜单 | `MenuBuilder` 区分 vanilla/extended | ✅ |

**不在 PL 范围、由 shim/事件桥实现的部分：**
- Forge `Capability` 体系：shim `CapabilityStore` + `ForgeCapabilities`；实体/方块能力已接，**物品能力的 Forge 形态不暴露**（改为 Fabric `FluidStorage.ITEM`）。
- Forge 事件：shim 事件 + `CommonEventBridges`/`ClientEventBridges` + mixin（见 docs/10）。
- Forge `IForgeItem` 的 `onItemUseFirst`：Nitori Wrench 用 Fabric `UseBlockCallback` 桥。
- `PieceBeardifierModifier`：`BeardifierMixin` 重建 Rigid 列表。

## 4. 接口级手动验证清单

### FCAP
- [ ] 删除 `config/l2configs/gensokyolegacy-server.toml`（开发环境为 `run/config/l2configs/…`），启动后文件包含 §1 的 4 个新键
- [ ] 把 `treasureBasketRadius` 改成 1，重启后篮子范围明显变小
- [ ] 把 `treasureBasketExpirySpeed` 改成 1，物品老化不再加速
- [ ] 把 `donationEffectDuration`/`donationRegenDuration` 改小，投币效果持续时间变化
- [ ] 专服改配置后客户端加入，服务端值同步（FCAP 行为）

### Porting Lib
- [ ] 水枪：右键水源装水，Fabric `FluidStorage` 存在（其它 Fabric 流体工具/管道应能对其抽取/注入）
- [ ] Trade / Doll / Treasure Basket 扩展菜单打开（已自动验证前两者，篮子已实测）
- [ ] `caps`/能力：实体/方块能力查询不崩（如炼药锅、篮子容器）
- [ ] 装备 ToolAction：Nitori Wrench 修复铁砧
- [ ] 模型：24 个 `separate_transforms` 物品模型显示正确（已自动断言）
- [ ] Loot modifier：Boss/结构的全局掉落正常（手动看掉落）
- [ ] 属性：reach 不翻倍（已自动验证）

## 5. 暂缓/不可用接口（不是 bug）

| 接口/兼容 | 原因 | 处理 |
|---|---|---|
| Curios 饰品 | Fabric 用 Trinkets | `GLTrinkets` 替代 |
| JEI 分类 | 无 Fabric JEI；用 REI | `compat/rei` 8 分类 |
| Youkai's Feasts / Display Delight / Some Assembly Required 的食物方块 | 无 Fabric 1.20.1 构建 | `port/held-back/optional-compat`，`BlockFoods` 只注册 FD/KC |
| Forge 物品 `initCapabilities` 通用形态 | Fabric 无 Forge capability 总线 | Water Pistol 改注册 Fabric `FluidStorage.ITEM`；其它物品无外部能力消费者 |
| Forge `PieceBeardifierModifier` 的 Forge 实现 | 无 Forge `Beardifier` patch | 已有 `BeardifierMixin`；需看结构地形贴合视觉 |

## 6. 结论

- 当前 **支持范围内的接口均有 FCAP/Porting Lib/Fabric 对应实现**；
- FCAP 的 4 个新配置键已定义；
- Porting Lib 35 模块均随包提供，`porting_lib_config` 有意让位给 FCAP；
- 唯一接口形态差异是 Forge `Capability`；实体/方块走 shim，物品流体走 Fabric `FluidStorage.ITEM`；
- 需要你手动确认的是**视觉/玩法行为**（见 docs/11），不是接口缺失。
