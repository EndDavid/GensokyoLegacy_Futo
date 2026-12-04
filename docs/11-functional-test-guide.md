# 11：1.0.8.3 功能测试指南（手动为主）

> 目标：验证移植版 **内容可用、实现完整、不会因缺内容崩溃**。自动化已验证的部分标记 ✅；需要你实际进游戏判断的标 🧪；不确定/仅部分接线的标 ⚠。
> 当前安装版本：`gensokyolegacy-fabric-1.20.1-1.0.8.3-futo.jar`（sha1 `29d1d662…`；包含隙间传送修复）。
> 开发环境配置在 `run/config/l2configs/`；你的正式实例在 `.minecraft/config/l2configs/`。
> 测试前请**备份存档**；不要在主世界上直接测试会 `/kill`、`/setblock` 的步骤。

---

## 0. 测试环境与准备

1. 启动实例，进入标题界面后确认 mod 列表里 `Gensokyo Legacy: Futo` 版本为 **1.0.8.3-futo**。
2. 新建一个测试世界（超平坦/普通均可，开作弊）；或复制一份现有世界。
3. 基础设置：
   ```mcfunction
   /gamemode creative
   /gamerule doDaylightCycle false
   /time set day
   /gamerule doMobSpawning false
   ```
4. 日志位置（出问题必发）：
   - `run/logs/latest.log`
   - `run/crash-reports/crash-*.txt`
   - 截图（F2），路径 `run/screenshots/`
5. 报告模板：
   ```
   版本: 1.0.8.3-futo
   测试项: <下面的编号/名称>
   维度/坐标:
   操作步骤:
   实际结果:
   期望结果:
   日志: latest.log / crash-report 文件名
   ```

---

## 1. 当前状态总览

| 状态 | 含义 |
|---|---|
| ✅ | 已在开发环境自动验证 |
| 🧪 | 实现已接线，需要你手动确认视觉效果/玩法 |
| ⚠ | 已知限制或仅部分实现 |

### 1.1 已自动验证 ✅

- 1.0.8.3 Java 合并、资源导入、`compileJava`、`build`
- 专服启动、客户端启动、专服+客户端 join（`players=1`）
- 旧回归：reach（0/6/3）、Hakkero/Talisman/Doll/Trade 四菜单、Reimu 对话 + 任务选项
- 内容 smoke：4 新角色 + 2 塔实体生成、11 新物品发放、donation box/treasure basket 放置、`TreasureBasketScreen` 打开
- 4 个新角色交互入口：Byakuren/Nazrin/Nitori/Nue 返回 `SUCCESS`
- Treasure Basket 到期收集：`expired=1 slots=[0=1xmystical_thread]`
- 命莲寺在 gensokyo 维度定位并生成（`/locate` 路径）
- REI 分类加载：mod 8 类，REI 共 31 categories / 190 displays
- `PieceBeardifierModifier` 已接入 `Beardifier`；Water Pistol 已注册 Fabric `FluidStorage.ITEM`

### 1.1b 如何进入 `gensokyolegacy:gensokyo`（以及为什么主世界也有这些结构）

模组有两个自定义维度：

| 维度 | 说明 |
|---|---|
| `gensokyolegacy:gap` | 间隙/过渡维度，正常生存要先到这里 |
| `gensokyolegacy:gensokyo` | 幻想乡主维度，包含完整的幻想乡群系与结构 |

**正常生存进入方式（Gap Portal）：**

1. **获得 Gap Portal**
   - 正常生存：完成灵梦任务 `reimu/talisman_materials` → `reimu/ender_materials`，然后与灵梦交易 `gensokyolegacy:reimu/gap_portal`：
     2 紫色羊毛 + 2 末影之眼 + 2 末影珍珠 + 2 哭泣的黑曜石 → 1 `gap_portal`（库存 1，6000 tick 补货）。
   - 测试/创造：`/give @s gensokyolegacy:gap_portal 4`（建议一次给 4 个，流程要两对门）。
2. **主世界 → gap 维度**
   - 把**没有 UUID**的 `gap_portal` 放在主世界（占两格高）。
   - 放置后：地上的门是 ENTRY，手里会出现同一 UUID 的 EXIT 门物品。
   - 用 EXIT 物品右键地上的 ENTRY 门：补全配对，在 `gensokyolegacy:gap` 生成出口门，物品消耗。
   - 走进门 → 到达 gap 维度。
3. **gap 维度 → gensokyo**
   - 在 gap 维度里，**再拿一个新的、没有 UUID 的 gap_portal** 放下。
   - 同样用生成的 EXIT 物品右键这个新 ENTRY 门：因为源维度是 GAP，这次配对会在 `gensokyolegacy:gensokyo` 生成出口门。
   - 走进去 → 到达幻想乡。
4. 右键空手可以取下门（返还带 UUID 的 portal 物品）；破坏/重新配对会清理旧端点。

