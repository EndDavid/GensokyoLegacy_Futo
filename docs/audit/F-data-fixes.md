# F. 数据/资源缺口修复报告（task-6：forge 标签迁移 + damage tag 合并 + 内嵌库资源 + FCAP 打包）

> 执行者：data-packaging（teammate）｜时间：2026-11-30（Asia/Shanghai）
> 基线依据：`docs/audit/B-data-gap.md`（§3.2/§3.3/§6/§8）、`docs/07-progress-20261130.md` §2、用户已批准 **Q4=A**（改 `c:` 标签，不保留 `forge:` 命名空间转发）。
> 约束遵守：**未运行 gradle、未联网**；只改 `src/main/resources/**`、`build.gradle`（另新建 `libs-maven/gl/embedded/forgeconfigapiport/8.0.3/**` 作为本地打包输入）；**未改任何 Java 源码**。
> 中间脚本与解包产物在 `%TEMP%\glfix`（bash 下 `/tmp/glfix`）；源 jar 解包自 `_ref+lib_mods/gensokyolegacy-1.0.7.2-1.20.1.jar` 的 `META-INF/jarjar/` 与 `_ref+lib_mods/dependences+optional/forge+1.20.1/[1.20.1]l2library-2.5.7.jar`（全部本地文件）。
> 编译/打包验证由 Lead 执行（`./gradlew build`）；本报告 §8 给出可在编译前独立运行的校验命令与实测输出。

---

## 0. 一页结论（数字）

| # | 项 | 结果 |
|---|---|---|
| 1 | `forge:dyes/<color>` → `c:<color>_dyes` | **82/82 条配方**，16 色全覆盖；剩余 `forge:dyes` 引用 **0** |
| 2 | `#forge:bosses` → `#c:bosses` | **1/1** 文件（`umbrella_capture_blacklist.json`）；剩余 **0**；`c:bosses` 已核对 = `ender_dragon + wither`，与 Forge 原 tag 同值 |
| 3 | 6 个 `minecraft/tags/damage_type` 合并 | 6/6，补回 9 个 `gensokyolegacy:*` 值；**额外**并入 l2damagetracker jar 的 16 个冲突值（见 §4.2） |
| 4 | 3 个 `danmaku_api/tags/items` 合并 | 3/3，补回 10 个 `gensokyolegacy:*` 值 |
| 5 | 内嵌库资源补齐 | 新增 **20** 个文件 + 覆盖 **2** 个 lang（fast_projectile_api 2、l2damagetracker 16、l2library 3）；21/21 与来源 jar 内条目 **sha256 逐字节相同** |
| 6 | 2 个 head 辅助物品 lang | 3 个语言文件各 +2 键（en_us/en_ud 1600、zh_cn 1626） |
| 7 | FCAP 打包 | `include files(...)` 在 Loom 1.15.5 下不可靠（§7.2），改用 **`libs-maven` 的 `gl.embedded:forgeconfigapiport:8.0.3` 坐标 + `include`**；`fabric.mod.json` depends 已加 `"forgeconfigapiport": ">=8"` |
| 8 | JSON 合法性 | 资源内 **3442** 个 `.json` 全部可解析，**0 非法、0 重复键** |
| 9 | 遗留来源缺失 | **无**（l2library 三项均在本机 Forge 依赖 jar 中找到来源） |

改动规模：**修改 97 个文件**（82 配方 + 1 实体 tag + 6 damage tag + 3 danmaku tag + 3 lang + `fabric.mod.json` + `build.gradle`）＋ **新增 22 个文件**（20 资源 + 2 个本地 maven 打包输入）。**未 touch Java**。

---

## 1. `forge:` 标签迁移（Q4=A）

### 1.1 命名空间映射（先核对提供者 jar）

