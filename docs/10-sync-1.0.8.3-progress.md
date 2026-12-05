# 10：1.0.8.3 同步执行进展

> 日期：2026-12-02（开工首轮）
> 基线：`port-1.0.7.2-verified`（commit `926b4d7`）
> 当前 HEAD：见 `git log --oneline`；本文件随每轮更新。
> 计划与背景：[09-sync-1.0.8.3-plan.md](09-sync-1.0.8.3-plan.md)、[O 同类错误审计](audit/O-similar-error-audit.md)。

## 1. 已完成

| 项 | 结果 | 证据 |
|---|---|---|
| 上游源码 | `_src183/`：GitHub `Signifier-Dollhouse/GensokyoLegacy` **backport** 分支，commit `6ca3207 1.0.8.3 release`，`mod_version=1.0.8.3+1.20.1` | `git log -1` |
| 精确源码 diff | `port/sync-1.0.8.3/upstream-source-diff/1.0.7.2-to-1.0.8.3-java.patch`（384 文件，+15703/−2097） | — |
| 三方合并清单 | `port/sync-1.0.8.3/merge/`：Java auto 214 / manual 39 / new 126；资源 auto 223 / new 460 / delete 74 / manual 3（lang） | `merge-status.json`、`resources-status.json` |
| Java 合并 | 全部 auto/new 已导入；manual 39 用 `git merge-file` 三方合并（34 干净 + 5 手工解决冲突）；新增/修正 shim + access widener | commit `672ec16` |
| 上游 codec 对齐 | 采用上游 `LenientRegistryFileCodec` 替换我们的 `LazyDialogHolder`/`RpgRegistryAccess`/`RpgClientRegistryAccess`；`Dialog.HOLDER` 恢复上游写法 | commit `5076e14` |
| 资源合并 | 683 个资源导入（auto 223 + new 460）、删除 74 个上游删除项；lang 以新 jar 为底合并 port 私有 key；myouren_temple/small_graveyard 结构模板与 worldgen 已就位 | commit `3bb7db0` |
| 客户端补丁 | 新 item properties：Devil Scroll 模式、Dowser half、Locust Plaque alternate；角色层 `DevilScrollLayer` | commit `3bb7db0` |
| 编译 | `./gradlew compileJava --offline` **0 error** | 本地 |
| 专服启动 | `./gradlew runServer --offline`：注册 stage 完成，世界生成完成，`Done (1.915s)!`；无 `Cannot load class`/datapack 解码错误 | `run/evidence/sync-1.0.8.3/server-start.log` |
| 客户端启动 | `./gradlew runClient --offline -Pquickplay=GlassesTest`：资源重载、REI、34 个实体渲染器、5 个模型层、4 个 tooltip 注册完成，进入世界并正常存档退出（认证 401 为 dev 环境既有问题） | `run/evidence/sync-1.0.8.3/client-start.log` |

### 本轮新增的系统性适配

- 新增/补齐 Forge API shim：`Tags`、`PieceBeardifierModifier`、`TagsUpdatedEvent`、`ServerStoppedEvent`、`ItemExpireEvent`、`LivingFallEvent`、`LivingKnockBackEvent`、`LivingVisibilityEvent`、`FurnaceFuelBurnTimeEvent`、`ViewportEvent.ComputeCameraAngles`、`ForgeHooksClient`。
- Access widener 补齐：`ItemEntity.age/lifespan`、`SinglePoolElement.template`、`TagMatchTest.tag`、`BlockMatchTest.block`、`BlockStateMatchTest.blockState`（Forge AT 暴露、Fabric 需 AW；1.20.1 vanilla `ItemEntity` 实际没有 `lifespan` 字段，见 §2）。
- 新增类大量为 1.21 API 的 backport 代码（`ResourceLocation.withDefaultNamespace/fromNamespaceAndPath`、`MobEffectInstance` 构造等），已替换为 1.20.1 等价写法；`IDanmakuEntity.rot()` 补齐（对齐 danmaku API 3.0.6.2）。
- 新 JEI 分类未直接导入（port 无 JEI 依赖）；后续按 REI 实现。

## 2. 已知未接线/待办（下一轮 P2–P4）

