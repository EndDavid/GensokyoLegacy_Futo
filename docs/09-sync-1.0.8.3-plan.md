# 09：同步上游 1.0.8.3 的准备工作与执行计划

> 日期：2026-12-02｜状态：**准备完成，等待开工**
> 目标上游：`GensokyoLegacy_Futo/_ref+lib_mods/gensokyolegacy-1.0.8.3-1.20.1.jar`（Forge 1.20.1，2026-12-01 构建）
> 当前移植基线：上游 **1.0.7.2** 源码（`_src201/GensokyoLegacy-backport`，mod_version=1.0.7.2+1.20.1）+ 本地移植修复
> Git：已有基线 commit `a80599d init`（但工作树上有本轮未提交的修复，开工前先提交干净并打 tag）
> 原始数据与 diffs：`port/sync-1.0.8.3/`（`README.md` 说明如何复现）
> **上游源码已取得**：`_src183/`（GitHub `Signifier-Dollhouse/GensokyoLegacy`，backport 分支，commit `6ca3207 1.0.8.3 release`，mod_version=1.0.8.3+1.20.1）。代理已打通，GitHub 仓库与 wiki 均可访问（wiki 是 `gh-page` 分支上的 JSON 内容浏览器）。
> **执行进展**：[10-sync-1.0.8.3-progress.md](10-sync-1.0.8.3-progress.md)（开工首轮已完成 bulk merge + 资源导入 + 专服/客户端启动）。
> 精确源码 diff：`port/sync-1.0.8.3/upstream-source-diff/1.0.7.2-to-1.0.8.3-java.patch`（基线 commit `289b466 1.0.7.2 release`）。

---

## 0. 结论摘要（先看这个）

1. **1.0.8.3 是一次大版本更新**，不是小补丁：
   - 文件：5543 → 6095（新增 **635**，删除 **83**，修改 **458**）
   - Java：**174 个新 class**、**226 个改动 class**、8 个删除 class
   - 资源：item 模型 +37、blockstate +24、贴图 +51、geckolib geo +5、动画 +5、结构模板 .nbt +31、worldgen JSON +65、loot table +37、advancement +7、recipe +1、RPG datapack 数据 +52
   - 语言：en_us +301 / -71 / 改 229 个 key
2. **依赖声明没有变化**（旧/新 `mods.toml` 只有版本号不同：l2library ≥2.5.7、geckolib ≥4.4、terrablender 3.x、patchouli、curios、FD/KC/YSF/DD/SAR 可选）。本地 L2 源码/依赖 jar 版本足够，不需要先行升级依赖。
3. **上游自己修了我们上轮遇到的问题**：新增 `LenientRegistryFileCodec`，`Dialog.HOLDER` 改用它——和我们的 `LazyDialogHolder` 是同一类方案。同步时应**采用上游实现**、删掉我们的私有 workaround，减少分叉。
4. **需要新增移植层能力的 Forge API（14 个新 import）**：`ComputeCameraAngles`、`Tags.Blocks/Items`、`PieceBeardifierModifier`、`TagsUpdatedEvent`、`ServerStoppedEvent`、`ItemExpireEvent`、`LivingFallEvent`、`LivingKnockBackEvent`、`LivingVisibilityEvent`、`FurnaceFuelBurnTimeEvent`、`ItemStackHandler`、`LazyOptional`、`ForgeBiomeModifiers`（详见 §4.3）。其中 `ItemStackHandler`/`LazyOptional` 的 shim 已有，其余需新增。
5. **工作量估计：13–18 人天**（已取得上游源码并生成了精确 patch，估时可下调；不含额外玩法平衡/美术调整）。
6. **最大风险**：新内容中的客户端类（新实体 renderer、screen、layer、geckolib 层）不能像 Forge 那样靠 `@OnlyIn` 自动剥离，必须按 ADR-0001 的"client 类隔离"模式接线；否则专服会重新出现 `Cannot load class`。其次是 1.0.7.3→1.0.8.3 累积的 **结构生成/容器/网络修复** 与我们已有的本地修复重叠。
7. **开工前置条件**：上游源码已取得；只剩把当前工作树提交干净并打 baseline tag（仓库已有 `a80599d init`，但之后还有未提交修复）。

---

## 1. 基线与资产