| 旧引用 | 新引用 | 提供者 | 核对方式 |
|---|---|---|---|
| `forge:dyes/<color>` | `c:<color>_dyes` | `libs-maven/gl/embedded/porting_lib_tags/3.0/porting_lib_tags-3.0.jar`（已由 `port/embedded-repo.txt` → `include` 内嵌进主 jar） | 解包 `data/c/tags/items/*_dyes.json`，**16/16 文件存在**，每色 `values = ["minecraft:<color>_dye"]`，与 Forge universal jar 的 `data/forge/tags/items/dyes/<color>.json` 同值（B 报告已逐色比对） |
| `#forge:bosses` | `#c:bosses` | 同上 jar `data/c/tags/entity_types/bosses.json` | 内容实测 `{"replace": false, "values": ["minecraft:ender_dragon", "minecraft:wither"]}`，与 Forge 原 tag 完全一致 |

> 选择 `c:` 而非补 `data/forge/**` 转发：用户已批准 Q4=A；且移植版 `GLTagGen.java:212` 本来就使用 PortingLib 的 `c:bosses` 常量，改 JSON 后与代码意图一致。

### 1.2 改动文件

| 类别 | 文件数 | 明细 |
|---|---:|---|
| 配方（item tag 原料） | **82** | `data/gensokyolegacy/recipes/*.json`；按色：white/blue 各 6，其余 14 色各 5 |
| 实体 tag 引用 | **1** | `data/gensokyolegacy/tags/entity_types/umbrella_capture_blacklist.json` |

- 改法：仅替换 tag 字符串，其余字节不动（配方 JSON 结构与键序完全保留），逐文件 `json.loads` 通过。
- 未改动 `data/gensokyolegacy/gensokyolegacy/{quest,trade}` 里的 `forge:nbt`/`forge:id`（B 报告 §6.4 已确认是字段名不是 tag）；未动 2 个 `forge:add_spawns`（`data/gensokyolegacy/forge/biome_modifier/*` 惰性 Forge 文件，Fabric 不读，见 B §10.2）。

---

## 2. 6 个 `data/minecraft/tags/damage_type/*` 合并（B §3.2 语义回退）

上游 generated（`_src201/GensokyoLegacy-backport/src/generated/resources/data/minecraft/tags/damage_type/*`）的 values 与移植版现有文件（= 内嵌 `danmaku_api` jar 原文件）**取并集**，保留库条目在前、上游条目按上游顺序追加；`is_drowning`/`wither_immune_to` 两个文件本来就正确（未被库覆盖），未改。

| 文件 | 改前 values | 改后 values | 补回的本模组值 |
|---|---:|---:|---|
| `bypasses_armor.json` | 2 | 7 | `gensokyolegacy:drowning`（+ 4 个 l2damagetracker，见 §4.2） |
| `bypasses_cooldown.json` | 2 | 3 | `gensokyolegacy:drowning` |
| `bypasses_effects.json` | 1 | 7 | `gensokyolegacy:koishi_attack`、`gensokyolegacy:rumia_attack`（+ 4 个 l2damagetracker） |
| `bypasses_enchantments.json` | 1 | 7 | 同上 |
| `bypasses_resistance.json` | 1 | 7 | 同上 |
| `no_impact.json` | 2 | 3 | `gensokyolegacy:drowning` |

- 代码依据（`src/main/java/.../init/data/GLDamageTypes.java:36-43`，与上游一致）：`KOISHI/RUMIA` → `L2DamageTypes.BYPASS_MAGIC`（= `bypasses_effects/enchantments/resistance`），`DROWNING` → `BYPASSES_ARMOR / IS_DROWNING / NO_IMPACT / WITHER_IMMUNE_TO / BYPASSES_COOLDOWN`。因此 6 个文件该补的 id 与上表一致。
- 合并后 `bypasses_cooldown` 与 `no_impact` 同时含 danmaku 库值（2）+ drowning，符合 Forge 运行时“多数据源同名 tag 合并”语义。

## 3. 3 个 `data/danmaku_api/tags/items/*` 合并（B §3.3）

| 文件 | 改前 | 改后 | 补回的条目 |
|---|---:|---:|---|
| `preset_spell.json` | 0 | 7 | `spell_{reimu,marisa,sanae,yukari_butterfly,yukari_laser,mystia,sakuya}` |
| `danmaku/butterfly.json` | 16 | 18 | `pink_butterfly_danmaku`、`blue_butterfly_danmaku` |
| `danmaku/star.json` | 16 | 17 | `star_danmaku` |