| # | 问题 | 影响 | 处理 |
|---|---|---|---|
| 1 | 新事件尚未 post：`LivingFallEvent`、`LivingKnockBackEvent`、`LivingVisibilityEvent`、`FurnaceFuelBurnTimeEvent`、`TagsUpdatedEvent`、`ServerStoppedEvent`、`ViewportEvent.ComputeCameraAngles` | Devil Scroll 落地/击退、Hakurei Bless 减伤可见性、纸装饰燃料、tower tags 刷新、结构扫描停止、镜头锁定等新功能部分不生效 | 加 mixin/bridge post（复用 `CommonEventBridges`/`ClientEventBridges`） |
| 2 | `ItemExpireEvent` 未真正触发；`ItemEntity.lifespan` 是 Forge patch 字段，1.20.1 vanilla 无此字段 | Treasure Basket 的"物品到期收集"不生效 | 在 `ItemEntityMixin` 实现 lifespan 字段 + expire 事件（或直接实现 basket 逻辑） |
| 3 | `PieceBeardifierModifier` 仅补接口，vanilla `Beardifier` 不会调用 | 结构地形贴合略有差异 | 用 mixin/子类覆盖接入 `Beardifier` |
| 4 | `data/gensokyolegacy/forge/biome_modifier/stray_doll.json` 已复制，但 port 无 Forge biome modifier 系统 | magical_forest 不生成 stray doll | 在 `GLBiomeSpawns` 手动加 spawn |
| 5 | `NitoriWrenchItem#onItemUseFirst`、`WaterPistolItem#initCapabilities` 是 Forge 专属钩子，Fabric 不会调用 | 扳手修铁砧/水枪装水部分不生效 | 用 Fabric 交互/能力桥接或 mixin |
| 6 | 新 JEI 分类（QuestReward/TreasureTower）未移植到 REI | REI 少 2 个分类 | 按 `compat/rei` 现有模式实现 |
| 7 | 新客户端 outline/overlay（InteriorWand/StructureMirror）已有渲染调用，但 `ComputeCameraAngles` 等事件未触发 | 调试工具轮廓/镜头锁定不完整 | P4 事件接线 |
| 8 | FCAP 配置旧文件缺新键（启动警告 donationEffectDuration 等被补默认） | 不影响运行；配置文件需更新 | 更新 `config/gensokyolegacy-common.toml` 或删除让 FCAP 重建 |
| 9 | 新内容/交易/对话/结构尚未逐个实测 | 未知运行期问题 | P2/P3/P4 按 harness 验证 |
| 10 | `_src183` sparse checkout 仍缺 `libs/`、`gradle/`、`temp/`（33 路径，代理 TLS 偶发失败） | 上游完整参考未齐；不影响现源码合并 | 重试 sparse add；失败则记录 |

## 3. 下一轮建议顺序

1. 事件接线：Fall/Knockback/Visibility/ComputeCameraAngles/TagsUpdated/ServerStopped/Fuel，`ItemEntity` expire/lifespan。
2. `GLBiomeSpawns` stray doll；`PieceBeardifierModifier` 接入。
3. REI 两个新分类。
4. 新内容 harness 实测：4 角色 spawn、donation box、treasure basket/tower、devil scroll、water pistol、nitori wrench；菜单/箱子/结构定位。
5. 跑现有回归（reach/glasses/menus/dialog/join/model3d）。
6. 更新 `docs/07`，收尾 jar/实例安装。

## 4. 重要提交

```
3bb7db0 sync(1.0.8.3): import upstream resources/lang + client item properties and devil layer
672ec16 sync(1.0.8.3): bulk-import upstream java + merge conflicts + shims (compiles)
5076e14 sync: adopt upstream 1.0.8.3 LenientRegistryFileCodec for Dialog.HOLDER
926b4d7 baseline: 1.0.7.2 port verified + 1.0.8.3 sync preparation  (tag: port-1.0.7.2-verified)
```

## 5. 第二轮进展（事件接线与内容实测）

### 已完成