| 项 | 路径/版本 |
|---|---|
| 当前移植源码 | `GensokyoLegacy_Futo/src/main/java`（基于 1.0.7.2 + 本仓库修复） |
| 当前移植数据 | `GensokyoLegacy_Futo/src/main/resources`（4249 文件，含移植版特有覆盖） |
| 旧上游源码 | `_src201/GensokyoLegacy-backport`（mod_version 1.0.7.2+1.20.1） |
| 旧上游 jar | `_ref+lib_mods/gensokyolegacy-1.0.7.2-1.20.1.jar` |
| 新上游 jar | `_ref+lib_mods/gensokyolegacy-1.0.8.3-1.20.1.jar` |
| 新旧反编译源码（离线参考） | `_ref+lib_mods/decompiled-1.0.7.2/`、`decompiled-1.0.8.3/`（已被 `.gitignore` 的 `_ref+lib_mods/` 忽略，仅本地） |
| 分析产物 | `port/sync-1.0.8.3/`（diff、清单、脚本、本报告数据源） |
| **上游 1.0.8.3 源码（已取得）** | `_src183/`：GitHub backport 分支 commit `6ca3207`（1.0.8.3 release），sparse clone；`src/main/java` 1369 文件 |
| **精确源码 patch** | `port/sync-1.0.8.3/upstream-source-diff/1.0.7.2-to-1.0.8.3-java.patch`（1.2MB） |
| 上游开发文档 | `_src183/AGENTS.md`（构建/注册/代码风格约定；需再 sparse-add `doc/backport/` 检查 merge checklist） |
| 构建 | Loom 1.15.5 / Gradle 9.3.0 / JDK17 target，`./gradlew build --offline` |
| Git | `master` 已有基线 commit `a80599d init`；开工前把工作树当前修复一并提交，并打 tag `port-1.0.7.2-verified` |

> 开工第一步：先把当前未提交的修复提交（`git add . && git commit -m "baseline: 1.0.7.2 port (verified, pre-1.0.8.3 sync)"`），并打 tag `port-1.0.7.2-verified`。这样 1.0.8.3 合并出问题时能一键回退。

---

## 2. 客观 diff 数据（1.0.7.2 → 1.0.8.3）

### 2.0 源码级（权威，基于 Git 提交 289b466 → 6ca3207）

| 维度 | 数量 |
|---|---|
| Java 文件变更（`git diff --name-status`，`src/main/java`） | **384**：修改 **257**、新增 **126**、删除 **1** |
| Java 行数 | **+15703 / −2097** |
| 资源路径变更（`src/main/resources` + `src/generated/resources`） | **762**：新增 **460**、修改 **228**、删除 **74** |
| 发布节奏 | 1.0.7.2（11-18）→ 1.0.7.3（11-22）→ 1.0.7.4（11-22）→ 1.0.8（11-28）→ 1.0.8.1（11-29）→ 1.0.8.2（11-29）→ 1.0.8.3（12-01） |

> 源码级数字与 §2.1 的 jar class 级数字（226 改/174 新/8 删）不矛盾：jar 数包含内部类/合成类，源码文件数才是合并单位。

### 2.1 文件级

| 类别 | 新增 | 删除 | 修改 |
|---|---:|---:|---:|
| Java class | **174** | 8 | **226** |
| assets（models/textures/blockstates/geo/animations/lang/patchouli…） | ~400+ | ~25 | ~80 |
| data（structures/worldgen/loot/advancements/recipes/tags/RPG 配置…） | ~230 | 48 | ~120 |
| 总计 | **635** | **83** | **458** |

### 2.2 资源数量变化（详见 `port/sync-1.0.8.3/resource-summary.md`）

| 资源 | 1.0.7.2 | 1.0.8.3 | 变化 |
|---|---:|---:|---:|
| `models/item` | 405 | 442 | +37 |
| `blockstates` | 282 | 306 | +24 |
| `textures` | 759 | 810 | +51 |
| `geo`（GeckoLib） | 19 | 24 | +5 |
| `animations` | 17 | 22 | +5 |
| `structures/*.nbt` | 81 | 112 | +31 |
| `worldgen/*` | 287 | 352 | +65 |
| `loot_tables` | 362 | 399 | +37 |
| `advancements` | 377 | 384 | +7 |
| `recipes` | 334 | 335 | +1 |
| RPG datapack 数据（dialog/quest/trade…） | 188 | 240 | +52 |

### 2.3 Java 变更分布

**改动 class 的包分布（226 个）**

| 包 | 数量 | 代表文件 |
|---|---:|---|
| `init/data`（含 datagen 源） | 70 | GLStructureGen、GLStructureTagGen、GLAdvGen、GLLang、各角色 QDGen |
| `content/entity` | 32 | StrayDollEntity（+331/-13）、GeoYoukaiAnim、YoukaiMoveTask |
| `content/attachment` | 21 | StructureInterior（+109/-34）、StructureHomeData |
| `init/registrate` | 20 | GLItems、GLEntities、GLFurniture、GLDecoBlocks |
| `content/rpg` | 19 | TradeScreen/TradeMenu、Dialog/Option、OfferKind |
| `compat/l2lib` | 12 | DatapackReg（Lenient codec 相关） |
| `content/item` | 11 | UfoItem、Dowser、DowserHalf、TreasureTower |
| `content/block` | 8 | DonationBoxBlock、DonationBoxBlockEntity |
| `event` | 7 | GLMetaEventHandlers、MiscEventHandlers、PlayerRenderEvent、GLClientEventHandlers |
| `content/ui` | 6 | TradeScreen 等 |
| `content/worldgen` | 5 | FlatCheckStructure → JigsawCheck/TerrainFit 重构 |
| 其它（init、command、mixin、jei、spell、util） | 26 | GLCommands（+471/-165）、ItemInHandRendererMixin |

**新增 class 的包分布（174 个）**

