# I. Iris shadow-pass 恢复 + Util datafixer 日志降级（task-9 C+D）

> 写范围（仅这 4 个文件）：`danmakuapi/compat/IrisCompat.java`、`danmakuapi/content/render/EntityRenderPass.java`、
> `gensokyolegacy/mixin/UtilMixin.java`、`docs/audit/I-irisfix.md`。
> 未运行 gradle（Lead 统一编译），未改 `build.gradle` / `gensokyolegacy.mixins.json`（由 Lead 接线，见 §4）。
> 自检：用 `build/javac-args.txt` 的完整 classpath（+`build/javac-out`+Iris jar）对 3 个 java 文件跑
> `javac -proc:none --release 17`（输出 `/tmp/glcheck2`，不写 build 目录），**exit 0 零错误**。

## 1. C：Iris shadow-pass 恢复

| 项 | 内容 |
|---|---|
| 来源 | `port/held-back/optional-compat/dev__xkmc__danmakuapi__compat__IrisCompat.java`（原样恢复） |
| 落地 | `src/main/java/dev/xkmc/danmakuapi/compat/IrisCompat.java`（新建目录/包 `dev.xkmc.danmakuapi.compat`） |
| 与参考实现的差异 | ① `LOADED = ModList.get().isLoaded("iris") || ...isLoaded("oculus")` → **只保留 `"iris"`**（Oculus 是 Forge 端 Iris 分支，Fabric 上不存在；移植版 `net.minecraftforge.fml.ModList` shim 直接转 `FabricLoader.isModLoaded`）；② 其余原样：`isShadowPass() = LOADED && ShadowRendererHolder.isActive()` |
| 延迟加载 | Iris 类引用只放在私有嵌套类 `ShadowRendererHolder` 里；Iris 不存在时 `LOADED=false` 短路，嵌套类不会被加载 → **无 NoClassDefFoundError**，专服/无 Iris 客户端均安全 |
| Iris 字段核实 | `_ref+lib_mods/dependences+optional/fabric+1.20.1/iris-1.7.6+mc1.20.1.jar` 内 `net/irisshaders/iris/shadows/ShadowRenderer.class`：`public static boolean ACTIVE`（javap 已核对，2026-12-01） |
| 调用点 | `EntityRenderPass.isMainPass()` 由 `danmakuapi/content/entity/ItemBulletRenderer.java:85,87`、`ItemLaserRenderer.java:63` 使用（均为客户端渲染器） |

`EntityRenderPass.isMainPass()` 改动：

```java
public static boolean isMainPass() {
    return !IrisCompat.isShadowPass();   // 原: return true;（Iris shadow-pass 未移植）
}
```

语义：Iris 的 shadow map pass 里实体渲染器也会被调用，但 `RenderLevelStageEvent` 不会触发（弹幕批处理
只在主 pass flush）。旧实现恒 `true` → shadow pass 期间入队的弹幕会留到主 pass 用光空间矩阵画出来（重影/错位）。
恢复后 shadow pass 的入队被丢弃，与上游 Forge 行为一致。

## 2. D：datafixer 日志降级（UtilMixin）

| 项 | 内容 |
|---|---|
| 文件 | `src/main/java/dev/xkmc/gensokyolegacy/mixin/UtilMixin.java`（新建；**未**改 mixins.json） |
| 目标 | `@Mixin(net.minecraft.Util.class)` |
| 注入点 | `method = "doFetchChoiceType"`（private static `(Lcom/mojang/datafixers/DSL$TypeReference;Ljava/lang/String;)Lcom/mojang/datafixers/types/Type;`，Mojang 映射名；`fetchChoiceType` 是 public 包装，不注入） |
| Redirect 目标 | `Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;)V`（javap 核对：`doFetchChoiceType` 内唯一一处 `Logger.error`，在 `catch (IllegalArgumentException)` 分支，形参 `"No data fixer registered for {}"` + 类型 id） |
| 处理器 | `private static void gensokyolegacy$dataFixerMissingIsDebug(Logger logger, String format, Object arg) { logger.debug(format, arg); }` |
| 依据 | Forge 47.4.10 对同一处调用的补丁就是 error → debug；vanilla 的 `SharedConstants.IS_RUNNING_IN_IDE` 时 `throw` 行为**保持不变**（只换日志方法，不动控制流） |
| 影响面 | 只影响 `Util.doFetchChoiceType` 内这一条日志；其它 datafixer 错误（真正的 error 日志）不受影响 |

```java
@Mixin(Util.class)
public class UtilMixin {
	@Redirect(method = "doFetchChoiceType", at = @At(value = "INVOKE",
			target = "Lorg/slf4j/Logger;error(Ljava/lang/String;Ljava/lang/Object;)V"))
	private static void gensokyolegacy$dataFixerMissingIsDebug(Logger logger, String format, Object arg) {
		logger.debug(format, arg);
	}
}
```

