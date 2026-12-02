# B. 数据/资源缺口审计（上游 Forge 1.20.1 成品 jar → Fabric 1.20.1 移植版）

> 审计员：data-gap（teammate，task-2）｜时间：2026-11-30（Asia/Shanghai）
> 基线：上游源码 `_src201/GensokyoLegacy-backport/`（`src/main/resources` 1028 + `src/generated/resources` 2965 = merged **3993** 文件）+ 上游成品 jar `_ref+lib_mods/gensokyolegacy-1.0.7.2-1.20.1.jar`（jar 内 assets/data 条目 3990，与 merged src 同集合，仅 `META-INF/mods.toml` 字节不同）。
> 移植版：`GensokyoLegacy_Futo/src/main/resources` = **4249** 文件；成品 `build/libs/gensokyolegacy-fabric-1.20.1-futo-1.0.7.2-futo.1.jar` 内 assets/data = **4239**，与源码目录的 assets/data **4239 逐一相等**（打包无增减）。
> 运行证据：`GensokyoLegacy_Futo/glasses-verify-run.log`、`koishi-hat-verify-run.log`（客户端 1080p 冒烟，Lead 提供）、`run/logs/latest.log`+`debug.log`、`genserver.log`/`server-smoke.log`。
> 约定：**[已确认]** = 本报告直接读 JSON/jar/源码/日志得到并有 `file:line` 或命令输出；**[推断]** = 由机制推导未实测；**[未知]** = 无法核实，不写结论。
> 约束遵守：未运行 gradle、未联网、未改动任何源码/资源；全部脚本与中间产物在 `%TEMP%\gl_audit`（bash 下 `/tmp/gl_audit`）。
> 相邻报告：`A-code-gap.md`（代码层）、`C-config-fcap.md`（配置）、`D-portinglib-runtime.md`（PortingLib/事件；其 §2.4 已先行记录 `forge:` 标签问题，本报告 §6 做资源侧完整闭环与修法）。

---

## 0. 一页结论（数字）

| # | 维度 | 结果 | 口径 / 证据 |
|---|---|---|---|
| 1 | 文件级覆盖 | **100%**：merged 3993 中移植版命中 3991；仅缺 `META-INF/accesstransformer.cfg`、`META-INF/mods.toml`（预期替换为 accesswidener / `fabric.mod.json`） | §1/§2 集合比较 |
| 2 | 移植版多出的文件 | **258 = 238 内嵌库 + 20 自建**；238 个与上游 jar 内嵌 `danmaku_api-3.0.6+1.20.1.jar` **同相对路径且 sha256 相同**，20 个为移植版手写/框架文件 | §2.2 |
| 3 | 同名文件**内容**差异 | **37 / 3991（0.93%）**：35 个来自上游 `src/generated`、2 个来自 `src/main`（mixins/pack.mcmeta 预期改写）；其中 24 个是 item 模型、9 个是数据 tag、2 个配方/进度、2 个框架文件 | §3 |
| 4 | 语言文件 | **0 缺失**：en_us 1598 / zh_cn 1624 / en_ud 1598 键，与上游**逐键逐值完全相同**；新增的 2 个隐藏辅助物品无 lang（P2） | §4 |
| 5 | 模型/贴图/blockstate 闭环 | gensokyolegacy：item 模型 406、block 672、custom 73、blockstates 281，**0 个父模型缺失、0 个贴图缺失、0 个 blockstate→模型缺失**；92 个物品 id / 281 个方块 id 全部有模型/blockstate | §5 |
| 6 | 声音/粒子/geckolib/patchouli/worldgen | 全部与上游一致：sounds.json 7 事件（ogg 0 缺）、particles 13（贴图 0 缺）、geo 18 + animations 16（0 缺）、patchouli 116（日志实测 `preloaded 116 jsons`）、worldgen 293+1 = 294、structures 73、loot_tables 343 | §7 |
| 7 | 资源引用闭环（JSON 标签） | 142 个 tag 文件、32 条 `#tag` 引用：**30 本包 / 1 vanilla / 1 仅 Forge（实测 ERROR） / 0 其他缺失** | §6.1 |
| 8 | 实测唯一资源 ERROR | `Couldn't load tag gensokyolegacy:umbrella_capture_blacklist ... #forge:bosses`（两份日志同一行）；修法见 §6.2 | log:246 |
| 9 | `forge:dyes/*` | **82 个配方**引用 16 个 `forge:dyes/<color>`；Fabric 运行集**无任何** `data/forge/tags/**` 提供者（扫描 104 个本地 jar + 移植版资源），`Ingredient` 对缺失 tag **静默为空**（无 ERROR、配方仍“加载成功”）→ 这 82 条配方原料永远匹配不到。映射到 `c:<color>_dyes`（16/16 与 Forge 内容完全相同）即可修 | §6.3 |
| 10 | 内嵌库资源搬运缺口 | `danmaku_api` 247/247 全搬；`fast_projectile_api` **缺 2**（含 1 个代码引用贴图 `spell_circle.png`）；`l2damagetracker` **缺 14/20**；`l2library` **缺 3/3**；TerraBlender 由独立 Fabric mod 提供不算缺口 | §8 |
| 11 | datagen 覆盖风险 | **datagen 已显式禁用、无可运行入口**（`GensokyoLegacy.gatherData` 直接 `throw UnsupportedOperationException`）；若将来接回：**35 个手改 generated 文件会被改回 Forge 形态**（24 item 模型 + 6 damage tag + 3 danmaku tag + 1 recipe + 1 advancement），24 个物品会重新变成 Fabric 无法加载的 `separate_transforms` 模型 | §9 |
| 12 | 资源层完成度（估计） | 文件层 **100%**、内容层 **99.07%**、模型/贴图/方块引用闭环 **100%**（模组命名空间内）、标签引用闭环 **31/32**（+82 配方静默失效）、含内嵌库搬运与视觉退化后功能口径 **≈95%** | §11 |

一句话：**文件层面无缺口，内容层面只有 37 处改写且绝大多数有明确移植理由；真正需要修的是“Forge 标签命名空间”三类（`#forge:bosses`、82 条 `forge:dyes/*`、l2damagetracker 的 `forge:`/`l2damagetracker:` 标签未搬运）与 1 个丢失的 spell_circle 贴图。**

---

## 1. 方法与基线核验

| 步骤 | 做法 | 结果 |
|---|---|---|
| 基线集合 | `main/resources` ∪ `generated/resources`（同相对路径不存在重叠，overlap=0），按相对路径取并集 | merged **3993** |
| 移植集合 | `GensokyoLegacy_Futo/src/main/resources` 全量 | **4249** |
| 同名内容比较 | 对 3991 个同路径文件逐一算 sha256，并额外打印文本 diff | 37 个不同 |
| jar 权威性 | 解包上游成品 jar 的 `assets/`、`data/`、`pack.mcmeta`、`META-INF/mods.toml`；解包其 `META-INF/jarjar/` 4 个内嵌 jar | 上游 jar 资源 = merged src（仅 mods.toml 内容差 16B） |
| 移植 jar 核验 | 解包 `build/libs/…futo.1.jar`，与 `src/main/resources` 比较 | assets/data 4239 = 4239，无增删 |
| 引用闭环 | 递归解析模型 parent/textures、blockstate 模型、sounds/particles/geo、tag→tag 引用；对引用逐个在 ①本包 ②vanilla 解包数据 ③本地依赖 jar ④Forge 1.20.1 universal jar 中查找 | 见 §5/§6/§8 |

