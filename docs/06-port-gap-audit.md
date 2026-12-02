# 移植缺口审计（2026-11-28）

> ⚠️ 本文为历史记录，2026-11-30 现状以 `docs/07-progress-20261130.md` + `docs/audit/` 为准；已知过时点见 `07 §4`。

> 数据来源：`port/diff-sources.py`（文件级 diff）、`port/audit-events.py`（事件投递审计）、
> 占位代码扫描、帕秋莉手册条目对照、以及本项目已完成的实测（见 §6）。

---

## 1. 结论

**内容和数据是 100% 完整的**：369 个物品、116 条帕秋莉手册条目（与上游 116 条一一对应）、
333+ 配方、对话/任务/交易/结构/群系/战利品数据全部就位。

**缺的是"接线"**：上游 1244 个 java 文件里只有 26 个没有搬过来（其中一半是数据生成器），
但**监听的 77 种 Forge 事件里有 55 种在移植里从未被投递**。凡是依赖这些事件的玩法逻辑，
代码在、编译过、运行时不执行。

一句话：**能玩的部分是完整的，不能玩的部分是"事件没接"造成的**。

---

## 2. 文件级缺失（26 个，按性质分类）

| 类别 | 数量 | 文件 | 状态判定 |
|---|---|---|---|
| 数据生成器 | 4 | `GLDatapackProvider`、`GLBiomeModifierGen`、`GLGLMProvider`、`GLSlotGen` | 生成器本身不需要；但 **`GLBiomeModifierGen` 的产物（自然生成）需要手写替代 → 见 §4.1** |
| JEI 集成 | 8 | `compat/jei/*` | **已用 REI 替代实现**（§75）：6 个分类、135 条展示，可选依赖，不装 REI 也能启动 |
| 宴会·第三方菜肴 | 10 | `FeastFood`、`PieFood`、`SaucerFood`、`PotFood`、`CuisineBoardFood`、`SteamerRackFood`、`BiteFood`、`PlateFood`、`DisplayFood`、`SandwichFood` | 依赖 Farmer's Delight / Youkais' Homecoming / Kaleidoscope Cookery / Display Delight / Some Assembly Required 的方块类，**这些模组没有对应 Fabric 1.20.1 构建**，已移入 `port/held-back/optional-compat/` |
| 客户端渲染 | 1 | `StrangeGlassesRenderer`（奇怪眼镜） | 未移植，物品显示为普通模型（纯外观） |
| mixin | 1 | `ItemAccessor`（设置 `craftingRemainingItem`） | 不需要：我们用 `CraftingRemainingItems` 注册表 shim 实现了同一语义 |
| 客户端组织 | 1 | `init/GLClient` | 已在移植中拆成 `client/GLClient` + `GLClientBridges`，非缺失 |
| 其它 | 1 | `init/data/GLSlotGen` | 饰品栏数据生成；Trinkets 侧槽位由 Trinkets 自己提供 |

---

## 3. 事件级缺失（55 / 77 未投递）→ 受影响的玩法

`port/audit-events.py` 的输出见 `port/event-audit.txt`。按功能簇归纳：

### 3.1 Tick 簇（影响面最大）—— ✅ 已修复（2026-11-28）

| 未投递事件 | 监听者 | 失效的玩法 |
|---|---|---|
| `TickEvent.ServerTickEvent` | `SchedulerHandler`、`AttackEventHandler`、`GeneralEventHandler` | **调度器不执行**（结构修复队列 `/gensokyo` 之外的命令、延迟任务）；攻击冷却推进；通用 tick |
| `TickEvent.PlayerTickEvent` | `GLMetaEventHandlers`、`MiscEventHandlers`、`GLClientEventHandlers` | `CooldownClock`（**物品冷却加速不生效**）、八卦炉菜单 tick、`PendingItemStorage` 物品回退投递、客户端玩家侧效果 |
| `TickEvent.ClientTickEvent` | `ClientEffectRenderEvents`、`ClientGeneralEventHandler`、`GLClientEventHandlers` | 客户端效果渲染、输入/滚轮处理、客户端缓存 tick |