## 3. 验证方法（Lead 编译/冒烟时用）

前置：Lead 完成 §4 的两项接线后再编译。

1. **mixin 应用**
   - 启动日志无 `Mixin apply failed` / `UtilMixin` 相关错误；`-Dmixin.debug.verbose=true` 时可看到 `UtilMixin` 被应用。
2. **D 日志降级（客户端+专服）**
   - 客户端（`runclient.log`）与专用服务器（`runserver.log`）：
     ```bash
     grep -c "No data fixer registered" runclient.log   # 期望 0
     grep -c "No data fixer registered" runserver.log   # 期望 0
     ```
   - 反向确认 debug 生效（可选，需开 DEBUG 级别日志）：把 log4j 该 logger 调到 debug 后应能看到该文案以 DEBUG 输出；不调级别则完全静默。
   - 确认 IDE 行为未被破坏：`SharedConstants.IS_RUNNING_IN_IDE` 分支仍 `throw`（代码审查即可，未改控制流）。
3. **C Iris shadow-pass**
   - 无 Iris：`isMainPass()` 恒 `true`（`ModList.isLoaded("iris")==false`），弹幕表现与之前一致；无类加载异常。
   - 装 Iris（`modLocalRuntime` + Sodium）+ 启用任意 shadow 光影包：
     - 断言 `IrisCompat.isShadowPass()` 在 shadow pass 中为 `true`、主 pass 为 `false`。冒烟做法（临时调试，不提交）：在 `EntityRenderPass.isMainPass()` 里临时打印计数，确认一次世界渲染中出现 `shadow=true` 的调用批次（>0）且主 pass 为 true。
     - 功能断言：光照/阴影开启时弹幕**只出现一次**（旧实现会重影/错位）；关闭光影时行为不变。
   - 专服：`EntityRenderPass`/`IrisCompat` 均不被服务端引用（仅客户端渲染器调用），专服启动不受影响；`ModList` shim 本身可安全加载。

## 4. Lead 需接线的项

1. **`src/main/resources/gensokyolegacy.mixins.json`**：在 `"mixins"` 数组加 `"UtilMixin"`（common 段；按本任务约定未改该文件）。
2. **`build.gradle`**：加 Iris 的编译期依赖（仅编译需要，运行时不打包）。按本项目既有风格二选一：
   - 推荐（与 architectury/cloth 等纯 compileOnly 一致）：
     ```groovy
     compileOnly files("_ref+lib_mods/dependences+optional/fabric+1.20.1/iris-1.7.6+mc1.20.1.jar")
     ```
   - 或按 mod 依赖惯例：`modCompileOnly files("_ref+lib_mods/dependences+optional/fabric+1.20.1/iris-1.7.6+mc1.20.1.jar")`
   - 若要在 dev 环境实测 shadow pass（可选，不必须）：再补 `modLocalRuntime files(...)` + Sodium（Iris 1.7.6 需要 Sodium），否则不装 Iris 也不影响编译/运行。
   - 说明：只引用 Iris 自己的 public 字段 `ShadowRenderer.ACTIVE`（非 Minecraft 类），`compileOnly` 足够；`modCompileOnly` 亦可。
3. **文档联动（可选，不在本任务写范围）**：`docs/04-compat-registry.md` 里 "Iris shadow-pass detection is not ported" 的旧结论现已过时，可让文档 owner 更新。

## 5. 风险 / 未验证

| 风险 | 说明 |
|---|---|
| 编译依赖未接线 | 现在 `IrisCompat` 引用 `net.irisshaders.iris.shadows.ShadowRenderer`，在 Lead 加 §4.2 依赖前 gradle 编译会报 "package net.irisshaders.iris... does not exist"；这是预期的接线项，不是代码错误（javac 手动带 jar 校验已通过） |
| Iris 字段名变化 | `ShadowRenderer.ACTIVE` 是 Iris 1.7.6 的字段；升级 Iris 大版本若改名，仅当 Iris 已安装时触发 `NoSuchFieldError`（嵌套类加载时），无 Iris 环境零影响 |
| 混入点耦合 | `@Redirect` 默认 `require=1`：若另一个 mod 先改写了 `Util.doFetchChoiceType` 的该调用，会 mixin apply 失败。本地无此类 mod；Forge 47.4.10 同款补丁说明该点是稳定目标 |
| C 的客户端/专服副作用 | 无 Iris 时 `isMainPass()` 与旧行为完全一致；装 Iris 时才改变 shadow pass 的丢弃逻辑，属恢复上游语义 |
| 未验证 | 未运行客户端/专服，未装 Iris 实测；上述验证步骤留给 Lead 冒烟。本次仅完成静态核对（javap + javac 类型检查） |