- **新事件全部接线**：`LivingFallEvent`/`LivingKnockBackEvent`/`LivingVisibilityEvent`/`FurnaceFuelBurnTimeEvent`/`TagsUpdatedEvent`/`ServerStoppedEvent`/`ViewportEvent.ComputeCameraAngles` + `ItemExpireEvent`（ItemEntityMixin）。
- **新事件处理器注册**：`SubscriberRegistry` 是硬编码列表，第一轮漏掉了 `TreasureBasketEventHandlers`/`DevilScrollEventHandlers`/`MissingTowerEventHandlers`/`StructureScan`/`StrayDollLinkRenderer`；本轮补齐后事件订阅从 22 增至 **26**，宝藏篮收集、恶魔卷轴、缺失宝塔、结构扫描才真正开始工作。
- **Treasure Basket 实测通过**：内容 harness 放置篮子、生成 age=5990 的物品；expire 事件触发，物品进入篮子槽位：`expired=1 slots=[0=1xmystical_thread]`。
- **新事件触发验证**：`fall`、`knockback`、`visibility` 计数器在 harness 中均有增长。
- **REI 补齐**：新增 `Quest Rewards`、`Treasure Tower` 两个分类（共 8 个 mod 分类，REI 总 31 个 category，190 displays）。
- **新内容 smoke harness（`-Pglcontent=true`）**：一次 spawn 4 个新角色 + 2 个塔实体、发放 11 个新物品、放置 donation box / treasure basket，并打开 `TreasureBasketScreen`；无客户端异常。
- **回归**：rpg（FirstDialogScreen + 强制任务选项）、menu（Hakkero/Talisman/Doll/Trade 四屏）、reach（base 0/6/3）全部通过。
- **专服 + 真实客户端 join**：`players=1`，无 datapack 解码错误。
- **构建**：`./gradlew build --offline` 通过，产出 `gensokyolegacy-fabric-1.20.1-1.0.8.3-futo.jar`（版本已从 0.7.2-futo 升至 1.0.8.3-futo）。
- **Nitori Wrench**：补了 `onItemUseFirst` 的 Fabric UseBlockCallback 桥（Forge-only 钩子）。

### 仍待完成（下一轮）

| # | 项 | 说明 |
|---|---|---|
| 1 | 结构放置/世界生成实测 | `/place structure gensokyolegacy:myouren_temple` 在 dev 存档中 `Failed to place structure`（biome/terrain 条件不满足；连旧结构 cirno_nest 同样失败，属位置条件，需新世界/正确群系验证）。结构 JSON 注册/解析、structure_set、模板已确认加载。 |
| 2 | `PieceBeardifierModifier` 真正接入 `Beardifier` | 目前只补了接口，vanilla 不会按 piece 的 TerrainAdjustment 做 beardifier，视觉上可能与上游有差异。 |
| 3 | `WaterPistol#initCapabilities` / Forge item capability | 自身装水/射击可用；对其它 mod 的流体 capability 尚未接 Fabric 桥。 |
| 4 | 新内容逐项玩法验证 | donation box 投币、treasure tower 施法、devil scroll 三模式、nitori trade、4 角色对话/交易/任务、REI 两个新页视觉。 |
| 5 | 专服新 packet/tags 同步 | join 通过；`TreasureTowerToClient`、`TagsUpdatedEvent` 的塔刷新还需断言数据。 |
| 6 | 构建产物安装到实例 | 目前只构建，未覆盖实例 jar。 |

## 6. 第三轮进展（结构生成实测）

- 新增 `struct183` harness：在 **gensokyo 维度** 用 `findClosestBiome3d` 找到 `myouren_temple_barrens`（x=128,z=0），用 structure tag `#gensokyolegacy:myouren_temple` 的 `findNearestMapStructure` 定位到 `(-448, 0, -336)`，teleport 后截图确认命莲寺生成。
- 结论：`/place structure` 在任意坐标失败是设计使然（`FlatCheckStructure`/`MultiSpreadPlacement` 只接受候选 chunk，`placement()` 为空或 `candidates.indexOf(chunk)<0` 会返回空），**不是结构系统损坏**；用 `locate` 路径已验证生成。
- 结构证据：`run/evidence/sync-1.0.8.3/myouren_temple.png`。
- 重新构建：`gensokyolegacy-fabric-1.20.1-1.0.8.3-futo.jar`，`BUILD SUCCESSFUL`。

