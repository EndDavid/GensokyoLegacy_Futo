# PortingLib 35 模块全量内嵌、不裁剪；FCAP 补齐嵌入或依赖声明

移植版把 PortingLib 35 个模块（加 `reach-entity-attributes` 共 36 个嵌套 jar）全部内嵌进成品 jar，但源码真实引用只有 14 个模块。因为模块之间没有声明依赖、且多个模块通过注入接口作用在原版类上，静态无法证明"删掉零引用模块还安全"，裁剪收益又只有数百 KB，所以决定**保持全量内嵌、不裁剪**；同时 FCAP 不能停留在"只 `files()` 引入"，必须改成**嵌入或 `fabric.mod.json` 依赖声明**（至少其一）。

**Status**: accepted（2026-11-30）

## 背景

- 内嵌现状：`build.gradle` 对每个模块都 `modImplementation` + `include`（`build.gradle:188-193`），坐标走本地仓库 `libs-maven/`；成品 jar 的 `META-INF/jars/` 里 36 个嵌套 jar，共 1116 个 class / 3.3 MiB，成品 jar 10.7 MB。
- 使用率：源码 import 落在 **14 / 35 个模块**（40 种 FQN、158 行 import，集中在 `model_generators` 64、`fluids` 41、`base`/`entity` 各 11、`data` 10）；**21 个模块零引用**。
- 裁剪的障碍：35 个模块的 `fabric.mod.json` **模块间 depends 数为 0**，没有声明式依赖可推导；`extensions`/`fluids` 等模块通过 `loom:injected_interfaces` 向原版类挂接口，删模块可能连带影响别处的注入。要裁只能"删一个模块 → 跑客户端 + 专用服务器"逐个验证，成本大于收益。
- FCAP 现状（P1）：`build.gradle:197` 只有 `modImplementation files("libs/ForgeConfigAPIPort-...jar")`，**没有 `include`**，`fabric.mod.json` 的 `depends` 里也没有它；玩家漏装即 `NoClassDefFoundError: net/minecraftforge/common/ForgeConfigSpec`。`porting_lib_config` 不提供 `net.minecraftforge.*`，不能当替代；其 jar 内不含 night-config，与 FCAP 没有重复类冲突（`build.gradle:175-176` 那句"故意不引 `porting_lib_config`"的注释已过时）。

## 备选方案

| 方案 | 为什么没选 |
|---|---|
| **A. 裁到"实际被引用的 14 个模块"** | 模块间无 depends、injected interfaces 有连锁；必须对每个被删模块做客户端 + 服务端双端验证，工作量远超"少几百 KB + 少几个嵌套 mod"的收益；一旦上游新代码开始引用被裁模块，又得回滚。 |
| **B. 全部改用 Fabric API / 自研替换 PortingLib** | 模型生成器、流体、多部件实体、战利品修饰器、ToolAction 等功能簇在 Fabric API 没有对等物，等于重写；且 158 行 import 已深度绑定 PortingLib 类型。 |
| **C. 内嵌 + 裁掉 6 个"可裁候选"模块（`config`/`gametest`/`recipe_book_categories`/`obj_loader`/`model_builders`/`model_materials`，共 63 类）** | 收益约数百 KB，不是正确性问题；仍需双端验证，且 `porting_lib_config` 的裁剪会和 FCAP 的配置类归属纠缠。留作 P3 卫生项，不是本决策的一部分。 |
| **D. 全量内嵌 + FCAP 补齐（选定）** | 体积换稳定性：零引用模块不改变运行时行为（Fabric 只加载声明的入口/mixin），未来上游新增引用无需改构建；FCAP 补齐后消除"漏装即崩"的发布阻断。 |

## 决策

1. **PortingLib 35 个模块全量内嵌，不裁剪**；`libs/` 与 `libs-maven/` 两套逐字节重复副本的清理是 P3 仓库卫生问题，不是裁剪。
2. 把"内嵌"当作**发布形态的一部分**：模块清单固定为 36 个嵌套 jar，成品 jar 里必须能逐个列出；升级 PortingLib 时整组对齐 35 个坐标，不做"部分升级"。
3. **FCAP 不再裸 `files()` 引入**：改为 `include` 嵌入或 `fabric.mod.json depends` 声明（至少其一；嵌入体积 +约 1.2 MB、night-config 只有一份；选声明依赖则在 README 写安装说明）。
4. 对零引用模块的态度写死为"**内嵌但零引用不是缺口**"：不因"没人 import"而删，也不因"既然内嵌就必须用"而硬接。

