# 剩余未移植内容的实现方案（可行性优先）

> 日期：2026-11-30 深夜｜基线：`docs/07-progress-20261130.md` §8（P0/P1 已收口，综合 ≈93–95%）
> 本文只分析**还没做/没验证**的项，逐项回答三件事：**怎么做**、**凭什么保证做得出来**（本地可核对的 API/参考实现/先例）、**怎么验收**。
> 原则：优先选"有本地参考实现或已存在同类代码"的路线；无法保证的项明确标注"做不了/需要第三方"，不写成待办糊弄。
> 证据都在本机：`_src201`（上游源码）、`_ref+lib_mods/`（依赖 jar，含 **iris/sodium Fabric jar**）、`libs/`（PortingLib/FCAP）、gradle caches（Fabric API 源/类）、本机 Forge 47.4.10 与 MC 1.20.1 合并 jar（反编译核对）。

---

## 0. 总表

| # | 项 | 能否保证实现 | 实现路线 | 工作量 | 优先级 |
|---|---|---|---|---|---|
| A | **24 个 `separate_transforms` 模型（22 个物品手持 3D + 眼镜/帽子简化）** | ✅ **保证**：Fabric 有现成 model-loading API，vanilla `ItemRenderer.render` 有单点可换模型，24 个 JSON 全在本地 | 自写 `forge:separate_transforms` 等价 loader（PreparableModelLoadingPlugin + 自定义 UnbakedModel/BakedModel）+ `ItemRenderer` `@ModifyVariable` 换模型 + 恢复 24 个上游 JSON | **1.5–2 天** | P1（最大剩余项） |
| B | **lava-swim（Forge `canSwimInFluidType` 语义）** | ✅ 可做（**行为级**，非 Forge 流体 API 全量）：Forge 补丁点已全部反编译定位，可在 2 个 mixin 内复刻"岩浆里能游/游泳姿态/上浮"；需先定验收规格 | `EntityMixin`+`LocalPlayerMixin`+`LivingEntityMixin` 的 lava 专用分支（`isInLava()`+效果判定），不移植 Forge 通用流体高度系统 | **1–1.5 天** | P2 |
| C | **Iris shadow-pass 检测** | ✅ **保证**：上游 `IrisCompat` 就躺在 `port/held-back/optional-compat/`，Iris Fabric 1.7.6 jar 本地有，`ShadowRenderer.ACTIVE` 字段 javap 已核实 | 恢复 held-back 类（`ModList.isLoaded("iris")` shim 已有）→ `EntityRenderPass.isMainPass() = !IrisCompat.isShadowPass()`；`modCompileOnly` 本地 iris jar | **0.25 天** | P2 |
| D | **27 条 `No data fixer registered` 日志噪音** | ✅ **保证**：Forge 补丁就是"把 ERROR 降成 DEBUG"，已反编译对照（Forge `Util` line 236 vs vanilla line 37） | `@Redirect` `Util#doFetchChoiceType` 里那一次 `Logger.error` → `debug` | **0.1 天** | P3 |
| E | **C6 `ICondition` 求值** | ⚠️ 当前**不是缺口**：上游全部 815 个带 `conditions` 的文件里只有 **1 个配方**（`recipes/book.json`，条件=patchouli 已装=恒真）；移植版已去条件，等价 | 如未来要通用支持：`RecipeManager` mixin 过滤 `conditions` 字段（我们有完整 ICondition 族）| 0（通用支持再加 0.5–1 天） | P3 |
| F | **C7 `ModelData` 消费者** | ❌ **不需要**：上游源码 0 处使用（`grep ModelData` 只命中 GeckoLib 的 `EntityModelData`，不是 Forge `ModelData`） | — | 0 | 不立项 |
| G | **宴会第三方菜肴（YSF/Display Delight/Some Assembly）+ Ars/Iron's 联动** | ❌ **当前不可实现**：本地没有这些模组的 Fabric 1.20.1 构建（`_ref+lib_mods/dependences+optional/fabric+1.20.1/` 只有 FD/KC/REI/Iris/Sodium 等；Forge 侧也只有 patchouli/l2library/curios/geckolib） | 仅为"等第三方出 Fabric 版"的挂起项；FD/KC 两类已移植 | 0（外部依赖） | 挂起 |
| H | **端到端验证：B8 菜单、专服+真实客户端、客户端 6 事件的逐项玩法** | ✅ **保证**：仓库已有 20+ 个 `-Pgl*` dev harness 先例，检测/断言模式成熟 | 新增 4 个 harness（`glmenu`/`gljoin`/`glevent`/`glmodel3d`），见 §3 | **1–1.5 天** | P1（发布前必做） |
| I | **P2 卫生：测试脚手架隔离、DIRECT 命名空间统一** | ✅ 保证：纯重构 | 见 §4 | **0.5 天** | P3 |

