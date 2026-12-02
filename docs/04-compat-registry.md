# 联动 / 兼容登记册

> 本文件是"移出源码集的东西"与"还没接线的桥"的唯一登记处。
> 每一条都能回答：为什么移出、现在在哪、怎么恢复、恢复的验收标准是什么。
> 与 `docs/03-error-wall.md`（编译进度）配套看。

---

## 0. 两个约定

1. **移出的文件放在 `port/held-back/<类别>/`**，文件名把路径压平：
   `dev/xkmc/l2tabs/compat/CuriosWrapper.java` → `dev__xkmc__l2tabs__compat__CuriosWrapper.java`。
   恢复时按 `__` 反向还原目录。
2. **移出 ≠ 放弃**。每一条都必须在这里登记目标依赖与恢复条件，不允许"移出去就忘了"。

---

## 1. 被移出的可选兼容（文件级）

| 类别 | 上游依赖 | Fabric 侧现状 | 移出的文件 | 目录 | 恢复条件 |
|---|---|---|---|---|---|
| **装备栏** | Curios 5.x | **已接 Trinkets 3.7.2**：`compat/trinkets/GLTrinkets` + 重写的 `compat/curios/CuriosManager`；帽子/翅膀/符纸三类物品实现 `Trinket` 并在 `onInitialize` 里注册 | 仍暂存：**列表界面**（`l2tabs/compat/*`、`l2screentracker` 的 Curios 追踪）与两个渲染层（`TouhouHatRenderer`、`StrangeGlassesRenderer`）、`GLSlotGen` | `port/held-back/curios/` | 物品侧已完成；界面侧要把 Curios 的槽位界面换成 Trinkets 自带的界面（或自己做一页），属独立工作 |
| **JEI** | JEI 15.20+ | **JEI Fabric 1.20.1 存在** | 8 个（`compat/jei/*`） | `port/held-back/jei/` | 引入 JEI Fabric 依赖即可基本原样归位；注意 Forge 的 `recipe extras` API 在 Fabric 版可能缺失 |
| **菜谱联动** | Farmer's Delight / Kaleidoscope Cookery / Display Delight / Youkais' Homecoming | **FD 与 KC 已完成**（§79）：FeastFood / PieFood（FD，直接引用）与 BiteFood / PlateFood（KC，反射，兼容 1.0.1 与 1.4.x） | 仍移出：DisplayFood、SandwichFood、Youkais' Homecoming 的 4 个 | `port/held-back/optional-compat/` | 其余目标 mod 无 Fabric 版，保持移出 |
| **法器/伤害联动** | Ars Nouveau / Iron's Spellbooks | 均无 Fabric 版（且非必需） | 4 个（`L2DamageTypes`、`L2DamageTracker`、`ArsEventCompat`、`TotemHelper`） | `port/held-back/damage-compat/` | 基本确定不恢复；若将来有 Fabric 版再评估 |
| **世界生成修饰** | Forge `BiomeModifier` 数据驱动 | Fabric 用代码式 `BiomeModifications` | `GLBiomeModifierGen` | `port/held-back/worldgen/` | **不是简单归位**：要把生成 JSON 的语义翻译成 `BiomeModifications.addSpawn/addFeature` 代码（P8） |

> `l2tabs/init/L2Tabs.java` 是个特例：原件在 `held-back/curios/` 留档，源码集里有一份**剥掉 Curios 四行**的版本。
> 恢复 Curios 时用原件覆盖回去。

---

## 2. 还没接线的桥（运行时集成点）

这些不是"文件被移出"，而是**类型齐了、行为还没接**。全部记在这里，避免上线时漏。