> `TickEvent.LevelTickEvent` **已经修好**（§63 之后的工作），区域效果、队伍 tick、弹幕渲染队列都已在跑。
>
> **2026-11-28**：`TickBridge`（服务端）+ 客户端入口补上了 `ServerTickEvent` / `PlayerTickEvent` /
> `ClientTickEvent` 的 START/END 投递。实测：`server=104 player=181 client=158`（100 tick 内），
> 调度器、`CooldownClock`、八卦炉菜单、`PendingItemStorage`、客户端效果 tick 全部恢复。

### 3.2 玩家生命周期（同步类）—— ✅ 已修复（2026-11-28）

`PlayerEvent.PlayerLoggedInEvent / LoggedOutEvent / RespawnEvent / StartTracking / StopTracking`、
`ClientPlayerNetworkEvent.Clone / LoggingOut`

> **2026-11-28**：`PlayerSyncBridge` 接了服务端 6 个回调（JOIN/DISCONNECT/COPY_FROM/AFTER_RESPAWN/
> START_TRACKING/STOP_TRACKING），客户端 3 个（LoggingIn/LoggingOut/Clone——Clone 用本地玩家实例变化检测）。
> 每个回调都有空值守卫。实测：
> `login=1 start=168 stop=85 clone=1 respawn=1`（服务端）、`LoggingIn=1 Clone=1`、
> `LoggingOut posted`（玩家非空）、全程 **NPE 次数 = 0**。
>
> 修复前的失效清单：娃娃登录/登出/重生同步（`DollEventHandlers`）、效果同步（`EffectSyncEvents`）、
> 弹幕追踪（`DanmakuTrackHandler`）、玩家数据追踪开始/结束（`MiscEventHandlers.startTracking`）。

### 3.3 交互簇（眩晕系统的全部依赖）—— ✅ 已修复（2026-11-28）

`PlayerInteractEvent.EntityInteract / EntityInteractSpecific / LeftClickBlock / LeftClickEmpty /
RightClickBlock / RightClickItem`

> **2026-11-28**：`InteractBridge` 把 `UseBlockCallback` / `UseItemCallback` / `UseEntityCallback` /
> `AttackBlockCallback` 四位映射到 Forge 事件，`LeftClickEmpty` 由客户端在攻击键上升沿且无目标时投递。
> 实测：`rightBlock=2 rightItem=1 leftBlock=2 entity=2`（双击路径 = 客户端+服务端各一次）。
> `LeftClickEmpty` 无法用脚本伪造按键（原版每帧用真实键态覆盖 `KeyMapping`），只做了代码审查。
>
> 失效清单（修复前）：
- **眩晕（`StunEffect`）整套**：禁止攻击/跳跃/使用物品/交互，全靠这几个事件（`StunEventHandlers`）；
- **锚的左键投掷**（`AnchorEventHandlers.onLeftClickEmpty`）；
- **娃娃左键/对方块交互**（`DollEventHandlers`）；
- 对话的"右键交互"路径改用实体 `mobInteract`，不受影响（已验证可用）。

### 3.4 战斗簇 —— ✅ 已修复（2026-11-28）

`AttackEntityEvent`、`CriticalHitEvent`、`ShieldBlockEvent`

失效：玩家攻击修正/暴击修正（`AttackEventHandler` 的玩家侧）、盾牌格挡（Koishi/Rumia 判定）、
锚的近战半径攻击。**注**：`LivingHurtEvent`/`LivingDamageEvent` 由 `ForgeHooks` 在
`DamageRefactorEntity#hurt` 内投递，所以**我方实体受伤时伤害事件是通的**（已实测）。

### 3.5 药水/效果簇 —— ✅ 已修复（2026-11-28）

`MobEffectEvent.Applicable`、`MobEffectEvent.Expired`

失效：效果免疫判定（`GeneralEventHandler`）、过期清理与同步（`EffectSyncEvents`）。

### 3.6 区块与世界簇 —— ✅ 已修复（2026-11-28）

`ChunkEvent.Load`、`ChunkWatchEvent.Watch / UnWatch`、`LevelEvent.Unload`、`OnDatapackSyncEvent`

失效：结构信息同步到客户端（`GLMetaEventHandlers`）、宴会/队伍清理（`PartyTicker`）、
区域效果卸载、服务端配置下发（客户端配置不同步）。

### 3.7 物品簇 —— ✅ 已修复（2026-11-28）