> 存档可复现脚本（都在 `%TEMP%\gl_audit`）：`build_index2.py`（文件/hash 差异）、`jar_cmp.py`（jar 对账）、`provenance.py`（额外文件溯源）、`closure.py`（模型/贴图/blockstate 闭环）、`tag_closure3.py`（tag 闭环 + forge:dyes 统计）、`final_stats.py`（lang/差异来源）、`registry2.py`（注册 id 对账）、`cat_table.py`（分目录计数）。

---

## 2. 文件级覆盖与额外文件来源

### 2.1 集合差异（[已确认]）

| 集合 | 数量 | 清单 |
|---|---|---|
| merged 有、移植版无 | **2** | `META-INF/accesstransformer.cfg`、`META-INF/mods.toml`（→ 对应 `gensokyolegacy.accesswidener`、`fabric.mod.json`，预期替换，非缺口） |
| 移植版多出 | **258** | 按命名空间：`danmaku_api` 238 + 其他 20（明细见 2.2） |
| 同路径 | **3991** | 内容相同 3954，不同 37 |

### 2.2 258 个额外文件的来源（[已确认]，逐文件 sha256 比对）

| 来源 | 数量 | 说明 |
|---|---:|---|
| 上游 jar 内嵌 `META-INF/jarjar/danmaku_api-3.0.6+1.20.1.jar` | **238** | 同相对路径 + sha256 完全一致：`assets/danmaku_api/models/item/*` 180、`assets/danmaku_api/textures/**` 39、`lang` 3、`data/danmaku_api/**` + `data/minecraft/tags/damage_type/*` + `data/neoforge/**` + `data/c/**` 共 15、`assets/minecraft/atlases/blocks.json` 1。**不是模组差异，是内嵌库资源被展开进主 jar** |
| 移植版自建 | **20** | ① 2 个头部辅助模型 `models/item/{koishi_hat_head,strange_glasses_head}.json`（2026-11-30 渲染修复）；② 6 个 l2tabs/l2damagetracker 资源（2+2 lang、`l2tabs/textures/gui/empty.png`、`data/l2tabs/l2tabs_config/attribute_entry/vanilla.json`）；③ 5 个 Trinkets 兼容数据 `data/trinkets/**`；④ 7 个框架文件（`fabric.mod.json`、`gensokyolegacy.accesswidener`、5 个 mixins json） |
| 交叉：danmaku_api jar 内**与上游同路径但内容不同** | 9 | 3 个 `data/danmaku_api/tags/items/*` + 6 个 `data/minecraft/tags/damage_type/*`（这些路径上游也有文件，因此计数上不算“多出”，但**内容被库版本覆盖**，后果见 §3.2/§3.3） |

> 结论：258 = 238（内嵌库，非模组差异）+ 20（移植自建）；其中 20 个自建文件里 19 个为 Fabric 基础设施或兼容数据，只有 2 个 head 模型属于内容性新增。

---

## 3. 同名文件内容差异（37 个）

### 3.1 分类总表（[已确认]）

| 类别 | 数量 | 上游来源 | 移植版改法 | 性质 |
|---|---:|---|---|---|
| `assets/gensokyolegacy/models/item/*.json` | **24** | generated | Forge `separate_transforms` → 平面 `item/generated`（或复用自定义 GUI 模型） | 必要适配（Fabric 无 Forge 模型 loader）；22 个物品因此失去手持 3D |
| `data/minecraft/tags/damage_type/*.json` | **6** | generated | 被 danmaku_api 库版本覆盖（只剩 danmaku 伤害类型） | **语义回退**（丢失本模组 3 个伤害类型的 6 项 tag 语义） |
| `data/danmaku_api/tags/items/*.json` | **3** | generated | 被库版本覆盖（`preset_spell` 变空；`butterfly/star` 只剩库物品） | 语义变化（运行时未发现消费者，影响低） |
| `data/gensokyolegacy/recipes/book.json` | 1 | generated | 删除 `forge:mod_loaded` 条件 | 正确迁移（Fabric 无 recipe condition；patchouli 是 `depends`） |
| `data/gensokyolegacy/advancements/recipes/book.json` | 1 | generated | 同上 | 正确迁移 |
| `gensokyolegacy.mixins.json` | 1 | main | Forge mixin 清单 → Fabric 化 | 预期改写 |
| `pack.mcmeta` | 1 | main | 去 `forge:*_pack_format`、改描述 | 预期改写 |
| **合计** | **37** | 35 generated + 2 main | — | 内容层 3954/3991 = **99.07%** 字节相同 |

### 3.2 6 个 damage_type 标签：被内嵌库覆盖造成的**语义回退**（[已确认]，P1）

| 文件 | 上游（generated）内容 | 移植版内容（= danmaku_api jar 原文件，sha256 相同） | 丢失的语义 |
|---|---|---|---|
| `data/minecraft/tags/damage_type/bypasses_armor.json` | `gensokyolegacy:drowning` | `danmaku_api:danmaku/abyssal_danmaku` | 溺水伤害不再无视护甲 |
| `…/bypasses_cooldown.json` | `gensokyolegacy:drowning` | 同上 | 溺水伤害恢复受击冷却（`DrowningEffect.java:31` 注释明确依赖“bypasses hurt cooldown”） |
| `…/no_impact.json` | `gensokyolegacy:drowning` | 同上 | 溺水伤害重新产生击退 |
| `…/bypasses_effects.json` | `gensokyolegacy:koishi_attack`、`rumia_attack` | `danmaku_api:abyssal_danmaku` | 小町/露米娅攻击不再无视药水效果 |
| `…/bypasses_enchantments.json` | 同上 | 同上 | 不再无视附魔减伤 |
| `…/bypasses_resistance.json` | 同上 | 同上 | 不再无视抗性提升 |

- 机制：上游这些文件由 `GLDamageTypes(DamageTypeAndTagsGen)` 生成（`GLDamageTypes.java:36-42` 对 KOISHI/RUMIA `.add(L2DamageTypes.BYPASS_MAGIC)`、对 DROWNING `.add(DamageTypeTags.BYPASSES_ARMOR/NO_IMPACT/BYPASSES_COOLDOWN…)`）；而内嵌 `danmaku_api-3.0.6` jar 也带同名 6 个文件。Forge 运行时按 datapack 多来源**合并**同名 tag，两者共存；Fabric 移植版把库资源展开成**同一资源包内的一个文件**，只能保留库版本 → 本模组条目丢失。
- 修法：把上游 6 个文件的 values 与现状**合并**（各文件加回 `gensokyolegacy:*` 条目），或恢复 `GLDamageTypes` 的 datagen 输出后再合并。