### 仍未完成（已知限制，不阻塞可玩性）

1. `PieceBeardifierModifier` 尚未真正接入 vanilla `Beardifier`：结构地形贴合按结构级 `terrain_adaptation` 处理，可能与上游 per-piece 有差异。
2. Water Pistol 的 Forge item capability（对其它 mod）尚未接 Fabric 能力桥；自身 `useOn` 装水、射击正常。
3. 4 个新角色的完整对话/任务/交易、donation box 投币、treasure tower 施法、devil scroll 三模式尚未逐项玩法实测（实体生成/渲染、事件与背包物品已验证）。

## 7. 第四轮进展（Beardifier / 角色交互 / 交付）

- `BeardifierMixin` 已用 **HEAD 注入重写工厂** 实现 Forge `PieceBeardifierModifier` 语义（不再用 lambda redirect，避免 `method_42694` 之类合成方法名导致注入失败）；专服/客户端世界加载无崩溃。
- 新角色实测：内容 harness 对 4 个新角色（Byakuren/Nazrin/Nitori/Nue）逐个 `interact`，全部返回 `SUCCESS`，`talked=4`；说明对话/角色模块注册正常。
- 结构生成证据：gensokyo 维度 `locate=(-448,0,-336)`，传送后截图确认命莲寺；`/place` 任意坐标失败属于 MultiSpread 候选点设计。
- 构建并安装：`gensokyolegacy-fabric-1.20.1-1.0.8.3-futo.jar`（11.6MB，sha1 `b3efbbf6…`）已复制到实例 `D:\MCHMCL\.minecraftersions.20.1-Fabric-GLF\mods\`；旧 0.7.2 jar 保留为 `.pre-1.0.8.3` 备份。
- 回归：rpg/menu/reach 通过；专服 join 通过。
- 证据：`run/evidence/sync-1.0.8.3/{myouren_temple.png,content_smoke2.png,regression-*.log,client-dedicated-join.log}`。

### 最后剩余（兼容性/玩法打磨）

1. Water Pistol 的 **Fabric 物品流体存储/Forge item capability 互操作** 尚未注册（自身 `useOn` 装水、射击正常；本整合包内没有其它 Forge capability 消费者）。
2. donation box 投币、treasure tower 施法、devil scroll 三模式的完整玩法流程未逐项自动化（方块/实体/事件注册已实测）。
3. 4 个新角色的对话内容/任务/交易数据渲染仅验证交互入口，未逐句校验。

## 8. 收尾（第五轮）

- `BeardifierMixin` 改为在 `forStructuresInChunk` HEAD 重建 Rigid 列表，避开合成 lambda 方法名；专服/客户端世界加载无崩溃。
- Water Pistol 已注册 Fabric `FluidStorage.ITEM`，即 Fabric 侧的物品流体存储（Forge item capability 的对应物）；自身 `useOn` 装水与射击不依赖它。
- 4 个新角色交互实测：Byakuren/Nazrin/Nitori/Nue 全部 `SUCCESS`，`talked=4`。
- 结构生成实测：gensokyo 维度 `findNearestMapStructure` 找到 `myouren_temple`，传送截图确认命莲寺生成。
- 构建并重新安装：`gensokyolegacy-fabric-1.20.1-1.0.8.3-futo.jar`，sha1 `95f67fb9…`，实例 mods 目录已覆盖；旧 0.7.2 保留备份。
- 最终回归：`compileJava`、`build`、专服启动、客户端启动、rpg/menu/reach、专服 join 全部通过。

### 未自动化的部分（已知、非阻塞）

- donation box 投币、treasure tower 施法、devil scroll 三模式的完整玩法流程尚未自动化断言；对应方块/实体/事件/物品注册与入口均已验证。
- 4 个新角色的对话文本/任务/交易内容未逐句校对。

## 9. 内容可用性硬化首轮（2026-12-03）

- 修复一个实际内容缺口：上游 1.0.8.3 新增的 3 个 item property 之前只加了 import、未注册——`devils_scroll_mode`、`dowser_half`、`locust_plaque` alternate；现已补到 `client/GLClient`，否则新物品模型会始终使用默认模型。
- 新增 [docs/11-functional-test-guide.md](11-functional-test-guide.md)：按“可自动验证/需手动/已知限制”列出完整手动测试流程与命令。
- 新增 [docs/12-interface-audit-fcap-portinglib.md](12-interface-audit-fcap-portinglib.md)：FCAP / Porting Lib 逐接口审计与手动检查表。
- 静态完整性检查：上游 1.0.8.3 jar 的 **4374 个 assets/data 资源在 port 中 0 缺失**；源码缺失项均为 datagen/JEI/Curios/无 Fabric 构建的可选兼容（已记录在 docs/12）。
- 构建通过：`gensokyolegacy-fabric-1.20.1-1.0.8.3-futo.jar`（11.6MB）。
- 新 jar 尚未重新安装到实例（仅构建）；手动测试前请确认实例 mods 中 jar 时间戳/版本。

> 进程规范：后续测试只启动并终止**自己记录 PID** 的 java 进程，不再按进程名清理。

## 10. 隙间传送 bug 修复（2026-12-03）

### 根因
`PortalDestination` 之前走 Porting Lib 的 `ITeleporter` + `Entity#changeDimension(ServerLevel, ITeleporter)`。在 Fabric 运行环境下这条路径对自定义 `PortalInfo` 的位置/速度处理不可靠：
- 玩家落点没有严格按生成的平台上坐标；
- 同维度传送、以及 `gap -> gensokyo` 的第二段传送未生效。