> 结论：**A 是唯一"大项"且路线确定**；C/D 是低成本高确定性；B 可做但要先定行为验收规格；F 直接取消；G 是外部阻塞而不是待办。

---

## 1. A：`forge:separate_transforms` 等价 loader（22 物品手持 3D）

### 1.1 现象与目标

上游 24 个 item 模型用 Forge 的 `forge:separate_transforms` loader：`base`（3D/方块模型）+ `perspectives.{ctx}`（按展示上下文换模型）。典型：

- `iron_dagger`：base=`custom/iron_dagger`（3D），`gui`=平面图标；
- `dagger_glove`：base=平面 + `firstperson/thirdperson`=手部 3D + `overrides` 按模式切换；
- `plate`/`tower_grass_*`：base=方块模型，`gui`=平面图标。

移植版把 24 个模型全部改成平面（B 报告 §3.4），于是 22 个物品（除眼镜/帽子已用辅助物品补偿）在手上/展示框里是 2D。目标：**恢复上游 JSON 原样**，让 Fabric 也能按上下文换模型。

### 1.2 为什么保证做得出来（本地证据）

1. **Fabric 1.20.1 自带 model-loading API v1**（`fabric-api-0.92.2` 的嵌套模块 `fabric-model-loading-api-v1-0.92.2.jar`，本地 gradle cache 已解包核对）：
   - `ModelLoadingPlugin.register(plugin)`、`ModelLoadingPlugin.Context.resolveModel() -> Event<ModelResolver>`；
   - `ModelResolver.resolveModel(Context)` 返回 `UnbakedModel`；`Context.id()`/`getOrLoadModel(ResourceLocation)`/`loader()`；
   - `PreparableModelLoadingPlugin<T>` + `DataLoader.load(ResourceManager, Executor) -> CompletableFuture<T>`：**可以在模型加载前读资源包 JSON**（这正是识别 `"loader": "forge:separate_transforms"` 的入口）。
2. **baking 能力足够**：`UnbakedModel` 的 `getDependencies()/resolveParents()/bake(ModelBaker, spriteGetter, ModelState, id)` 与 `ModelBaker.getModel(id)` / `bake(id, state)` 都可用 → 自定义 UnbakedModel 完全可以把 base/perspective 子模型交给原版 bake。
3. **换模型的单点存在且已核实**：`ItemRenderer.render(ItemStack, ItemDisplayContext, boolean, PoseStack, MultiBufferSource, int, int, BakedModel)`（javap 已确认）就是"应用显示变换 + 画模型"的唯一入口；且 `renderStatic(...)` 最终调用它（javap：`ItemRenderer.renderStatic` → `render(...)`，offset 35 `invokevirtual render`）。所以在 `render` 的 `BakedModel` 参数上 `@ModifyVariable(argsOnly=true, index=8)` 换成 `perspectives[ctx]`，后续 `getTransforms().getTransform(ctx)` 会自然应用**透视模型自己的** display 变换——与 Forge `SeparateTransformsModel.Baked#applyTransform` 语义逐条一致（Forge 41.4.10 的该类已反编译对照）。
4. **参考实现**：Forge `SeparateTransformsModel`（本机 Forge jar 已反编译）给出字段/优先级/回退语义；Fabric 侧不需要复刻它的 loader 注册，只要 resolver 命中 id。
5. **数据齐全**：24 个 JSON 原样在 `_src201/GensokyoLegacy-backport/{src/main,src/generated}/resources/`（列出：anchor_wet、dagger_glove{,_single,_fan,_homing}、doll_glove、doll_lance、glove_{suicide,summon,super,volley}、ibuki_gourd、iron_dagger、koishi_hat、minamitsu_anchor{,_destroy,_storm,_voyage}、mini_shield、nue_trident、plate、strange_glasses、tower_grass_{large,small}）。