### 3.3 3 个 `danmaku_api` 物品 tag（[已确认]，P2）

| 文件 | 上游内容 | 移植版内容 | 影响 |
|---|---|---|---|
| `data/danmaku_api/tags/items/preset_spell.json` | 7 张 spell 卡 | `{"values": []}` | 7 张法术卡不再属于 `preset_spell`；但移植版另有 `data/gensokyolegacy/tags/items/spell_card.json`（内容与上游一致，7 张全在）承接玩家可见分类；**在 vendored danmaku_api 源码内未发现 `PRESET_SPELL` 的运行时读取**（仅 datagen/注册引用）→ 影响低（[推断] 目前无功能后果） |
| `data/danmaku_api/tags/items/danmaku/butterfly.json` | `gensokyolegacy:pink_butterfly_danmaku`、`blue_butterfly_danmaku` | 16 个 `danmaku_api:*_butterfly_danmaku` | 移植版仍注册（并 `.tag(Bullet.BUTTERFLY.tag)`）这 2 个遗留物品（`GLItems.java:220-230`），但资源文件里没有它们 → 它们的弹幕 tag 归属丢失（若代码按 tag 找弹幕，会漏掉） |
| `data/danmaku_api/tags/items/danmaku/star.json` | `gensokyolegacy:star_danmaku` | 16 个 `danmaku_api:*_star_danmaku` | 同上（`GLItems.java:215-218` 的 `star_danmaku`） |

### 3.4 24 个 item 模型：`separate_transforms` → 平面（[已确认] 文件层面）

上游 Forge 用 `forge:separate_transforms` 让同一物品「GUI=平面图标 / 手持或头部=3D 模型」；Fabric 端 PortingLib 未提供该 loader（`porting_lib_model_loader`/`porting_lib_models` 内无 `SeparateTransforms*` 类；移植版资源里 `separate_transforms` 出现次数 **0**），因此逐个改写为单一平面模型，**丢掉了 hand/HEAD 透视的 3D 几何**。

| 组 | 数量 | 文件 | 上游失去的展示 | 移植版现状 |
|---|---:|---|---|---|
| A. 有 3D base 的物品 | 13 | `anchor_wet`、`doll_lance`、`ibuki_gourd`、`iron_dagger`、`minamitsu_anchor`、`minamitsu_anchor_{destroy,storm,voyage}`、`mini_shield`、`nue_trident`、`plate`、`tower_grass_{large,small}` | 手持/展示框/掉落物 3D | 改平面图标：如 `plate`→`item/utensil/plate`、`doll_lance`→`item/tool/doll_lance_icon`、`tower_grass_*`→`custom/nature/tower_grass_icon`（该模型上游已存在） |
| B. 手套类（held-hand 3D） | 9 | `dagger_glove`、`dagger_glove_{single,fan,homing}`、`doll_glove`、`glove_{suicide,summon,super,volley}` | 四个 hand 透视的手部模型 + override 分模式 | 改平面图标；`overrides` 谓词仍保留（`DaggerGloveModel`/`GloveHandModel` 的 datagen 代码仍写 `neoforge:separate_transforms`，但资源已是平面） |
| C. 头部饰品 | 2 | `koishi_hat`、`strange_glasses` | HEAD 透视 3D | **有补偿**：注册隐藏辅助物品 `koishi_hat_head`/`strange_glasses_head`（`GLItems.java:687/798`）+ `models/item/*_head.json`（parent=`custom/*_head`）+ `HeadItemRenderer`/`TouhouHatRenderer`；日志 `Registered 3 hat and 1 glasses trinket renderers`（glasses log:217），2026-11-30 已实测 1080p |

#### 3.4.1 逐文件回退方式（[已确认]，24 个 port JSON 的 parent/textures 实测）