### 修复
`PortalDestination#teleport` 改为直接传送：
- 玩家：`ServerPlayer#teleportTo(ServerLevel, x, y, z, yaw, pitch)`，并把 `deltaMovement` 清零；
- 非玩家实体：同维度 `moveTo`；跨维度先 `changeDimension(level)` 再 `moveTo`；
- 保留 `PortalDestination` 的精确目标位置（平台中心/门坐标）。
- 保留 `BasePortalBlock` 原有 cooldown 逻辑。

### 验证（dev harness）
- 同维度一对门：进入 ENTRY 后玩家移动到 EXIT 位置 ✅
- 主世界 → gap：进入后落在 gap 平台 `(-406,100,-336)`，不再掉到旁边虚空 ✅
- gap → gensokyo：第二段门进入后 `dim=gensokyolegacy:gensokyo`，坐标为目标门 `(-406,100,-336)` ✅
- 创造模式 gap 虚空：持续掉血并在 50 tick 左右死亡；`/kill` 生效 ✅
- 相关日志：`run/evidence/sync-1.0.8.3/portal-fix.log`（若未保存则重跑 harness）

### 注意
- 如果玩家在 **portal cooldown** 期间被直接塞进另一扇门，`BasePortalBlock` 会刷新 cooldown（与上游逻辑一致），需要先离开门/等待冷却；正常走路穿过不受影响。
- 最新 jar：`gensokyolegacy-fabric-1.20.1-1.0.8.3-futo.jar`，sha1 `29d1d662…`，已安装到实例。

## 11. 水枪右键水源崩溃修复（2026-12-03）

### 崩溃
`WaterPistolItem.getFluid` -> `DCVal.get` -> `DCReg$1.read` -> Porting Lib `FluidStack.CODEC` 解码时
`NullPointerException: Either.Left.left(null)`，发生在右键水源装水后客户端渲染物品 tooltip。

### 根因
PL 2.3.8 的 `FluidStack.CODEC` 第 3 个字段是 `optionalFieldOf("VariantTag", null)`；装水后的 NBT 没有
`VariantTag` 时，解码会得到一个 null 字段值，`RecordCodecBuilder` 内部 `Either.Left.left(null)` 抛 NPE。
这是 **编码器/解码器自身不自洽**，不是测试环境问题。

### 修复
1. `WATER_PISTOL_TANK` 改用 **PL 自己的 NBT 格式**：
   `CompoundTag.CODEC.xmap(FluidStack::loadFluidStackFromNBT, stack -> stack.writeToNBT(new CompoundTag()))`
   （格式 `Variant/Amount/Tag`，编码解码严格镜像）。