| 包 | 数量 | 主要内容 |
|---|---:|---|
| `content/item` | 46 | Devil Scroll、Water Pistol、Nitori Wrench、Gift Box、Mystical Thread、Treasure Tower/Basket 相关、Interior/StructureMirror 调试工具、UFO 三色变体 |
| `content/entity` | 32 | 博丽灵梦以外的 4 个新角色（Byakuren / Nazrin / Nitori / Nue）+ TreasureTower/MissingTower 实体 + 渲染器/层 |
| `content/block` | 23 | 博丽神社/命莲寺装饰：bed、scroll、lantern、flagpole、donation box、treasure basket 等 |
| `content/worldgen` | 22 | FallbackStructure、SecondaryStructure、LocatableStructure、JigsawCheck、TerrainFit/TerrainPredicate、GLBeardedPiece、RegionMemo 等 |
| `init/data` | 12 | Nazrin/Nitori QDGen、GiftBoxLootGen、新结构生成 helper |
| `content/rpg` | 11 | 条件对话、OfferKind、LenientRegistryFileCodec、RPG 数据变更 |
| `content/client` | 8 | InteriorWand/StructureMirror 轮廓渲染、DevilScroll 层、RopeRenderer、StrayDollLinkRenderer |
| `compat/jei` | 5 | QuestRewardCategory、TreasureTowerCategory（→ 需 REI 版） |
| 其它（attachment/event/particle/spell/command/effect/ui/mixin） | 13 | 3 个新事件 handler、黑烟粒子、HakureiBless 效果、StructureScan 命令、ItemEntityMixin 等 |

### 2.4 新增 Forge import（拟 shim/桥的完整候选）

```
net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles
net.minecraftforge.common.Tags.Blocks
net.minecraftforge.common.Tags.Items
net.minecraftforge.common.util.LazyOptional
net.minecraftforge.common.world.PieceBeardifierModifier
net.minecraftforge.event.TagsUpdatedEvent
net.minecraftforge.event.TagsUpdatedEvent.UpdateCause
net.minecraftforge.event.entity.item.ItemExpireEvent
net.minecraftforge.event.entity.living.LivingEvent.LivingVisibilityEvent
net.minecraftforge.event.entity.living.LivingFallEvent
net.minecraftforge.event.entity.living.LivingKnockBackEvent
net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent
net.minecraftforge.event.server.ServerStoppedEvent
net.minecraftforge.items.ItemStackHandler
```

---

## 3. 1.0.8.3 新内容清单（feature inventory）

### 3.1 新角色 / 实体（6 个 EntityType）

| 实体 | 说明 |
|---|---|
| `hijiri_byakuren` | 圣白莲（Boss Youkai，geckolib 模型/动画、床、对话/任务/交易） |
| `nazrin` | 娜兹玲（同上） |
| `kawashiro_nitori` | 河城荷取（同上） |
| `houjuu_nue` | 封兽鵺（同上） |
| `treasure_tower` / `missing_treasure_tower` | 宝塔 / 缺失宝塔（不是普通生物，带 manager/state/结构定位逻辑） |

配套资源：5 个 geo 模型、5 个动画、renderer/layer、6 张床、全新 dialogue/quest/trade datapack 数据、掉落/礼物/宴会礼物表。

### 3.2 新物品 / 方块 / 效果 / 粒子 / 菜单

**新物品（11）**
`devils_scroll`、`water_pistol`、`nitori_wrench`、`gift_box`、`mystical_thread`、`treasure_tower`、`interior_wand`、`structure_mirror_stick`、`blue_ufo`、`red_ufo`、`green_ufo`
**删除 / 重命名（3）**：`dowser_left`、`dowser_right`（→ `DowserHalf` 组件）、`ufo`（→ 三色变体）

**新方块（24）**
6 张角色床（byakuren / ichirin / kyouko / nazrin / nue / shou）、`censer`、`flagpole`、`myouren_flag`、`paper_lantern`、`green_frame_lantern`、`red_spider_lily`、`locust_plaque`、`locust_wall`、`myouren_donation_box`、`treasure_basket`、`scroll_empty`/`scroll_cloud`/`scroll_bishamonten`/`scroll_sun`/`scroll_temple`/`scroll_text`/`scroll_pile`、`green_scroll_pile`

**新效果（1）**：`hakurei_bless`（对亡灵/妖怪减伤 20/30/40%）
**新粒子（1）**：`black_smoke`
**新菜单（1）**：`treasure_basket`（带容器/物品 handler，客户端有 Screen）
**新配置键（4）**：`treasureBasketRadius`、`treasureBasketExpirySpeed`、`donationEffectDuration`、`donationRegenDuration`
**新声音/语言/成就**：sounds.json 有变动；lang +301 key；advancement +7（myouren_temple / koishi_hat / anchor / nue_trident / treasure_basket / treasure_tower / suwako_hat 等）

### 3.3 新系统（按实现复杂度排序）