**调试/作弊快捷方式：**
```mcfunction
/execute in gensokyolegacy:gensokyo run tp @s 0 100 0
```
（`/execute in` 会切换执行维度；如果服务器权限/版本不允许，仍用上面的 Gap Portal 流程。）

**为什么主世界也能找到这些结构？**
- `myouren_temple_barrens` 这个群系同时也注册在 **overworld 的 TerraBlender region** 中，结构集又会按群系 tag 生成，所以主世界也能 `locate` 到命莲寺/小墓园。
- `gensokyolegacy:gensokyo` 是额外的完整幻想乡维度，拥有自己的群系、地形和结构布局；两处都出现是预期行为，不是串维度 bug。
- 想测试“纯幻想乡”版本时，用上面的 gap portal 进维度，再执行：
```mcfunction
/execute in gensokyolegacy:gensokyo run locate structure gensokyolegacy:myouren_temple
```

### 1.1c 隙间传送修复验证（本轮已修）

按下面顺序测试（最新 jar）：
1. 主世界放一个**无 UUID**的 `gap_portal`，用手里生成的 EXIT 物品右键它 → gap 维度出现出口门+黑曜石平台。
2. 走进主世界门：应**站在 gap 平台中央**，不再掉旁边虚空。
3. 在 gap 里用第二个新 `gap_portal` 重复配对 → 生成 gensokyo 出口。
4. 走进 gap 门：应到达 `gensokyolegacy:gensokyo`（而不是原地/旁边）。
5. 同维度两扇门（同一 UUID）应互通；创造模式在 gap 掉虚空会持续掉血，`/kill` 应死亡。

若仍异常，记录：门坐标、目标维度、进入前后维度/坐标、`latest.log`。

### 1.2 需要你手动确认 🧪

#### A. 新世界生成/群系
- [ ] 主世界能正常生成 **magical forest / sakura forest**
- [ ] `gensokyolegacy:gensokyo` 维度能进入，群系颜色/地形正常
- [ ] 命莲寺（myouren_temple）结构外观、内部房间、床、NPC 正常
- [ ] small_graveyard 小墓园生成
- [ ] 结构修复/扫描命令不崩

**命令：**
```mcfunction
/execute in gensokyolegacy:gensokyo run locate structure gensokyolegacy:myouren_temple
/execute in gensokyolegacy:gensokyo run locate structure gensokyolegacy:small_graveyard
/execute in gensokyolegacy:gensokyo run locate biome gensokyolegacy:myouren_temple_barrens
/gensokyo structure scan gensokyolegacy:alice_house 64 first
```

#### B. 4 个新角色
- [ ] `/summon gensokyolegacy:hijiri_byakuren`、`nazrin`、`kawashiro_nitori`、`houjuu_nue` 能生成且模型/动画/碰撞正常
- [ ] 空手右键能打开对话，选项可推进
- [ ] 对话里能进入交易/任务；交易界面能买卖
- [ ] 送礼物/宴会邀请/返回礼物行为正常（按各自角色）

```mcfunction
/summon gensokyolegacy:hijiri_byakuren ~ ~ ~
/summon gensokyolegacy:nazrin ~ ~ ~
/summon gensokyolegacy:kawashiro_nitori ~ ~ ~
/summon gensokyolegacy:houjuu_nue ~ ~ ~
/gensokyo character gensokyolegacy:hijiri_byakuren info @s
/gensokyo character gensokyolegacy:nazrin info @s
```

#### C. 新物品逐项
| 物品 | 命令 | 检查点 |
|---|---|---|
| Devil Scroll | `/give @s gensokyolegacy:devils_scroll` | 三种模式显示/切换、瞄准镜头锁定、落地免伤、击退规则、激光反击 |
| Water Pistol | `/give @s gensokyolegacy:water_pistol` | 右键水源装水；对敌对生物射击应造成约 4 点基础伤害；装水后 tooltip 不应崩溃（已修） |
| Nitori Wrench | `/give @s gensokyolegacy:nitori_wrench` | 右键损坏铁砧修复、修复掉落装备 |
| Gift Box | `/give @s gensokyolegacy:gift_box` | 右键打开、随机礼物 |
| Treasure Tower | `/give @s gensokyolegacy:treasure_tower` | 先充能：右键地藏消耗经验，或 `/give @s gensokyolegacy:treasure_tower{spiritual_power:1000}`；再对矿石+宝石使用 |
| Mystical Thread | `/give @s gensokyolegacy:mystical_thread` | 修复 doll（`/give @s gensokyolegacy:doll` 后操作） |
| Interior Wand / Structure Mirror | `/give @s gensokyolegacy:interior_wand` / `structure_mirror_stick` | 调试模式轮盘、结构轮廓、选中/保存 |
| UFO ×3 | `/give @s gensokyolegacy:blue_ufo` / `red_ufo` / `green_ufo` | 三种颜色模型、骑乘/攻击行为 |