- 这 3 个物品在移植版仍注册（`GLItems.java:215/220/226`），资源补回后其弹幕 tag 归属恢复；`data/gensokyolegacy/tags/items/spell_card.json`（玩家可见分类，7 张）未动。

---

## 4. 内嵌库资源补齐（禁止联网，全部来自本地 jar）

### 4.1 逐库清单

| 库 | 新增 | 覆盖 | 来源（本地） | 说明 |
|---|---:|---:|---|---|
| `fast_projectile_api-3.1.2+1.20.1.jar` | **2** | 0 | 上游成品 jar `META-INF/jarjar/` | `assets/fast_projectile_api/textures/entities/spell_circle.png`（`SpellCircleLayer`/`YoukaiSpellCircleLayer` 引用，修复 missing texture）；`data/fast_projectile_api/fast_projectile_api_config/spell/test.json` |
| `l2damagetracker-0.4.4.jar` | **14** | **2** | 上游成品 jar `META-INF/jarjar/` | 见 §4.2；覆盖 2 个 = `assets/l2damagetracker/lang/{en_us,zh_cn}.json` |
| `l2library-2.5.7.jar` | **3** | 0 | `_ref+lib_mods/dependences+optional/forge+1.20.1/[1.20.1]l2library-2.5.7.jar`（另有 `_src201/GensokyoLegacy-backport/libs/l2library-2.5.7{.jar,-sources.jar}` 同源） | `assets/l2library/lang/zh_cn.json`、`data/l2library/tags/items/dummy_smithing_template.json`（`["minecraft:paper"]`）、`data/l2library/tags/mob_effect/tracked_effects.json`（空 tag，与上游 jar 一致） |
| **合计** | **20** | **2** | — | 21 个来源文件 sha256 与 jar 内条目逐字节相同 |

l2damagetracker 14 项明细：6 个 `data/l2damagetracker/damage_type/{player,mob}_attack{,-bypass_armor,-bypass_magic,-bypass_armor-bypass_magic}.json`、`data/l2damagetracker/tags/damage_type/material_mux.json`、`data/l2damagetracker/tags/attribute/{negative,percentage}.json`、`data/forge/tags/damage_type/{is_magic,ignore_scaling,direct}.json`、`data/l2damagetracker/l2tabs_config/attribute_entry/l2extra.json`、`assets/l2damagetracker/lang/en_ud.json`。

### 4.2 与 B 报告清单的差异（以实际 jar 内容为准）

1. **l2damagetracker jar 实际有 18 个 assets/data 条目，不是 20/缺 14**：除 B 报告列的 14 项外，还有 2 个已存在的 lang（`en_us`/`zh_cn`）与 **4 个 `data/minecraft/tags/damage_type/*`**（`bypasses_{armor,effects,enchantments,resistance}`）。
2. **4 个 minecraft 同路径文件不覆盖、改为合并**（理由与 §2 完全相同：Forge 运行时 4 个 jar 各自是独立数据源、同名 tag 自动并集；Fabric 单资源包必须合并）：
   - 4 个文件各追加 4 个 `l2damagetracker:*` 值（共 16 个），与 `danmaku_api` + `gensokyolegacy` 值共存。
   - 这样 `l2damagetracker` 的 wrapper 伤害类型（`{player,mob}_attack-bypass_armor/-bypass_magic/...`）恢复 B §6.5 描述的伤害分流语义。
