# C. 配置系统 & ForgeConfigAPIPort 覆盖审计

> 审计人：config-fcap（teammate）｜日期：2026-11-30｜任务：task-3
> 基线：上游源码 `_src201/GensokyoLegacy-backport` + 上游成品 jar `_ref+lib_mods/gensokyolegacy-1.0.7.2-1.20.1.jar`；L2 库源码 `_l2src/`；移植版 `GensokyoLegacy_Futo/src`。
> FCAP：`GensokyoLegacy_Futo/libs/ForgeConfigAPIPort-v8.0.3-1.20.1-Fabric(1).jar`（下称 FCAP）。
> 运行产物：移植版 `run/`（dev，客户端+专用服务器各若干次）；上游 Forge 实例 `D:/MCHMCL/.minecraft/versions/1.20.1-Forge-test/`（只读，含 `config/` 与 `saves/*/serverconfig/`）。
> 约定：**已确认**＝有 `file:line` / 命令输出 / 产物 diff 直接支撑；**推断**＝基于机制推理未实测；**未知**＝无法核实。
> 约束遵守：未运行 gradle、未联网、未改动任何源码/资源/两个 run config 目录；jar 解包与临时脚本均在 `/tmp`。
> 严重度：**P0 阻断**｜**P1 行为缺失**｜**P2 卫生/体验**。相邻报告：`docs/audit/A-code-gap.md`（下称 **A 报告**），其 §7 已对"专用服务器 client 类泄漏"做系统分析，本文件只引用其结论、不重复论证。

---

## 0. 结论摘要（数字）

| 指标 | 结果 | 口径/证据 |
|---|---|---|
| 上游 `ForgeConfigSpec` 配置类 | **7 个**（GL 1 + L2 6），拆成 **14 个 spec / 14 个 toml**（GL 2 + danmaku 2 + 其余 L2 库 10） | §1.1 |
| 上游配置键总数 | **66 键**（GL 23 + danmaku_api 18 + 其余 L2 库 25） | §1.2；与上游 jar 内 lang 键 59 条互证 |
| 移植版配置类/键 | **7 个 / 66 键**，**0 缺失、0 新增、0 改名键** | §2.1；5 个文件仅改"合并后 modid 路径常量" |
| 配置定义语义一致 | **7/7 类相等**（其中 2 类字节相同、5 类仅路径常量+注释不同） | §2.1 `diff` 输出 |
| 配置 lang 键 | 上游 jar **59 条 en_us / 49 条 zh_cn**，移植版**同名同值 59/59、49/49** | §2.2 Python 集合比较 |
| 运行时 toml 对端可比文件 | **12/12 语义一致**（10 个**字节相同**；danmaku common 与 server 仅节内键序不同，排序后 diff 为空） | §3.2 |
| 运行时文件命名差异 | **1 组**：`danmaku_api-{client,common}.toml` → `gensokyolegacy-{client,common}.toml` | §3.3 |
| SERVER 配置落盘位置差异 | Forge：`<存档>/serverconfig/l2configs/*`；FCAP：全局 `config/l2configs/*` | §3.3、§4.7 |
| FCAP API 覆盖（上游用到的 builder/spec API） | **100%**（Builder 全套 + ForgeConfigSpec + ModConfig/Type/IConfigSpec/ConfigTracker） | §4.2 javap |
| FCAP 打包状态 | **未 `include`、未写进 `fabric.mod.json depends`** | §4.6（P1） |
| 客户端-服务端 SERVER 配置同步 | FCAP jar 内**有实现**（`ConfigSync` 登录期下发），移植版用 SERVER 类型注册 → 理论上可用；**未实测** | §4.4（P2 验证项） |
| 配置界面（Cloth/ModMenu） | 上游**没有**配置界面，移植版也**没有** → 对等，非缺口 | §4.5 |
| 数据包配置 | 13 份：12 份与上游**字节相同**、1 份来自 l2tabs 库 | §5.1 |
| 数据包配置专用服务器失败 | **3 份** `menu_layout/*` 反序列化失败（A 报告 P0-4），其余 10 份正常 | §5.3 |
| 配置"真的被读取" | 66 键中 **57 键**在移植版有 `.get()` 读取点；**9 个死键**＝7 个上游同款（powerInfo×4、muteCyclicDamageInterrupt、selectionDisplayRequireShift、l2screentracker.showTabs）+ 2 个端口特有（Curios 未移植） | §6.2 |
| 配置"真的生效" | 客户端/集成服：**已确认生效**（region 注册日志）；专用服务器：`regionWeight` **已确认失效**（根因 A 报告 P0-1） | §6.4 |
| **配置系统完成度估计** | **≈ 91%**（分维度加权，见 §8） | §8 |

一句话：**配置内容本身是"高保真搬家"——66/66 键、7/7 类、12/12 运行时 toml 与上游一致，FCAP 对 Forge 配置 API 的覆盖是完整的；缺口不在配置内容，而在"配置能否算依赖、能否跨端下发、以及服务端某条 commonSetup 链路断掉导致一个键空转"。**

---

## 1. 上游配置定义清单

### 1.1 类清单（7 个类 → 14 个 spec / 14 个 toml 文件；下表 9 行 = GL/danmaku 各拆 2 行 + 其余 5 个 L2 库各 1 行含 2 个 spec）

| # | 类（上游） | 内部 spec | `ModConfig.Type` | 注册方式 | 上游文件位置 | 键数 |
|---|---|---|---|---|---|---|
| 1 | `init/data/GLModConfig.Common` | `Common` | **COMMON**（不同步） | `GLRegistrate.registerUnsynced` → `ConfigInit.register` | `l2configs/gensokyolegacy-common.toml` | 1 |
| 2 | `init/data/GLModConfig.Server` | `Server` | **SERVER**（同步） | `GLRegistrate.registerSynced` | `l2configs/gensokyolegacy-server.toml` | 22 |
| 3 | `danmakuapi/init/data/DanmakuConfig.Client` | `Client` | **CLIENT** | 直接 `registerConfig`（无文件名） | 顶层 `danmaku_api-client.toml` | 11 |
| 4 | `danmakuapi/init/data/DanmakuConfig.Server` | `Server` | **COMMON**（上游就这么写，非笔误） | 直接 `registerConfig(COMMON, SERVER_SPEC)` | 顶层 `danmaku_api-common.toml` | 7 |
| 5 | `l2damagetracker/init/data/L2DamageTrackerConfig` | `Client` / `Common` | CLIENT / COMMON | 显式路径 `l2_configs/<modid>-<type>.toml` | `l2_configs/l2damagetracker-{client,common}.toml` | 0 / 6 |
| 6 | `l2itemselector/init/data/L2ISConfig` | `Client` / `Common` | CLIENT / COMMON | 同上 | `l2_configs/l2itemselector-{client,common}.toml` | 1 / 0 |
| 7 | `l2library/init/L2LibraryConfig` | `Client` / `Common` | CLIENT / COMMON | 同上 | `l2_configs/l2library-{client,common}.toml` | 6 / 1 |
| 8 | `l2screentracker/init/L2ScreenTrackerConfig` | `Client` / `Common` | CLIENT / COMMON | 同上 | `l2_configs/l2screentracker-{client,common}.toml` | 1 / 1 |
| 9 | `l2tabs/init/data/L2TabsConfig` | `Client` / `Common` | CLIENT / COMMON | 同上 | `l2_configs/l2tabs-{client,common}.toml` | 5 / 4 |