#### D. 新方块/装饰/功能方块
```mcfunction
/give @s gensokyolegacy:myouren_donation_box
/give @s gensokyolegacy:treasure_basket
/give @s gensokyolegacy:myouren_flag
/give @s gensokyolegacy:flagpole
/give @s gensokyolegacy:censer
/give @s gensokyolegacy:paper_lantern
/give @s gensokyolegacy:scroll_empty
/give @s gensokyolegacy:red_spider_lily
```
- [ ] 6 张新床（byakuren/ichirin/kyouko/nazrin/nue/shou）放置/朝向/睡觉正常
- [ ] scroll 系列、绿色卷轴堆、灯笼、旗、香炉模型与交互正常
- [ ] **Donation Box**：在命莲寺/结构内投币（丢出 `gensokyolegacy:coin` 到箱子上方），8 枚后获得效果；不在结构内应拒绝
- [ ] **Treasure Basket**：范围物品到期进篮子；打开界面取放；破坏篮子内容物掉落

Treasure Basket 快速测试：
```mcfunction
/setblock ~ ~ ~ gensokyolegacy:treasure_basket
/summon minecraft:item ~ ~1 ~ {Item:{id:"minecraft:stone",Count:1b},Age:5990b,NoGravity:1b}
```
等待 1-2 秒，右键篮子，`stone` 应出现在 54 格界面中。

#### E. 新效果/粒子/系统
- [ ] Hakurei Bless：获得 `gensokyolegacy:hakurei_bless` 后亡灵/妖怪伤害降低；`/effect give @s gensokyolegacy:hakurei_bless 60 0`
- [ ] 黑烟粒子（Stray Doll 盾破/相关动画）可见
- [ ] Treasure Tower/Missing Tower 管理：`/gensokyo treasure_tower stats`、`/gensokyo missing_tower list`
- [ ] Missing Tower 跟随/落地/拾取/任务流程
- [ ] `/gensokyo party ...` 宴会流程未回归项

#### F. REI
- [ ] 打开 REI，能看到 `Quest Rewards`、`Treasure Tower` 两个新分类
- [ ] 分类中条目能显示物品/任务/矿石配方，点击不崩

#### G. FCAP 配置
- [ ] 开发环境 `run/config/l2configs/gensokyolegacy-server.toml`、正式实例 `.minecraft/config/l2configs/gensokyolegacy-server.toml` 中出现 4 个新键：
  - `blocks.treasureBasketRadius`
  - `blocks.treasureBasketExpirySpeed`
  - `blocks.donationEffectDuration`
  - `blocks.donationRegenDuration`
- 若没有：删除该配置文件后重启，让 FCAP 重新生成；再确认数值生效（改半径/时效后行为变化）。

#### H. 回归（每次改代码后都建议跑）
- [ ] 眼镜/帽子显示（`-Pglglassestest` 已自动；手动看头部）
- [ ] Hakkero/Talisman/Doll/Trade 四菜单（已自动）
- [ ] Reimu 对话/任务（已自动）
- [ ] Reach（攻击距离不翻倍，已自动）
- [ ] 24 个 `forge:separate_transforms` 模型（物品图标 3D 正确，已自动脚本）
- [ ] 专服 + 客户端 join（已自动；手动再进一次看新内容同步）

---

## 2. 手动测试优先级（建议顺序）

1. **启动/进入世界** → 确认版本与无崩溃
2. **gensokyo 维度 + 命莲寺** → 结构、床、NPC
3. **4 新角色** → 对话/交易/任务
4. **Treasure Basket / Donation Box** → 新系统
5. **Devil Scroll / Water Pistol / Nitori Wrench** → 物品功能
6. **其余装饰方块 + REI + FCAP**
7. **旧存档升级测试**（复制旧 0.7.2 存档进入，确认旧物品 `ufo`/`dowser_left/right` 缺失不崩）

---

## 3. 已知限制 / 不需要报 bug 的项

- 上游 JEI 分类在 Fabric 版用 **REI** 对应实现，内容页布局不同是预期。
- Curios 在 Fabric 版用 **Trinkets**，饰品槽通过 Trinkets 提供。
- Youkai's Feasts / Display Delight / Some Assembly Required 等可选食物兼容：**没有 Fabric 构建，已按设计暂缓**（FD/Kaleidoscope 兼容已接）。
- `/place structure` 对 `multi_spread` 结构在任意坐标失败是**设计行为**；请用 `locate` 测试。
- 旧 `ufo`、`dowser_left/right` 已被上游 1.0.8.3 移除，旧存档里对应物品失效属于上游行为。
- 若客户端出现 “Missing model/texture” 但无崩溃，记录具体物品/方块名；这属于资源缺口，需要修。

---

## 4. 反馈方式

把第 0 节日志 + 截图 + 按第 0 节模板填写的内容发我。对不确定项（尤其 Devil Scroll 模式、Treasure Tower 施法、Donation Box 投币、Missing Tower 流程）请直接描述实际表现，我按你的实测继续修。