3. **2 个 lang 覆盖而非跳过**：上游 jar 的 `assets/l2damagetracker/lang/{en_us,zh_cn}.json` 含移植版自建文件缺少的 `l2damagetracker.tooltip.tool.immune` 键（`L2DTLangData.ARMOR_IMMUNE` / `AttrTooltip` 使用），且译名与上游一致，故以上游 jar 为准覆盖。
4. **`l2damagetracker:bypass_magic` 无数据文件不是缺口**：上游 0.4.4 jar 与 gensokyolegacy generated 均无该 tag 文件（Forge 端也为空；该常量在移植版仅用于已禁用的 datagen 路径）。不编造。
5. **桥接文件（1 个，新增）**：移植版 `src/main/java/dev/xkmc/l2damagetracker/init/data/L2DamageTypes.java:19` 把上游的 `forge:direct` 改名为 `l2damagetracker:direct`，而上游 jar 只提供 `data/forge/tags/damage_type/direct.json`。为让 `GeneralAttackListener.setupProfile` 的 `source.is(DIRECT)` 分支在 Fabric 端仍可生效，额外复制同内容到 `data/l2damagetracker/tags/damage_type/direct.json`（与 `data/forge/tags/damage_type/direct.json` 字节相同）。**属资源侧桥接，未改 Java**；若 Lead 后续把 `L2DamageTypes.DIRECT` 改回 `forge:direct`（代码侧），此文件可删。
6. `data/forge/tags/damage_type/is_magic.json` 中 `{"id": "#irons_spellbooks:...", "required": false}` 一类“可选条目”：已确认 vanilla 1.20.1 `TagEntry.CODEC`（`/tmp/mcout/net/minecraft/tags/TagEntry.java`）原生支持 `id/required`，未安装的联动 mod tag 会被跳过、不报错，故原样搬运。

### 4.3 l2library 来源结论

**找到来源，无“缺失来源”项**：`_ref+lib_mods/dependences+optional/forge+1.20.1/[1.20.1]l2library-2.5.7.jar` 内即含这 3 个资源（为上游 Forge 独立依赖、非 jarjar，故上游成品 jar 内没有）；与 `_l2src/l2library-2.5.7` 源码目录同源。3 个文件已按原字节复制。

---

## 5. 2 个辅助 head 物品 lang（B §4 P2）

| 文件 | 新增键 | 值 |
|---|---|---|
| `assets/gensokyolegacy/lang/en_us.json` | `item.gensokyolegacy.koishi_hat_head` / `item.gensokyolegacy.strange_glasses_head` | `Koishi Hat (Head)` / `Strange Glasses (Head)` |
| `assets/gensokyolegacy/lang/zh_cn.json` | 同上 | `帽子先生（头部）` / `奇怪的眼镜（头部）` |
| `assets/gensokyolegacy/lang/en_ud.json` | 同上 | 按任务要求复制 en_us 键值 |

- 插入位置紧随各自基础物品键（`item.gensokyolegacy.koishi_hat` / `...strange_glasses`），只增 2 键、未改任何既有键；键数 en_us/en_ud 1598→1600、zh_cn 1624→1626。

---

## 6. FCAP 打包（ForgeConfigAPIPort）

### 6.1 采用方案（任务允许的备选方案 B）

`libs-maven` 本地仓库新增模块坐标，并在 `build.gradle` 用 `modImplementation` + `include`：

```
libs-maven/gl/embedded/forgeconfigapiport/8.0.3/forgeconfigapiport-8.0.3.jar   （= libs/ForgeConfigAPIPort-v8.0.3-1.20.1-Fabric(1).jar，sha256 337a8f6c…）
libs-maven/gl/embedded/forgeconfigapiport/8.0.3/forgeconfigapiport-8.0.3.pom   （与既有 gl.embedded 模块相同的极简 pom）
```

```groovy
modImplementation "gl.embedded:forgeconfigapiport:8.0.3"
include "gl.embedded:forgeconfigapiport:8.0.3"
```

### 6.2 为什么不用 `include files(...)`

反编译本机 Loom 1.15.5（`~/.gradle/caches/.../fabric-loom-1.15.5.jar`）核对：`RemapJarTask` 的嵌套来源是 `includeInternal` 配置，`processIncludeJars` 由 `NestableJarGenerationTask.from(Configuration)` 驱动，该方法用 `incoming.artifactView(...).getArtifacts()`（`ResolvedArtifactResult`）构造 jar 元数据；元数据只认 `ModuleComponentIdentifier` 或 variant capability，文件依赖（`files(...)`）两者都没有 → 要么不进入 artifact 视图、要么在 `Objects.requireNonNull(metadata)` 处 `RuntimeException`。任务已预授权此情形改用 `libs-maven` 的 `gl.embedded` 坐标 include，故采用该可行方案（与既有 37 个内嵌模块——36 个 PortingLib 模块 + reach-entity-attributes——完全相同的模式，`build/processIncludeJars` 已验证输出与源 jar 字节一致）。