> 键数合计：GL 23 + danmaku 18 + L2 库 25 = **66**。
> 全仓 `ForgeConfigSpec` 使用者只有这些（`grep -rln ForgeConfigSpec _src201` 仅 2 文件，其余在 `_l2src`）；`l2serial`、`l2modularblock`、`fast_projectile_api` **无** ForgeConfigSpec。

### 1.2 键级清单（上游定义，移植版逐键一致 → 差异列全为"无"）

**GL 23 键**（`GLModConfig.java:11-158`）

| 文件/节 | 键 | 默认 | 范围 | 移植版 |
|---|---|---|---|---|
| common `[worldgen]` | `regionWeight` | 2 | 0–100 | 一致 |
| server `[reputation]` | `reputationDecayFloor` | 0.8 | 0–1 | 一致 |
| server `[visit]` | `visitStayMultiplier` | 1.0 | 0.1–5 | 一致 |
| server `[blocks]` | `sealingPotRadius` | 4 | 1–8 | 一致 |
| server `[blocks]` | `jizoXpRatio` | 2.0 | 0–100 | 一致 |
| server `[party]` | `partyScanDistance` | 32 | 4–64 | 一致 |
| server `[party]` | `partyGuestRadius` | 24 | 4–64 | 一致 |
| server `[cooldown]` | `cooldownMaxRate` | 4.0 | 1–16 | 一致 |
| server `[suwako_hat]` | `frogEatCountForHat` | 3 | 1–10 | 一致 |
| server `[koishi_attack]` | `koishiAttackCoolDown` | 6000 | 1–1e6 | 一致 |
| server `[koishi_attack]` | `koishiAttackChance` | 0.001 | 0–1 | 一致 |
| server `[koishi_attack]` | `koishiAttackDamage` | 100 | 0–1e8 | 一致 |
| server `[koishi_attack]` | `koishiAttackBlockCount` | 3 | 0–100 | 一致 |
| server `[danmaku_battle]` | `danmakuMinPHPDamage` | 0.02 | 0–1 | 一致 |
| server `[danmaku_battle]` | `danmakuPlayerPHPDamage` | 0.1 | 0–1 | 一致 |
| server `[danmaku_battle]` | `danmakuHealOnHitTarget` | 0.2 | 0–1 | 一致 |
| server `[minamitsu_anchor]` | `anchorStormDanmaku` | true | — | 一致 |
| server `[morichika]` | `morichikaReplaceChance` | 0.3 | 0–1 | 一致 |
| server `[ghost]` | `curiosDecayInterval` | 100 | 1–1e6 | 一致 |
| server `[ghost]` | `foodieDecayInterval` | 100 | 1–1e6 | 一致 |
| server `[ghost]` | `livelyDecayInterval` | 100 | 1–1e6 | 一致 |
| server `[ghost]` | `curiosSkillCost` | 10 | 0–1000 | 一致 |
| server `[ghost]` | `hauntingSkillCost` | 10 | 0–1000 | 一致 |

**danmaku_api 18 键**（`DanmakuConfig.java:13-84`；上游 3.0.6）

| spec/节 | 键 | 默认 | 范围 | 移植版 |
|---|---|---|---|---|
| client | `laserRenderAdditive` | true | — | 一致 |
| client | `laserRenderInverted` | true | — | 一致 |
| client | `laserTransparency` | 0.5 | 0–1 | 一致 |
| client | `farDanmakuFading` | 0.5 | 0–1 | 一致 |
| client | `selfDanmakuFading` | 0.5 | 0–1 | 一致 |
| client | `fadingStart` | 8.0 | 0–128 | 一致 |
| client | `fadingEnd` | 64.0 | 0–128 | 一致 |
| client | `powerInfoXAnchor` | 1 | −1–1 | 一致 |
| client | `powerInfoXOffset` | −8 | −1000–1000 | 一致 |
| client | `powerInfoYAnchor` | 0 | −1–1 | 一致 |
| client | `powerInfoYOffset` | 0 | −1000–1000 | 一致 |
| server→**COMMON** `[danmaku_battle]` | `playerDanmakuCooldown` | 20 | 5–1000 | 一致 |
| 同上 | `playerLaserCooldown` | 80 | 5–1000 | 一致 |
| 同上 | `playerSpellCooldown` | 40 | 5–1000 | 一致 |
| 同上 | `playerLaserDuration` | 100 | 5–1000 | 一致 |
| 同上 `[custom_spell]` | `customSpellMaxDuration` | 60 | 1–1000 | 一致 |
| 同上 | `ringSpellDanmakuPerItemCost` | 32 | 1–1024 | 一致 |
| 同上 | `homingSpellDanmakuPerItemCost` | 8 | 1–1024 | 一致 |

**L2 库 25 键**（`_l2src` 各 `*Config.java`）

| 库 | 键 | 默认 | 移植版 |
|---|---|---|---|
| l2damagetracker (COMMON) | `enableCyclicDamageEventInterrupt` | false | 一致 |
| 同上 | `cyclicDamageThreshold` | 1 | 一致 |
| 同上 | `muteCyclicDamageInterrupt` | false | 一致（**上游/移植均无读点**） |
| 同上 | `printDamageTrace` | false | 一致 |
| 同上 | `savePlayerAttack` | false | 一致 |
| 同上 | `savePlayerDamaged`（字段名 `savePlayerHurt`） | false | 一致（字段/键名错位为上游原样，保留） |
| l2itemselector (CLIENT) | `useFastSwitchWheel` | false | 一致 |
| l2library (CLIENT) | `infoAlpha` | 0.5 | 一致 |
| 同上 | `infoAnchor` | 1 | 一致 |
| 同上 | `infoMaxWidth` | 0.3 | 一致 |
| 同上 | `selectionDisplayRequireShift` | false | 一致（**上游/移植均无读点**） |
| 同上 | `selectionScrollRequireShift` | true | 一致 |
| 同上 | `renderOverlayIcons` | true | 一致 |
| l2library (COMMON) | `restoreFullHealthOnRespawn` | true | 一致 |
| l2screentracker (CLIENT) | `showTabs` | true | 一致 |
| l2screentracker (COMMON) | `tabSafeMode` | false | 一致 |
| l2tabs (CLIENT) | `showTabs` | true | 一致 |
| 同上 | `showTabsOnlyCurio` | false | 一致（**移植版无读点**，见 §6.2） |
| 同上 | `redirectInventoryTabToCuriosInventory` | true | 一致（**移植版无读点**） |
| 同上 | `attributeLinePerPage` | 15 | 一致 |
| 同上 | `hiddentTabs`（键名三处拼写错，字段 `hiddenTabs`） | `[]` | 一致（上游原样，保留） |
| l2tabs (COMMON) | `syncPlayerAttributeName` | true | 一致 |
| 同上 | `syncAllEntityAttributeName` | false | 一致 |
| 同上 | `generateAllAttributes` | false | 一致 |
| 同上 | `generateAllAttributesHideUnchanged` | false | 一致 |

> 交叉验证：上游成品 jar 内 `assets/gensokyolegacy/lang/en_us.json` 的 `gensokyolegacy.configuration.*` 恰为 **59 条**（23 键 ×2 名称+tooltip + 12 节标题 + 1 个 `configuration.title`），与源码推导完全吻合 → 上游 jar 与本审计使用的 `_src201` 一致（`javap` 上游 jar 的 `GLModConfig` 字段亦一致）。