1. **结构生成体系重构（最大）**
   - 新 `FallbackStructure` / `SecondaryStructure` / `LocatableStructure` / `JigsawCheck` / `TerrainFit` / `TerrainPredicate` / `GLBeardedPiece` / `RegionMemo` / `LevelBounds`
   - 新的结构生成 helper（`StructFallbackBuilding`、`StructFallbackSingleBuilding`、`Role`、`StructureConfigBuilder`）
   - 新结构：**myouren_temple**（命莲寺）、**small_graveyard**，并把原有 home 结构迁移到 fallback 机制
   - 新 structure fix 标签体系（`data/gensokyolegacy/tags/blocks/structure_fix/...`）
2. **Treasure Tower / Missing Tower**：结构定位、缺失塔的登录补全、`TreasureTowerToClient` 包、JEI/REI 分类、OreRecipe
3. **Treasure Basket**：方块 + BlockEntity + `ItemStackHandler` 容器 + Menu/Screen + 区域效果（物品老化/收集）+ `ItemEntityMixin` + 2 个配置项
4. **Myouren Donation Box**：方块/BlockEntity/Renderer + 捐赠效果 + 2 个配置项 + `donation_box` datapack 配置
5. **Devil Scroll**：多种模式、客户端瞄准/镜头锁定（`ComputeCameraAngles`）、模型/层、落地/击退规则（`LivingFallEvent`/`LivingKnockBackEvent`）
6. **Water Pistol**：`LazyOptional` 流体 capability、蓄水/喷射
7. **Nitori Wrench**：`Tags.Items` 交互（扳手类工具行为）
8. **Gift Box / Mystical Thread / Coin Purse**：新物品系统与掉落
9. **Structure Mirror / Interior Wand + StructureScan 命令**：调试工具、轮廓渲染、结构修复/扫描
10. **对话框条件选项与 Lenient codec**：`ConditionalDialogOption`/`ConditionalEntry`、`LenientRegistryFileCodec`（替换我们的 LazyDialogHolder）
11. **Trade 面板重写**：`OfferKind` 替换 `IClientOffer`，TradeScreen/TradeMenu 大幅改动
12. **JEI 分类**：`QuestRewardCategory`、`TreasureTowerCategory`（→ 移植版需要 REI 等价分类）
13. **Stray Doll 行为/渲染重构**：群组/leader、持矛 flash、RopeRenderer/StrayDollLinkRenderer
14. **新事件/钩子**（见 §4.3）：Hakurei bless 的 LivingVisibility、燃料、tags updated、server stopped、compute camera angles 等

### 3.4 上游 changelog 与版本映射（来自 `_src183/changelog.txt`）

| 版本 | 关键内容 | 对本 port 的含义 |
|---|---|---|
| 1.0.7.3 | 修复 gap portal 崩溃、宴会食物残留、生物群系过小/结构定位过慢、动画过渡 | 1.0.7.2 之后的 bugfix；我们的 port 需要对照检查是否已有等价修复 |
| 1.0.7.4 | **修复服务器连接** | 需看 diff 确认是否 Forge 专有；我们的专服登录问题此前已用 datapack 同步方案修过（N 报告），不要盲目照搬 |
| 1.0.8 | 命莲寺/白莲/娜兹玲/鵺/港（minamitsu 重做）、Treasure Basket/Tower、Nue Trident、Minamitsu Anchor、**捐赠箱**、Gift Box、交易库存修复、gap/聊天气泡渲染、Trade GUI 筛选 | 主体内容；TradeScreen/TradeMenu 与 RPG 数据需要大改 |
| 1.0.8.1 | 访问命莲寺崩溃、匕首手套、结构修复 CME、灵梦日常任务成本、Stray Doll 盾牌机制、Mystic Thread | 多处与我们已修/已有代码重叠，需按源码 diff 区分 |
| 1.0.8.2 | Patchouli 修复 | 资源/手册层 |
| 1.0.8.3 | 封印壶/Treasure Basket 崩溃、尼托莉/扳手/水枪、Hakurei Bless、金币不再伤妖怪、Stray Doll 持盾动画 | 最后一批；与新增 14 个 Forge API 直接相关 |

### 3.5 删除/重构类（8 个）

`IClientOffer$SellOffer`、`IClientOffer$WantOffer`、`IClientOffer`（→ `OfferKind`）
`FlatCheckStructure$Prefilter/RegionReport/RegionStats/Validated`（→ `JigsawCheck` 体系）
`DollHeldItemLayer$SpearPose`（→ `SpearFlashRenderer`）

---

## 4. 移植影响分析与方案

### 4.1 合并策略（针对"当前 port 已有大量本地修复"）

不要直接把新上游源码全量覆盖。建议**三方合并**：

```
上游 1.0.7.2 源码  ──diff──▶  上游 1.0.8.3 源码（有源码时最可靠；没有则用反编译 diff）
        │                              │
        └──── 当前移植版（1.0.7.2 + 本地修复）◀── apply/手工合并
```

