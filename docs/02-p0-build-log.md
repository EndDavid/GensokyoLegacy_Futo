# P0 / P0.5 施工记录（已完成）

> 日期：2026-11-21 夜
> 结论：**M0（工程能构建、dev 服务端起得来）与 P0.5（Porting Lib 装配探针）双双通过。**

---

## 1. 最终定版（已写进 `gradle.properties`）

| 项 | 值 | 为什么是这个值 |
|---|---|---|
| Gradle | **9.3.0**（wrapper） | 本机已缓存；8.12 也在，但见下一行 |
| Loom | **1.15.5** | Loom 1.6.x 与 1.7.4 都会调用 `Problems.forNamespace`，这是 Gradle 8.13+ 的 API → 跑在 8.12 上直接 `NoSuchMethodError`。而下载 Gradle 8.14 实测只有 **29 KB/s**（130 MB ≈ 75 分钟），不值得。1.15.5 是"本机能立刻用"的最低点 |
| Gradle daemon JVM | **JDK 21**（`D:/codename_EndDavid/hello java/jdk-21.0.2`） | Loom 1.15 硬要求；`JAVA_HOME` 为空，必须显式钉住 |
| 编译目标 | **Java 17**（toolchain + `release=17`） | 与上游一致；Java 21 只是构建宿主的要求，玩家侧无感 |
| Minecraft | 1.20.1 | — |
| Fabric Loader | **0.15.7** | Porting Lib 2.3.8 的 `depends` 下限 |
| Fabric API | **0.92.2+1.20.1** | 满足 Porting Lib 的 `>=0.91.0` |
| 映射 | `officialMojangMappings()` | 上游 Parchment/named 基本一致，源码几乎原样编译 |

> 注：若将来愿意花 75 分钟下载 Gradle 8.14，可以把 Loom 降到 1.6.12 —— 但**没有必要**：
> Loom 版本不影响产物，只影响构建脚本 API。

## 2. 依赖装配方式

- `libs/` 里放了 **从 `porting_lib-2.3.8` 拆出的 35 个模块 jar**（Loom 不展开 `files()` 的 JiJ，
  必须逐个拆），外加 `mixinextras-fabric-0.4.0-beta.2`、`reach-entity-attributes-2.4.0`、
  `porting_lib_config`、`core-3.6.6`、`toml-3.6.6`。
- `build.gradle` 用 `fileTree(dir:'libs', include:['porting_lib_*.jar', ...]).each { modImplementation files(it) }`。
- ForgeConfigAPIPort 8.0.3 单独 `modImplementation files(...)`（它自带 152 个 night-config 类）。

### 踩到的两个坑（都已解决）

1. **`porting_lib_config` 不能省。** 原计划"不引 config 以避免 night-config 与 FCAP 冲突"是错的：
   `porting_lib_base` 的 `ConfigCommand` 无条件引用 `porting_lib/config/ConfigType`，
   启动直接 `NoClassDefFoundError`。现已引入 config 模块。
2. **night-config 版本共存。** `porting_lib_config` 编译期对着 night-config 3.6.6；
   FCAP 8.0.3 把 night-config 打进了自己本体。目前**没有**把 `core-3.6.6` / `toml-3.6.6`
   加进构建（它们躺在 `libs/` 里但没被 fileTree 匹配），实测 dev 服务端能正常起——
   说明 FCAP 内嵌的那份够用。若后续出现 `NoSuchMethodError`，再把这两个 jar 加进去。

## 3. 验证结果

`.gradlew.bat build` → **BUILD SUCCESSFUL**，产物
`build/libs/gensokyolegacy-fabric-1.20.1-futo-1.0.7.2-futo.1.jar`。

`.gradlew.bat runServer`（`run/server.properties` 里端口改 **25566**，25565 被别的进程占着）→

```
[probe] FluidStack via Lazy: 1000 mB of WaterFluid$Source
[probe] registered block gensokyolegacy:probe_block
[probe] datapack registry listener attached
[probe] datapack registry hook fired          <- 关键：动态注册表钩子真的会触发
[probe] PartEntity present: ...PartEntity
Done (11.396s)! For help, type "help"
```

即：**Porting Lib 的四块地基（流体 / 注册 / 动态数据包注册表 / 多部位实体）在 1.20.1 Fabric 上全部立住。**

## 4. 遗留问题（下一步要处理）

1. **`Registry 'porting_lib:global_loot_modifier_serializers' was empty after loading`**
   （ERROR 级，不致命）。含义：porting_lib 的战利品序列化注册表没有条目。
   等到 P7 移植 `GLGLMProvider` / 3 个 `loot_modifiers` JSON 时，必须把序列化器注册进这个表，
   否则全局战利品修改器不会生效。
2. dev 服务端在 SERVER 环境下会刷一批 `@Mixin target ... was not found` 警告（客户端 mixin），
   属正常，不用管。
3. `run/` 与 `build/` 尚未加入 `.gitignore` 复核（目前用的是 TLM 的 .gitignore，需要按本工程调整）。

## 5. 下一步（M1）

1. 把上游 `backport` 分支的 `src/main/java` 全量拷进本工程（1244 个文件），先 `build` 看错误墙，
   按错误聚类的顺序补兼容层——这比"先写 30 个垫片再编译"更快定位真实缺口。
2. 同步搬 `src/main/resources`（703 png / 240 json / 73 nbt）与 `src/generated/resources`（2965 json），
   但**先剔除** `data/forge/**` 与 117 个含 `forge:` 的命名空间引用，避免误以为是资源缺失。
3. 27 条 AT 转 `accesswidener`，20 个 mixin 去 refmap。