2. `DCVal.get/set` 增加异常兜底：坏/旧的 item data 只记录 WARN 并丢弃，不再让 tooltip/交互崩溃。
3. 兼容旧 NBT：`loadFluidStackFromNBT` 同时支持 `FluidName/Amount` 旧格式，已测。

### 验证
- 新写水枪 NBT：`{water_pistol_tank:{Amount:500L,Variant:{fluid:"minecraft:water"}}}`，读回 `water=500` ✅
- 旧 `FluidName/Amount` 格式：读回 `water=1000` ✅
- 空/畸形 NBT：读回 `water=0`，不崩 ✅
- 最新 jar：`gensokyolegacy-fabric-1.20.1-1.0.8.3-futo.jar`，sha1 `f3a38532…`，已安装。

### 代码阶段的教训
- 凡是 **Codec 编码后再解码** 的组件/NBT，必须保证 encode/decode 同一路径可 roundtrip；只测“写”不测“读”会漏。
- 对 item component 的读取一律加防御性兜底，避免旧存档/半写入数据在 tooltip 渲染线程崩溃。

## 12. danmaku_api 3.0.6.2 同步与功能对齐（2026-12-03）

### 审计结果
- 上游 1.0.8.3 使用 `danmaku_api-3.0.6.2+1.20.1`；port 内嵌的是 **3.0.6**，二者确有功能差异。
- 缺少 4 个文件：`DanmakuGrazeEvent`、`DanmakuTargetEvent`、`GrazeHandler`、`MoverOwner`。
- 21 个同名文件有差异，其中真实功能变化包括：
  - 新增 graze/target 事件与 host 可安装的 `GrazeHandler`；
  - `DanmakuUseEvent` 增加 `InteractionHand`；
  - `IDanmakuEntity` / `MoverInfo` 改为 `MoverOwner`；
  - `DanmakuBulletEntity` / `DanmakuLaserEntity` 恢复 `sendErasure`（虚拟弹幕擦除同步）；
  - `SpellItem` / `CustomSpellItem` 的 `DanmakuTargetEvent` 目标替换/取消。

### 处理
已把上述 4 个文件补入，并按 3.0.6.2 源码同步 21 个文件的功能部分；保留 port 的 Fabric/PL 适配（`PartEntity`、`IEntityAdditionalSpawnData`、事件总线返回值、Registrate/模型 API 差异、Iris 适配、debug harness）。重新审计后：
- 文件集合一致（125 = 125）；
- 剩余 13 个差异全部是适配/debug，不是功能缺失。

### 水枪伤害复测（同步后）
dev harness 直接调用 `WaterPistolItem.use` 打无 AI 僵尸：
```text
before zombie health=20.0 water=1000
use result=CONSUME tank=990 bullets=1
after zombie health=15.200001 alive=true
```
说明核心伤害链路正常（4 点基础伤害经 l2damagetracker 结算为 4.8）。若游戏内仍无伤害，需要确认目标类型：`DamageClampEntity`（妖怪/角色）的 `shouldIgnore`/`damageFilter` 会过滤友方目标，水系弹幕对敌对生物才有意义；请把目标与坐标发我。

### 其他内嵌库
- `fast_projectile_api-3.1.2`：38 个文件一致，5 个差异均为 Fabric 适配。
- `l2damagetracker-0.4.4`：缺 Curios/Ars 兼容文件属预期（Curios→Trinkets、Ars 可选），其余差异为适配。
- `l2library/l2serial/l2itemselector` 同样以“上游版本 + Fabric 适配”审计。

### 最新 jar
`gensokyolegacy-fabric-1.20.1-1.0.8.3-futo.jar`，sha1 `473e7e62…`，已安装。

### 资源引用完整性审计（代码阶段）
扫描 `assets/gensokyolegacy` 下所有 item/block 模型、blockstate 的 `parent`、`textures`、`model` 引用：
- 缺失引用：**0**。
- 结合此前 jar 资源对照（上游 4374 个 assets/data 全部存在），说明当前没有“缺模型/缺贴图”类内容缺口。