- **首选**：以上游源码为基准，用 `port/sync-1.0.8.3/upstream-source-diff/1.0.7.2-to-1.0.8.3-java.patch` 作为逐文件参考（这是从 `289b466` 到 `6ca3207` 的真实源码 diff）；对当前 port 已重写/拆分过的文件（见 §4.2）手工三方处理。
- 次级参考：`port/sync-1.0.8.3/diffs/`（反编译源码 diff，用于核对 jar 行为/资源）。
- 新 class：从上游源码拷贝，按 port 规则改装（client 类隔离、shim API、资源路径、Fabric 注册）。
- 新资源：优先从 jar 直接复制；但必须保留 port 特有覆盖（见 §4.4）。
- **datagen 不启用**：上游 1.0.8.3 的生成资源已在 jar 里，直接取用；不要在 port 跑 datagen（会覆盖分离模型、reach 显示 intrinsic、forge→c 标签等修复）。

### 4.2 必须保护/手工合并的 port 私有分叉

| 分叉 | 文件/位置 | 处理 |
|---|---|---|
| 专服 client 类隔离（ADR-0001） | `Proxy/ClientProxy`、`MenuLayoutConfigClient`、`GLClient/GLClientFabric`、client-only renderer 注册 | 新 renderer/screen/layer 全部走 client 侧注册；`EntityBridges`/`GLClient` 扩展，不能从 common 直接引用 |
| Fabric separate_transforms loader | `SeparateTransformsModelLoader`、`ItemRendererMixin`、24 个恢复的 item 模型 | 新上游资源若仍是 `forge:separate_transforms`，现有 loader 已兼容；不要覆盖我们恢复的 24 个 JSON |
| 菜单注册类型修复 | `MenuBuilder`、`GLMisc` 的 vanilla/extended 区分 | 新 `treasure_basket` 菜单是 4 参 fromNetwork（extended），自动走 expanded 分支；检查其它菜单 |
| 自建 registry 修复 | `RegistryObject.lookup`、`RegistryManager` | 保留；新代码若新增自建 registry 复用此路径 |
| 数据包 registry 同步方案 | `DatapackReg`、`LazyDialogHolder`/`RpgRegistryAccess`/`RpgClientRegistryAccess` | **改用上游 `LenientRegistryFileCodec`**（`Dialog.HOLDER` 等），删除我们的私有懒 holder；确认专服 join/单机对话回归 |
| reach 属性修复 | `PlayerSyncBridge`（迁移旧 base）、`vanilla.json` 的 intrinsic 4.5/3.0 | 保留；若上游 datagen 重写 l2tabs config，重新应用 intrinsic |
| 事件桥 | `CommonEventBridges`/`ClientEventBridges`/各 bridge、mixin 清单 | 新事件按现有 bridge 模式扩展；上游新 mixin（ItemEntityMixin）加入 json |
| 移植版数据修复 | forge→`c:` 标签、damage tag 合并、内嵌库资源、`l2damagetracker:direct` 桥接、lang 补充 | 复制新资源时避免覆盖这些文件 |
| 测试 harness | `-Pglmenu/-Pglrpg/-Pglreach/-Pglmodel3d/-Pgljoin/-Pglglassestest` | 保留并扩展新内容测试 |

### 4.3 新增 Forge API → 移植方案

| Forge API | 上游用途 | 移植方案 |
|---|---|---|
| `ViewportEvent.ComputeCameraAngles` | DevilScroll 瞄准锁定 | 在 `ViewportEvent` shim 增加嵌套事件；客户端 mixin `Camera.setup`/`GameRenderer` 投递；`ClientEventBridges` 扩展，`ClientEventHandlers` 接 `DevilScrollAim.lockCamera` |
| `Tags.Blocks` / `Tags.Items` | NitoriWrench / TreasureTower 匹配铁/石类标签 | 新增 `net.minecraftforge.common.Tags` shim，映射到 vanilla `BlockTags`/`ItemTags`（Forge 这些 tags 本质是 `c:`/forge 命名空间；按 Q4=A 不转发 `forge:`，用 `c:`/vanilla） |
| `PieceBeardifierModifier` | `GLBeardedPiece` 自定义结构地形 adjustment | 检查 vanilla `Beardifier` 是否直接使用 `PoolElementStructurePiece#getTerrainAdjustment()`；若是，则让 `GLBeardedPiece` 直接 override 方法即可；否则用 mixin 扩展 `Beardifier` |
| `TagsUpdatedEvent` (+`UpdateCause`) | 塔 manager 在 tags reload 后刷新 | 用 Fabric 资源重载/服务器数据重载监听桥；新增 shim 事件或在 bridge 中直接调用 |
| `ServerStoppedEvent` | 塔 manager/结构扫描清理 | 现有 `ServerLifecycleEvents.SERVER_STOPPED` 桥接；无需新 shim 也可直接调用 |
| `ItemExpireEvent` | Treasure Basket 收集老化物品 | 新增 shim 事件 + `ItemEntity` mixin/桥（也可直接把逻辑放进 `ItemEntityMixin`，如上游的 `onItemTick`） |
| `LivingFallEvent` | Devil Scroll superhuman 免摔 | 新增 shim + `LivingEntity` fall 相关 mixin 投递（port 已有 damage/tick mixin 体系） |
| `LivingKnockBackEvent` | Devil Scroll 击退改写/免击退 | 新增 shim + `LivingEntity#knockback` mixin 投递 |
| `LivingVisibilityEvent` | Hakurei Bless 对亡灵/妖怪的可见性 | 新增 shim + `LivingEntity#isInvisibleTo`/visibility mixin 投递 |
| `FurnaceFuelBurnTimeEvent` | 纸灯笼/卷轴作为燃料 | 新增 shim + `AbstractFurnaceBlockEntity#getBurnDuration` mixin（或 Fabric FuelValue API） |
| `ItemStackHandler` / `LazyOptional` | Treasure Basket / Water Pistol capability | port shim 已有 `ItemStackHandler`/`LazyOptional`；核对序列化/`getStackInSlot`/`insertItem` 语义，必要时补全；流体用 PortingLib fluids |
| `ForgeBiomeModifiers.AddSpawnsBiomeModifier` | 在 magical_forest 生成 stray doll | port 没有 Forge biome modifier 系统；手动在 `GLBiomeSpawns` 加 stray_doll（与现有 spawn 注册同处） |
| `LenientRegistryFileCodec`（上游自己的类） | 替代 `RegistryFileCodec` 解 dialog 自引用 | 直接移植该类；`Dialog.HOLDER` 换用它；删除 `LazyDialogHolder`/`RpgRegistryAccess`/`RpgClientRegistryAccess`，恢复同步方案 |