`EntityItemPickupEvent`、`AnvilUpdateEvent`、`ItemTooltipEvent`、`LivingExperienceDropEvent`

失效：拾取时物品转换（`ItemConvertor`）、铁砧相关（娃娃修复/符纸）、部分 tooltip、
幽灵的经验掉落（`GhostEventHandlers`）。

### 3.8 实体/维度/爆炸 —— 部分修复（战斗/物品已接，维度/爆炸待 P3）

`EntityJoinLevelEvent`、`EntityTravelToDimensionEvent`、`ExplosionEvent.Detonate`

失效：娃娃入场处理、跨维度时的娃娃/效果清理、爆炸药水联动。

### 3.9 客户端注册与渲染

| 未投递事件 | 修复前后果 | 现状 |
|---|---|---|
| `RegisterItemDecorationsEvent` | 弹幕物品图标装饰不显示（`ENTRIES` 恒空） | ✅ **已修**：客户端入口 post 该事件，`ENTRIES=185` |
| `RegisterParticleProvidersEvent` | 弹幕粒子 provider 未注册 | ✅ **已修**：同上 |
| `RegisterGuiOverlaysEvent` | HUD 覆盖层不显示（`OVERLAYS` 恒空） | ✅ **已修**：`OVERLAYS=7` |
| `RegisterClientReloadListenersEvent` | 弹幕色相贴图/资源监听器不加载（`RELOAD_LISTENERS` 恒空） | ✅ **已修**：`listeners=3` |

> 之前 `GLClientBridges` 的"桥"其实读的是**空列表**：这些 `IModBusEvent` 事件从未投递，
> 列表只能由事件处理器填充。修复方式是在客户端入口、桥读取之前把这四个事件 post 到 mod 总线。
| `RenderHandEvent`、`RenderBlockScreenEffectEvent`、`ViewportEvent.RenderFog`、`ComputeFovModifierEvent` | 第一人称手部渲染、屏幕效果（水下/传送）、雾、FOV 修正不生效（多数是外观） |

### 3.10 注册类（多数已被专用桥替代）

| 事件 | 现状 |
|---|---|
| `AddReloadListenerEvent` | ✅ 已用 `ServerDataReloadBridge` 替代（§61） |
| `RegisterEvent` | ✅ 已用 `fireRegistries()` 替代；但 `L2Library.registerRecipeSerializers` 里的 `CraftingHelper` 自定义配方组件（附魔/药水/效果材料、条件序列化器）**未注册** —— 当前 333 个内置配方都没用到，所以不报错；数据包一旦用就会失败 |
| `RegisterCapabilitiesEvent` | 仅注册能力 token，我们的 shim 不需要（无实际影响） |
| `GatherDataEvent` | 数据生成，明确不移植 |

---

## 4. 系统级半成品 / 未验证

### 4.1 自然生成 —— ✅ 已修复（2026-11-28）

上游用 Forge 的 `BiomeModifier` 给生物群系加刷新：
`plain_fairy`（权重 10，3–3 只，标签 `PLAIN_FAIRY_SPAWN`）、`stray_ghost`（权重 10，1 只，Myouren Barrens）。

移植里 `GLBiomeModifierGen` 被移出且**没有写 Fabric 的 `BiomeModifications.addSpawn` 替代**。

> **2026-11-28**：新增 `GLBiomeSpawns`，在注册表刷写之后调用 `BiomeModifications.addSpawn`
> （`plain_fairy` 权重 10/3–3 走生物群系标签，`stray_ghost` 权重 10/1 走 Myouren Barrens）。
> 实测：`biomes with plain_fairy=19 stray_ghost=1`。

### 4.2 宴会系统

- 核心（`PartySend`、`PartyAttachment`、`PartyArea`、`PartyWand`、`InvitationLetter`）在；
- 我们自己的食物处理器（`CakeFood`、`GensokyoPlateFood`、`BlockItemFood`）已注册；
- **第三方菜肴 10 类缺失**（§2），即"用别的模组的菜办宴席"这条玩法不完整；
- `/gensokyo party preview/send` 需要准星对着餐桌，自动化测试里客户端视角覆盖导致未端到端验证；
  **建议实机验证一次**（放一张大桌 → 手持请柬/宴席魔杖 → `/gensokyo party <玩家> preview`）。

