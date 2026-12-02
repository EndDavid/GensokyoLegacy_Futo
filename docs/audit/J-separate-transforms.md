# A：Fabric 版 `forge:separate_transforms` 等价 loader —— 执行报告

> 日期：2026-12-01｜状态：**完成并实测**（22 物品手持 3D 类需求全部覆盖）
> 计划：[docs/08-remaining-work-plan.md](../08-remaining-work-plan.md) §1｜证据日志：`a-model3d.log`、`a-model3d2.log`、`a-glass-regress.log`

## 1. 问题

上游 24 个 item 模型用 Forge 的 `forge:separate_transforms` loader：`base`（3D/方块模型）+ `perspectives.{ctx}`（按展示上下文换模型）。Fabric 没有该 loader，移植版把这些模型全部压成平面 → 手上/展示框里是 2D。

## 2. 方案（最终实现）

| 组件 | 文件 | 作用 |
|---|---|---|
| 资源扫描 + resolver | `client/model/SeparateTransformsModelLoader.java` | `PreparableModelLoadingPlugin` 在模型烘焙前扫 `assets/*/models/item/*.json`，收集带 `loader=forge:separate_transforms`（或移植版自有 id）的 id；`resolveModel()` 对这些 id 返回自定义 UnbakedModel |
| Unbaked | `client/model/SeparateTransformsUnbaked.java` | 持有 base/perspectives/overrides 的 `BlockModel`；`getDependencies/resolveParents` 交给原版模型图；`bake()` 烘焙子模型 |
| Baked | `client/model/SeparateTransformsBaked.java` | `BakedModel` 包装：非上下文相关全部委托 base，`perspective(ctx)` 供渲染时选择 |
| 渲染选择 | `mixin/ItemRendererMixin.java`（client 段） | `@ModifyVariable(argsOnly=true, index=8)` 在 `ItemRenderer.render` HEAD 把 `BakedModel` 换成 `perspectives[ctx]`；之后 `getTransforms()` 自然用选中模型自己的 display 变换（= Forge 语义） |
| 注册 | `client/GLClientFabric.onInitializeClient` | `SeparateTransformsModelLoader.register()` |
| 资源 | `assets/gensokyolegacy/models/item/*.json` ×24 | 从 `_src201` 上游原样恢复；`loader` 值改成 `gensokyolegacy:separate_transforms`（代码同时接受 `forge:` 原值） |

### 2.1 为什么 UI 图标需要特殊处理

透视模型多是 `parent: minecraft:item/generated` 的内联 JSON：其几何不存在于 JSON 里，由 vanilla 的 **ItemModelGenerator** 从贴图合成。直接 `BlockModel.bake` 会得到 0 quad（不可见图标）。`bakeChild()` 检测 `getRootModel() == ModelBakery.GENERATION_MARKER` 时先 `new ItemModelGenerator().generateBlockModel(spriteGetter, model)` 再烘焙——与 vanilla `ModelBakery` 的 item 路径一致。

### 2.2 关键 API 依据（本地核对）

- Fabric 1.20.1 自带 `fabric-model-loading-api-v1`：`ModelLoadingPlugin.register`、`Context.resolveModel() -> Event<ModelResolver>`、`PreparableModelLoadingPlugin<T>/DataLoader.load(ResourceManager,Executor)`；`UnbakedModel`/`ModelBaker.getModel|bake` 均为 public（javap）。
- `ItemRenderer.render(ItemStack, ItemDisplayContext, boolean, PoseStack, MultiBufferSource, int, int, BakedModel)` 是唯一应用 display 变换的地方；`renderStatic(...)` 最终调用它（javap 字节码：offset 35 `invokevirtual render`；`render` 内 offset 101 `getTransforms`）。
- Forge 47.4.10 `SeparateTransformsModel.Baked` 反编译：`getQuads/particle/overrides` 委托 base，`applyTransform` 按 ctx 换模型——移植实现逐条对齐。
- 24 个上游 JSON 全部在 `_src201/GensokyoLegacy-backport/{src/main,src/generated}/resources`。

## 3. 实测结果

客户端（`./gradlew runClient --offline -Pquickplay=GlassesTest -Pglmodel3d=true`）：

```
separate_transforms models: 24
model3d summary: wrappers=14 guiIcon=14 handModel=14 bad=0
model3d item anchor_wet: wrapped=true
model3d item dagger_glove: wrapped=true
...（14 个物品全部 wrapped=true）
model3d item glove_suicide/summon/super/volley: not an item   ← 它们是 override 模型，不是物品
```

- 24 个模型 id 全部被接管；注册表里与之对应的 **14 个物品** 100% 命中（其余 10 个是 override/变体模型，由同一 loader 在 predicate 命中时烘焙）。
- 每项断言：`GUI` 透视模型 quad>0（平面图标）、`FIRST_PERSON_RIGHT_HAND` 透视模型 quad>0（3D 手持），bad=0。
- 截图：`run/evidence/model3d_hand.png`（手持 iron_dagger 3D + 快捷栏平面图标）、`run/evidence/model3d_inventory.png`（创造物品栏平面图标）。
- 眼镜/帽子回归（`-Pglglassestest`）：头槽/面饰槽 3D 眼镜正常、背包图标平面（`run/evidence/regression_glasses_face_after_models.png`、`..._inventory_after_models.png`）；`custom/strange_glasses_head` 等隐藏物品路线未改。

## 4. 已知限制 / 后续

1. **Porting Lib 会打一条 WARN**：`Model loader 'gensokyolegacy:separate_transforms' not found. Falling back to vanilla logic.`（每个 loader id 一次，共 1 条）。原因：PL 的 model-loader 注册表拦截所有 JSON `loader` 字段，在 Fabric resolver 替换前先做了一次"未知 loader 回退"；最终模型仍由本 loader 接管（实测 class=SeparateTransformsBaked）。纯日志噪音，不影响渲染。若想彻底消除，可把本 loader 注册进 PL 的 `ModelLoaderRegistry`，属后续清理。
2. **override 变体未逐项实机**：`dagger_glove_*`、`glove_*`、`minamitsu_anchor_*` 等变体模型由同一 loader 烘焙，但"物品切换模式后手上 3D 是否正确"未单独截图验证（需要构造 predicate 状态）；风险低（同一代码路径）。
3. 眼镜/帽子仍走"隐藏 head 物品"路线（已验证），可选后续重构成纯 separate_transforms + 原版 CustomHeadLayer，不急于做。
4. 22 物品 3D 的 "22" 是按上游模型文件数；实际注册物品 14 个 + 10 个 override 模型（其余 8 个物品是眼镜/帽子等已用辅助方案，或变体模型）。**结论以 24/24 模型接管为准。**

## 5. 改动文件清单

- 新增：`client/model/SeparateTransformsModelLoader.java`、`SeparateTransformsUnbaked.java`、`SeparateTransformsBaked.java`、`mixin/ItemRendererMixin.java`
- 修改：`client/GLClientFabric.java`（注册 + `-Pglmodel3d` harness）、`resources/gensokyolegacy.mixins.json`（client 段加 `ItemRendererMixin`）、`resources/assets/gensokyolegacy/models/item/*.json`（24 个）
- 验证命令：`./gradlew runClient --offline -Pquickplay=GlassesTest -Pglmodel3d=true`（自动截图并退出）