### 1.3 实现清单（新增 4 个文件 + 1 个 mixin + 资源恢复）

1. `client/model/SeparateTransformsModelLoader.java`（client-only）：
   - `PreparableModelLoadingPlugin<Map<ResourceLocation, Spec>>`：`DataLoader` 遍历 `assets/*/models/**/*.json`，筛 `"loader": "forge:separate_transforms"`，解析 `base`、`perspectives`、`gui_light`，得到 `Spec(baseId, Map<ItemDisplayContext, ResourceLocation>, guiLight)`；
   - `onInitializeModelLoader(data, ctx)`：`ctx.resolveModel().register(res -> data.containsKey(res.id()) ? new SeparateTransformsUnbaked(spec) : null)`。
2. `client/model/SeparateTransformsUnbaked.java`：`UnbakedModel` 实现——`getDependencies()` 返回 base+perspective ids；`resolveParents()` 用 `getOrLoadModel` 递归；`bake()` 里 `baker.bake(baseId, state)` 与各 perspective 的 `baker.bake(id, state)`，返回 `SeparateTransformsBaked(base, perspectives, guiLight)`。
3. `client/model/SeparateTransformsBaked.java`：`BakedModel` 包装——`getQuads/isGui3d/usesBlockLight/isCustomRenderer/getParticleIcon/getOverrides/getTransforms` 委托 base（与 Forge 一致）；暴露 `perspective(ctx)`。`getRenderTypes` 走默认（Fabric/vanilla BakedModel 无该方法；ItemRenderer 用 `ItemBlockRenderTypes`）。
4. `client/GLClientFabric.onInitializeClient` 里 `ModelLoadingPlugin.register(...)`（client entrypoint；顺序无要求）。
5. `mixin/ItemRendererMixin`（client 段）：`@ModifyVariable(method="render", at=@At("HEAD"), argsOnly=true, index=8)` → `model instanceof SeparateTransformsBaked st && st.has(ctx) ? st.perspective(ctx) : model`。注意需要 `ItemDisplayContext` 参数（index 2）参与：ModifyVariable 只能拿方法参数，用 `@ModifyVariable` 时可用 `@Local`/`argsOnly` 配 `ItemStack`？更简单用 `@Redirect` 包 `BakedModel.getTransforms()` 不可行（拿不到 ctx）。**推荐改用 `@ModifyArg`/`@ModifyVariable` + 在 handler 里通过 `@Local(argsOnly=true) ItemDisplayContext`**（MixinExtras `@Local` 可用，版本已有 MixinExtras）或 `@ModifyExpressionValue` 包 `getTransforms` —— 具体签名在实现时以 mixin 编译器为准；这是**唯一的实现细节风险点，留给 30 分钟 spike 验证**（见 1.5 退路）。
6. 资源恢复：把 24 个 `models/item/*.json` 换回上游原文（`processResources` 直接打包，datagen 已禁用不会覆盖）；`gui_light: front` 由 base/loader 保留。

### 1.4 验收（客观断言，不靠肉眼）

新增 dev harness `-Pglmodel3d`（客户端）：
- 对 24 个 item id 打印：`gui` 上下文选到的模型 quad 数（应为平面：1 个 quad/2 层）、`firstperson_righthand`/`thirdperson_righthand`/`head` 上下文 quad 数（应 >1，3D）；对 `dagger_glove` 用 `ItemProperties` 检查 override 模式仍生效；
- 断言 `isGui3d/isBlockLight` 与 Forge 语义一致（base 委托）；
- 截图：手持 `iron_dagger`/`mini_shield`/`plate` 第一人称 + 展示框，与上游 Forge 版同角度对照（本机有 Forge 实例可出对照图）。
- 回归：`-Pglglassestest`（眼镜/帽子仍需正常——恢复 koishi_hat/strange_glasses 的 separate_transforms 后，当前"辅助物品+HeadItemRenderer"路线仍可用，不需要改；见 1.6）。

### 1.5 风险与退路（保证不烂尾）