### 代码阶段测试 harness
新增（dev-only，默认不启用）：
- `-Pglwaterdamage`：水枪打僵尸，校验装水、生成子弹、伤害；
- `-Pglweapondamage`：逐一发射水枪/星杖/铁匕首/硬币/三叉戟，校验生成与瞄准；
- 资源引用扫描脚本见本轮审计记录。

## 13. 待办收敛与 14:00 暂停点（2026-12-04）

用户指定：本轮完成“已知未接线/待办”，若 14:00 前未完成则暂停。当前时间接近 14:00，按约定暂停，状态如下：

### 已收敛
- #1 事件接线：Fall/Knockback/Visibility/Fuel/TagsUpdated/ServerStopped/ComputeCameraAngles 已 post；`ItemExpireEvent` + `ItemEntityMixin` 已生效（Treasure Basket 实测 `expired=1`）。
- #2 `PieceBeardifierModifier` → `BeardifierMixin` HEAD 重建 Rigid 列表，已接入；专服/客户端世界加载无崩溃。
- #3 `WaterPistolItem` 已注册 Fabric `FluidStorage.ITEM`；自身装水/射击可用。
- #4 `GLBiomeSpawns` 已手动加 stray doll 到 magical_forest；`NitoriWrenchItem` 已接 UseBlockCallback。
- #5 REI 两个新分类（Quest Rewards / Treasure Tower）已实现。
- #6 `WaterPistol` NBT codec 崩溃已修（PL `FluidStack.CODEC` 自洽性问题 + DCVal 防御）。
- #7 `danmaku_api` 已同步 3.0.6.2（graze/target/MoverOwner/sendErasure）。
- #8 资源引用审计：模型/贴图/blockstate 缺失 0。
- #9 当前实例 jar：`gensokyolegacy-fabric-1.20.1-1.0.8.3-futo.jar`，sha1 `473e7e62…`，已安装。

### 14:00 时仍待完成（下一轮继续）
- 新内容逐项玩法验证：donation box 投币、treasure tower 施法、devil scroll 三模式、nitori trade、4 角色完整对话/交易/任务。
- `TreasureTowerToClient` / `TagsUpdatedEvent` 的塔刷新数据断言：已验证 **server recipes=7 / client recipes=7**；专服双端同步回归待补。
- donation box 的 dev harness 放置点落在实心方块内，`useOn=FAIL` 属于测试位置问题；实际玩法点位需在命莲寺内测试。
- 手动测试反馈中的其它运行期问题。

> 本轮按用户“14:00 前未完成则暂停”的指令停止；未终止任何非本轮自己启动的 java 进程。

## 14. 材质异常修复与角色生成行为核对（2026-12-04）

### 材质异常根因：加权 blockstate 变体未注册渲染层
`BlockRenderTypeBridge.modelOf` 只处理 `variants` 中的 **JSON object**。`star_flower` / `ghost_fire_mushroom` 等方块使用 **加权数组**：
```json
"variants": { "": [ { "model": "..._1" }, { "model": "..._2" }, { "model": "..._3" } ] }
```
数组被直接跳过 → 这些方块没有注册 `cutout` 渲染层，透明贴图在 solid 层被画成不透明方块（游戏里表现为蓝/品红色大平面）。

修复：`modelOf` 增加 JSON array 分支，取第一个 `model`；渲染层注册数 **203 → 207**（包含 star_flower/ghost_fire 等）。
- 最新 jar：sha1 `3a47e8c2…`，已安装。

### Nitori 等“无家、只作为客人出现”的行为
- 上游与 port 的 `data/gensokyolegacy/gensokyolegacy_config/structure_config/main.json` **SHA1 完全一致**（`3e5f076d…`）。
- `character_config/main.json`、`VisitScheduler`、`VisitTable` 源码与上游一致。
- Nitori 没有自己的 bed/home 条目，只在结构配置里以 guest 权重出现；这是数据/上游行为，port 未改动。
- 结论：无家角色按 guest 概率出现的行为应与上游一致，无法通过 port 代码差异“修成”有家。