---

## 2. 源码级对照（移植版 vs 上游）

### 2.1 逐文件 diff

| 上游文件 | 移植版 | diff 结果 |
|---|---|---|
| `init/data/GLModConfig.java` | 同名 | **字节相同** |
| `compat/l2lib/ConfigInit.java` | 同名 | **字节相同** |
| `compat/l2lib/GLRegistrate.java` | 同名 | **字节相同** |
| `danmakuapi/init/data/DanmakuConfig.java` | 同名 | **字节相同** |
| `l2damagetracker/init/data/L2DamageTrackerConfig.java` | 同名 | 仅 `register()` 路径常量：`mod.getModId()` → `L2DamageTracker.MODID`（+注释+import） |
| `l2itemselector/init/data/L2ISConfig.java` | 同名 | 同上（`L2ItemSelector.MODID`） |
| `l2library/init/L2LibraryConfig.java` | 同名 | 同上（`L2Library.MODID`） |
| `l2screentracker/init/L2ScreenTrackerConfig.java` | 同名 | 同上（`L2ScreenTracker.MODID`） |
| `l2tabs/init/data/L2TabsConfig.java` | 同名 | 同上（`L2Tabs.MODID`） |

**为什么改路径常量（已确认）**：上游每个 L2 库是独立 mod（`_ref+lib_mods/gensokyolegacy-...jar` 内 `META-INF/jarjar/{danmaku_api,l2damagetracker}.jar`；`mods/[1.20.1]l2library-2.5.7.jar` 内 jarjar 了其余库）。移植版把 8 个库**并入一个 mod**（modid 恒为 `gensokyolegacy`），若沿用 `getActiveContainer().getModId()`，14 个 spec 会全部落在 `l2configs/gensokyolegacy-<type>.toml` 上互相覆盖。改常量后**文件名与上游逐字相同**，是本审计认可的等价替换。

### 2.2 配置 lang 键（文案/描述/节标题）

| 语言 | 上游 jar | 移植版 | 集合差 | 值差 |
|---|---|---|---|---|
| en_us | 59 条 | 59 条 | 0 | 0 |
| zh_cn | 49 条 | 49 条 | 0 | 0 |

> 说明：zh_cn 少 10 条是上游本身如此（部分 tooltip 未翻译），移植版逐条一致。

### 2.3 缺失/新增/改名汇总

| 类别 | 数量 | 明细 |
|---|---|---|
| 缺失配置类 | **0** | 7/7 类都在 |
| 缺失配置键 | **0** | 66/66 键都在 |
| 新增配置键 | **0** | — |
| 改名配置键 | **0** | — |
| 改名**文件** | **1 组** | `danmaku_api-client.toml` → `gensokyolegacy-client.toml`；`danmaku_api-common.toml` → `gensokyolegacy-common.toml`（因为无文件名注册走 `ModLoadingContext.defaultFileName()`，见 §4.1） |
| 改**目录** | **1 项** | SERVER 配置：上游 `<存档>/serverconfig/l2configs/` → 移植版全局 `config/l2configs/`（FCAP `forceGlobalServerConfigs=true`） |
| 新增空文件 | **2 个** | `l2_configs/l2damagetracker-client.toml`、`l2_configs/l2itemselector-common.toml`（空 spec，FCAP 也落盘 2 字节；上游实例无同名文件，成因未定，无功能影响） |

---

## 3. 运行时产物对照

### 3.1 文件清单对照

| 上游 Forge 实例 | 移植版 dev `run/config/` | 判定 |
|---|---|---|
| `danmaku_api-client.toml` (512B) | `gensokyolegacy-client.toml` (512B) | **字节相同**（仅文件名变） |
| `danmaku_api-common.toml` | `gensokyolegacy-common.toml` (694B) | 语义相同（节内键序不同） |
| `l2configs/gensokyolegacy-common.toml` | 同名 (53B) | **字节相同** |
| `saves/新的世界/serverconfig/l2configs/gensokyolegacy-server.toml` (1182B) | `l2configs/gensokyolegacy-server.toml` (1182B) | **排序后 diff 为空**（仅节内键序不同） |
| `l2_configs/l2library-{client,common}.toml` | 同名 | **字节相同** ×2 |
| `l2_configs/l2tabs-{client,common}.toml` | 同名 | **字节相同** ×2 |
| `l2_configs/l2screentracker-{client,common}.toml` | 同名 | **字节相同** ×2 |
| `l2_configs/l2damagetracker-common.toml` | 同名 | **字节相同** |
| `l2_configs/l2itemselector-client.toml` | 同名 | **字节相同** |
| （无） | `l2_configs/l2damagetracker-client.toml` (2B 空) | 移植版多出 |
| （无） | `l2_configs/l2itemselector-common.toml` (2B 空) | 移植版多出 |
| （无） | `l2configs/gensokyolegacy-server.toml` | 位置差异（见 §3.3） |
| `terrablender.toml` (552B) | 同名 (552B) | **字节相同**（第三方，参照） |
| （无，Forge 侧为 `patchouli-client.toml`） | `patchouli.json5` | 第三方 Patchouli Fabric 换格式，**不属本 mod 配置系统** |
| 上游实例无 gensokyolegacy **CLIENT** 配置文件 | （GL 无 CLIENT spec，故也无） | 对等 |

### 3.2 逐文件语义 diff 结果

| 文件 | 命令 | 结果 |
|---|---|---|
| `gensokyolegacy-client.toml` vs 上游 `danmaku_api-client.toml` | `diff` | **无输出** |
| `l2configs/gensokyolegacy-common.toml` | `diff` | **无输出** |
| `l2configs/gensokyolegacy-server.toml` | `diff` → 仅 3 个节内键序（`koishi_attack`/`danmaku_battle`/`ghost`）；`sort` 后 `diff` | **无输出**（键名+默认值+Range 注释 100% 相同） |
| `gensokyolegacy-common.toml` vs `danmaku_api-common.toml` | `diff` | 仅 2 个节内键序（`danmaku_battle`、`custom_spell` 内部），无键/值差异 |
| `l2_configs/*` 8 个 | `diff -q` | **8/8 相同** |

> 结论（**已确认**）：**移植版运行期配置值 = 上游 Forge 运行期配置值**。唯一差异是 night-config/FCAP 的 HashMap 迭代顺序导致节内键序不同（同一侧多次运行也会变），不影响解析。

### 3.3 差异性质

| 差异 | 事实 | 影响 |
|---|---|---|
| SERVER 配置位置 | 上游 Forge：`saves/新的世界/serverconfig/l2configs/gensokyolegacy-server.toml`；移植版：`run/config/l2configs/...`（FCAP `forgeconfigapiport.toml` 的 `forceGlobalServerConfigs=true`，8.0.3 默认） | 每世界独立 serverconfig 语义丢失，一份服务器配置通吃所有存档；**需在 README/文档写明**（P2） |
| 老配置迁移 | 从 Forge 整合包迁到移植版时，`danmaku_api-*.toml` 不会被读取（改名），其余 10 个文件原位可用（`config/l2_configs/`、`config/l2configs/`） | 仅影响 danmaku 冷却/渲染/自定义符卡上限（18 键）的手工调整，回落到默认值；**P2** |
| 2 个空文件 | FCAP 会为空 spec 落盘 `\r\n`（2B）；上游实例无这两个文件 | 无功能影响（P2 卫生） |
| `.bak` 残留 | `l2_configs/l2screentracker-client-1.toml.bak`（41B，2026-11-26）、`l2configs/gensokyolegacy-server-1.toml.bak`（0B，2026-11-25） | **历史产物**：FCAP `ConfigLoadingHelper.backUpConfig` 命名规则 `<name>-<n>.toml.bak`（jar 内 `javap` 确认），来自早期移植状态（当时 server 配置曾为空/解析修正）。当前 4 份最新 log 中**无**"could not be parsed / Correcting"告警 → 不是现状问题（P2 可删） |