| 风险 | 概率 | 退路 |
|---|---|---|
| Modifier 里拿不到 `ItemDisplayContext` | 低 | 用 MixinExtras `@ModifyVariable` + `@Local(argsOnly=true) ItemDisplayContext`；仍不行则改 `@Redirect` 包 `BakedModel.getTransforms`/`ItemRenderer` 内嵌 helper（先 spike 30 分钟） |
| resolveModel 事件不覆盖 item 模型 id | 低 | API 文档/实现类 `ModelLoadingEventDispatcher` 已确认按所有模型 id 派发；spike 时打日志验证 1 个 id |
| 24 个 JSON 里有 `overrides`/`display` 继承细节 | 低 | Forge 语义在 `getTransforms/getOverrides` 委托 base 已覆盖；逐个跑断言 |
| 与现有隐藏物品方案冲突（眼镜/帽子） | 无 | 眼镜/帽子保持现状；24 个模型恢复后仅替换资源文件，不动隐藏物品 |

### 1.6 顺带可做但非必须

恢复 `koishi_hat`/`strange_glasses` 的 separate_transforms 后，可以删掉 `koishi_hat_head`/`strange_glasses_head` 隐藏物品与 `StrangeGlassesRenderer`/`TouhouHatRenderer` 里的辅助逻辑，回到"上游一份 JSON + 原版 CustomHeadLayer"。**不建议现在做**（刚验证通过，收益只是删代码），记为后续重构。

---

## 2. B：lava-swim（行为级复刻）

### 2.1 上游到底改了什么（已反编译核对）

Forge 47.4.10 补丁（本地 Forge jar 反编译）：

- `Entity`：`canSwimInFluidType(FluidType)` 是 `IForgeEntity` 默认方法；被 `Entity#updateSwimming`（游姿）、`Entity#isVisuallySwimming`、`LocalPlayer#aiStep`（冲刺/停下游泳）、`LivingEntity#aiStep`（`getMaxHeightFluidType`/`jumpInFluid`/`sinkInFluid`）使用；
- `LocalPlayer#aiStep` 有三处 `isInFluidType(ft -> canSwimInFluidType(ft))`；`IForgeLivingEntity` 还有 `jumpInFluid/sinkInFluid/moveInFluid` 默认实现；
- 移植版没有 Forge 的通用流体高度系统（PortingLib 的 fluids 模块只有 `FluidType`/`FluidState` 映射，**无** `LivingEntity` 流体补丁——已核对 5 个 mixin 清单）。

### 2.2 保证可行的最小实现（只针对"岩浆 + LAVA_AFFINITY/抗火"）

新增 `util/LavaSwimHelper` + 三个 mixin（均可复用现有 mixin 注册）：

1. `EntityMixin`（已有，追加）：`updateSwimming`/`isVisuallySwimming` 相关判定改为"水中 **或**（在岩浆中且 `LavaEffectsHelper.canLavaSwim(this)`）"——只需在 HEAD 注入并 `cir.setReturnValue(true)` 的局部条件，或 wrap 原方法返回值；
2. `LocalPlayerMixin`（已有，替换死钩）：删掉对不存在方法 `canSwimInFluidType` 的 WrapOperation，改为在 `aiStep` 的对应判定处用 `isInLava() && canLavaSwim` 替代（用 `@WrapOperation` 包三次 `isInWater()`? 更稳：`@Inject` 到 `aiStep` HEAD 调 helper 设置/清除一个 `ThreadLocal` 标志，再用 `@ModifyExpressionValue` 处理各判定——实现时先 spike 1 处，验证后再铺开）；
3. `LivingEntityMixin`（已有，追加）：`jumpInFluid`/`sinkInFluid` 的 lava 分支——当 `isInLava() && canLavaSwim` 时，按 Forge `jumpInFluid(LAVA)` 的公式给 `deltaMovement.y += 0.04 * swimSpeed`；潜行时向下（`sinkInFluid`）。

### 2.3 验收规格（先定规格再写代码，避免"做了但没法证明"）

新增 `-Pgllavaswim`（服务端+客户端）：
- 基线：无效果玩家在岩浆表面静止 → y 单调下降到沉底；
- 开启 LAVA_AFFINITY：同一位置 → y 保持在水面 ±0.1、`isVisuallySwimming()` 为 true、按跳跃向上、潜行向下；
- 抗火（`FIRE_RESISTANCE`）同样成立（`LavaEffectsHelper.canLavaSwim` 的定义）；
- 不影响水中/无效果行为（回归：普通游泳）。

工作量 1–1.5 天；风险：**行为是"近似上游"而非 Forge 流体 API 逐字节等价**——这一点在验收规格里写清楚即可（用户要的是玩法效果，不是 API 形态）。

---