## 后果

- **正面**：不需要每加一个模块就重跑双端验证矩阵；对上游后续版本的适配面窄（保持 35 个坐标整体对齐）；成品 jar 自包含，安装步骤简单。
- **负面**：成品 jar 里 3.3 MiB / 36 个嵌套 mod 会增加加载与审计噪音；`NOTICE`/licence 覆盖范围要包含全部内嵌库；`libs/` 与 `libs-maven/` 的重复副本让"到底哪套被命中"需要跑 gradle 才能定论（P3 清理）。
- **FCAP**：嵌入会增加体积但保证不漏装；只声明依赖则体积小、但必须让用户知道要装，否则仍是启动崩溃。
- **升级路径**：PortingLib 版本升级是全有或全无的整体操作；零引用模块若在未来被上游代码用到，无需改构建即可使用。

## 验证断言

- 成品 jar `META-INF/jars/` 列出全部 36 个嵌套 jar（35 个 `porting_lib_*` + `reach-entity-attributes`）。
- FCAP：`META-INF/jars/` 内出现 ForgeConfigAPIPort（若选嵌入），或 `fabric.mod.json` 的 `depends` 含 `forgeconfigapiport`（若选声明）；两种情况下"玩家未装 FCAP"都不再以 `NoClassDefFoundError: ForgeConfigSpec` 崩溃。
- `runServer`：36 个嵌套 mod 正常挂载；PortingLib 只产生 4 条预期内的 client-target mixin 警告（BoatRenderer / CreateWorldScreen / FishingHookRenderer / CreativeModeInventoryScreen），无其它异常。

## 证据入口

`docs/audit/D-portinglib-runtime.md` §1（模块清单/使用率/零引用判断/内嵌证据）、§6；`docs/audit/C-config-fcap.md` §4.6（FCAP 打包缺口）；`build.gradle:175-176,188-197`；`port/embedded-repo.txt`；`server-smoke.log:74-109,117-124`。

## Update 2026-11-30：FCAP 最终选"只声明依赖"，PortingLib 仍全量内嵌

- **PortingLib 维持全量内嵌**：成品 jar 内 36 个嵌套 jar（35 个 `porting_lib_*` + `reach-entity-attributes`），
  `runServer` 正常挂载且无异常。
- **FCAP 改为只声明依赖、不内嵌**。执行时先按"嵌入"方案落地（libs-maven + `include`），构建成功且
  `META-INF/jars/` 出现 FCAP；但随后反编译 Fabric Loader 0.16.14 的 `ModResolver` 确认：同一 mod id 出现两次
  （嵌套 FCAP + 玩家自装 FCAP）会抛 `ModResolutionException: duplicate mod %s` 并**启动失败**。FCAP 是玩家
  常装的 library，内嵌会让"已装 FCAP"的玩家崩溃，风险高于"漏装提示"。最终改为：
  - `fabric.mod.json`：`depends: {"forgeconfigapiport": ">=8"}`（漏装时加载器给出可读的缺依赖提示）；
  - `build.gradle`：`modImplementation files("libs/ForgeConfigAPIPort-v8.0.3-1.20.1-Fabric(1).jar")`，无 `include`；
  - 成品 jar 的嵌套 jar 数回到 36（无 FCAP）。
- 安装说明：玩家需自备 Forge Config API Port（与 GeckoLib/Trinkets/Patchouli 同类外部依赖）。

验证断言更新：

- `unzip -l build/libs/*.jar | grep META-INF/jars/` → 36 项，不含 FCAP；
- `fabric.mod.json` 的 `depends` 含 `forgeconfigapiport`；
- 故意不装 FCAP 时加载器报"缺 forgeconfigapiport"而不是 `NoClassDefFoundError`（机制上成立，未单独实机复测）。