| 回退方式 | 数量 | 文件（parent / layer0 或 textures） |
|---|---:|---|
| **仅平面**：`minecraft:item/generated` + 图标贴图，无 display/perspectives/overrides 变化 | **19** | `anchor_wet`(item/anchor/anchor_voyage)、`doll_lance`(item/tool/doll_lance_icon)、`ibuki_gourd`(item/tool/ibuki_gourd_icon)、`iron_dagger`(item/tool/iron_dagger_icon)、`mini_shield`(item/tool/mini_shield_icon)、`nue_trident`(item/tool/nue_trident_icon)、`plate`(item/utensil/plate)、`dagger_glove_fan`/`dagger_glove_homing`/`dagger_glove_single`(item/dagger_glove/*)、`glove_{suicide,summon,super,volley}`(item/doll_glove/*)、`minamitsu_anchor_destroy/storm/voyage`(item/anchor/anchor_*)；**其中 `koishi_hat`/`strange_glasses` 的 item model 本身也是平面**，头部 3D 另由 helper 物品补偿（见下行） |
| **平面 + 保留 overrides 谓词**（模式切换仍生效，只是每个子模型也变成平面） | **3** | `dagger_glove`（6 个 overrides）、`doll_glove`（8 个 overrides）、`minamitsu_anchor`（6 个 overrides） |
| **改用 `custom/*.json` 做平面 GUI 模型**（带 display.gui 缩放、双面元素，仍是 2D billboard，不是 3D） | **2** | `tower_grass_large`/`tower_grass_small` → parent `gensokyolegacy:custom/nature/tower_grass_icon`，textures `{"plant": "gensokyolegacy:block/nature/tower_grass_*"}` |
| **头部 3D 的补偿（不属于 24 个改写文件，但决定了 koishi_hat/strange_glasses 的回退效果）** | 2 个 helper 物品 | 新注册 `koishi_hat_head`/`strange_glasses_head`（`GLItems.java:687/798`）→ `models/item/*_head.json`（parent `custom/*_head`，真实 3D elements + `item/curio/*_head` 贴图）+ `HeadItemRenderer` 绘制 |

> 结论：24 个文件里 **19 个纯平面化、3 个平面化并保留 overrides、2 个改用 `custom/nature/tower_grass_icon`**；koishi_hat/strange_glasses 的头部 3D 由 helper 物品 + 渲染器补偿（2026-11-30 已实测）。所有 `layer0` 贴图与 helper 模型贴图均存在（§5 闭环 0 缺失），**不存在“改写后指向不存在贴图”的情况**；唯一真实缺失贴图在 `fast_projectile_api`（§8）。
- [已确认] 客户端自检 probe 也显示这些物品是平面模型：`probe ibuki_gourd -> SimpleBakedModel quads=0 gui3d=false`（glasses log:266-270）。
- [推断] A/B 共 **22 个物品**的手持 3D 几何在 Fabric 版丢失（未见任何 运行时补偿代码；`ItemInHandRendererMixin` 只做 dowser 分持、骑扫帚隐藏、锚已抛出隐藏，未恢复 3D 模型）。属**视觉层退化**，不影响物品功能/存档。

### 3.5 其他 2 项（[已确认]）

- `data/gensokyolegacy/{recipes,advancements/recipes}/book.json`：删掉 `{"type":"forge:mod_loaded","modid":"patchouli"}` 条件。Fabric 无 Forge recipe condition；patchouli 已在 `fabric.mod.json` 的 `depends` 中，因此不会出现「无 patchouli 时配方类型缺失」的情况。
- `gensokyolegacy.mixins.json`/`pack.mcmeta`：框架文件，预期改写；port 的 mixins 清单里包含 PortingLib/Fabric 侧新增 mixin（如 `CustomHeadLayerMixin`、`PortingLibLootMixin`），与代码一致。

---

## 4. 语言文件（lang）

| 文件 | 上游键数 | 移植版键数 | 是否逐键逐值相同 | 备注 |
|---|---:|---:|---|---|
| `assets/gensokyolegacy/lang/en_us.json` | 1598 | 1598 | **相同（dict 相等）** | 上游来自 generated |
| `assets/gensokyolegacy/lang/zh_cn.json` | 1624 | 1624 | **相同** | 上游来自 main（由 `src/test/resources` 分片合并而来） |
| `assets/gensokyolegacy/lang/en_ud.json` | 1598 | 1598 | **相同** | — |

- **缺失 key = 0**（相对上游）。[已确认]
- `src/test/resources/gensokyolegacy/lang/zh_cn/*.json`（18 个分片，含 `configs.json` 49 键、`items.json` 嵌套段等）是上游 LangFileOrganizer 的**输入**；逐键比对发现 12 个“仅存在于分片”的键全部是**分片结构键**（`item.gensokyolegacy` 这类嵌套段名、`-cartesian/-slash` 排序标记），**不是遗漏翻译**。配置键（`gensokyolegacy.configuration.*`）已并入正式 lang：en_us 59、zh_cn 49，与上游一致。[已确认]
- 两个新增隐藏物品 `item.gensokyolegacy.{koishi_hat_head,strange_glasses_head}` **没有 lang 键**（三个语言都没有）：它们不进创造模式标签页、只作为头部渲染载体，正常玩法不可见；仅 `/give` 时会显示原始键名。P2 卫生问题。
- 内嵌库 lang：`assets/danmaku_api/lang/{en_us 290,zh_cn 226,en_ud 290}`（来自库 jar，zh_cn 缺 64 键属**库自身不完整**，与上游 Forge 运行时同源，不是移植缺口）；`assets/l2damagetracker/lang/{en_us,zh_cn}`、`assets/l2tabs/lang/{en_us,zh_cn}` 由移植版补齐（上游对应 lib jar 提供）。

---

## 5. 模型 / 贴图 / blockstate 引用闭环

### 5.1 对照总表（[已确认]，脚本 `closure.py`）

| 项目 | 上游 merged | 移植版 | 移植版缺失 |
|---|---:|---:|---|
| `models/**`（所有命名空间，可校验命名空间） | 1149 | 1329（+180 danmaku_api） | 父模型缺失 **0** |
| `models/**` 贴图引用（沿 parent 链合并后） | 0 缺 | 144 条“缺 png” | **全部是假阳性**：144 条均为 `danmaku_api:item/bullet/<shape>/<color>`，由 `assets/minecraft/atlases/blocks.json` 的 9 个 `minecraft:unstitch` 源（9 张 `bullet_sheet/*.png` × 16 色 = **144 个 sprite**）在 atlas 里生成，不需要独立 png（数量精确吻合） |
| `blockstates/**` | 281 | 281 | blockstate→模型引用缺失 **0**；不可解析 **0** |
| `models/item/*.json` | 404 | 406（+2 head 辅助模型） | — |
| `models/block/*.json` | 672 | 672 | — |
| `models/custom/*.json` | 73 | 73 | — |
| `textures/**` | 704 | 704（+danmaku 39） | 贴图文件缺失 **0**（模组命名空间内） |

### 5.2 注册表 → 资源闭环（[已确认]，脚本 `registry2.py`）

| 注册维度 | 来源 | 数量 | 资源缺失 |
|---|---|---:|---|
| 物品 id | 源码显式注册 77 + lang `item.gensokyolegacy.*` 90（并集 92，含 hexbrew 变体等动态注册） | 92 | **0**（全部有 `models/item/<id>.json`） |
| 方块 id | lang `block.gensokyolegacy.*` 281 | 281 | **0**（全部有 blockstate；反向 blockstate 无孤儿） |
| 方块物品模型 | 316 个 block-item 模型 | 316 | 归属齐全（blockstates 281 + 变体） |
| 代码引用贴图 | 源码里 `gensokyolegacy:textures/**` 与 `loc("textures/**")` 共 34 条 | 34 | 0（3 条命名空间误判已排除：`danmaku_api` laser、`fast_projectile_api` spell_circle） |

> 备注：`fast_projectile_api:textures/entities/spell_circle.png` 是**真缺失**，见 §8。

---

## 6. 资源引用闭环（含 Lead 指定的标签扫描）

### 6.1 JSON 内 `#tag` 引用闭环（[已确认]，`tag_closure3.py`）

扫描 `src/main/resources/data/**/tags/**/*.json` 共 **142** 个 tag 文件，其中的 `#namespace:path` 引用 **32 条**；解析规则为“同注册表类型的 tag 路径”（含 `worldgen/biome`、`worldgen/structure` 子目录；tag 子目录参与 tag id）。

| 解析去向 | 条数 | 例 |
|---|---:|---|
| ① 本资源包内提供 | 30 | `#danmaku_api:danmaku/circle`、`#gensokyolegacy:chair`、`#gensokyolegacy:is_forest`、`#gensokyolegacy:cirno_nest`… |
| ② vanilla 数据提供 | 1 | `#minecraft:is_forest`（vanilla `data/minecraft/tags/worldgen/biome/is_forest.json`，已解包核对存在） |
| ③ 内嵌库提供（`porting_lib_tags`/Fabric convention 的 `c:` 等） | 0 | 本模组 tag 没有引用 `c:` 标签 |
| ④ **仅 Forge 提供（Fabric 缺失）** | **1** | `#forge:bosses`（`data/gensokyolegacy/tags/entity_types/umbrella_capture_blacklist.json`） |
| ⑤ 其他缺失 | **0** | — |

### 6.2 实测唯一资源 ERROR：`#forge:bosses`（[已确认]，P1）

两份客户端日志同一条：
`glasses-verify-run.log:246` / `koishi-hat-verify-run.log:246`
`[Worker-Main/ERROR] (Minecraft) Couldn't load tag gensokyolegacy:umbrella_capture_blacklist as it is missing following references: #forge:bosses (from fabric)`

- 文件内容：`{"values": ["#forge:bosses", "minecraft:warden"]}`；`CaptureMode.java:80` 用该 tag 判定雨伞不可捕捉实体。
- `forge:bosses` 上游由 **Forge 1.20.1 universal jar** 提供：`data/forge/tags/entity_types/bosses.json = {"values":["minecraft:ender_dragon","minecraft:wither"]}`（已解包 `D:/MCHMCL/.minecraft/libraries/net/minecraftforge/forge/1.20.1-*/*universal.jar`）；Fabric 运行集没有任何 jar 提供 `data/forge/tags/**`（见 §6.3 扫描）。
- 后果：该 tag 加载报错后仍加载其余条目 → 黑名单只剩 `minecraft:warden`，**末影龙/凋灵可被雨伞捕捉**（[推断] 行为层；加载错误本身[已确认]）。
- **修法（推荐 A）**：
  - **A. 改引用为 `#c:bosses`**：`porting_lib_tags-3.0.jar` 提供 `data/c/tags/entity_types/bosses.json = {"values":["minecraft:ender_dragon","minecraft:wither"]}`，**内容与 Forge 原 tag 完全一致**；且移植版自己的 datagen 代码 `GLTagGen.java:212` 已经用 PortingLib 的 `Tags.EntityTypes.BOSSES`（即 `c:bosses`）来生成该条目 → 改 JSON 与代码意图一致，无需新增文件。
  - **B. 补 `data/forge/tags/entity_types/bosses.json`**（列出原版 boss；如愿意可加模组 boss），保留 `#forge:bosses` 引用。缺点：继续依赖 `forge:` 命名空间，与 Fabric 生态不一致。
- 另：`porting_lib_tags` 同 jar 提供 323 个 `c:` tag，`fabric-api` 的 `fabric-convention-tags-v1` 另提供 161 个（16 色 `c:<color>_dyes`、`c:dyes`、`c:bosses` 等）。

### 6.3 `forge:dyes/*`：82 条配方的**静默**失效（[已确认] 数据缺失；[已确认] 无 ERROR；[推断] 配方不可合成）

| 项 | 数值 | 证据 |
|---|---:|---|
| `data/gensokyolegacy/recipes/*.json` | 333 | 与上游逐字节相同（除 `book.json`） |
| 含 `"tag": "forge:…"` 的配方 | **82** | 16 个 tag：`forge:dyes/{white,orange,magenta,light_blue,yellow,lime,pink,gray,light_gray,cyan,purple,blue,brown,green,red,black}`（white/blue 各 6 条，其余各 5 条） |
| Fabric 运行集的 `data/forge/tags/**` 提供者 | **0** | 扫描 104 个本地 jar（`libs/`、`libs-maven/**`、`_ref+lib_mods/dependences+optional/fabric+1.20.1/`，含 36 个 PortingLib 模块、Fabric API 各模块、FCAP、geckolib、patchouli、trinkets、terrablender、farmersdelight、kaleidoscope）+ 移植版资源；`data/forge/tags` 命中 0；移植版 `data/forge/` 只有 1 个文件的 `loot_modifiers` |
| 日志中的 recipe 解析错误 | **0** | 两份 log 中 `Parsing error` 计数 0 |
| `Loaded 14 recipes` 的含义 | 是**配方类型数**，不是配方数 | 反编译 1.20.1 `RecipeManager.java:52`：`LOGGER.info("Loaded {} recipes", map2.size())`，`map2` 以 `RecipeType` 为键 → vanilla 12 + 自定义 2 = 14；333 个配方文件全部加载成功 |

- **为什么没有报错**：`Ingredient` 反序列化只 `TagKey.create(...)`（`Ingredient.java:167`）不校验存在性；运行时 `TagValue.getItems()` 用 `BuiltInRegistries.ITEM.getTagOrEmpty(tag)`（`Ingredient.java:202-205`）→ 缺失 tag 得到空集合，**不抛异常**。因此这 82 条配方的染料原料是空集合，`matches` 恒 false：**配方仍显示/加载，但永远无法合成，且日志无任何提示**（[推断]：基于上述两处 UUID 级代码路径；未做实际合成测试）。
- **修法**：把 16 个 `forge:dyes/<color>` 改为 Fabric convention 的 `c:<color>_dyes`。已逐色比对：Forge universal jar 的 `data/forge/tags/items/dyes/<color>.json` 与 `porting_lib_tags-3.0.jar` 的 `data/c/tags/items/<color>_dyes.json` **16/16 values 完全相同**（每种 1 项，即该色染料物品），语义无损。也可选择在 `data/forge/…` 下补齐 16 个 alias 文件（改动量大、不推荐）。

### 6.4 L2serial 自定义数据里的 `forge:nbt` / `forge:id`（**不是缺口**，[已确认]）

- 移植版 `data/gensokyolegacy/gensokyolegacy/`：`dialog` 22、`dialog_starter` 35、`quest` 27、`trade` 63；其中仅 `quest` 5 处 `forge:nbt`、`trade` 1 处 `forge:id`（字段名，不是 tag 引用）。
- Lead 已在运行实例实测这些数据全部加载成功（dialog 22/starter 35/quest 27/trade 63），说明 L2serial 侧的 codec 已支持，**不得报成缺口**；与上游源码相比文件逐字节相同。

### 6.5 代码引用的 tag（补充核查）：内嵌库 tag 未搬运的后果（[已确认] 数据缺失 / [推断] 功能退化）

| tag | 代码引用 | 资源提供情况 | 影响 |
|---|---|---|---|
| `forge:is_magic` | `L2DamageTypes.MAGIC`（`L2DamageTypes.java:19`），`GeneralAttackListener.java:76` 判定 | **无**；内嵌 danmaku_api jar 只带 `data/neoforge/tags/damage_type/is_magic.json`（命名空间是 `neoforge`，与代码的 `forge` 不匹配）；l2damagetracker jar 的 `data/forge/tags/damage_type/is_magic.json` 未搬运 | MAGIC tag 为空 → l2damagetracker 的“魔法伤害”分支对 danmaku/本模组伤害不生效 |
| `l2damagetracker:material_mux` / `bypass_magic` / `direct` | `L2DamageTypes.java:18/20/21`；`GeneralAttackListener.java:39/52` | **无**（`l2damagetracker-0.4.4.jar` 的 3 个 tag 文件 + 6 个 damage_type 文件未搬运，见 §8） | 伤害分流/绕过逻辑（material、direct、bypassMagic 配置）整体失效 |
| `l2library:tracked_effects` / `l2library:dummy_smithing_template` | `EffectSyncEvents.java:26`、`AbstractSmithingRecipe.java:21` | **无**（l2library 3 个资源未搬运） | 效果同步只剩空 tag 判定；dummy smithing 占位原料为空（该占位配方是否还有使用待确认） |
| `c:*`（PortingLib/Fabric convention） | 例如 `Tags.EntityTypes.BOSSES` | 由 `porting_lib_tags`（323 个）/`fabric-convention-tags`（161 个）提供 | — |
| `#forge:bosses` | 资源 tag 引用（非代码） | 无 | 见 §6.2 |

---

## 7. 声音 / 粒子 / geckolib / patchouli / 世界生成数据覆盖（[已确认]，逐文件 hash 与集合比较）

| 类别 | 上游 merged | 移植版 | 内容差异 | 闭环检查 |
|---|---:|---:|---:|---|
| `sounds.json` | 1（7 个事件） | 1（7 个事件） | 0（字节相同） | 7 事件的 `.ogg` 全部存在，缺失 0 |
| `sounds/*.ogg` | 7 | 7 | 0 | — |
| `particles/*.json` | 13 | 13 | 0 | 13 个注册 id 与文件名一一对应；粒子贴图缺失 0 |
| `geo/*.json` | 18 | 18 | 0 | 18 个可解析；引用的 geo 贴图缺失 0；animations 引用缺失 0 |
| `animations/*.json` | 16 | 16 | 0 | — |
| `patchouli_books`（assets） | 116（58 en_us + 58 zh_cn） | 116 | 0 | 日志实测 `BookContentResourceListenerLoader preloaded 116 jsons`（glasses log:244）；`data/…/patchouli_books/tools_guide/book.json` 1 个 |
| `data/gensokyolegacy/worldgen` | 268 | 268 | 0 | 全局 worldgen 文件 294（另 `youkaisfeasts` 1）：biome 43、configured_feature 86、placed_feature 82、density_function 11、noise 7、noise_settings 1、processor_list 25、structure 11、structure_set 3、template_pool 25 |
| `structures/*.nbt` | 73 | 73 | 0 | — |
| `loot_tables` | 343 | 343 | 0 | — |
| `recipes` / `advancements` | 333 / 367 | 333 / 367 | 仅 `book.json` 各 1 | 见 §3.5 |
| `tags`（gensokyolegacy） | 81 | 81 | 见 §3.2/§6 | — |
| `geo` 相关 (`textures/geo`) | 47 | 47 | 0 | — |

> 子目录计数逐项相等（`advancements 367`、`recipes 333`、`loot_tables 343`、`structures 73`、`worldgen 268`、`tags 81`、`dimension 2`、`dimension_type 2`、`damage_type 3`、`gensokyolegacy_config 9`、`l2library_config 3`、`gensokyolegacy 147` 等），即**数据文件没有少、也没有多**。

---

## 8. 内嵌库资源搬运缺口（对照上游 jar 内嵌 jar 与上游 Forge 依赖 jar）

上游 Forge 运行时 = 模组 jar + `META-INF/jarjar/` 4 个内嵌 jar（danmaku_api 3.0.6、fast_projectile_api 3.1.2、l2damagetracker 0.4.4、TerraBlender 3.0.1.10）+ 独立依赖（l2library 2.5.7 等）。移植版把这些库的**源码** vendored 进 `dev/xkmc/*`，但**资源只搬了 danmaku_api 一个库**：

| 库 | jar 内 assets/data | 移植版已搬 | 缺失 | 缺口清单（代表性） | 影响 |
|---|---:|---:|---:|---|---|
| `danmaku_api-3.0.6` | 247 | **247** | 0 | — | 完整（238 个作为额外文件、9 个覆盖了上游同路径文件，见 §3.2/§3.3） |
| `fast_projectile_api-3.1.2` | 2 | 0 | **2** | `assets/fast_projectile_api/textures/entities/spell_circle.png`、`data/fast_projectile_api/fast_projectile_api_config/spell/test.json` | **已确认缺贴图**：`SpellCircleLayer.java:14`、`YoukaiSpellCircleLayer.java:25` 用该贴图绘制妖怪法术圈 → 运行时显示 missing texture（P2 视觉）；配置 test.json 无影响 |
| `l2damagetracker-0.4.4` | 20 | 6 | **14** | `data/l2damagetracker/damage_type/*` 6 个（`{player,mob}_attack{,-bypass_armor,-bypass_magic,-bypass_armor-bypass_magic}`）、`tags/damage_type/material_mux.json`、`tags/attribute/{negative,percentage}.json`、`tagss`[sic] `data/forge/tags/damage_type/{is_magic,ignore_scaling,direct}.json`、`data/l2damagetracker/l2tabs_config/attribute_entry/l2extra.json`、`assets/l2damagetracker/lang/en_ud.json` | `GeneralAttackListener`/`L2DamageTypes` 的伤害分流、magic/bypass/direct 语义失效（同 §6.5）；en_ud 仅缺一门“海盗英语” |
| `l2library-2.5.7`（上游 Forge 依赖） | 3 | 0 | **3** | `assets/l2library/lang/zh_cn.json`、`data/l2library/tags/items/dummy_smithing_template.json`、`data/l2library/tags/mob_effect/tracked_effects.json` | 中文 UI 退化为英文；`tracked_effects`（`EffectSyncEvents.java:26`）与 dummy smithing 占位 tag 为空（P2/P1） |
| `TerraBlender-forge-3.0.1.10` | 9 | — | — | 不适用 | 移植版用独立 Fabric mod `TerraBlender-fabric-3.0.1.11.jar`（自带资源），非缺口 |
| l2tabs / l2screentracker / l2itemselector / l2serial / l2modularblock | 上游为独立 Forge 依赖 jar（未 jarjar），资源极少 | 移植版按需自建（`assets/l2tabs/lang` 等） | — | — | 以自建/库内资源为准 |

> 结论：内嵌库资源是**移植版资源层唯一成体系的真实缺口**；其中 `fast_projectile_api` 贴图与 `l2damagetracker`/`l2library` 的 tag 文件可直接影响运行语义，其余为 lang/config 卫生问题。

---

## 9. datagen 覆盖风险（[已确认] 现状 + [推断] 恢复后后果）

**现状：datagen 已被显式关闭，且没有可运行入口。**
- `build.gradle` 的 `loom.runs` 只有 `client`（无 `runDatagen`/`data`）；全文件 grep `datagen|DataGen|runDatagen` 无任务定义。
- `src/main/resources/fabric.mod.json` 的 `entrypoints` 只有 `main`/`client`/`rei_client`，无 `fabric-datagen`。
- `GensokyoLegacy.java:278-285`：`gatherData(GatherDataEvent)` 方法体直接 `throw new UnsupportedOperationException("Datagen is not part of this Fabric port")`，注释写明“generated JSON in src/main/resources is the source of truth”。上游的 datagen provider 代码仍在（Registrate/`GLTagGen`/`GLDamageTypes` 等），但没有事件总线接线，Fabric 也不会触发 Forge `GatherDataEvent`。

**若将来接回 datagen（例如为了同步上游新内容），以下文件会被“重新生成”并覆盖手改结果：**

| 类别 | 文件 | 覆盖后形态 | 后果 |
|---|---|---|---|
| item 模型 | **24** 个 §3.4 的文件（anchor_wet、dagger_glove*、doll_glove*、glove_*、koishi_hat、strange_glasses、plate、minamitsu_anchor*、mini_shield、nue_trident、ibuki_gourd、iron_dagger、doll_lance、tower_grass_*） | Forge/NeoForge `separate_transforms` JSON（代码里 `.model(...)` 仍这么生成，如 `GloveHandModel`/`DaggerGloveModel`/`GLItems` 的 hat 分支） | Fabric 无该 loader → 模型加载失败/回退 missing model，**24 个物品图标与手持全坏**（含已修复的 2 个头部饰品） |
| damage tag | 6 个 §3.2 文件 | 重新按代码生成（含本模组 3 个伤害类型的 tag 语义），但会**再次与 danmaku_api 库的同路径文件冲突**（除非同时解决 §3.2 合并策略） | 合并策略不解决则回退；解决则修复 §3.2 |
| danmaku 物品 tag | 3 个 §3.3 文件 | 按 `.tag(DanmakuTagGen.PRESET_SPELL/Bullet.*.tag)` 生成 7 张 spell + 3 个遗留弹幕物品 | 会修复 §3.3（若与库文件冲突已解决） |
| recipe/advancement | `data/gensokyolegacy/{recipes,advancements/recipes}/book.json` | 带 `forge:mod_loaded` 条件 | Forge 条件在 Fabric 无 effect，但 vanilla 会忽略未知字段；风险低 |
| lang | `assets/gensokyolegacy/lang/{en_us,en_ud}.json`（generated 侧） | 重新由 Registrate 生成 | 若含新物品会新增键；两个 head 辅助物品仍无键（除非代码加 `.lang()`） |
| 其余 generated 文件 | 2930 个（2965 − 35） | 与现资源相同 | 无影响 |

**建议**：保持 datagen 关闭；若必须启用，先给 24 个 item 模型加“Fabric 平面化”后处理、给 6+3 个 tag 加合并后处理，并把 `GensokyoLegacy.gatherData` 的 `throw` 替换为受开关控制的 provider 列表。

---

## 10. 遗留缺失 / 永久缺口（held-back、可选模组、Forge-only 惰性数据）

### 10.1 `port/held-back/`（[已确认] 目录清单）

| 子目录 | 文件数 | 内容 | 资源层影响 |
|---|---:|---|---|
| `curios/` | 35 | Curios API 集成（槽位/菜单/渲染器/`GLSlotGen`/`GLClient`） | Curios 无 Fabric 版 → 移植版用 **Trinkets**：自建 `data/trinkets/{entities,tags}` 5 文件补位（槽位 `head/hat`、`head/face`、`chest/back`、`hand/ring`），日志实测 3 帽 + 1 眼镜渲染器注册成功。上游 `data/curios/**` 4 个文件仍留在资源里但**无人读取**（惰性，非缺口） |
| `jei/` | 9 | JEI 插件（上游 Forge） | 移植版改用 REI（`GLReiPlugin`），无数据文件依赖；`GLTagGen` 中 `jei` 相关 lang 键仍在但不显示 |
| `damage-compat/` | 4 | L2DamageTracker/Totem 兼容 | 见 §6.5 / §8（l2damagetracker 数据未搬） |
| `datagen/` | 2 | `GLDatapackProvider`、`GLGLMProvider` | 与 §9 一致：datagen 未接线 |
| `optional-compat/` | 11 | `IrisCompat`、Ars 事件、Jeed 数据生成、多种食物类 | 可选第三方 mod 无 Fabric 版或不需要；**不产生资源缺口**（相关资源本来由对方 mod 提供） |
| `worldgen/` | 1 | `GLBiomeModifierGen` | 上游 `data/gensokyolegacy/forge/biome_modifier/*.json` 2 个文件仍在资源里但 Fabric 不读；由 `GLBiomeSpawns.java:8-36` 用 Fabric `BiomeModifications` 代码补位（**已在日志实测**：`Applied 148 biome modifications to 79 of 88 new biomes`，glasses log:250） |

### 10.2 Forge-only 但**不算**缺口的数据（[已确认] 有消费方或语义等价）

| 文件/目录 | 说明 |
|---|---|
| `data/forge/loot_modifiers/global_loot_modifiers.json`（1） | PortingLib loot 模块消费（`GLClientFabric.java:478` 用 `LootModifierManager`）；`GLMisc`/`PortingLibLootMixin` 有接线 → **有效**，不是缺口 |
| `data/gensokyolegacy/forge/biome_modifier/*.json`（2） | Fabric 不读，但同名功能由 `GLBiomeSpawns` 代码实现并实测生效 → 惰性文件，非缺口 |
| `data/curios/**`（3 + 1） | Curios 不存在 → 惰性；Trinkets 数据已补 |
| `data/minecraft/tags/blocks/*.json`（10）+ `data/minecraft/tags/damage_type/*` 中未冲突的 2 个 | 上游 datagen 复制/覆写的 vanilla tag，内容与上游一致；Fabric 正常读取 |

### 10.3 因第三方模组无 Fabric 版而“永久缺失”的资源

- **文件级：没有**。移植版 jar 的 assets/data 与上游 merged 资源集合只差 2 个预期文件（§2.1）；不存在“上游有、移植版永久拿不到”的资源文件。
- 真正的“永久”只发生在**功能层**：Curios/JEI/Ars/Iris 等 Forge-only 集成被 held-back，其对应资源本就不由本模组提供，因此不构成资源缺口。
- 可选模组 Farmer's Delight / Kaleidoscope 在 Fabric 均有现成版本（`_ref+lib_mods/dependences+optional/fabric+1.20.1/` 有 `farmers-delight-fabric-1.4.3.jar`、`kaleidoscopecookery-1.0.1-fabric+mc1.20.1.jar`），日志中二者已加载（`farmersdelight`、`kaleidoscope_cookery`），因此依赖它们的配方/标签**在开发运行环境是可用**的；`suggests` 里其余（youkaisfeasts/displaydelight/someassemblyrequired）为可选，缺它们只会少联动内容，不报错。

---

## 11. 资源层完成度估计（多口径，[已确认] 计数 / [推断] 百分比）

| 口径 | 指标 | 估计 |
|---|---|---|
| 文件覆盖 | 上游 merged 3993 → 命中 3991（缺 2 为预期替换） | **100%**（可比文件） |
| 字节内容 | 同路径 3991 中 3954 相同 | **99.07%** |
| 模组命名空间模型/贴图/blockstate 闭环 | 父模型/贴图/blockstate→模型 缺失均为 0 | **100%** |
| 语言 | en_us/zh_cn/en_ud 与上游逐键逐值相同，0 缺失 | **100%** |
| JSON 标签引用闭环 | 32 条引用：31 可解析（30 本包 + 1 vanilla）、1 仅 Forge | **96.9%**（1 条 ERROR） |
| 配方数据可用性 | 82/333 条配方因 `forge:dyes/*` 无提供者而静默失效 | **≈75%**（251/333 可用；[推断]，未实测合成） |
| 内嵌库资源搬运 | 需搬 272（danmaku 247 + fast 2 + l2dmg 20 + l2lib 3），已搬 253 | **≈93%** |
| 视觉/展示 | 24 个物品由 3D→平面（2 个头部已补偿，22 个手持 3D 丢失）；1 个法术圈贴图缺失 | 视觉口径 **≈97%** |
| **综合（功能口径，推断）** | 上述加权（文件 20%、内容 20%、闭环 15%、标签/配方 20%、库资源 15%、视觉 10%） | **≈95%** |

> 与 A/D 报告的口径区别：A 看代码、D 看 PortingLib/事件；本报告的 95% 是**资源/数据可用性**口径。若只看“客户端视觉与图标是否齐全”，约 97%；若看“配方/伤害语义是否与 Forge 等价”，约 90–95%。

---

## 12. 待确认 / 未覆盖（诚实边界）

| 项 | 状态 | 说明 |
|---|---|---|
| 82 条 `forge:dyes/*` 配方是否真的不可合成 | **[推断]** | 代码路径已确认（`Ingredient` 缺失 tag 静默为空），未做实际合成/REI 检查；建议下次运行实例里试摆一条（如 `red_cushion`）或在 REI 中看该配方原料格 |
| `#forge:bosses` 修复后的黑名单行为 | **[推断]** | 错误加载[已确认]；修复后末影龙/凋灵“不可被雨伞捕捉”的语义按 Forge 原 tag 恢复（推荐方案 A 内容一致） |
| 22 个物品手持 3D 丢失的视觉影响 | **[推断]** | JSON 层[已确认] 无 separate_transforms、无补偿代码；1080p 实机是否可接受未逐物品截图 |
| fast_projectile_api `spell_circle.png` 缺失的可见程度 | **[推断]** | 代码引用[已确认]；日志未出现 missing texture 警告（该图层仅在妖怪施法时绘制，冒烟未覆盖），实际会出现紫黑格 |
| l2damagetracker / l2library tag 缺失的功能影响 | **[推断]** | 数据缺失[已确认]；`GeneralAttackListener` 等消费者路径已读，但未做伤害数值对比 |
| `rendertype_entity_translucent_emissive ... Sampler2` 着色器警告 | **[待确认]**（Lead 指定记一条） | 两份 log 均有（glasses log:239 / koishi log:239），出现在 atlas 初始化阶段；疑似 geckolib/PortingLib 透光自发光 shader 与 Fabric 渲染管线的 sampler 差异。属渲染层小问题，是否影响妖怪自发光实体外观未验证 |
| `Loaded 14 recipes` 的误读风险 | [已确认] 澄清 | 14 = 配方**类型**数（反编译 `RecipeManager.java:52`），不是配方文件数；333 个配方文件均已加载、0 解析错误 |
| Forge 端 `data/minecraft/tags/blocks/*` 10 个文件是否与 vanilla 重复 | [已确认] 无害 | 内容与上游相同，Fabric 直接读取（覆盖 vanilla 同名 tag） |

---

## 附录 A：关键证据索引（file:line / log:line）

| 结论 | 证据 |
|---|---|
| 缺失 2 文件为预期替换 | `build_index2.py` 输出；`fabric.mod.json` / `gensokyolegacy.accesswidener` 存在 |
| 238 额外文件来自内嵌 danmaku_api jar | `provenance.py`：238/238 与 `danmaku_api-3.0.6+1.20.1.jar` 同路径+同 sha256 |
| 24 个 item 模型改写原因 | `diffs.txt`（24 个文件上游均为 `"loader": "forge:separate_transforms"`，移植版均无该字段） |
| 手套/帽子 datagen 仍生成 3D | `GloveHandModel.java:20-40`、`DaggerGloveModel.java:64`、`GLItems.java:694-707/794-806` |
| 头部饰品补偿 | `GLItems.java:687/798`（helper items）、`HeadItemRenderer.java:22`、`StrangeGlassesRenderer.java:42`、`TouhouHatRenderer.java:54`；log:217/270 |
| 24 个物品平面化实测 | glasses log:266-270 `probe ... quads=0 gui3d=false` |
| 6 个 damage tag 被库覆盖 | `grep` 对比 + 与 danmaku_api jar 逐个 sha256 相同（`tag_closure3.py` 输出 SAME×6） |
| 伤害 tag 语义丢失 | `GLDamageTypes.java:36-42`（上游生成来源）、`DrowningEffect.java:31`（依赖 bypasses cooldown 的注释） |
| `#forge:bosses` ERROR | glasses log:246、koishi log:246；Forge universal jar `data/forge/tags/entity_types/bosses.json`；`porting_lib_tags-3.0.jar` `data/c/tags/entity_types/bosses.json`（同值） |
| `c:<color>_dyes` 与 Forge `forge:dyes/<color>` 同值 | `dye_tags.py` 输出 16/16 equal=True |
| 82 条配方引用 forge:dyes | `grep -roE '"tag"\s*:\s*"(forge:[a-z0-9_/]+)"'`，16 个 tag、82 次 |
| 缺失 tag 在 Ingredient 中静默为空 | `/tmp/mcout/net/minecraft/world/item/crafting/Ingredient.java:167,202-205`；`RecipeManager.java:52` |
| datagen 已禁用 | `GensokyoLegacy.java:278-285`、`build.gradle` loom.runs 仅 client、`fabric.mod.json` 无 datagen entrypoint |
| l2serial forge:nbt/id 非缺口 | `data/gensokyolegacy/gensokyolegacy/{quest,trade}` grep 计数 + Lead 实测 22/35/27/63 加载成功 |
| biome modifier 由代码补位 | `GLBiomeSpawns.java:8-36`；glasses log:250 |
| patchouli 116 条 | glasses log:244 |
| 声音/粒子/geo 闭环 | `assets_misc.py`：UP/PORT 两边 0 missing |

## 附录 B：按目录计数对照（[已确认]，节选）

| 目录 | 上游 | 移植版 | Δ |
|---|---:|---:|---:|
| assets/models | 1149 | 1329 | +180（danmaku_api 180，另 +2 head 计入 gensokyolegacy 1151） |
| assets/textures | 704 | 743 | +39（danmaku_api） |
| assets/lang | 3 | 10 | +7（danmaku_api 3 + l2damagetracker 2 + l2tabs 2） |
| assets/blockstates | 281 | 281 | 0 |
| assets/geo / animations / particles | 18/16/13 | 18/16/13 | 0 |
| assets/patchouli_books | 116 | 116 | 0 |
| assets/sounds(.json) | 7(+1) | 7(+1) | 0 |
| data/gensokyolegacy | 1638 | 1638 | 0 |
| data/minecraft | 32 | 32 | 0 |
| data/danmaku_api | 3 | 19 | +16 |
| data/trinkets | 0 | 5 | +5 |
| data/forge | 1 | 1 | 0 |
| data/curios | 3 | 3 | 0 |
| data/neoforge | 0 | 1 | +1（danmaku_api jar） |
| root 框架文件 | mixins/pack.mcmeta/logo | 同 + 6 个新 mixins/aw/fabric.mod.json | 见 §2.2 |
| **总计** | **3993** | **4249** | **+256**（+258 多出 −2 缺失） |