## 3. C/D/E/F 与端到端验证

### 3.1 C：Iris shadow-pass（0.25 天，高确定性）

- 参考实现原样在 `port/held-back/optional-compat/dev__xkmc__danmakuapi__compat__IrisCompat.java`；本地 Iris Fabric 1.7.6 jar 已核实 `net.irisshaders.iris.shadows.ShadowRenderer.ACTIVE` 是 `public static boolean`，`IrisApi.isRenderingShadowPass()` 也存在；
- 步骤：复制回 `dev/xkmc/danmakuapi/compat/IrisCompat.java`（`ModList.get().isLoaded("iris")`，去掉 oculus）；`build.gradle` 加 `modCompileOnly files("_ref+lib_mods/.../iris-1.7.6+mc1.20.1.jar")`；`EntityRenderPass.isMainPass()` 改为 `!IrisCompat.isShadowPass()`；
- 验收：javap/静态；加 `-Pgliristest` 在装 Iris 的 dev 运行时里断言 `isMainPass()` 在普通 pass 为 true；**shadow pass 需要 shaderpack 才能真实触发**，本地无 shaderpack → 标注"逻辑就位、shadow 分支未实机"，这是可接受的最小验证。

### 3.2 D：datafixer 日志（0.1 天）

- 反编译对照已锁定：vanilla `Util.doFetchChoiceType` 的 catch 用 `LOGGER.error`，Forge 补丁（47.4.10）改成 `LOGGER.debug`；
- 实现：`mixin/UtilMixin`，`@Redirect(method="doFetchChoiceType", at=@At(value="INVOKE", target="Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;)V"))` → 调 `debug`；
- 验收：客户端/服务端启动日志 `grep -c "No data fixer registered"` = 0。

### 3.3 E/F：C6/C7（不立项）

- C6：上游只有 `recipes/book.json` 一处 `forge:mod_loaded: patchouli`，而 patchouli 在移植版是**硬依赖**（`fabric.mod.json depends`），条件恒真；移植版去掉 conditions 行为等价。**若**未来要支持第三方数据包，再实现 `RecipeManager` mixin + 已有 ICondition 族（0.5–1 天，路线明确）。
- C7：上游 0 使用 `ModelData`；Fabric 也没有对应模型数据体系。不立项。

### 3.4 H：端到端验证（1–1.5 天，发布前必做）

1. **B8 菜单**：新增 `-Pglmenu`：服务端依次给玩家 `mini_hakkero`/`talisman_pocket`/`doll_loadout`/`border_umbrella` 并触发 `openMenu`（都是 `MenuProvider`），客户端自动收到 Screen；断言 4 个 Screen 打开且 `MenuLayoutConfigClient` 渲染无异常，截图存档。覆盖刚拆分的"菜单布局配置 client 半边"。
2. **专服 + 真实客户端**：`build.gradle` 加 `-Pgljoin=<host:port>` → `programArg '--quickPlayMultiplayer'`；先 `runServer` 再 `runClient` 连入；断言：服务端日志 22 订阅者、无 client 类加载/无 tick 异常；客户端能进服并看到世界；再触发 1 次交互（右键对话/椅子）验证链路。
3. **客户端 6 事件逐项玩法**：新增 `-Pglevent`：分别构造条件并断言（眩晕 → 禁跳/禁物品/禁放/禁挖；猫铃铛 → 骑乘被取消；附身头 → 交互键退出；锚蓄力 → `getFieldOfViewModifier` 变化；鼠标滚轮 → l2itemselector 事件计数；RenderHand/RenderFog/ScreenEffect 用截图 + 事件计数）。
4. **22 物品 3D**：并入 §1.4 的 `glmodel3d`。

### 3.5 G：第三方联动（外部阻塞，不是待办）

- 本地 Forge/Fabric 依赖目录里**没有** Youkaisfeasts / Display Delight / Some Assembly Required 的 Fabric 1.20.1 构建，也没有 Ars Nouveau / Iron's Spells 的 Fabric 版；对应 10 个 held-back 类（CuisineBoardFood/DisplayFood/PotFood/SaucerFood/SteamerRackFood/SandwichFood + damage-compat 4 个）无法编译验证。
- 处理：保持 held-back；如果这些模组将来出 Fabric 1.20.1 版，移植成本约 0.5–1 天/个（FD/KC 的 `FeastFood/PieFood/BiteFood` 已是可复制模板）。
- 不写进"剩余工作量"（不能承诺第三方不存在的东西）。