---

## 4. FCAP 集成质量

### 4.1 注册链路与时机（已确认）

```
GLModConfig.java:163  COMMON = REGISTRATE.registerUnsynced(Common::new)   ← 类初始化时执行
GLModConfig.java:165  SERVER = REGISTRATE.registerSynced(Server::new)
        ↓
GLRegistrate.java:42-48   ConfigInit.register(this, ModConfig.Type.COMMON / SERVER, factory)
        ↓
ConfigInit.java:56-62    path = folder + modid + "-" + type.extension() + ".toml"   (markL2() ⇒ "l2configs/")
                         ModLoadingContext.get().registerConfig(type, spec, path)
        ↓
src/main/java/net/minecraftforge/fml/ModLoadingContext.java:46-51   （移植版自写垫片；FCAP 不提供此类）
                         fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry.INSTANCE
                             .register(activeModId="gensokyolegacy", type, forgeSpec, fileName)
        ↓
FCAP `ForgeConfigRegistryImpl` → `new net.minecraftforge.fml.config.ModConfig(...)`
   · ModConfig 构造器：`CommonAbstractions.isModLoaded(modId)` 为 false 即抛 `IllegalArgumentException: No mod with mod id %s`；
     随后 `ConfigTracker.INSTANCE.trackConfig(this)` 并**立即打开 CLIENT/COMMON 文件**（jar 内 `javap` 确认）
```

注册时机：全部发生在 `GensokyoLegacy.onInitialize()`（Fabric `ModInitializer` = Forge 的 mod 构造期）：
`GensokyoLegacy.java:83-87` 构造 5 个 L2 库（其构造器各自 `XxxConfig.init()`）→ `:101` `GLModConfig.init()` → `:104` `L2DamageTrackerConfig.init()`。逐库核对 `.init()` 调用点：`L2Library.java:70`、`L2Tabs.java:34`、`L2ScreenTracker.java:40`、`L2ItemSelector.java:37`、`DanmakuAPI.java:39`、`GensokyoLegacy.java:104`（注释明写历史缺陷"This one was missed"），GL 走静态字段。**7/7 类均注册，时机正确**（已确认，且当前 log 无 "Cannot get config value before config is loaded"）。

### 4.2 FCAP 是否提供上游用到的全部 ForgeConfigSpec API

上游实际用到的 API（`grep` 统计）：`builder.comment` ×32、`builder.text`（GL 自研，非 Forge）、`push` ×14、`pop` ×14、`configure` ×12、`defineInRange` ×8、`define`（含 `ConfigInit` 覆盖的 `define(List, ValueSpec, Supplier)`）、`build`；类型用到 `ForgeConfigSpec.{IntValue,DoubleValue,BooleanValue,ConfigValue<List<String>>}`。

| FCAP jar 内类/方法 | 覆盖 |
|---|---|
| `net.minecraftforge.common.ForgeConfigSpec` + `Builder`/`BuilderContext`/`ConfigValue`/`IntValue`/`LongValue`/`DoubleValue`/`BooleanValue`/`EnumValue`/`ValueSpec`/`Range` | ✅ 全部存在 |
| Builder：`comment(String…)`、`translation`、`worldRestart`、`push(String)`、`push(List)`、`pop()`、`pop(int)`、`define`（8 重载，含 `define(List, ValueSpec, Supplier)`）、`defineInRange`（int/long/double + 泛型共 16 重载，返回 `IntValue/DoubleValue/LongValue`）、`defineInList`、`defineList`、`defineListAllowEmpty`、`defineEnum`、`configure`、`build` | ✅ 与 Forge 1.20.1 同构 |
| `net.minecraftforge.fml.config.{ModConfig, ModConfig.Type(COMMON/CLIENT/SERVER + extension()), IConfigSpec, ConfigTracker, ConfigFileTypeHandler, ConfigFileTypeHandler.ConfigWatcher}` | ✅ |
| `net.minecraftforge.fml.ModLoadingContext` | ❌ FCAP **不提供**（官方改用 `ForgeConfigRegistry`）→ 移植版用 67 行自写垫片补齐，见 §4.1 |
| `net.minecraftforge.fml.config.ModConfigEvent`（Forge 事件） | ❌ 不提供，FCAP 改提供 `ModConfigEvents.loading/reloading/unloading`；**上游不用此事件**，当前无影响 |
| 内置 night-config（`com.electronwill.nightconfig` 159 个类） | ✅ 免额外依赖 |

结论（**已确认**）：**上游用到的 API 100% 被 FCAP 覆盖**；缺口只在 `ModLoadingContext` 这个入口类，而其语义已被等价垫片实现。

### 4.3 加载时序与"配置未加载"风险（已确认机制）

FCAP `ConfigTracker.trackConfig()` 的 `loadTrackedConfig()`（jar 内 `javap`）：
- `CLIENT` → 立即 `openConfig(getClientConfigDirectory())`
- `COMMON` → 立即 `openConfig(getCommonConfigDirectory())`
- `SERVER` → 不在此处加载，由 `ForgeConfigAPIPortFabric` 在 `ServerLifecycleEvents.SERVER_STARTING` 调 `ConfigTracker.loadConfigs(SERVER, …)`；`SERVER_STOPPED` 时 `unloadConfigs`。

即 **COMMON/CLIENT 在注册那一刻就落盘，SERVER 在服务器启动时落盘**。与 Forge 的时序一致（Forge 也在 mod 构造期载入 COMMON/CLIENT）。对移植版的影响：
1. 任何"在 onInitialize 里读 COMMON 值"的代码是安全的（端口内确有此模式：`TerraBlenderCompat` 在延迟 setup 读 COMMON，见 §6.3）；
2. 任何试图在服务器启动前读 SERVER 值的代码会抛异常——当前**无**此类读点（SERVER 读点全在 gameplay 路径）。
3. **副作用（已确认）**：`CLIENT` 类型在**专用服务器**上也会被 FCAP 打开/创建（`loadTrackedConfig` 无环境判断）。证据：`run/config/gensokyolegacy-client.toml`、`l2_configs/*-client.toml` 的 mtime 都是 `2026-11-30 20:14`，与 `server-smoke.log` 的专用服务器运行同刻（客户端运行是 19:22/19:44/20:02）。无功能影响（服务端不读这些值），属卫生问题（P2）。

### 4.4 客户端-服务端 SERVER 配置同步

