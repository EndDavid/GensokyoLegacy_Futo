# 专用服务器 client 类泄漏：拆 client 类 + DistExecutor + mixin 分段，不复刻 Forge 的 `@OnlyIn` 剥离

上游 Forge 在成品 jar 里会把 `@OnlyIn(Dist.CLIENT)` 成员剥离/改写，因此公共类可以"安全地"引用客户端类型；Fabric 不做这一步，同样代码在专用服务器上会因类加载而炸。本项目已实测 4 类专服缺陷（其中一类会丢实体），决定**不引入构建期剥离工具**，而是逐点走"拆 client 类 + `DistExecutor` 按需守卫 + common/client mixin 分段"的保守修复路线，以专服启动日志断言为验收。

**Status**: accepted（2026-11-30）

## 背景

- `@OnlyIn` 在 Fabric 下只是普通注解，**公共类的字节码仍引用 `net.minecraft.client.*`**。一旦该公共类在服务端被完整加载（类初始化 / 反射枚举成员 / 公共 mixin handler 执行），就会 `RuntimeException: Cannot load class net.minecraft.client.X in environment type SERVER`。
- 已实测的 4 条失败（`server-smoke.log`）：
  1. `GensokyoLegacy.gatherData` 拖入 `GatherDataEvent` → 订阅注册失败，**服务端只注册 21/22 个订阅者**，`commonSetup` 整组不执行，`gensokyolegacy:magical_forest` region 缺失；
  2. `l2library` 的实体 glow mixin → `Proxy` → `LocalPlayer`：**加载带 GlowingTag 的实体 NBT 即丢实体**（存档数据风险）；
  3. `RayTraceUtil.<clinit>` → `EnderEntityTarget` → `Proxy`：`serverTick` 每 tick 异常（实测 575 次/28s）；
  4. `MenuLayoutConfig` 成员签名含 `AbstractContainerScreen`：3 份 `menu_layout` 配置反序列化失败（`(Wrappers) Throwing`）。
- 扫描面：244 个文件 import 了 `net.minecraft.client.*`；按服务端入口做 import 闭包有 151 个"可达且脏"类，但这是过近似；再按"反射成员签名 / `<clinit>` 链 / 公共 mixin handler"三条判据收敛，实测失败 4 条 + 少量高度可疑类。**全量清单不可靠，逐点收敛才是可执行的。**

## 备选方案

| 方案 | 为什么没选 |
|---|---|
| **A. 构建期字节码剥离**（自研 ASM 工具复刻 Forge 的 `@OnlyIn` 剥离） | 要自建并长期维护一条 Loom 之外的构建阶段；剥离后的失败形态从"启动时明确报错"退化为运行期 `NoSuchMethodError`/`AbstractMethodError`，更难定位；还要处理 mixin 注解、access widener 与映射的交互。维护成本与风险都高于收益。 |
| **B. 全面 `DistExecutor`/反射化所有 client 调用点** | 151 个候选里实测只有 4 条真失败；mixin handler 没有调用点可以包守卫，序列化类的**成员签名**也不是靠调用点能挡的。全面改会大面积偏离上游源码，后续合并上游版本时 diff 失控。 |
| **C. 只发布客户端/整合服，声明不支持专服** | 与已定的目标冲突：专服要可发布（视觉 3D 补偿暂缓）。 |
| **D. 拆 client 类 + `DistExecutor` 按需 + mixin 分段**（选定） | 改动局部、客户端行为不变，失败点会在启动期显式暴露，可逐条加断言回归。 |

## 决策

1. **拆 client 类**（首选，公共类里整段只是客户端逻辑的）：`Proxy` 拆成服务端半 + `client/ClientProxy`；`EntityTarget.tickRender` 下沉到 client 侧；`MenuLayoutConfig` 的 renderer/`Screen` 拆到 client 类；`GensokyoLegacy.gatherData` 移出公共订阅类（datagen 已弃）。
2. **`DistExecutor` / 反射按需**（公共路径"可能"调到客户端时）：如 `EntityAttributeCreationEvent` 的调用点。
3. **mixin 分段与改目标**：公共 mixin 段只留服务端安全逻辑；触 client 的 handler 移入 client mixin 段或改目标——`l2library/mixin/EntityMixin` 改为读写服务端 id 集合/移段，`LocalPlayerMixin` 目标不存在直接删，`LivingEntityMixin` 重力钩改用 `@ModifyVariable` 对齐 PortingLib 的注入点（或 `ENTITY_GRAVITY` 属性）。
4. **接受 `@OnlyIn` 只是意图注释**：公共类的字段、方法签名、`<clinit>` 不得出现 client 类型；新增 `@OnlyIn` 必须同时有拆分或守卫，审计脚本把"公共包新增 `net.minecraft.client` import"当作回归信号。

## 后果

- **正面**：无需自研构建工具；客户端行为与上游保持一致；修复面集中在约 6 个文件，可逐条用 `runServer` 断言验证；错误形态清晰（启动即报类加载异常）。
- **负面**：类结构会与上游偏离（`Proxy`/`EntityTarget`/`MenuLayoutConfig` 的调用点被改写），将来合并上游版本需手工对齐；`@OnlyIn` 不再是"服务端安全"的保证，新代码仍可能重新引入同类缺陷，必须靠审计规则与双端冒烟守住。
- **刻意接受**：成品 jar 的类布局与上游 Forge 生产 jar 不同——不再有"服务端类不存在"的隐式保护，这是本项目明确选择的代价，不要用"补一个剥离工具"来"修复"它。

## 验证断言

- `runServer` 日志：`Registered 22 event subscribers`；含 `gensokyolegacy:magical_forest` region；无 `Cannot load class`、`NoClassDefFoundError`、`(Wrappers) Throwing`、`error invoking ...GeneralEventHandler.serverTick`。
- 实体存档：读取带 GlowingTag 的实体 NBT 不丢实体（重进存档后实体数不变）。
- `runClient`：1080p 冒烟无回归（内容/渲染/事件计数与 2026-11-30 记录一致）。

## 证据入口

`docs/audit/A-code-gap.md` §7（机制、4 条失败、三判据、修法 5 类）、§9；`docs/audit/D-portinglib-runtime.md` §5.2；`server-smoke.log:141-143`（P0-1）、`:380-419`（P0-2）、`:436-456`（P0-3）、`:242-243`（P0-4）；`docs/07-progress-20261130.md` P0-1。