### 4.4 资源合并注意

- **新资源**（模型/贴图/blockstate/geo/动画/结构 NBT/worldgen/loot/advancement/RPG 数据/配置 JSON）：直接按路径从 1.0.8.3 jar 复制。
- **Port 私有覆盖**（不要被上游覆盖）：
  - 24 个 `models/item/*.json`（我们从上游恢复的 `forge:separate_transforms` 版本；如果新 jar 已是同版本可覆盖，但要用我们的 loader 验证）
  - `data/minecraft/tags/damage_type/*`（我们合并过 danmaku/gensokyo 语义）
  - `data/*/tags/...` 的 forge→`c:` 修复、`#forge:bosses`→`#c:bosses`
  - `data/l2tabs/l2tabs_config/attribute_entry/vanilla.json` 的 reach intrinsic 4.5/3.0
  - 内嵌库资源（l2damagetracker/fast_projectile_api/l2library 的 tags/lang/贴图）
  - lang 中我们补的 head/helper 物品 key、koishi_hat 等
- 新 jar 的 `data/gensokyolegacy/gensokyolegacy_config/` 与 `data/gensokyolegacy/gensokyolegacy/` 是 RPG 配置数据，按文件覆盖/合并（新增 `donation_box`）。
- 复制后统一做 JSON 校验（`json.load` 全量），并核对新 `data/gensokyolegacy/forge/biome_modifier/stray_doll.json` 是否保留（保留作参考，实际由代码注册）。

### 4.5 客户端类隔离检查（ADR-0001 强制）

新增的客户端类（renderer/screen/layer/outline/wheel/geckolib layer 等）包括但不限于：

- `content/entity/.../render/*`：Byakuren/Nazrin/Nitori/Nue renderer、SpearFlashRenderer、RopeRenderer、StrayDollLinkRenderer
- `content/block/deco/donation/DonationBoxRenderer`
- `content/block/functional/treasure/TreasureBasketScreen`
- `content/client/debug/InteriorWandOutlineRenderer`、`StructureMirrorOutlineRenderer`
- `content/item/debug/client/InteriorWandModeWheel`、`content/item/devil/client/DevilScrollAim/ModeWheel`
- `content/client/model/DevilScroll*`、`FrogHatLayer`、`IceWings*`

处理：
1. 这些类只允许从 `GLClient`/`GLClientFabric`/`EntityBridges`/client mixin 引用；
2. 在 `EntityBridges.registerRenderers/registerModelLayers/registerTooltipFactories` 增加新实体/模型注册；
3. **验收**：`runServer` 启动日志断言零 `Cannot load class`（除既有 4 条 PortingLib client-target 警告），专服 + 真实客户端 join 通过。

---

## 5. 工作分解、顺序与估时

> 顺序原则：先让"骨架"（注册/初始化/事件/API shim）能编译跑起来，再补内容；结构生成与系统功能最后；资源可较早导入但需最后合并校验。