| 项 | 结论 | 证据 |
|---|---|---|
| FCAP 是否实现"服务端配置下发" | **是**（8.0.3 已含） | jar 内 `fuzs/forgeconfigapiport/impl/network/config/ConfigSync`：`onSyncConfigs()` 从 `ConfigTracker.configSets().get(ModConfig.Type.SERVER)` 取全部 SERVER 配置，按 `ModConfig.getFullPath()` 读字节打包，登录期经 `ServerLoginNetworking` 查询通道下发；客户端 `ConfigSyncClient.onSyncConfigs → receiveSyncedConfig → ModConfig.acceptSyncedConfig`；`forgeconfigapiport.common.mixins.json` 里有 `client/ClientHandshakePacketListenerImplMixin` |
| 移植版是否接上 | **是（形式上）**：`GLModConfig.Server` 用 `registerSynced` = `ModConfig.Type.SERVER`（`GLRegistrate.java:47`），文件名 `l2configs/gensokyolegacy-server.toml` 两端一致 | 同上 |
| 是否实测 | **未实测** | 现有一切 log 均无客户端连接专用服务器的记录（`server-smoke.log` 无 "joined the game"；客户端 log 全是 dev 集成服）。**P2 验证项**：需一次"专用服务器 + 带 FCAP 客户端"登录，观察客户端 `config/l2configs/gensokyolegacy-server.toml` 是否被覆盖为服务端值 |
| 与上游差异 | Forge 走 `ModConfigEvent`+`NetworkHooks`；FCAP 走自定义 payload（`forgeconfigapiport:sync_configs`）。语义等价（**推断**） | — |
| 失败模式 | 客户端若**没有 FCAP**，则两端连握手通道/类加载都缺 → 间接印证 §4.6 打包缺口的严重性 | — |

### 4.5 配置界面（Cloth Config / ModMenu）

| 项 | 上游 | 移植版 | 判定 |
|---|---|---|---|
| 配置 GUI（`IConfigScreenFactory`/`ConfigScreenHandler`/Cloth Config Screen） | **无**（`grep -r "ConfigScreen\|IConfigScreenFactory\|ClothConfig" _src201 _l2src` 0 命中；上游 jar 无 ConfigScreen 类） | **无** | **对等，非缺口** |
| 用户如何改配置 | 手改 TOML | 手改 TOML | 对等 |
| 配置文案 | `ConfigInit` 把每个键的 name/tooltip 写进 lang（给"未来的 GUI"用） | 同（`ConfigInit.java:92-100`），lang 59/59 一致 | 等价 |
| Cloth Config 依赖 | 无 | 仅 `build.gradle:159,164`（另有 `:210` 本地运行时）作为 REI 的运行时依赖，未用于配置界面 | 非配置项 |

> 结论：旧文档 `docs/00-feasibility-and-plan.md:135` 写 "Cloth Config 11.1.136｜FCAP 配置界面用" —— **该规划未落地且无需落地**（上游本来就没有配置界面）。若后续要做 GUI，FCAP 侧需要另接 Cloth/ModMenu，属新功能而非移植缺口。

### 4.6 打包 / 依赖声明（**P1，本审计最实的 FCAP 缺口**）

| 项 | 事实 | 证据 |
|---|---|---|
| `build.gradle` 引入方式 | `modImplementation files("libs/ForgeConfigAPIPort-v8.0.3-1.20.1-Fabric(1).jar")`（**没有 `include`**） | `build.gradle:197` |
| 成品 jar 是否内嵌 FCAP | **否**（`META-INF/jars/` 36 个嵌套 jar 中无 ForgeConfigAPIPort） | `unzip -l build/libs/gensokyolegacy-fabric-1.20.1-futo-1.0.7.2-futo.1.jar \| grep jars/` |
| 成品 `fabric.mod.json` 是否声明依赖 | **否**（`depends` 只有 loader/fabric-api/minecraft/java/mixinextras/geckolib/terrablender/patchouli/trinkets） | `fabric.mod.json:36-46`（源码与成品 jar 同） |
| 玩家漏装 FCAP 的后果 | 启动即 `NoClassDefFoundError: net/minecraftforge/common/ForgeConfigSpec`（本 mod 直接引用；`porting_lib_config` 只提供 `io.github.fabricators_of_create.porting_lib.config.ModConfigSpec`，**不提供** `net.minecraftforge.*`） | 类依赖关系（已确认）；崩溃属**推断**（未实机卸 jar 验证） |
| 当前"约定" | FCAP jar 被放在 `_ref+lib_mods/dependences+optional/fabric+1.20.1/` 由人手动安装；README 仅 5 行、无安装说明 | `_ref+lib_mods/...`、`README.md` |

建议（二选一）：`include files(...)`（体积 +约 1.2MB，night-config 只此一份，安全）或 `fabric.mod.json` 增加 `"forgeconfigapiport": ">=8.0.3"`。**这是"配置系统能否在真实整合包里跑起来"的前置条件。**

### 4.7 其它 FCAP/Forge 行为差异

| 方面 | 上游 Forge | 移植版 FCAP | 影响 |
|---|---|---|---|
| SERVER 配置目录 | `<存档>/serverconfig/`（每世界） | 全局 `config/`（`forceGlobalServerConfigs=true`） | P2：语义变化，需文档化 |
| 无文件名注册的默认名 | `<modid>-<type>.toml` | 同公式，但 modid 恒为 `gensokyolegacy` | 仅 danmaku 一对文件改名（P2） |
| `ModConfig.getModId()` | 各库真实 modid（l2library/l2tabs/…） | 全部 = `gensokyolegacy`（文件名里保留了库名） | FCAP 的 `/forgeconfigapiport config` 命令、`ModConfigEvents` 归属都变成 gensokyolegacy；功能不受影响 |
| 空 spec 落盘 | 上游实例无 `l2damagetracker-client.toml` / `l2itemselector-common.toml` | 落盘 2B 空文件 | P2，成因未定（推断 Forge 侧不落盘或上游实例库版本不同） |
| 配置热重载 | Forge `ConfigFileTypeHandler.ConfigWatcher` 文件监听 | FCAP 同款 watcher（jar 内 `ConfigWatcher` + night-config `FileWatcher`；专用服务器停止时 `FileWatcher.stop()`） | 对等；当前无代码监听 reload 事件（上游也无） |
| 第三方 `porting_lib_config` | — | `porting_lib_config-2.3.8` **实际被 `include` 进成品 jar**（`port/embedded-repo.txt:10` + 成品 jar 内确有该 jar），与 `build.gradle:175` 注释"deliberately absent"和 `docs/01-porting-lib-assessment.md:102` "不引"矛盾 | **核实无冲突**：两 jar 对 `net.minecraftforge.*`/`com.electronwill.nightconfig.*` 的重叠类数均为 **0**（`unzip -l | grep -c`）。属文档/注释与实际不一致（P2 卫生） |
| `ModLoadingContext` 垫片静默分支 | — | `ModLoadingContext.java:47-50`：`spec` 不是 `ForgeConfigSpec` 时**静默不注册**（无告警）。当前 14 个 spec 都是 ForgeConfigSpec → 无影响；将来若有人用 porting_lib 的 `ModConfigSpec` 会得到"配置永远读不到默认值"的怪 bug | P2 潜在坑（建议 else 抛异常） |

### 4.8 旧文档勘误