---

## 4. I：P2 卫生与一致性（0.5 天）

| 项 | 做法 | 验收 |
|---|---|---|
| `l2damagetracker:direct` 命名不一致 | 代码侧 `L2DamageTypes.java:19` 把 `forge:direct` 改名成 `l2damagetracker:direct`，数据侧 F 报告补了桥接 JSON。统一方案：代码改回 `forge:direct`（与上游一致），删掉桥接 `data/l2damagetracker/tags/damage_type/direct.json` | 编译 + `-Pglp2test` 伤害分流断言 |
| 测试脚手架隔离 | 43 处 `-Dgl.*`/22 个 `-Pgl*` 目前混在 `GLClientFabric`/`build.gradle`。抽到 `client/dev/DevHarnesses.java`（仅 dev 入口注册），或统一 `FabricLoader.isDevelopmentEnvironment()` 守卫 | 生产 jar 不含 dev harness 分支（可选：用 source set 排除） |
| 2 个辅助 head 物品 lang | 已在 F 报告补齐（en_us/en_ud 1600、zh_cn 1626） | 已验收 |
| `fabric.mod.json suggests` 清理 | 去掉 JEI/youkaisfeasts/displaydelight/someassemblyrequired 中已确定无 Fabric 版的项，或保留作"未来兼容"说明 | 清单与 README 一致 |

---

## 5. 推荐执行顺序与总工作量

1. **A（separate_transforms）**——1.5–2 天，收益最大（22 物品 + 为眼镜/帽子简化铺路）；先花 30 分钟做 ItemRenderer modifier spike。
2. **H（端到端验证）**——1–1.5 天，和 A 的验收合并做；发布前必须过。
3. **B（lava-swim）**——1–1.5 天，先写验收规格再实现。
4. **C + D**——0.35 天，几乎零风险。
5. **I**——0.5 天，收尾卫生。

**总剩余：约 4–5.5 人天**（不含已判定为外部阻塞的 G 与不立项的 E/F）。做完后从"≈93–95%"推进到"上游内容等价、单机+专服均通过端到端验证"的可发布状态。

---

## 6. 附：本文引用的本地核对材料

| 结论 | 材料 |
|---|---|
| Fabric model-loading API v1 可用 | `~/.gradle/caches/.../fabric-api-0.92.2+1.20.1.jar` 内嵌 `fabric-model-loading-api-v1-0.92.2.jar`；`ModelLoadingPlugin$Context/ModelResolver/PreparableModelLoadingPlugin` javap 输出 |
| 模型换点唯一 | MC 1.20.1 merged jar：`ItemRenderer.render(...)` javap（offset 101 取 `getTransforms`；`renderStatic`→`render`） |
| Forge separate_transforms 语义 | 本机 `forge-1.20.1-47.4.10-universal.jar` 反编译 `SeparateTransformsModel.java`（`/tmp/forge/out`） |
| 24 个上游 JSON | `_src201/GensokyoLegacy-backport/{src/main,src/generated}/resources/assets/gensokyolegacy/models/item/*.json` |
| Forge lava 补丁点 | 本机 `forge-client.jar` 反编译 `Entity/LivingEntity/LocalPlayer`；`IForgeEntity/IForgeLivingEntity` javap（`canSwimInFluidType` 等） |
| Iris 字段 | `.../fabric+1.20.1/iris-1.7.6+mc1.20.1.jar` javap：`ShadowRenderer.ACTIVE`、`IrisApi.isRenderingShadowPass()` |
| Forge datafixer 补丁 | `forge-client.jar` 反编译 `Util.java:236`（debug）vs vanilla `Util:37`（error） |
| C6 现状 | `_src201/.../{src/main,src/generated}resources` 中 `"conditions"` 仅 1 个 recipe（`book.json`） |
| C7 现状 | `_src201/.../src/main/java` 中 `ModelData` 仅命中 GeckoLib `EntityModelData` |
| 第三方联动不可做 | `_ref+lib_mods/dependences+optional/{forge,fabric}+1.20.1/` 目录清单（无 YSF/DD/SAR/Ars/Iron's） |

---

## 7. 执行结果（2026-12-01，按本计划顺序落地）