### 6.3 `fabric.mod.json`

`depends` 增加 `"forgeconfigapiport": ">=8"`（内嵌的 8.0.3 满足；开发环境 `modImplementation` 也满足）。FCAP 自身 `fabric.mod.json` 要求 `fabricloader >=0.14.21`、`fabric-api >=0.83.0`、`minecraft 1.20.1`、`java >=17`，均在主 mod 的声明范围内。

### 6.4 Lead 构建后请验证

```bash
cd GensokyoLegacy_Futo
./gradlew build
unzip -l build/libs/gensokyolegacy-fabric-1.20.1-futo-1.0.7.2-futo.1.jar | grep -E "META-INF/jars/forgeconfigapiport"
# 期望：META-INF/jars/forgeconfigapiport-8.0.3.jar 出现一次（与 37 个 porting_lib_* 同级）
```

> 若 Lead 更希望 FCAP 由玩家单独安装（不内嵌），回退方式：删掉 `include "gl.embedded:forgeconfigapiport:8.0.3"` 与 2 个 libs-maven 文件，`modImplementation` 恢复 `files("libs/ForgeConfigAPIPort-...jar")`，仅保留 `fabric.mod.json` 的 depends。本报告建议保留内嵌。

---

## 7. 校验命令与实测输出

| 校验 | 命令（在 `GensokyoLegacy_Futo/` 下） | 实测输出 |
|---|---|---|
| JSON 合法性 + 重复键 | `python verify.py`（脚本见 `/tmp/glfix/verify.py`：遍历 `src/main/resources`，`json.load` 全部 `.json`，`object_pairs_hook` 查重键） | `json files: 3442 invalid: 0 duplicate-key files: []` |
| `forge:dyes` 剩余 | `grep -rl "forge:dyes" src/main/resources \| wc -l` | `0` |
| `#forge:bosses` 剩余 | `grep -rl "#forge:bosses" src/main/resources \| wc -l` | `0` |
| 新 `c:` 染料引用 | `grep -roh '"c:[a-z_]*_dyes"' src/main/resources/data/gensokyolegacy/recipes \| sort \| uniq -c` | 16 色共 **82** 次（white/blue 各 6，其余各 5） |
| `c:` 提供者核对 | 解包 `libs-maven/gl/embedded/porting_lib_tags/3.0/porting_lib_tags-3.0.jar` 的 `data/c/tags/items/*_dyes.json` | `16/16` 存在且 `values=[minecraft:<color>_dye]` |
| `c:bosses` 内容 | `cat …/data/c/tags/entity_types/bosses.json` | `ender_dragon`、`wither` |
| 搬运来源字节一致 | `python provenance_check.py`（把 21 个文件与来源 jar 内条目比 sha256） | `byte-identical to source jar: 21 mismatch: []` |
| 搬运文件存在 | `verify.py` §new lib resources | 20 个新文件全部 OK（含 `spell_circle.png` 2906B） |
| damage tag 内容 | `cat src/main/resources/data/minecraft/tags/damage_type/{bypasses_armor,bypasses_effects,…}.json` | 见 §2/§4.2 表（各文件 values 数 7/7/7/3/3） |
| danmaku item tag | `cat src/main/resources/data/danmaku_api/tags/items/{preset_spell,danmaku/butterfly,danmaku/star}.json` | 7 / 18 / 17 条，`gensokyolegacy:*` 分别 7/2/1 |
| lang 键 | `python -c "import json;…"` 读 3 个语言文件 | en_us 1600、zh_cn 1626、en_ud 1600，两键均在 |
| build.gradle / fabric.mod.json | `grep -n "forgeconfigapiport" build.gradle src/main/resources/fabric.mod.json` | 命中 2 行（modImplementation/include）与 1 个 depends 键 |

---

## 8. 遗留 / 风险 / 交 Lead 的事项