| 旧文档说法 | 现状 | 判定 |
|---|---|---|
| `docs/06-port-gap-audit.md:102` "服务端配置下发（客户端配置不同步）"（列在 `OnDatapackSyncEvent` 失效条目下） | 指的是 **l2serial 数据包配置**（`gensokyolegacy_config/*`）而不是 FCAP 的 SERVER 配置；该事件现已由 `init/P2Bridges.java:54-59`（`ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS` → `MinecraftForge.EVENT_BUS.post(new OnDatapackSyncEvent(...))`）投递，`PacketHandlerWithConfig.onDatapackSync`（`:30-35`）随之工作 | **该条已修复**（代码路径已确认；双端实测未做） |
| `docs/00-feasibility-and-plan.md:156` "FCAP 自带 `ConfigSync`…即服务端配置下发已实现" | 本次 jar 复核成立（§4.4） | **成立** |
| `docs/00-feasibility-and-plan.md:161-162` "补一个 10 行的 `ModLoadingContext` 垫片" | 实际为 67 行（含 `ModContainer` record/`isLoaded`/默认文件名） | 已落地（行数差异无影响） |
| `docs/00-feasibility-and-plan.md:135` "Cloth Config…FCAP 配置界面用" | 未实现、且上游无配置界面 | **规划未落地且无必要** |
| `build.gradle:175` "porting_lib_config is deliberately absent" | 成品 jar 内嵌了 `porting_lib_config-2.3.8` | **注释过时**（无冲突，见 §4.7） |

---

## 5. 数据包配置（`data/*/…_config/`，l2serial 的"另一套配置"）

### 5.1 文件清单与内容

| 路径（`src/main/resources/`） | 上游对应 | `cmp` |
|---|---|---|
| `data/gensokyolegacy/gensokyolegacy_config/bed_data/main.json` | 上游 generated 同名 | **相同** |
| `.../character_config/main.json` | 同 | **相同** |
| `.../default_dialog/main.json` | 同 | **相同** |
| `.../gift_data/main.json` | 同 | **相同** |
| `.../gift_dialog/main.json` | 同 | **相同** |
| `.../gift_preference/main.json` | 同 | **相同** |
| `.../morichika_offer/main.json` | 同 | **相同** |
| `.../party_taste/main.json` | 同 | **相同** |
| `.../structure_config/main.json` | 同 | **相同** |
| `data/gensokyolegacy/l2library_config/menu_layout/doll_loadout.json` | 上游 main 同名 | **相同** |
| `.../menu_layout/mini_hakkero.json` | 同 | **相同** |
| `.../menu_layout/talisman_pocket.json` | 同 | **相同** |
| `data/l2tabs/l2tabs_config/attribute_entry/vanilla.json` | 上游由 **l2tabs 库 jar** 提供（GL 源码树无） | 移植版并入 GL 资源；内容未与库 jar 对照（`_l2src` 只有源码） |

**共 13 份：12 份字节相同 + 1 份来自内嵌库**。上表 12 份 `cmp -s` 全部 `SAME`（已确认）。

### 5.2 合并命名空间的必要修复（移植版新增，已确认）

上游 `PacketHandlerWithConfig.ConfigReloadListener` 用 `ModList.get().isLoaded(namespace)` 过滤 datapack 配置命名空间；迁到单一 mod 后 `l2library/l2tabs/...` 都不再是"已加载 mod"，**所有库级配置会被静默丢弃**（历史症状：属性页空白）。移植版新增白名单：`PacketHandlerWithConfig.java:110-112` `MERGED_NAMESPACES = {l2library, l2tabs, l2screentracker, l2itemselector, l2damagetracker, l2modularblock, danmaku_api, fastprojectileapi}`，判据改为 `:119-122`。→ `data/l2tabs/l2tabs_config/...` 在移植版能被读到（已确认；本条是上游没有、移植版必须有的改动）。

### 5.3 专用服务器失败：3 份 `menu_layout`（与 Lead 的发现一致）

| 项 | 结论 |
|---|---|
| 现象 | `server-smoke.log:242-243 / 279-280 / 316-317` 恰好 **3 次** `(Wrappers) Throwing → RuntimeException: Cannot load class net.minecraft.client.gui.screens.inventory.AbstractContainerScreen in environment type SERVER`，栈顶 `PacketHandlerWithConfig$ConfigReloadListener.addJson:135` → `JsonCodec.from` → `ClassCache.getMethods` |
| 命中文件 | 正是 `data/gensokyolegacy/l2library_config/menu_layout/{doll_loadout,mini_hakkero,talisman_pocket}.json`（其余 `gensokyolegacy_config/*` 9 份 + `l2tabs` 1 份**没有**失败；`Throwing` 总数=3 = 3 份 GUI 布局） |
| 根因 | `l2library/base/menu/base/MenuLayoutConfig.java:63,145` 成员签名含 `AbstractContainerScreen`，l2serial `ClassCache.getMethods()` 反射枚举成员 → 加载 client 类失败。**根因与 A 报告 §7.2 P0-4 同源**，且属上游同款代码（该文件除 Mojang 字段改名外与 `_l2src` 一致），不是移植引入 |
| 后果 | 服务端这 3 份配置反序列化为 `null` → **不进服务端配置集合 → 不会随登录下发**。客户端自己从本端 jar 读取（客户端环境类可加载）→ **单机/客户端正常**；"服务端集中定义布局"场景失效（**推断**） |
| 修法 | 把 `MenuLayoutConfig` 的 client 成员拆到 client 子类（A 报告 §7.5 类别①） |

### 5.4 下发链路（l2serial 版，已接通/未实测）

`P2Bridges.java:54-59`（`SYNC_DATA_PACK_CONTENTS` → `OnDatapackSyncEvent`）→ `PacketHandlerWithConfig.onDatapackSync:30-35`（`toClientPlayer`/`toAllClient`）→ `SyncPacket.handle`（`SyncPacket.java:31-36`）→ `ConfigReloadListener.apply(ArrayList)`（`PacketHandlerWithConfig.java:150-156`）。代码路径完整（**已确认**），双端实测未做（**未知**）。

---

## 6. "配置是否真的被加载并生效"抽查

### 6.1 加载证据（已确认）

| 证据 | 内容 |
|---|---|
| 落盘 | 14 个 GL/L2 配置文件在 `run/config/`（§3.1）；**专用服务器那次运行也把 SERVER+CLIENT 类文件写了一遍**（mtime 20:14 = `server-smoke.log` 运行时刻） |
| 无异常 | 4 份最新 log（`runclient.log`、`koishi-hat-verify-run.log`、`glasses-verify-run.log`、`server-smoke.log`）中均无 `Cannot get config value before config is loaded` / `Config file ... could not be parsed` / `Detected config file conflict` / `ConfigTracker` WARN |
| FCAP 自身日志 | FCAP 只在 DEBUG 打 "Config file {} for {} tracking"，当前 log 无 FCAP 的 WARN/ERROR（Lead 点名确认项 ✅） |
| 键完整 | 运行期 toml 键数 = 源码键数：`gensokyolegacy-client` 11、`gensokyolegacy-common` 7、`l2configs/gensokyolegacy-{common,server}` 1+22、`l2_configs/*` 0+6+1+0+6+1+1+1+5+4 = **66**（`grep -c '=' ` 统计） |
| 值完整 | 键名/默认值/Range 注释与上游 Forge 运行产物逐字一致（§3.2） |

### 6.2 读取点统计（66 键 → 57 键有 `.get()` 读取点；相对上游 64/66）