| 阶段 | 任务 | 交付/验收 | 估时 |
|---|---|---|---:|
| **P0 准备** | ✅ 上游源码已取得（`_src183`，6ca3207）；精确 patch 已生成；剩余：baseline commit/tag、确认依赖、把 `doc/backport/` 与 `tools/` 加入 sparse checkout | 可回退的基线、可复现 diff | 0.5d |
| **P1 核心基线合并** | 226 个改动 class（剔除新内容）；最先：`GLItems/GLEntities/GLBlocks*/GLMisc/GLWorldGen/GLModConfig/GLPackets/GensokyoLegacy/GLClient`；同步 `LenientRegistryFileCodec`（替换 LazyDialogHolder）；补 shim 使编译通过 | `./gradlew build --offline` 通过；老功能回归（reach/glasses/menus/dialog/join） | 3–4d |
| **P2 新注册内容** | 11 新物品、24 新方块、6 实体、1 效果、1 粒子、1 菜单；geckolib 资源/渲染器；新 packet；client-only 注册；JEI→REI 2 个分类 | 游戏内可见/可用；专服不加载 client 类 | 4–6d |
| **P3 结构/世界生成** | Fallback/Secondary/Locatable/JigsawCheck/TerrainFit/GLBeardedPiece/RegionMemo；myouren_temple + small_graveyard；home 结构 fallback 迁移；structure_fix 标签；biome spawn（stray doll） | `/locate structure gensokyolegacy:myouren_temple` 可见；旧 home 结构仍生成 | 2–3d |
| **P4 系统/事件/交互** | Treasure Tower/Basket/Donation Box/Devil Scroll/Water Pistol/Nitori Wrench/Gift Box/Mystical Thread；Conversions：`Tags`、`TagsUpdated`、`ServerStopped`、`ItemExpire`、`Fall`、`Knockback`、`Visibility`、`Fuel`、`ComputeCameraAngles`；结构镜/内景杖 + StructureScan | 新系统可用；事件计数/行为测试通过 | 3–4d |
| **P5 资源/本地化/数据** | 复制 new jar 资源；合并 lang（+301 key）；RPG datapack 数据（+52）；loot/advancement/recipe；结构模板；保留 port 私有覆盖 | 资源 JSON 全量校验；lang 无缺失 key | 1–2d |
| **P6 验证/收尾** | 新增 dev harness；全量回归；专服 join；client class leak 断言；build/jar；更新 docs/07/08/09 | 验收清单全绿 | 2–3d |
| **合计** | | | **13–18 人天**（已有源码与精确 patch；不含额外玩法平衡/美术） |

---

## 6. 验证计划（复用现有 harness，再补新内容）

### 6.1 现有回归（每阶段结束都跑）

| 命令 | 断言 |
|---|---|
| `./gradlew build --offline` | 构建通过；jar 内嵌依赖数量符合预期 |
| `./gradlew runServer --offline` | 22/22 event subscribers、`magical_forest` region、无 client 类加载、无 tick 异常 |
| `runClient -Pgljoin=127.0.0.1:25565` | 专服加入 `players=1`；无 datapack 解码错误 |
| `runClient -Pglreach=true` | reach base 0、pick 6.0、attack 3.0 |
| `runClient -Pglmenu=true` | Hakkero/Talisman/Doll/Trade 四屏打开 |
| `runClient -Pglrpg=true` | 灵梦对话 + quest 侧栏渲染 |
| `runClient -Pglmodel3d=true` | 24 个 separate_transforms 模型断言 |
| `runClient -Pglglassestest` | 眼镜/帽子渲染回归 |

### 6.2 新内容 harness（建议新增）

| harness | 覆盖 |
|---|---|
| `-Pglnewcontent` | 生成 4 个新角色 + 新物品，打开 donation box / treasure basket / gift box，确认 block entity 与菜单 |
| `-Pgldevil` | Devil Scroll 模式切换、镜头角度事件计数、落地/击退事件计数 |
| `-Pglstructure` | 强制 locate spawn `myouren_temple` / `small_graveyard`，截图；检查 fallback home 结构生成 |
| `-Pgltower` | Treasure Tower/Missing Tower 管理、packet 同步 |
| `-Pglrei`（可选） | REI 分类（QuestReward / TreasureTower）展示与 recipe lookup |

### 6.3 发布级验收

1. 单机新世界 + 旧存档（1.0.7.2 port 存档）均能加载：旧物品移除/改名不崩溃。
2. 专服 + 真实客户端：新实体/方块/结构同步正常，无 client 类加载。
3. 旧回归全绿（reach/glasses/hats/menus/dialog/model loader）。
4. `git diff` 中 port 私有修复全部保留；`docs/audit` 记录本轮变更。

---

## 7. 风险与缓解

| 风险 | 等级 | 缓解 |
|---|---|---|
| ~~没有上游 1.0.8.3 源码~~ | — | **已解决**：backport 分支 6ca3207 源码已 sparse clone 到 `_src183/`；精确 patch 已生成 |
| 结构生成体系大改（FlatCheckStructure → JigsawCheck/TerrainFit/Fallback），且 1.0.7.3 修过结构定位/群系大小 | 高 | 先单独建分支移植 worldgen 框架，用 `/locate` + 固定种子截图对比；Forge `PieceBeardifierModifier` 是唯一 API 差异，单独 spike |
| 新 client 类泄漏到专服（ADR-0001） | 高 | 所有新 renderer/screen/layer 只从 client 入口/EntityBridges 引用；每次服务端启动断言零 `Cannot load class` |
| 事件/API shim 遗漏 | 中 | 以 `new-forge-imports.txt` 为 checklist；每个新事件都要有触发 harness 计数器（沿用 ClientEventBridges 经验） |
| 资源覆盖 port 修复 | 中 | 维护"port 覆盖清单"（§4.4），复制资源后用脚本对比差异并逐项确认 |
| 旧存档兼容（物品删除/改名、结构格式变化） | 中 | 用现有 run 存档做升级测试；必要时加 DataFixer/兼容别名（上游可能也没有，先记录） |
| JEI → REI 分类 | 低 | 只做 2 个分类，参照现有 `compat/rei` 模式 |
| 菜单/容器（treasure_basket） | 低 | 新菜单是 4 参 fromNetwork（extended），现有 MenuBuilder 已支持；treat like doll loadout |
| datagen 覆盖 | 中 | port 继续禁用 datagen；资源从 jar 取，不上游 datagen |