| # | 桥 | 现状 | 接法 | 验收 |
|---|---|---|---|---|
| B1 | **伤害管线** | `ForgeHooks.onLivingHurt/onLivingDamage` 已实现，但**没有人调用** | mixin `LivingEntity#hurt / actuallyHurt`，或在 `ServerLivingEntityEvents` 里调用 | 攻击一只怪，`AttackEventHandler` 收到事件且数值可改 |
| B2 | **能力持久化 mixin** | 已写（`CapabilityEntityMixin` / `ChunkSerializerMixin` / `LevelChunkMixin`），**未真机验证** | 首次 `runServer` 验证 | 存档→退出→重进，玩家/区块数据仍在 |
| B3 | **玩家能力同步** | `CapabilityEvents` 已接 JOIN/COPY_FROM/START_TRACKING | 依赖 `L2Library.PACKET_HANDLER` 真正注册 | 客户端能收到 `PlayerCapToClient` 并生效 |
| B4 | **HUD 叠加层** | ✅ **已接线**：`GLClientBridges.registerOverlays()` 用 `HudRenderCallback` 回放 `ClientRegistration.OVERLAYS` | — | 选择轮盘/符卡 HUD 能画出来（需 `runClient` 验证） |
| B5 | **按键注册** | ✅ **已接线**：`GLClientBridges.registerKeyMappings()` → `KeyBindingHelper` | — | 设置里能看到按键并能改绑 |
| B6 | **资源重载监听** | ✅ **已接线**：`GLClientBridges.registerReloadListeners()`，用 `Identified` 包装器补 `getFabricId()` | — | F3+T 后资源被重新加载 |
| B7 | **方块实体能力** | `BlockEntityCaps` 是按类型的注册表 | 注册各处 `IItemHandler` 提供者（炼金锅等） | 漏斗/比较器能读炼金锅 |
| B8 | **容器菜单打开** | `NetworkHooks.openScreen` → Porting Lib | 需要 `ExtendedScreenHandlerFactory` 适配（带额外数据） | 打开娃娃装备/交易界面不丢数据 |

---

### 2.1 客户端三桥的接线方式（已完成）

`dev.xkmc.gensokyolegacy.client.GLClientFabric`（Fabric `client` 入口点）依次调用：

1. `registerKeyMappings()` —— `ClientRegistration.KEYS` → `KeyBindingHelper.registerKeyBinding`
2. `registerOverlays()` —— `ClientRegistration.OVERLAYS` → `HudRenderCallback.EVENT`，
   每帧用 `ForgeGui` 包装 `minecraft.gui` 后逐个 `render`，单个 overlay 抛异常只记日志不拖垮 HUD
3. `registerReloadListeners()` —— `ClientRegistration.RELOAD_LISTENERS` → `ResourceManagerHelper`，
   用 `Identified` 记录包装器补上 Fabric 需要的 `getFabricId()`

**顺序前提**：Fabric 会先跑 `main` 入口点再跑 `client`，所以模组的注册链必须放在 `main` 里
（已完成：`GensokyoLegacy` 现在是真正的 `ModInitializer`，并在末尾回放
`fireRegistries()` → `fireCommonSetup()`）。

## 3. 恢复顺序建议

1. **B1 伤害桥**、**B2 持久化验证** —— 这两个影响后续所有战斗/存档判断，越早越好；
2. **B4–B6 客户端三桥** —— 一次做完（HUD / 按键 / 重载），都在客户端初始化；
3. **B7/B8 容器与能力** —— 炼金锅是整个玩法闭环的核心；
4. **JEI**（依赖现成）→ **Curios/Trinkets**（要写适配层，工作量最大）→ 其余菜谱联动按是否真的有 Fabric 版逐个决定。

---

## 4. 不该被"联动"吞掉的前提

- 联动全部是**可选**的：Core 玩法（世界生成、角色、炼金、任务）不得依赖上表任何一项；
- 每个联动文件在恢复时必须带 `ModList.get().isLoaded(...)` 或 `@Environment` 守卫（上游已有，恢复时别丢）；
- 恢复任何一项后，都要在 `docs/03-error-wall.md` 追加一条记录，并在本表把状态改为"已恢复"。