### 4.3 炼金

锅、配方（`unordered_alchemy`/`witch_merge`/`witch_enhance`/`potion_alchemy_stage`）都在，
界面可用；**漏斗/能力自动化交互（`IItemHandler`）未验证**，`RegisterCapabilitiesEvent` 未投递意味着
Forge 侧的能力注册没发生（我们的 shim 有独立实现，需实测漏斗能否插入）。

### 4.4 娃娃

实体、手套、装备界面在；但 `AnvilUpdateEvent`（铁砧修复/命名）、`LeftClickEmpty`（空手左键）、
`EntityJoinLevelEvent`（入场）未投递 ⇒ 部分交互缺失。

### 4.5 眩晕（不可用）

`StunEffect` 的"禁止攻击/跳跃/用物品/交互"完全建立在 §3.3 的交互事件上，这些事件没投递，
所以眩晕目前只有"减速"生效，其它限制不生效。

### 4.6 锚

左键投掷（`LeftClickEmpty`）缺失，只有右键路径可用。

### 4.7 其它

- `EntityRenderPass` 的 Iris 阴影通道检测未移植（恒返回 `true`，在 Iris 下弹幕可能重复进队列）；
- 奇怪眼镜无自定义渲染（纯外观）；
- 弹幕物品图标装饰与粒子 provider 未注册（§3.9，纯外观）。

---

## 5. 不需要移植 / 明确放弃

- **数据生成器**（4 个）：移植直接使用上游生成的 JSON；
- **Curios 界面**：物品侧已改用 Trinkets，界面侧未做（`port/held-back/curios/`）；
- **Ars Nouveau / Iron's Spellbooks 联动**：均无 Fabric 版；
- **JEI 分类**：可移植，但优先级低于玩法接线；
- **第三方菜肴联动**：目标模组无 Fabric 版，保持 `held-back`。

---

## 6. 已实测可用（避免误判为缺失）

| 系统 | 验证方式 |
|---|---|
| 对话（含分支、点击回传） | `-Dgl.dialogtest`，`options=2`、点击往返成功 |
| 任务/交易/对话数据注册表 | `dynreg`: dialog 22 / starter 35 / quest 27 / trade 63 |
| 结构访客、床链接 | `-Pglstructtest`：`locatedBlocks=2 linked=2 youkaiNearby=1` |
| 椅子/大型椅 | 客户端与服务端都确认骑乘 |
| 铜币投掷（生成、飞行、渲染） | `rendertrace`/`flushtrace` 19 帧绘制 |
| 战利品修正器 | `loottest: 3 global loot modifiers loaded` |
| `/gensokyo` 全部子命令 | 20 条实测通过（§71） |
| 帕秋莉手册 | 116/116 条目，书籍可获得 |
| 潜行/按键、HUD、模型层、渲染器 | 此前各轮实测 |

---

## 7. 建议修复顺序（按影响面/成本）

| 优先级 | 项 | 成本 | 影响 |
|---|---|---|---|
| ~~P0~~ | ~~Tick 三事件~~ | ~~低~~ | ✅ 已修（`TickBridge`） |
| ~~P0~~ | ~~交互簇~~ | ~~中~~ | ✅ 已修（`InteractBridge`；`LeftClickEmpty` 仅代码审查） |
| ~~P0~~ | ~~自然生成~~ | ~~低~~ | ✅ 已修（`GLBiomeSpawns`，19+1 个群系） |
| ~~P1~~ | ~~`PlayerEvent.*` 同步簇~~ | ~~中~~ | ✅ 已修（`PlayerSyncBridge`） |
| ~~P1~~ | ~~客户端注册四事件~~ | ~~低~~ | ✅ 已在本轮修复（装饰 185 / HUD 7 / 重载 3） |
| ~~P2~~ | ~~战斗簇~~ | ~~中~~ | ✅ 已修（§74） |
| ~~P2~~ | ~~药水/物品/区块簇~~ | ~~中~~ | ✅ 已修（§74）；`ShieldBlockEvent` 只观察 |
| **P3** | JEI、奇怪眼镜渲染、Iris 检测、宴会第三方菜肴 | 高/低收益 | 体验与联动 |