---

## 8. 立即行动清单（按顺序）

1. ~~取得 1.0.8.3 上游源码~~ ✅ 已完成：`_src183/`（commit `6ca3207`，backport 分支）；wiki 也已可访问（`gh-page` 的 JSON 内容浏览器，主要用于玩法/数据核对）。
2. 把当前工作树提交干净（仓库已有 `a80599d init`，但之后还有未提交修复）：`git add . && git commit -m "baseline: 1.0.7.2 port (pre-1.0.8.3)"`，打 tag `port-1.0.7.2-verified`。
3. 在 `port/sync-1.0.8.3/` 已有 diff 的基础上，用源码重新生成一份"源码级 old→new diff"（有源码时替换反编译 diff）。
4. 建同步分支（如 `sync/1.0.8.3`），按 P1 先从注册/初始化/事件骨架开始，保持每一步可编译、可跑现有回归。
5. P1 期间优先完成：`LenientRegistryFileCodec` 合并（替换 LazyDialogHolder）、`GLPackets` 新包、`GLModConfig` 4 个新键、新 Forge API shim 骨架。
6. P2/P3 再并行推进内容与结构；资源导入可与 P1 后期并行，但统一在 P5 做覆盖核对。
7. 每阶段结束跑 §6.1 回归；P6 做发布级验收并更新 `docs/07`、`docs/08`、本文件状态。

---

## 9. 附件（`port/sync-1.0.8.3/`）

- `jar-diff.json`、`changed-stats.json`、`new/removed/changed-classes.txt`
- `diffs/`（151 个变更 class 的 unified diff）
- `new-forge-imports.txt`、`new-registrations.json`、`lang-diff.json`、`resource-summary.md`
- `analyze.py`（离线复现脚本）、`README.md`
- 反编译参考源码（不提交）：`_ref+lib_mods/decompiled-1.0.7.2/`、`decompiled-1.0.8.3/`

---

## 10. 上游源码工作流（已就绪）

### 10.1 源码位置与版本

- `_src183/`：`Signifier-Dollhouse/GensokyoLegacy`，**backport** 分支，`6ca3207 1.0.8.3 release`；`gradle.properties` mod_version=1.0.8.3+1.20.1；`src/main/java` 1369 文件。
- 基线上游：`289b466 1.0.7.2 release`（与我们 `_src201` 版本一致）。
- 精确 patch：`port/sync-1.0.8.3/upstream-source-diff/1.0.7.2-to-1.0.8.3-java.patch`（`git diff 289b466 6ca3207 -- src/main/java`）。
- 资源路径差异：`port/sync-1.0.8.3/upstream-source-diff/resource-name-status.txt`（A460/M228/D74）。

### 10.2 上游文档/工具（对合并有用）

- `_src183/AGENTS.md`：构建（`runData` → `src/generated/resources`，`build` 产出 slim/jarJar）、注册约定、代码风格、语言文件（en 生成 / zh_cn 手工合并）、Patchouli、mixin 规则。
- `doc/backport/README.md` / `api.md` / `libraries.md` / `tools.md`（可用 sparse-checkout 取）：1.21.1 → 1.20.1 的逐区域映射表与陷阱，可直接用于判断"新代码是否用了 1.21 API 语义"。
- `tools/`：`export_dialogs.py`（导出 dialog/quest 校对文本）、`stripjarjar.py`、`checkconfig.py`（校验 structure_config）、`terrain.py`/`cave_bands.py`（世界生成可视化）。这些可以复用做同步后的数据/结构验证。
- wiki：`https://signifier-dollhouse.github.io/GensokyoLegacy`（`gh-page` 分支，前端直接读 `src/generated/resources` 的 RPG JSON）；用于核对新对话/任务/交易数据，不参与构建。

### 10.3 建议的合并命令（参考）

```bash
# 已有源码后，用 patch 做逐文件对照（不直接 apply 到 port，port 已有本地修改）
cd GensokyoLegacy_Futo
git apply --stat  port/sync-1.0.8.3/upstream-source-diff/1.0.7.2-to-1.0.8.3-java.patch
git apply --check port/sync-1.0.8.3/upstream-source-diff/1.0.7.2-to-1.0.8.3-java.patch  # 预期会因 port 分叉失败，仅作 checklist 用

# 对照旧/新源码（有源码时优先）
diff -u _src201/GensokyoLegacy-backport/src/main/java/dev/xkmc/...         _src183/src/main/java/dev/xkmc/...
```

> 注意：`1.0.7.4` 里有 "Fix server connection"；合并前先看该提交 diff，判断是否 Forge 专有（我们的专服登录问题已由 N 报告方案解决，避免重复/冲突修复）。