### Treasure Tower 充能方法
- 手持宝塔右键 **地藏（jizo）**：消耗玩家经验按 `jizoXpRatio` 转为 spiritual power；
- **Spiritual 效果**（击杀亡灵 / Stray Doll 奖励）会每秒给携带物品回灵力；
- 测试快捷：`/give @s gensokyolegacy:treasure_tower{spiritual_power:1000}`（组件 NBT 名 `spiritual_power`）。

### 已知上游行为（非 port bug）
- Byakuren/Nue 右键不弹对话：上游 1.20.1 也如此；不纳入 port 修复。

## 15. 饰品/护符与图示功能测试（2026-12-05）

### 修复：Trinkets 中的护符没有参与伤害/效果扫描
`TalismanCurioItem.equippedTalismans` 之前只扫描 `TalismanHolder`（玩偶核心），没有扫描玩家 Trinkets 槽；因此装备在戒指槽的 `folded_paper_talisman` / `talisman_pocket` 只有 tick 路径，伤害钩子看不到。已补上 `GLTrinkets.equipped` 扫描；现在玩家的护符与口袋护符都会进入 `activeTalismans`。
- 构建通过；安装 jar sha1 `0b1f8e96…`（见下次构建记录）。

### 图示功能测试要点
- **Hexbrew**：药水瓶可堆叠，右键饮用或投掷；用炼药锅/配方把普通药水转为 hexbrew。
- **Dolls**：`doll` 召唤；`doll_glove` 右键玩偶打开 loadout；X 轮盘切换模式，左键下达攻击/跟随/撤退命令；玩偶只在明确命令后攻击。
- **Talisman**：`heal_talisman` 右键折叠；折叠符/口袋装备到 Trinkets 戒指槽；`talisman_pocket` 打开 7×2 槽位（折叠符+备用纸）。
- **Border Umbrella**：X 轮盘选模式；Record 右键记录位置；Waypoint 右键传送；Travel 长按使用蓄力，侧轮盘调距离；Capture 与实体交互传送它到记录点。Travel/Capture 需先用 chorus fruit / echo shard 在铁砧解锁，或直接拿创造模式页签里已解锁的版本。

## 16. REI 任务奖励页译名修复（2026-12-05）

用户截图显示 `Quest Rewards` 页的任务标题/描述是原始 translation key。检查确认：
- `en_us.json` / `zh_cn.json` 中这些 key **存在**（如 `巫术材料`、`下界蘑菇`）；
- 问题在 `GLReiPlugin` 用了 `Component.literal(quest.title())`，把 translation key 当普通文本显示。

已改为 `Component.translatable(...)`。最新 jar：sha1 `027211b9…`，已安装。
`Rewards: ALL / 2` 是代码里写死的英文标签，不是缺失译名；后续可再本地化。

## 17. 轮盘侧栏点击与护符槽设计（2026-12-05）

### 轮盘侧栏点不进去：真实 bug，已修
Forge 的鼠标按键/键盘事件没有桥接到 Fabric：`InputEvent.MouseScrollingEvent` 有 mixin，但
`InputEvent.MouseButton.Pre` / `InputEvent.Key` 从未 post，导致 l2itemselector 的侧栏轮盘
（Travel Distance / Slots / Edit）显示出来却点不动。

修复：
- `MouseHandlerMixin#onPress` → `ClientEventBridges.postMouseButton`；
- 新增 `KeyboardHandlerMixin#keyPress` → `ClientEventBridges.postKey`；
- `WheelHandler.handleClick` 的取消也会阻止原版点击。
客户端启动验证：mixin 正常加载，无异常。

### `heal_talisman` 不能直接放人偶槽：设计
`DollLoadoutItemHandler.isItemValid`：CORE 槽只接受 `FoldedPaperTalisman`，手部槽只接受
`usableInHand` 的物品。未折叠的 `heal_talisman` 是护符纸，不是成品；右键折叠后即可放 CORE/手部。

### Border Umbrella 距离
默认 1000 是上游默认；可选 10/100/1000/10000。修好后：按住 X 打开轮盘 → 鼠标移到左侧距离侧栏
左键进入 → 滚轮/方向键选择距离。侧栏点击修复后应能进入。
- 最新 jar：sha1 `33dd495a…`，已安装。