| # | 项 | 状态 |
|---|---|---|
| 1 | 编译与打包验证 | 未执行（按分工由 Lead 跑 `./gradlew build`）；本次只保证 JSON/资源层合法。**重点看 `build` 是否接受 `include "gl.embedded:forgeconfigapiport:8.0.3"` 与新增 depends 键** |
| 2 | 内嵌 FCAP 与玩家已装 FCAP 的重复 mod id | [推断] Fabric Loader 会按版本择一（同为 8.0.3 时告警而非崩溃）；若 Lead 在运行实例观察到冲突，按 §6.4 回退说明改为“仅 depends 不内嵌” |
| 3 | 代码侧 `L2DamageTypes.DIRECT = l2damagetracker:direct`（上游为 `forge:direct`） | 资源侧已用 `data/l2damagetracker/tags/damage_type/direct.json` 桥接；建议代码侧统一回 `forge:direct` 后删桥接文件（本次不改 Java） |
| 4 | `l2damagetracker:bypass_magic` tag 无数据 | 上游也为空，**不是**本次引入的缺口；如需 datagen 语义恢复需另立代码任务 |
| 5 | 运行时验证（本报告无法覆盖） | 建议 Lead 在客户端/服务器日志确认：① `Couldn't load tag gensokyolegacy:umbrella_capture_blacklist` 消失；② 无 `Couldn't load tag` 对新增 `forge:`/`l2damagetracker:` tag 的报错（`is_magic` 的可选条目不应报错）；③ 一条 `c:red_dyes` 配方（如 `red_cushion`）在 REI/合成台可匹配 |
| 6 | 82 条配方“真实可合成”验证 | B 报告标为 [推断]；建议 Lead 运行实例抽测 1–2 条（本报告只做到 tag 引用与提供者闭环） |

---

## 9. 文件变更清单（汇总）

| 操作 | 数量 | 路径 |
|---|---:|---|
| 修改 | 82 | `src/main/resources/data/gensokyolegacy/recipes/*.json`（`forge:dyes/<c>` → `c:<c>_dyes`） |
| 修改 | 1 | `src/main/resources/data/gensokyolegacy/tags/entity_types/umbrella_capture_blacklist.json` |
| 修改 | 6 | `src/main/resources/data/minecraft/tags/damage_type/{bypasses_armor,bypasses_cooldown,bypasses_effects,bypasses_enchantments,bypasses_resistance,no_impact}.json` |
| 修改 | 3 | `src/main/resources/data/danmaku_api/tags/items/{preset_spell,danmaku/butterfly,danmaku/star}.json` |
| 修改 | 3 | `src/main/resources/assets/gensokyolegacy/lang/{en_us,zh_cn,en_ud}.json` |
| 修改 | 1 | `src/main/resources/fabric.mod.json`（depends + `forgeconfigapiport`） |
| 修改 | 1 | `build.gradle`（FCAP → `gl.embedded:forgeconfigapiport:8.0.3` + `include`） |
| 新增 | 2 | `src/main/resources/assets/fast_projectile_api/**`、`data/fast_projectile_api/**` |
| 新增 | 14 | `src/main/resources/data/l2damagetracker/**`（6 damage_type、material_mux、attribute/{negative,percentage}、l2extra、l2tabs_config）+ `data/forge/tags/damage_type/{is_magic,ignore_scaling,direct}` + `assets/l2damagetracker/lang/en_ud.json` |
| 覆盖 | 2 | `src/main/resources/assets/l2damagetracker/lang/{en_us,zh_cn}.json` |
| 新增 | 1 | `src/main/resources/data/l2damagetracker/tags/damage_type/direct.json`（§4.2 桥接） |
| 新增 | 3 | `src/main/resources/assets/l2library/lang/zh_cn.json`、`data/l2library/tags/{items/dummy_smithing_template,mob_effect/tracked_effects}.json` |
| 新增 | 2 | `libs-maven/gl/embedded/forgeconfigapiport/8.0.3/{forgeconfigapiport-8.0.3.jar,.pom}` |
| 新增 | 1 | 本报告 `docs/audit/F-data-fixes.md` |

> 复现说明：全部解包/校验脚本在 `%TEMP%\glfix`：`fix_dyes.py`（§1）、`merge_tags.py`（§2/§3）、`copy_libs.py`+`merge_l2dmg_mctags.py`（§4）、`add_head_lang.py`（§5）、`verify.py`（§7）、`provenance_check.py`（§7）。未联网、未跑 gradle。