| # | 项 | 结果 | 证据 |
|---|---|---|---|
| A | separate_transforms loader | ✅ **完成**：24 个模型/14 个物品全部接管；GUI 平面 + 手持 3D 断言 `wrappers=14 guiIcon=14 handModel=14 bad=0`；眼镜/帽子回归通过 | `docs/audit/J-separate-transforms.md`；`a-model3d.log`、`a-model3d2.log`、`a-glass-regress.log`；`run/evidence/model3d_hand.png`、`model3d_inventory.png` |
| B | lava-swim | ✅ **完成（行为级）**：`none` 无泳态/下沉；`affinity` 泳态 42 tick、跳跃 Δy=+2.12、潜行更快下沉；`fireres` 泳态 42 tick、跳跃 Δy=+0.685 | `docs/audit/H-lava-swim.md`；`lava-{none,affinity,fireres}.log`；`run/evidence/lavaswim_*.png` |
| C | Iris shadow-pass | ✅ **完成**：恢复 held-back `IrisCompat`，`EntityRenderPass.isMainPass()` 已接；本地 Iris jar compileOnly 编译通过 | `docs/audit/I-irisfix.md`；`client-join4.log` 启动无 Iris 类加载错误 |
| D | datafixer 日志 | ✅ **完成**：`UtilMixin` 把 error 降为 debug；专服日志 `No data fixer registered` 计数 **0**（原 27） | `clear server-cd.log`（`grep -c` = 0） |
| E/F | C6/C7 | ✅ 判定不立项（证据见 §3.3；上游 0 使用 ModelData，条件仅 1 个恒真配方） | 本文档 §3.3 |
| G | 第三方联动 | ⏸ 外部阻塞（本地无 YSF/DD/SAR/Ars 的 Fabric 构建），保持 held-back | 本文档 §3.5 |
| H | 端到端验证 | ✅ 大部分完成：B8 菜单 3 屏全部打开（并修出 2 个真实 bug）；专服 + 真实客户端加入成功（并修出 datapack registry 同步崩溃）；客户端事件 5/6 由真实 hook 计数验证（interaction 需真实按键，无法 harness 模拟） | `docs/audit/K-b8-menus.md`、`docs/audit/L-dedicated-join.md`；`h-menu6.log`、`client-join4.log`、`h-event2.log` |
| I | P2 卫生 | ✅ 判定：`l2damagetracker:direct` 是移植版有意改名（Fabric 不转发 forge 命名空间），数据侧桥接文件已存在，保持一致；测试脚手架按既有约定保留（系统属性守卫） | `L2DamageTypes.java:21`、`data/l2damagetracker/tags/damage_type/direct.json` |

**H 中发现并修复的额外真实缺陷**（不在原计划内）：

1. `RegistryObject#lookup()` 只查 `BuiltInRegistries`，导致 mod 自建 registry（`l2screentracker:item_source`）的条目永远"not present" → 所有 hakkero/talisman/doll 菜单打不开。已改为同时查 `RegistryManager.OWN`。
2. registrate `MenuBuilder` 对所有菜单注册 vanilla `MenuType`，而 PortingLib 的扩展打开包只认 `ExtendedScreenHandlerType` → doll/trade 菜单静默不打开。已按"是否带附加数据"区分注册；Hakkero/Talisman 保持 vanilla 类型。
3. 4 个 synced datapack registry（dialog/dialog_starter/quest/trade）的自引用 codec 无法被 Fabric 登录包解码 → 专服加入即断线。**最终修复（2026-12-02）**：`Dialog.HOLDER` 改为懒解码 holder（`LazyDialogHolder`，id 解码不要求注册表），注册表恢复 synced；同时修好了"与灵梦对话崩溃（Missing registry: quest）"。详见 `docs/audit/N-dialog-crash-fix.md`。

**结论**：计划内 A/B/C/D/H/I 已完成（H 余 1 项无法自动化）；E/F 判定不立项；G 为外部阻塞。

---

## 8. 后续：上游 1.0.8.3 同步

本计划中的剩余项（A–I）完成后，上游已发布 1.0.8.3（新增 4 个角色、11 物品、24 方块、结构生成重构、Treasure Tower/Basket 等）。同步准备与分阶段执行计划见 [09-sync-1.0.8.3-plan.md](09-sync-1.0.8.3-plan.md)，原始 diff 数据在 `port/sync-1.0.8.3/`。