| 结论 | 键 | 说明 |
|---|---|---|
| 有读点（57） | 其余 57 键 | 每键 ≥1 处读取点；GL 的 23 键读点与上游**逐文件同源**（21 个含 `GLModConfig.` 的文件：18 个字节相同、1 个仅 import 改 `JizoBlock`、1 个新增 `TerraBlenderCompat`、1 个入口整体重写 `GensokyoLegacy`）。扫描方法：抽出 7 个配置类的全部字段名，在全 `src/main/java` 内查 `.<field>.get()`（排除定义文件） |
| 上游也没有读点（7，非缺口，原样保留以对齐上游） | `powerInfoXAnchor`、`powerInfoXOffset`、`powerInfoYAnchor`、`powerInfoYOffset`、`muteCyclicDamageInterrupt`、`selectionDisplayRequireShift`、`L2ScreenTrackerConfig.CLIENT.showTabs` | 在 `_l2src` 全库 grep，同样只在定义处出现 → 上游死键（前 4 个疑似 danmaku HUD 未完成功能） |
| 移植版没有读点（2，**端口特有**） | `showTabsOnlyCurio`、`redirectInventoryTabToCuriosInventory` | 上游在 `_l2src/l2tabs-0.4.0/dev/xkmc/l2tabs/compat/CuriosScreenCompatImpl.java:47,52` 读取；移植版把 `l2tabs/compat/*` 14 个文件整体删掉（Curios→Trinkets），键仍写进 toml 但无人读。**功能属替身失败（N/A），配置层表现为"改了没反应"**（P2，见 §7） |

### 6.3 抽样链路（值 → 消费点）

| # | 键 | 消费点 | 结论 |
|---|---|---|---|
| 1 | `worldgen.regionWeight` | `init/data/biome/TerraBlenderCompat.java:19` `Regions.register(new GLOverworldRegion(GLModConfig.COMMON.regionWeight.get()))` ← `GensokyoLegacy.java:275`（commonSetup 内） | 客户端：**生效**（`runclient.log:210` "Registered region gensokyolegacy:magical_forest to index 1 for type OVERWORLD"）；**专用服务器：失效**（见 §6.4） |
| 2 | `visit.visitStayMultiplier` | `content/entity/behavior/visit/VisitTable.java:41` `double multiplier = GLModConfig.SERVER.visitStayMultiplier.get();` | 读点存在；客户端/服务端同一份代码；无端到端观测点（未做行为实测） |
| 3 | `cooldown.cooldownMaxRate` | `content/cooldown/CooldownRates.java:33` `Mth.clamp(rate, 1.0F, GLModConfig.SERVER.cooldownMaxRate.get())` ← `CooldownClock.java:36` | 读点存在；`LivelySource` 的注册在 commonSetup（专服丢失，见 §6.4），但 clamp 上界仍会读该键 → 键本身在专服"有值可读" |
| 4 | `blocks.sealingPotRadius` | `content/block/functional/barriers/SealingPotBlock.java:45` `ChunkPosRange.ofOwner(pos, GLModConfig.SERVER.sealingPotRadius.get())` | 读点存在 |
| 5 | `danmaku_battle.playerDanmakuCooldown` | `danmakuapi/content/item/DanmakuItem.java:92` | 读点存在 |

### 6.4 "生效"结论（区分已确认/推断）

| 场景 | 结论 | 依据 |
|---|---|---|
| 客户端 / 集成服务器 | **配置已加载并生效** | 文件落盘、无异常、`regionWeight` 的下游日志出现（`runclient.log:210`） |
| 专用服务器：**`regionWeight` 失效** | **已确认失效** | `server-smoke.log:141-143` `Could not register event subscribers: dev.xkmc.gensokyolegacy.init.GensokyoLegacy` → `:164` 只注册 **21** 个（客户端 `runclient.log:139` = **22**）→ `commonSetup`（`GensokyoLegacy.java:243`）整组不执行 → `:275` `TerraBlenderCompat.registerRegions()` 从不调用 → `server-smoke.log:353-355` 只有 `minecraft:overworld/nether` 两个 region，**没有** `gensokyolegacy:magical_forest`。根因（`getDeclaredMethods()` 触发 `net.minecraft.client.Minecraft`）与修法见 **A 报告 §7.2 P0-1**；即：**COMMON 配置值本身加载正常，但它的唯一消费者没跑** |
| 专用服务器：其余 65 键 | 加载正常（文件/值已在）；"行为生效"**未端到端实测** | 读点均在 gameplay 路径，无观测日志。除 `regionWeight` 外**未发现**开关证据 → 标"推断可用" |
| 客户端-服务端 SERVER 配置同步 | **未实测**（无客户端连专服记录） | §4.4 |
| 热重载（运行中改 toml） | 未实测 | FCAP watcher 存在（jar 内），无代码依赖 reload 事件 |

---

## 7. 缺口清单（按影响排序）

| # | 严重度 | 缺口 | 证据 | 影响 / 修法 |
|---|---|---|---|---|
| C-1 | **P1** | **FCAP 未 `include`、未声明 `depends`** | §4.6 | 玩家只放 GL jar 必崩（NoClassDefFoundError）。修：`include` 或 `depends: forgeconfigapiport >=8.0.3` |
| C-2 | **P1** | **专用服务器 `regionWeight` 空转**（配置已加载，消费者 commonSetup 缺席） | §6.4；A 报告 P0-1 | 专服主世界没有 `gensokyolegacy:magical_forest` region → 群系不生成。修：A 报告 §7.5 类别①（`GensokyoLegacy.gatherData` 的签名把 client 类拖进来，最省事是删掉 datagen 残留方法或拆类） |
| C-3 | P2 | 2 个 l2tabs 键无读点（`showTabsOnlyCurio`、`redirectInventoryTabToCuriosInventory`） | §6.2 | Curios→Trinkets 的等价功能未移植，键仍暴露 → 用户改了不起作用。修：删键（会与上游 toml 不兼容）或在注释/文档标注 "Not applicable on Fabric (Trinkets)"；推荐后者 |
| C-4 | P2 | SERVER 配置同步**未验证** | §4.4 | 需一次专服+客户端登录实测；若失败则所有 `GLModConfig.SERVER` 调整在联机时只对服务端生效（客户端渲染/预测用的同键会是本地旧值） |
| C-5 | P2 | `danmaku_api-*.toml` 改名导致老配置不迁移 | §3.3 | 从 Forge 整合包迁移的 18 个 danmaku 键回落默认；修：README 迁移说明，或在 `onInitialize` 读旧文件一次性迁移（不必做） |
| C-6 | P2 | 空 spec 多落盘 2 个空文件；`.bak` 残留 2 个 | §3.3 | 纯卫生 |
| C-7 | P2 | `build.gradle:175` 注释 / `docs/01` 与事实不符（实际内嵌 `porting_lib_config`，与 FCAP 无重复类） | §4.7 | 改注释/文档；无代码风险 |
| C-8 | P2 | `ModLoadingContext` 垫片对非 `ForgeConfigSpec` 的 spec **静默忽略** | §4.7 | 建议 `else throw new IllegalArgumentException`，避免将来接 porting_lib `ModConfigSpec` 时静默失效 |
| C-9 | P2 | 3 份 `menu_layout` 数据包配置在专服反序列化失败 | §5.3 | 跨 team（A 报告 P0-4）；配置侧影响=服务端不持有、不下发这 3 份 GUI 布局 |

> 说明：C-2/C-9 的**根因**不是 FCAP，而是 Fabric 不剥离 client 类的通用问题（A 报告 §7）；本文件从"配置是否生效"角度确认了它们的配置层后果，避免两报告口径打架。

---

## 8. 完成度估计与补齐清单

### 8.1 分维度（加权）

| 维度 | 权重 | 得分 | 依据 |
|---|---|---|---|
| 配置定义完整性（类/键/默认值/范围/类型） | 30% | **100%** | 7/7 类、66/66 键、lang 59/59 与上游一致（§1、§2） |
| 运行时落盘与值一致 | 20% | **100%** | 12/12 对端可比文件语义一致，其中 2 个仅节内键序不同（§3.2） |
| 文件命名/路径兼容（迁移） | 10% | **90%** | danmaku 一组改名、SERVER 目录语义变化；其余 10 文件原位同名 |
| 值被读取（接线） | 15% | **95%** | 相对上游 64/66（仅 2 个 Curios 键端口特有失效；另 7 个上游本就是死键，原样保留） |
| 服务端生效 | 15% | **85%** | `regionWeight` 专服失效；其余未实测但读点齐全；同步未验证 |
| 打包/依赖声明（能否交付） | 10% | **50%** | FCAP 未内嵌未声明（C-1） |

**加权：0.30×100 + 0.20×100 + 0.10×90 + 0.15×95 + 0.15×85 + 0.10×50 = 91.0 → ≈ 91%**

若按"单机/客户端配置系统"单算：**≈ 96–98%**；若按"专服可用"单算：**≈ 85%**（受 C-2/C-9 拖累，且二者根因在别处）。

### 8.2 补齐清单（按影响排序，给 Lead 排期）

| 顺序 | 动作 | 价值 | 成本 |
|---|---|---|---|
| 1 | `include` FCAP 或写入 `fabric.mod.json depends`（C-1） | 让配置系统在真实整合包可用（现在漏装即崩） | 极低（1 行） |
| 2 | 修 `GensokyoLegacy` 订阅者注册失败（A 报告 P0-1，直接决定 C-2） | 专服恢复 `regionWeight` + commonSetup 整组 | 低（删/挪 `gatherData` 方法） |
| 3 | 一次专服+客户端登录实测，确认 SERVER 配置下发（C-4） | 关闭"联机时 SERVER 键是否生效"的未知 | 低（一次联调） |
| 4 | 修 `MenuLayoutConfig` client 成员（A 报告 P0-4，对应 C-9） | 3 份 GUI 布局可在专服加载/下发 | 中 |
| 5 | 给 `showTabsOnlyCurio`/`redirectInventoryTabToCuriosInventory` 加 "N/A（Trinkets）" 标注或删键（C-3） | 消除"改了没反应"的困惑 | 低 |
| 6 | 文档：README 解释 FCAP 为必需前置、配置迁移（danmaku 改名）、`forceGlobalServerConfigs` 语义（C-5/C-7） | 用户体验/迁移 | 低 |
| 7 | 卫生：删 `.bak`/空文件；`ModLoadingContext` 静默分支改抛异常（C-6/C-8） | — | 低 |

---

## 附录 A：方法与命令（可复现）

1. **上游/移植版类清单**：`grep -rln "registerConfig\|ConfigInit.register" _src201 _l2src`、`grep -rln ForgeConfigSpec _src201`。
2. **逐文件 diff**：`diff _l2src/<lib>/<path> GensokyoLegacy_Futo/src/main/java/<path>`；GL 侧 3 文件字节相同（`diff` 无输出）。
3. **lang 交叉验证**：解包上游 jar 的 `assets/gensokyolegacy/lang/{en_us,zh_cn}.json`，与移植版资源做 dict 集合差（Python，输出 `missing/extra/value diffs` 全空）。
4. **FCAP API**：`unzip -l` + `javap -p`（JDK 21：`jdk-21.0.2/bin/javap`）列出 `ForgeConfigSpec$Builder`/`ModConfig`/`Type`/`ConfigTracker` 全部方法；`javap -c` 读 `ModConfig` 构造器（modid 校验+trackConfig）、`ConfigTracker.trackConfig/loadTrackedConfig`（CLIENT/COMMON 立即加载）、`ForgeConfigAPIPortFabric`（SERVER 于 SERVER_STARTING 加载）、`ConfigSync`（SERVER 下发）、`ConfigLoadingHelper.backUpConfig`（`.bak` 命名）。
5. **运行时对照**：`diff`/`sort+diff`/`sha256sum`；上游 SERVER 产物取自 `saves/新的世界/serverconfig/l2configs/`（两份存档内容一致，互为佐证）。
6. **数据包配置**：`find … -path "*_config*"`、逐文件 `cmp -s`。
7. **日志**：`server-smoke.log`（专服）、`runclient.log`（客户端）、`koishi-hat-verify-run.log`、`glasses-verify-run.log` 中检索 config/region/subscriber/Wrappers 关键字。

## 附录 B：关键证据索引（file:line）

| 主题 | 位置 |
|---|---|
| GL 配置定义/注册 | `src/main/java/dev/xkmc/gensokyolegacy/init/data/GLModConfig.java:9-165` |
| ConfigInit 路径与注册 | `.../compat/l2lib/ConfigInit.java:48-67`、`:58`（path）、`:59`（registerConfig） |
| 同步/非同步入口 | `.../compat/l2lib/GLRegistrate.java:42-48` |
| FCAP 入口垫片 | `src/main/java/net/minecraftforge/fml/ModLoadingContext.java:18,37-51` |
| 注册时机 | `.../init/GensokyoLegacy.java:83-87,101,104`；`L2Library.java:70`、`L2Tabs.java:34`、`L2ScreenTracker.java:40`、`L2ItemSelector.java:37`、`DanmakuAPI.java:39` |
| FCAP 依赖引入 | `build.gradle:197`；成品 `build/libs/...-futo.1.jar` 的 `META-INF/jars/`；`src/main/resources/fabric.mod.json:36-46` |
| danmaku 默认文件名 | `src/main/java/dev/xkmc/danmakuapi/init/data/DanmakuConfig.java:93-94` |
| L2 库路径常量 | `L2LibraryConfig.java:81`、`L2TabsConfig.java:90`、`L2ScreenTrackerConfig.java:60`、`L2ISConfig.java:58`、`L2DamageTrackerConfig.java:76` |
| 专服订阅者失败 | `server-smoke.log:141-143`、`:164`（21 个）vs `runclient.log:139`（22 个）；`server-smoke.log:353-355`（无 magical_forest）vs `runclient.log:210` |
| commonSetup → region | `GensokyoLegacy.java:243-275`；`TerraBlenderCompat.java:13-20` |
| 数据包配置失败 | `server-smoke.log:242-243,279-280,316-317`；`MenuLayoutConfig.java:63,145` |
| 数据包配置下发 | `P2Bridges.java:54-59`；`PacketHandlerWithConfig.java:30-35,110-113,117-130,150-156` |
| 死键（Curios） | 上游 `_l2src/l2tabs-0.4.0/dev/xkmc/l2tabs/compat/CuriosScreenCompatImpl.java:47,52`；移植版 `find .../l2tabs/compat` 只剩 `package-info.java` |
| 抽样链路 | `TerraBlenderCompat.java:19`、`VisitTable.java:41`、`CooldownRates.java:33`、`SealingPotBlock.java:45`、`DanmakuItem.java:92` |
| 运行期产物 | `GensokyoLegacy_Futo/run/config/**`（14 文件）；上游 `D:/MCHMCL/.minecraft/versions/1.20.1-Forge-test/config/**` + `saves/新的世界/serverconfig/l2configs/gensokyolegacy-server.toml` |
