# M1 第一次错误墙（基线）

> ⚠️ 本文为历史记录，2026-11-30 现状以 `docs/07-progress-20261130.md` + `docs/audit/` 为准；已知过时点见 `07 §4`。

> 时间：2026-11-22
> 状态：上游 `backport` 分支 1244 个 java 文件已全量导入 `src/main/java`，
> 以 `officialMojangMappings()` + Porting Lib 2.3.8 + FCAP 8.0.3 + GeckoLib 4.8.5 编译。

## 0. 怎么复现这份数据

```bash
# Git Bash。PowerShell 版（port/scan-wall.ps1）已弃用：
# PS 5.1 会把子进程 stderr 包成 ErrorRecord 并按 80 列折行，中文还有 GBK/UTF-8 双重坑。
bash port/scan-wall.sh
```

脚本做的事：`gradlew dumpCompileClasspath` 拿到类路径 → python 生成 javac argfile →
**独立 javac**（绕开 Gradle，后者回传上千条诊断时会 OOM）→ python 聚合缺失包/符号/目录。
关键点：用 `JAVA_TOOL_OPTIONS='-Duser.language=en -Duser.country=US'` **强制英文诊断**，
输出变成 UTF-8 可解析的 `error: package X does not exist` / `symbol: class Y`，
不再依赖中文正则和代码页。

墙太大时的两个前置坑（已踩过）：
1. `gradlew compileJava` 在 3000 条诊断时把 daemon 撑爆（`Java heap space`）。
2. javac 的 argfile 里**反斜杠会被当转义**，路径必须写成正斜杠；文件也不能带 BOM，
   否则第一行报 `Invalid filename`。

## 1. 总量

| 指标 | 初版（1245 文件） | 移出 JEI 后（1236 文件） |
|---|---|---|
| javac 错误 | **6761** | **5950** |
| 缺失包（distinct） | 179 | 169 |
| 缺失符号（distinct） | 467 | 443 |

移除的是 `compat/jei`（8 个文件 + package-info）：JEI 是可选兼容，先移出源码集，
`port/held-back/jei` 保留原文件，P9 再接回来。

## 2. 按归属分组（仅统计「程序包不存在」共 2400 条）

| 归属 | 条数 | 处置 |
|---|---|---|
| 其它（有大量是 javac 把类名当包名，见 §4） | 795 | 需再细分 |
| **Forge 兼容层** `net.minecraftforge.*` | 302 | P1：自研 ~30 类 + Porting Lib |
| **l2serial**（serialization / network / util） | 288 | P3：最先做，因为几乎所有数据类都依赖 |
| **danmaku_api** | 258 | P5 |
| 自身（`dev.xkmc.gensokyolegacy.*`） | 196 | 多半是 datagen 与入口类，随主线消除 |
| **l2modularblock** | 158 | P4 |
| **Registrate** `com.tterrag.registrate.*` | 124 | P2 |
| **l2library** | 104 | P4 |
| JEI `mezz.jei.*` | 56 | 加 JEI Fabric jar，否则删 `compat/jei` |
| l2itemselector | 43 | P4 |
| 其它 L2 子库（tabs/screentracker/damagetracker） | 39 | P4 |
| fast_projectile_api | 23 | P5 |
| Curios `top.theillusivec4` | 14 | 写 Trinkets 适配层 |

## 3. 缺失符号 Top 15（跨包的真实缺口）

| 符号 | 条数 | 归属 |
|---|---|---|
| `类 SerialField` | 278 | l2serial `@Serialize` 注解 |
| `类 RawAnimation` | 183 (+171 变量) | GeckoLib 4.4→4.8 的**包路径**变化 |
| `类 SerialClass` | 153 | l2serial |
| `类 CardHolder` | 79 | danmaku_api |
| `类 BlockEntry` / `类 ItemEntry` | 73 / 60 | Registrate |
| `类 SubscribeEvent` | 72 | Forge 兼容层 |
| `类 FluidStack` | 62 | Porting Lib `fluids`（改 import 即可） |
| `类 RecordPacketBase` | 53 | l2serial |
| `类 DelegateBlock` / `BlockTemplates` | 47 / 47 | l2modularblock |
| `类 RegistrateBlockstateProvider` | 42 | Registrate datagen |
| `类 DataGenContext` | 40 | Registrate datagen |

## 4. 本轮的关键发现

### 4.1 GeckoLib：补线后 400+ 错误直接消失

第一版墙里 `software.bernie.geckolib.core.animation` 报"程序包不存在"，
根因不是版本不兼容——是 **`libs/` 里有 jar 但 `build.gradle` 没接线**。
接上 `geckolib-fabric-1.20.1-4.8.5` 及其 JiJ `mclib-20` 后，`RawAnimation` 类错误全部消失
（4.8.5 仍保留 `software.bernie.geckolib.core.animation` 包，与上游 4.4.9 一致）。

**教训：错误墙里"缺包"要先怀疑依赖没接，而不是 API 变了。**

### 4.2 顺手补齐的依赖（含 JiJ 拆包）

| jar | JiJ 需要单独拆出 |
|---|---|
| `geckolib-fabric-1.20.1-4.8.5` | `mclib-20` |
| `Patchouli-1.20.1-85-FABRIC` | `fiber-0.23.0-2` |
| `trinkets-3.7.2` | `cardinal-components-base/entity-5.2.0` |
| `TerraBlender-fabric-3.0.1.11` | `core/toml-3.6.7`（night-config） |
| `cloth-config-11.1.136` | `basic-math-0.6.1` |

### 4.3 删 datagen 不能整包删

试过把 `init/data/**` + `compat/datagen/**` 整体移出源码集（1171 文件），
错误不但没少，**反而多出一整批 `dev.xkmc.gensokyolegacy.init.data`（174）与
`GLLang.*`（约 200）**——因为 `init/data` 里混着两个**运行期必需**的类：

- `init/data/GLModConfig.java` —— 配置入口（`GLModConfig.SERVER` 有 29 处引用）
- `init/data/GLLang.java` —— 语言键枚举（`GLLang.ItemUmbrella` 等 200+ 处引用）

**结论：datagen 裁剪必须按文件挑**，只移出那些 `implements RegistrateXxxProvider` /
用 `net.minecraftforge.client.model.generators` 的类，`GLLang` 与 `GLModConfig` 留在原位。
已把两目录恢复。

### 4.4 JEI 未接线

`mezz.jei.*` 缺 56 条。要么加 JEI Fabric 1.20.1 jar，要么把 `compat/jei` 移出源码集。
建议后者（JEI 是可选兼容，放到最后做）。

## 5. 建议的施工顺序（按"错误数 / 实现成本"排）

1. **P1-A 事件总线 + `@Mod`/`@EventBusSubscriber` 垫片**（302 条里近半）：纯反射派发，
   TLM 已有 6 个类可抄。
2. **P3 l2serial**（288 + 278 + 153 + 53 条）：它是所有 `@Serialize` 数据类的地基，
   做完这一块，`content/**` 里大量文件会自然通过。
3. **P2 Registrate 子集**（124 + 73 + 60 条）：注册骨架，决定方块/物品/实体能否登记。
4. **P4 l2modularblock / l2library / l2itemselector**（158 + 104 + 43 条）。
5. **P5 danmaku_api / fast_projectile_api**（258 + 23 条）。
6. **P1-B 能力系统、流体、网络**（Forge 兼容层剩下的部分）。
7. **JEI / Curios 兼容**（56 + 14 条），放最后，可先移出源码集。

## 6. 尚未做的事

- `src/main/resources`（703 png / 240 json / 73 nbt）与 `src/generated/resources`（2965 json）
  还没搬进来——它们不影响编译，但影响 `runClient`。
- 27 条 AT 还没转 `accesswidener`；缺了它们，被 AT 打开的成员会报"无法访问"类错误
  （当前墙里还没显现，因为大多数引用先卡在缺包上）。
- 20 个 mixin 还没去 refmap、没核对 target。

---

## 7. 复扫记录（工具链切到 Git Bash + P1-A 起步）

| 步骤 | 错误总数 | 说明 |
|---|---|---|
| 基线（含 JEI） | 6761 | 依赖未接全时 |
| 接上 GeckoLib/Patchouli/Trinkets/TerraBlender + 移出 JEI | 5950 | — |
| 加事件总线垫片（P1-A 第一批） | **5779** | `net.minecraftforge.eventbus.api.*` + `@Mod`/`@EventBusSubscriber` |

垫片来源：`touhou_little_maid_futo` 的 `net/minecraftforge/` 兼容层，已搬入
`eventbus/api/{Event,SubscribeEvent,EventPriority,IEventBus,Cancelable}`、
`eventbus/impl/SimpleEventBus`、`fml/common/Mod`、`api/distmarker/{Dist,OnlyIn}`。

### 7.1 把"其它 421 条"拆开后的真实占比

`javac` 在遇到 `ModelFile.UncheckedModelFile` 这类写法时，会把**类名当包名**报
（`package ModelFile does not exist`），所以第一版分桶里有一大坨"其它"。拆开后：

| 归属 | 条数 | 备注 |
|---|---|---|
| **L2 栈合计** | **668** | l2serial 291、l2modularblock 158、l2library 122、itemselector 43、其它 42 |
| **danmaku / 投射物** | **358** | `DanmakuItems` 84、`danmakuapi.*` 259、fast_projectile 23 |
| **Registrate / datagen** | **~334** | `ModelFile` 97、providers 87、entry 20、loot 20、models 49 |
| **Forge 兼容层合计** | **~150** | 事件目录 53、capabilities 45、fluids 26、其它 26 |
| 可选兼容（youkaisfeasts / farmersdelight / kaleidoscope / displaydelight） | 19 | 建议同 JEI 一样移出 |
| 自身 | 少量 | datagen 与入口类 |

### 7.2 结论：下一步做 l2serial

L2 栈是最大一块（668），而 **l2serial 是 L2 栈的地基**：`@Serialize`／`SerialClass`／
`SerialField` 被 125 个模组文件使用，`RecordPacketBase` 是所有网络包的基类。
它一旦能编译，`content/**` 里大量数据类会连带通过，所以顺序是：

1. **P3 l2serial**（源码在 `_l2src/l2serial-1.2.8`，57 个文件，其中只有 8 个碰 Forge）
2. **P1-B Forge 事件目录**（把 `TickEvent`/`PlayerInteractEvent`/`LivingAttackEvent` 等
   具体事件类补上，并接到 Fabric 回调）
3. **P2 Registrate 子集**
4. **P4 l2modularblock / l2library**
5. **P5 danmaku**

另外，`compat/{youkaisfeasts,farmersdelight,kaleidoscope,displaydelight}` 这类**可选兼容**
建议先整体移出源码集（像 JEI 那样），把墙压到"主业"上，最后再逐个接回。

---

## 8. P3 完成：l2serial 已移植（−859 条）

| 步骤 | 错误总数 |
|---|---|
| 事件总线垫片 | 5779 |
| **l2serial 移植完成** | **4920 → 4917**（三处签名修正后） |

`dev/xkmc/l2serial/**` 自身编译错误 = **0**（最终复扫确认）。57 个源文件里只有 8 个碰 Forge，
实际改动集中在 5 个文件 + 3 个新垫片。

### 8.1 改了什么

| 文件 | 改动 |
|---|---|
| `network/BasePacketHandler.java` | **整体重写**：Forge `SimpleChannel` → Fabric 网络。线格式保持"varint 包 id + 原编码器写入的 body"，单 channel 按 direction 分发；`PacketDistributor` 的 5 种投递换成 `ServerPlayNetworking.send` / `PlayerLookup.tracking|around` / `ServerLifecycleHooks` |
| `serialization/custom_handler/StackHelper.java` | `ForgeRegistries.ITEMS/FLUIDS` → `BuiltInRegistries.ITEM/FLUID`；`CraftingHelper`、`FluidStack` 改用 Porting Lib 的同名类（API 完全一致） |
| `serialization/custom_handler/Handlers.java` | 同上；`enableVanilla` 的 `Supplier<IForgeRegistry<T>>` → `Supplier<Registry<T>>` |
| `serialization/custom_handler/RLClassHandler.java` | `ForgeRegistry` 的数字 id API → vanilla `Registry#getId/byId` |
| `serialization/custom_handler/StringRLClassHandler.java` | 同上，只用 `getKey/get` |

### 8.2 三个设计决定

1. **数字 id 一律不用。** 上游按"Forge 是否同步该注册表"决定用数字 id 还是 `ResourceLocation`；
   我们**全部用 `ResourceLocation`**。多几个字节，但彻底避开"两端数字 id 必须一致"这个
   Fabric 上无保障的前提。`RLClassHandler` 保留下来（公开 API），只是默认不再走它。
2. **`NetworkEvent.Context` 变成纯载体。** Fabric 本来就在主线程分发，所以
   `enqueueWork(Runnable)` 直接 `run()`，`setPacketHandled` 只记标志位。
   上游 125 个模组文件里没有一个直接用 `NetworkEvent`，只有 l2serial 基类用，风险可控。
3. **`FluidStack` 暂时用 Porting Lib 的那份。** 模组自己有 18 个文件 import
   `net.minecraftforge.fluids.FluidStack`，那份垫片留到 P1-B 统一做；届时要让
   l2serial 的 handler 跟着换成垫片类型（已在该文件留 TODO 位置）。

### 8.3 新增的 Forge 垫片

| 类 | 作用 |
|---|---|
| `net.minecraftforge.network.NetworkDirection` | `PLAY_TO_CLIENT` / `PLAY_TO_SERVER` 枚举 |
| `net.minecraftforge.network.NetworkEvent` | 带 `getSender/getDirection/enqueueWork/setPacketHandled` 的 `Context` |
| `net.minecraftforge.fml.loading.FMLEnvironment` | `dist`（由 `FabricLoader#getEnvironmentType()` 求得） |

### 8.4 下一步

剩下的大块：danmaku_api 259、Forge shim 253、l2modularblock 158、Registrate 142、l2library 105。
按"地基优先"，建议先 **l2library**（它给 l2modularblock / l2itemselector / 网络包配置层提供基类），
再 l2modularblock（方块系统，158），然后 Registrate（注册骨架，142 + providers）。

---

## 9. l2library 阶段：搬入 + 注册表垫片（4917 → 4753）

l2library 的 190 个源文件已全部搬入 `dev/xkmc/l2library/**`。

| 步骤 | 错误总数 | l2library 自身错误 |
|---|---|---|
| l2serial 完成 | 4917 | — |
| 搬入 l2library | 4793 | 571 |
| 补 `net.minecraftforge.registries` 垫片 | **4753** | 552 |

注意第一行到第二行：总数只降了 124，因为 l2library **自己**带进来 571 个错误，
同时**替模组消掉了** 105 个"找不到 dev.xkmc.l2library"的错误。

新增垫片（0 编译错误）：`IForgeRegistry`、`SimpleForgeRegistry`、`ForgeRegistries`（含 `Keys`）、
`RegistryManager`。`ForgeRegistries` 的 14 个成员全部映射到 `BuiltInRegistries`；
`Keys.BIOME_MODIFIERS` / `GLOBAL_LOOT_MODIFIER_SERIALIZERS` 是 Forge 独有注册表，
先声明成独立 `ResourceKey` 保证编译，P7 再接 Porting Lib 的实现。

### 9.1 l2library 错误归因（64/190 个文件有错，126 个已编译通过）

| 归属 | 错误数 | 代表文件 |
|---|---|---|
| 依赖 Registrate 的文件 | **201** | `base/L2Registrate`（56） |
| 流体系统（`IFluidHandler`/`FluidStack`） | **89** | `base/tile/BaseTank`（47）、`CombinedTankWrapper`（42） |
| Forge 事件 / 注册表事件 | 22 | `init/L2Library` |
| 配方构建器（`ShapedRecipeBuilder` 私有成员等） | 52 | `serial/recipe/Custom*Builder`、`BaseRecipeCategory` |
| 其它（capability、patchouli、effects） | ~85 | `GeneralCapabilitySerializer`、`PatchouliHelper`、`EffectUtil` |

### 9.2 结论：依赖顺序要改 —— Registrate 必须先于 l2library

`L2Registrate extends com.tterrag.registrate.AbstractRegistrate`，所以 l2library 有 201 个错误
在 Registrate 到位之前**无法消除**。原先计划里的 "l2library → Registrate" 顺序是错的，
正确顺序是：

1. **Registrate 子集**（同时解掉模组 `init/registrate` 那 142 条）
2. **Forge 流体垫片**（解 l2library 89 条 + 模组 18 个文件）
3. **l2library 收尾**（剩余 capability / 事件 / 配方）
4. l2modularblock → itemselector → danmaku

---

## 10. Registrate 起步（4753 → 4701）

从 `tterrag1098/Registrate` 的 `1.20` 分支拉到源码（70 个 java），只搬**运行期**部分：
`providers/`（datagen 全套）与 `BiomeBuilder` 直接删掉，进树 42 个文件。

> `gh-proxy.com` 这一轮开始返回 403（`Access to proxy rules is forbidden on this hostname`），
> 直连 `codeload.github.com` 反而通（135 KB，秒级）。以后 GitHub 先试直连。

### 10.1 Registrate 内部的 Forge 依赖清单（按引用文件数）

| Forge 依赖 | 文件数 | 处置 |
|---|---|---|
| `registries.RegistryObject` | 18 | **已实现**（本轮） |
| `registries.ForgeRegistries` | 9 | 已有 |
| `fml.DistExecutor` / `api.distmarker.Dist` | 6 / 6 | `Dist` 已有；`DistExecutor` 待补 |
| `fml.event.lifecycle.FMLClientSetupEvent` / `FMLCommonSetupEvent` / `FMLLoadCompleteEvent` | 3 / 1 / 1 | 空事件类 + 转发到 Fabric 生命周期 |
| `fluids.ForgeFlowingFluid` / `fluids.FluidType` | 3 / 3 | 接 Porting Lib 的 `BaseFlowingFluid` / `FluidType` |
| `registries.RegisterEvent` / `NewRegistryEvent` / `RegistryBuilder` / `DataPackRegistryEvent` | 2 / 1 / 1 / 1 | 注册期事件垫片 |
| `eventbus.api.{IEventBus,EventPriority,Event}` | 2 / 2 / 1 | 已有 |
| `fml.util.ObfuscationReflectionHelper` | 2 | 直接转 `ReflectionHelper`（Fabric 无混淆，名字即真名） |
| `common.util.Lazy` / `NonNullFunction` | 2 / 1 | Porting Lib `Lazy` 已有 |
| `client.event.{RegisterColorHandlersEvent,EntityRenderersEvent}` | 2 | 客户端注册事件 |
| `common.{MinecraftForge,ForgeSpawnEggItem,IForgeMenuType,IIngredientSerializer}` | 各 1 | 分别处理 |
| `network.NetworkHooks` | 1 | Porting Lib 已有同名类 |
| `fml.javafmlmod.FMLJavaModLoadingContext` | 1 | 待补 |
| `event.BuildCreativeModeTabContentsEvent` / `event.entity.EntityAttributeCreationEvent` | 1 / 1 | 物品栏页签 / 属性注册 |
| `data.event.GatherDataEvent` / `data.loading.DatagenModLoader` | 1 / 1 | datagen 已放弃 → 桩 |
| `client.model.generators.BlockStateProvider$ConfiguredModelList` | 1 | 仅 datagen 路径 → 桩 |

### 10.2 当前墙的归属拆分

| 归属 | 错误行数 |
|---|---|
| 模组自身 `dev.xkmc.gensokyolegacy` | 3782 |
| l2library | 487 |
| **Registrate** | **432** |

最痛的单个文件仍是 `com/tterrag/registrate/AbstractRegistrate`（160），
其次是 `init/registrate/GLItems`（91）——两者都在等同一批生命周期/注册期事件垫片。

### 10.3 下一步（按依赖序，一次一批）

1. `DistExecutor`、`FMLJavaModLoadingContext`、生命周期事件（`FMLCommonSetupEvent` 等）
2. `RegisterEvent` / `NewRegistryEvent` / `RegistryBuilder` / `DataPackRegistryEvent`
3. `ObfuscationReflectionHelper` → 直接反射（Fabric 运行时无混淆）
4. `ForgeFlowingFluid` / `FluidType` → Porting Lib `BaseFlowingFluid` / `FluidType`
5. 客户端注册事件（`RegisterColorHandlersEvent`、`EntityRenderersEvent`）
6. `IForgeMenuType`、`ForgeSpawnEggItem`、`BuildCreativeModeTabContentsEvent`、`EntityAttributeCreationEvent`

---

## 11. 第 1 批垫片 + Lombok（4701 → 2355，腰斩）

### 11.1 新增的垫片

| 类 | 说明 |
|---|---|
| `fml.DistExecutor` | `runWhenOn` / `safeRunWhenOn` / `unsafeRunWhenOn` / `callWhenOn`，保留 `Supplier<Supplier<Runnable>>` 的双层形状（源码兼容），实现只是环境判断 |
| `fml.event.IModBusEvent` | mod 总线事件标记 |
| `fml.event.lifecycle.ParallelDispatchEvent` | `enqueueWork(...)` 改为**内联执行**：Fabric 的初始化阶段本来就在注册表冻结之前，顺序等价 |
| `FMLCommonSetupEvent` / `FMLClientSetupEvent` / `FMLLoadCompleteEvent` | 三个生命周期事件 |
| `fml.javafmlmod.FMLJavaModLoadingContext` | 全局 mod 总线（`SimpleEventBus`）+ `fireCommonSetup/fireClientSetup/fireLoadComplete` 供入口点按 Forge 顺序触发 |
| `fml.util.ObfuscationReflectionHelper` | Fabric 无 SRG，`findField/findMethod` 直接按真名反射 |
| `registries.RegistryObject.empty()` | Registrate 用反射取这个名字构造 EMPTY 单例 |

### 11.2 Lombok 接进构建

Registrate 源码用 `@Getter`/`@RequiredArgsConstructor`/`@Log`/`@Delegate`。处理方式：
`libs/lombok-1.18.30.jar` 作为 `compileOnly` + `annotationProcessor`，扫描脚本去掉 `-proc:none`。

**这是本轮数字腰斩的真正原因**：`RegistryEntry` 用 `@Delegate` 转发 `RegistryObject` 的约 30 个方法，
没有 Lombok 时模组里每一次 `entry.get()` / `isPresent()` 都是一个错误。

| 归属 | 上一轮 | 本轮 |
|---|---|---|
| 模组 | 3782 | **1841** |
| l2library | 487 | **216** |
| registrate | 432 | **298** |
| 合计 | 4701 | **2355** |

> 注：javac 报完 2355 条后以退出码 4 结束（会打印 `printing javac parameters`）。
> 两次复跑数字完全一致（加 `-J-Xmx3g` 也一样），说明诊断是完整的，属编译器收尾异常。

### 11.3 一个新结论：datagen 不能"砍掉"，但可以"架空"

原计划是整体丢弃 datagen。实际搬入后发现有 69 个模组文件触及 datagen API——
因为 **provider 类型是注册 DSL 的一部分**（`blockstate(ctx -> ...)`、`.loot((t,b) -> ...)`），
不是独立的数据生成脚本。所以正确做法是：

- **重新引入 `providers` 包**，把生成器适配到 Porting Lib 的 `porting_lib_model_generators`
  （`ModelBuilder`/`BlockStateProvider`/`ItemModelProvider` 与 Forge 版同构）；
- `GatherDataEvent` 保持不触发（不跑 datagen），于是这些 provider 只是**类型占位**，
  编译期通过、运行期永不执行。

### 11.4 下一批（batch 2）

1. `RegisterEvent` / `NewRegistryEvent` / `RegistryBuilder` / `DataPackRegistryEvent`（小，解 `AbstractRegistrate` 核心流程）
2. `providers` 包（按上面方式架空）
3. `ForgeFlowingFluid` / `FluidType` → Porting Lib（解 `FluidBuilder` 82 条 + l2library `BaseTank` 47 条）
4. 客户端注册事件（`RegisterColorHandlersEvent` / `EntityRenderersEvent`）与 `IForgeMenuType` 等零散项

---

## 12. batch 2：注册期事件（2355 → 2335）

新增：

| 类 | 说明 |
|---|---|
| `registries.RegisterEvent` | 带 `getRegistryKey()` + `register(key, Consumer<Registry<T>>)` + `register(key, id, Supplier)`；`all()` 枚举所有可注册表（内建 + 模组自建） |
| `registries.NewRegistryEvent`（含 `Create` 子类） | `create(RegistryBuilder)` 建自建注册表 |
| `registries.RegistryBuilder<T>` | `setName/setType/disableSaving/disableSync/hasTags/onCreate`；`build()` 用 `MappedRegistry` 建真实注册表 |
| `registries.DataPackRegistryEvent.NewRegistry` | `dataPackRegistry(key, codec[, networkCodec])`，请求记入 `PENDING` 等 Porting Lib 桥接 |
| `RegistryManager` | 新增自建注册表表（`OWN`），`getRegistry` 先查它再查 `BuiltInRegistries` |
| `RegistryObject.updateReference(RegisterEvent)` | 懒查找刷新 |
| `FMLJavaModLoadingContext.fireRegistries()` | 先 `NewRegistryEvent`，再逐个注册表 `RegisterEvent` |

结果：registrate 284（−14）、l2library 212（−4）、模组 1839（−2）。降幅小，因为
`AbstractRegistrate` 剩下的 136 条里绝大多数来自 **`providers` 包缺失**，而不是注册期事件。

### 12.1 结论：providers 是最后一块结构性缺口

`providers` 是注册 DSL 的类型参数来源（`blockstate(ctx -> ...)`、`.loot((t, b) -> ...)`、
`.lang(...)`），所以它同时卡着 Registrate（~136）与模组 69 个文件。

下一轮的做法（已确认可行）：

1. 从 `_reg` 里**恢复**原版 `providers/` 源码，不重写；
2. 把 import 换到 Porting Lib 的同构实现：
   - `net.minecraftforge.client.model.generators.*` → `io.github...porting_lib.models.generators.*`
   - `ExistingFileHelper` → `porting_lib.data.ExistingFileHelper`
   - loot tables 的 Forge 包装 → vanilla `BlockLootSubProvider` / `EntityLootSubProvider`
3. `GatherDataEvent` 用我们自己的桩（不触发 → provider 只是类型占位）。

Porting Lib 的 `BlockStateProvider` 构造器与 Forge 版一致（`DataGenerator, String modid, ExistingFileHelper`），
所以这一步主要是改 import 与少数基类，不是重写。

### 12.2 顺带记录

- `javac` 仍以退出码 4 收尾（报完错后打印 `printing javac parameters`）。两次复跑数字一致；
  疑与 Lombok 代理 + 大量诊断有关，暂不影响分析。
- 当前墙：模组 1839 / registrate 284 / l2library 212。

---

## 13. providers 恢复（2335 → 1998）

从 `_reg` 恢复 `providers/`（19 个文件），并把基类换到 Porting Lib 的同构实现。

### 13.1 改了什么

| 项 | 处理 |
|---|---|
| `net.minecraftforge.client.model.generators.BlockStateProvider` | → `porting_lib.models.generators.block.BlockStateProvider` |
| `...ItemModelProvider` / `ItemModelBuilder` | → `porting_lib.models.generators.item.*` |
| `...VariantBlockStateBuilder` / `MultiPartBlockStateBuilder` | → `porting_lib.models.generators.block.*` |
| `...ModelFile(.UncheckedModelFile)` | → `porting_lib.models.generators.ModelFile(.UncheckedModelFile)` |
| `net.minecraftforge.common.data.ExistingFileHelper` | → `porting_lib.data.ExistingFileHelper` |
| `net.minecraftforge.common.Tags` | → `porting_lib.tags.Tags` |
| `RegistrateRecipeProvider` 的 GENERATED 段（596→309 行） | **删除**：它镜像的是 Forge 对 `RecipeProvider` 的补丁签名（`FeatureFlagSet`、protected `saveAdvancement`/`buildAdvancement`），原版 1.20.1 没有；datagen 不跑，删掉无副作用 |

新增垫片：`fml.LogicalSide`、`common.data.LanguageProvider`（累积条目、不写文件）、
`data.event.GatherDataEvent`（**永不触发**，`getLookupProvider()` 显式抛异常说明原因）。

### 13.2 数字

| 归属 | 恢复前 | 恢复后 | 删 GENERATED 段后 |
|---|---|---|---|
| 模组 | 1839 | 1555 | **1555** |
| registrate | 284 | 335 | **264** |
| l2library | 212 | 178 | **178** |
| 合计 | 2335 | 2069 | **1998** |

恢复 providers 时 registrate 一度 +51（providers 自带错误），删掉 GENERATED 段后回落到 264，
模组侧则一口气降了 284——说明 provider 类型确实是大量注册代码的编译前提。

### 13.3 下一批：流体

`registrate` 剩下的 264 条里，`FluidBuilder` 36 条 + `AbstractRegistrate` 的 fluid 导入占大头；
l2library 的 `BaseTank` 19 + `CombinedTankWrapper` 18 也是同一件事。

做法：把 `net.minecraftforge.fluids.*` 接到 Porting Lib——
`FluidType` → `porting_lib.fluids.FluidType`、`ForgeFlowingFluid` → `porting_lib.fluids.BaseFlowingFluid`、
`FluidStack` 已有同构实现。这一步同时会解掉模组 18 个 import `FluidStack` 的文件。

其余零散项：`BuildCreativeModeTabContentsEvent`、`DatagenModLoader`、`IForgeMenuType`、
客户端注册事件（`RegisterColorHandlersEvent` / `EntityRenderersEvent`）。

---

## 14. 流体批次（1998 → 1686）

### 14.1 改 import（29 个文件）

Porting Lib 的 `BaseFlowingFluid` / `FluidType` 与 Forge 版**结构完全同构**（连
`Properties` / `Source` / `Flowing` 三个嵌套类都对得上），所以直接改 import，不写垫片：

| Forge | Porting Lib |
|---|---|
| `net.minecraftforge.fluids.FluidStack` | `porting_lib.fluids.FluidStack`（21 文件） |
| `net.minecraftforge.fluids.FluidType` | `porting_lib.fluids.FluidType`（8 文件） |
| `net.minecraftforge.fluids.ForgeFlowingFluid` | `porting_lib.fluids.BaseFlowingFluid`（5 文件） |

`FluidStack` 的方法面也对得上：`getFluid/getAmount/setAmount/grow/copy/isEmpty/getTag/hasTag/setTag/isFluidEqual/getDisplayName` 全有，
`loadFluidStackFromNBT` / `writeToNBT` / `readFromPacket` / `writeToPacket` 也都在。

### 14.2 新增：流体能力接口

`net.minecraftforge.fluids.capability.IFluidHandler`（含 `FluidAction` 枚举）与 `IFluidHandlerItem`：
保持 Forge 的词汇，因为 `BaseTank` / `HexBrewWrapper` 直接实现它，炼金锅整套都讲这个接口。
与 Fabric `Storage<FluidVariant>` 的适配放在 `FluidUtil`（**下一批**，见 14.4）。

### 14.3 顺带清掉的三处（−122 条）

| 问题 | 处理 |
|---|---|
| `javax.annotation.Generated`（51 条） | JSR-305 里没有这个注解；它只出现在被我们删掉的 generated 段，连 import 一起删 |
| `ForgeFlowingFluid` 残留（20 条） | 首轮改名只覆盖了带点的用法，裸类型名（`Class<ForgeFlowingFluid>`）漏了，全局替换 |
| `net.minecraftforge.client.model.generators` 残留（50 条） | 模组侧还有 `ModelFile`/`ModelBuilder` 导入，一并换到 Porting Lib |

### 14.4 数字

| 归属 | 本轮开始 | 流体改 import | 清残留后 |
|---|---|---|---|
| 模组 | 1555 | 1481 | **1434** |
| registrate | 264 | 185 | **111** |
| l2library | 178 | 142 | **141** |
| 合计 | 1998 | 1808 | **1686** |

### 14.5 剩下的聚类（复扫结果）

| 缺口 | 条数 | 归属 |
|---|---|---|
| `CardHolder` / danmaku 包 | ~280 | P5 弹幕 |
| `l2modularblock`（`DelegateBlock` 47、`DefaultStateBlockMethod` 17 …） | ~112 | P4 |
| `net.minecraftforge.common.capabilities`（`Capability` 19 …） | 58 | P1 能力系统 |
| `PlayerSlot` 20 / `Ticker` 19 | ~40 | l2library 收尾 |
| `FluidUtil` 的 6 个静态方法 + `PlayerInvWrapper` | ~30 | 需要 items 垫片 + 在 Fabric transfer 上实现 |

下一批建议按"地基"顺序：**items 垫片 + FluidUtil 实现**（解炼金锅）→ **Forge 事件目录**
（`TickEvent`/`LivingAttackEvent` 等，事件处理器那一堆）→ **能力系统（Attachment）** → 弹幕 → l2modularblock。

---

## 15. items 垫片 + FluidUtil（1686 → 1662）

数字只降 24，但这一批的意义是**把两块运行期地基补齐**，垫片自身 0 编译错误。

### 15.1 `net.minecraftforge.items`（9 个文件用到）

| 类 | 说明 |
|---|---|
| `IItemHandler` / `IItemHandlerModifiable` | Forge 的槽位式物品库存接口 |
| `ItemStackHandler` | NBT 自动序列化，**保持 Forge 的 NBT 形状**（`Size` + `Items[Slot/id/Count/tag]`），旧存档能直接读 |
| `ItemHandlerHelper` | `insertItem` / `insertItemStacked` / `canItemStacksStack` |
| `SlotItemHandler` | 菜单槽，背后是 handler 而不是 `Container`（内部用空容器占位） |
| `wrapper.InvWrapper` | 把任意 vanilla `Container`（箱子/熔炉/玩家背包）包成 handler |
| `wrapper.PlayerInvWrapper` | 玩家主背包 36 格（排除护甲与副手，与 Forge 一致） |
| `wrapper.EmptyHandler` | 0 槽单例 |

### 15.2 `FluidUtil` + `FluidActionResult`

Porting Lib 的 `FluidUtil` 只有一个 `getTranslationKey`，没有容器搬运逻辑，所以自己实现：

- 容器解析：`Map<Item, Function<ItemStack, IFluidHandlerItem>>` 注册表，内置桶（`BUCKET`/`WATER_BUCKET`/`LAVA_BUCKET`，1000 mB）；
- `getFluidHandler` / `getFluidContained`；
- `tryEmptyContainer` / `tryFillContainer`：先 SIMULATE 试算，`doTransfer` 时才 EXECUTE（与 Forge 相同的两段式）；
- `...AndStow`：搬运后把结果容器塞进背包，剩下的留在手上（正好对应炼金锅 `player.setItemInHand(hand, ans.getResult())` 的写法）。

`register(Item, factory)` 是留给模组自己的钩子——六种 `HexBrew` 药水瓶走这里注册
（`HexBrewWrapper` 本身就是 `IFluidHandlerItem`）。

### 15.3 当前墙

| 归属 | 上一个批次 | 本批 |
|---|---|---|
| 模组 | 1434 | **1411** |
| registrate | 111 | **111** |
| l2library | 141 | **140** |
| 合计 | 1686 | **1662** |

### 15.4 剩下的六个聚类（复扫）

| 缺口 | 条数 |
|---|---|
| `dev.xkmc.l2modularblock`（`DelegateBlock` 47） | 112 |
| `dev.xkmc.danmakuapi`（`CardHolder` 77、`ItemBulletEntity` 19） | ~200 |
| `net.minecraftforge.common.capabilities`（`Capability` 19） | 58 |
| `dev.xkmc.l2itemselector.wheel` | 31 |
| `PlayerSlot` 20 / `Ticker` 19（l2library 内部） | ~40 |

下一批建议二选一：
- **l2modularblock**（112，纯方块系统，无运行期风险，收益确定）；
- **能力系统 → Attachment**（58，风险最高、也是 71 个 `GLMeta` 文件的地基，越早做越能暴露问题）。

---

## 16. 能力系统（1662 → 1570）

### 16.1 关键设计决定：不往原版类注入接口

Forge 把 `ICapabilityProvider` 补丁进 `Entity` / `Level` / `LevelChunk` / `BlockEntity`，
所以 `player.getCapability(CAP)` 能直接调用。Fabric 上有两条路：

| 方案 | 代价 |
|---|---|
| A. `loom:injected_interfaces` 把接口注入原版类 | 依赖 Loader 的注入特性；给 `Entity` 加默认方法，后面与其它 mod 冲突面大 |
| **B. 不改原版，改查询点**（采用） | 需要改 L2 的 holder 与 3 个小门面（`AttVal`/`AttType`/`AttReg`） |

选 B 的原因：整个模组的能力查询**只经过** `GLMeta` → `AttVal` → `GeneralCapabilityHolder` 这一条路，
没有一处直接调用 `entity.getCapability(...)`。所以只要把这一处改成走全局 store，就完全不需要碰原版类。

### 16.2 新增（`net.minecraftforge.common.capabilities`）

| 类 | 作用 |
|---|---|
| `Capability<T>` | 按名字唯一的能力键（`equals` 按名字，保证 `cap == holder.capability` 成立） |
| `CapabilityToken<T>` | `new CapabilityToken<>() {}` 的匿名类名即唯一键，无需 ASM |
| `CapabilityManager` | 由 token 类名派生 `ResourceLocation` 并缓存单例 |
| `ICapabilityProvider` / `ICapabilitySerializable` | 描述 provider（不再要求原版类实现） |
| `AttachCapabilitiesEvent<T>` | 移到 `net.minecraftforge.event`（与 Forge 同包名） |
| `CapabilityStore` | 对象身份表 + **首次查询时惰性触发 attach**；`setAttacher(...)` 由模组注入 |
| `LazyOptional` | `of/empty/cast/resolve/isPresent/ifPresent/orElse/orElseGet/map/flatMap/addListener/invalidate` |

### 16.3 L2 与模组的改动

- `GeneralCapabilityHolder.get/isProper`：`e.getCapability(cap)` → `CapabilityStore.get(e, cap)`；
  泛型约束从 `E extends ICapabilityProvider` 放开为 `E`；
- `PlayerCapabilityHolder.get`：删掉 `reviveCaps()/invalidateCaps()`，直接走 `super.get`；
- `AttVal`/`AttType`/`AttReg`：去掉 `ICapabilityProvider` 约束；
- `GensokyoLegacy.attach(AttachCapabilitiesEvent)` → `attach(Object)`，并在静态块里
  `CapabilityStore.setAttacher(GensokyoLegacy::attach)`。

### 16.4 还没做（重要，R2 仍未关闭）

**持久化没有实现。** 目前能力数据存在 `WeakHashMap` 里：存档 → 退出 → 重进会丢，
甚至换维度重建实体也会丢。Forge 的做法是把 `ICapabilitySerializable` 的 NBT 写进实体的
`ForgeCaps` 标签。

下一步的具体方案（已想清，二选一）：

1. **mixin 存档钩子**：`Entity#addAdditionalSaveData/readAdditionalSaveData` 与
   `ChunkSerializer#write/read` 上各挂一个注入，读写 `ForgeCaps` 复合标签；
2. **Fabric Attachment 承载**：给 Entity / Chunk / Level 各注册一个
   `AttachmentRegistry.createPersistent(..., CompoundTag.CODEC)`，由钩子把 provider 的 NBT 写进去。

无论哪条，都需要"保存时从 provider 序列化"这一步——这正是 `ICapabilitySerializable` 的用途，
接口已经就位。

### 16.5 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 1411 | **1345** |
| registrate | 111 | **111** |
| l2library | 140 | **114** |
| 合计 | 1662 | **1570** |

---

## 17. 能力系统补完（1570 → 1544）

上一版只做了"能编译"，这一版按上游语义补齐。目标：**功能对标 Forge 的 capability 生命周期**。

### 17.1 补了什么

| 上游行为（Forge） | 本移植实现 |
|---|---|
| `AttachCapabilitiesEvent` 由原版类触发 | `CapabilityStore.ensureAttached` 首次查询时触发，**并遵守 `holder.shouldHaveCap` 谓词** |
| `Entity#saveWithoutId/load` 写 `ForgeCaps` | `CapabilityEntityMixin` 的同名注入，**标签名保持 `ForgeCaps`**（与 Forge 存档可互换） |
| `ChunkSerializer` 写 chunk 的 `ForgeCaps` | `ChunkSerializerMixin`（save/read 两端）+ `ChunkCaps` 工具类 |
| `Entity#remove` 时 `invalidateCaps()` | `CapabilityEntityMixin` 在 `remove` 后调 `CapabilityStore.invalidate` |
| `PlayerLoggedInEvent` → 全量同步 | `ServerPlayConnectionEvents.JOIN` |
| `PlayerEvent.Clone` → 复制 + `onClone(wasDeath)` + 同步 | `ServerPlayerEvents.COPY_FROM`（第三参 `alive` 取反即 `wasDeath`） |
| `PlayerEvent.StartTracking` → 同步给追踪者 | `EntityTrackingEvents.START_TRACKING` |
| `TickEvent.PlayerTickEvent` → `holder.tick()` | `ServerTickEvents.END_WORLD_TICK` 遍历玩家 |

新增 `dev.xkmc.l2library.init.events.CapabilityEvents`，替代上游的 `BaseCapabilityEvents`
（后者已删除，避免两套监听器同时存在）。

### 17.2 顺带补的四个小垫片

`fml.ModList`（→ `FabricLoader#isModLoaded`）、`common.MinecraftForge`（全局事件总线）、
`common.capabilities.RegisterCapabilitiesEvent`（空事件，数据能力走 store 不需要它）、
`common.crafting.CraftingHelper`（转发 Porting Lib 的同名实现）。

### 17.3 现状：编译层面"完整"

`CapabilityEvents`、`L2Library`、`CapabilityEntityMixin`、`ChunkSerializerMixin`、`ChunkCaps`、
`CapabilityStore` 全部 **0 编译错误**。

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 1345 | **1337** |
| registrate | 111 | **110** |
| l2library | 114 | **97** |
| 合计 | 1570 | **1544** |

### 17.4 仍待运行时验证（不隐瞒）

1. **mixin 目标签名是推断的**：`Entity#saveWithoutId/load/remove`、`ChunkSerializer#save/read`
   在 Mojang 映射下的描述符只能靠编译期推断，`defaultRequire: 1` 下若签名不符会在启动时**硬失败**。
   这是能力系统最大的未验证点，第一次 `runServer` 就能暴露。
2. **客户端侧**：`PlayerCapToClient` 在客户端落数据依赖同一套 store；玩家实体在客户端存在，
   惰性 attach 应能工作，但未实测。
3. **Level 能力**（`LevelAreaAttachment`）：Forge 本身不持久化 Level 能力（每会话重建），
   本实现同样只存在内存里，行为一致。

---

## 18. runServer 尝试 + mixin 静态验证

### 18.1 runServer 仍然起不来（而且原因不是 mixin）

```
> Task :compileJava FAILED
  100 errors
BUILD FAILED in 6s
```

`runServer` 依赖 `compileJava`，1544 个编译错误一个都没消，所以根本到不了启动阶段。
这与垫片质量无关——**编译未过是唯一阻塞点**。

### 18.2 于是改成静态验证 mixin 目标（这活本来也该做）

新增 `port/check-mixins.py`：解析 `mixin/` 下每个 `@Mixin(X.class)` 与 `@Inject(method="…")`，
把简单类名经 import 解析成全限定名，再用 `javap` 在**已重映射的 1.20.1 jar** 上核对成员是否存在。
这正是 mixin 处理器在加载时做的事，只是提前到构建前。

结果：**16/16 通过**（含上游搬来的 13 个 mixin + 我们新写的 3 个）。

### 18.3 顺手抓到一个真 bug

第一版 `ChunkSerializerMixin` 假设 `read(...)` 返回 `ChunkAccess`，实际签名是：

```java
public static ProtoChunk read(ServerLevel, PoiManager, ChunkPos, CompoundTag);
```

返回值是 **`ProtoChunk`**，此时区块还没有能力；真正的 `LevelChunk` 是之后由提升构造器
`LevelChunk(ServerLevel, ProtoChunk, PostLoadProcessor)` 建出来的。
Forge 是靠改 `read` 的返回类型来写能力的，我们改不了原版签名，于是改成：

1. `read` 的 `@RETURN` 把 `ForgeCaps` NBT **暂存**到 `ChunkCaps.PENDING`（按 ProtoChunk 身份）；
2. 新增 `LevelChunkMixin` 在提升构造器 `@TAIL` 里取回并写入真正的 `LevelChunk`。

`ChunkSerializer.write`（不是 `save`）的签名也一并核对过。

> 这个 bug 编译期完全看不出来，`defaultRequire: 1` 下会在启动时硬失败。
> 用户提的"先跑一次"虽然被编译挡住，但**查签名这一步确实值回票价**。

### 18.4 现在的验证链条

| 层 | 工具 | 状态 |
|---|---|---|
| 全量编译错误 | `port/scan-wall.sh` | 1544 |
| 真构建闸门 | `gradlew compileJava` | 失败（6s，报前 100 条） |
| mixin 目标存在性 | `port/check-mixins.py` | **16/16 通过** |
| 运行时行为 | `runServer` | **被编译阻塞** |

---

## 19. l2modularblock（1544 → 1207）

### 19.1 搬入与耦合点

61 个源文件搬进 `dev/xkmc/l2modularblock/**`，**自身 0 编译错误**。它的 Forge 耦合只有 5 处：

| 耦合 | 处理 |
|---|---|
| `net.minecraftforge.common.ToolAction`（2 文件） | → `porting_lib.tool.ToolAction`（同名同构，`ToolAction.get("...")`） |
| `net.minecraftforge.items.ItemHandlerHelper`（1 文件） | 已有垫片 |
| `ForgeCapabilities.ITEM_HANDLER` + `e.getCapability(...)`（1 处） | 见下 |

那处 `e.getCapability` 在 `getAnalogOutputSignal` 里，是"方块实体不是 `Container`、但有物品库存"时的兜底。
新增 `net.minecraftforge.items.BlockEntityCaps`：**按 `BlockEntityType` 注册一个 `Function<BE, IItemHandler>`**，
查表即可，不需要给 `BlockEntity` 打补丁。同时给 `ItemHandlerHelper` 补了
`calcRedstoneFromInventory`（按原版容器规则：满堆记 1，部分填充按比例）。

### 19.2 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 1337 | **1000** |
| registrate | 110 | **110** |
| l2library | 97 | **97** |
| 合计 | 1544 | **1207** |

降了 337，其中 l2modularblock 自己只贡献 112 条"缺包"——其余是**连带**：
`DelegateBlock` 等类一到，模组侧大量引用它的方块类立刻通过。

### 19.3 一次自己制造的事故（记录在案）

给 `ItemHandlerHelper` 加方法时用了 `s.replace("}\n", ...)`，结果命中了**构造函数的花括号**，
把文件写坏（方法插进了构造函数体内、类提前闭合）。更麻烦的是：**语法错误会让 javac 提前投降**，
那一轮聚合出来只有 144 条错误、且全在一个文件里——**看起来像大跃进的假数据**。
修复后复扫才是真实的 1207。

教训：结构性插入必须用唯一锚点（例如方法签名整段），改完先核对行数/花括号，再相信扫描数字。

### 19.4 剩余聚类

| 缺口 | 条数 |
|---|---|
| **danmaku_api**（`CardHolder` 77、`ItemBulletEntity` 19、`ActualSpellCard` 13 …） | ~250 |
| `l2itemselector.wheel` | 31 |
| `net.minecraftforge.client.event`（客户端注册事件） | 18 |
| `net.minecraftforge.client.model.generators` 残留 | 15 |
| l2library 内部（`PlayerSlot` 20、`Ticker` 19） | ~40 |

下一批建议：先把 **l2itemselector + l2tabs + l2screentracker**（三个小 L2 库，合起来约 40 条）
吃掉，再集中做 **danmaku_api**（121 个文件，是最后一块大工程）。

---

## 20. l2itemselector + l2tabs + l2screentracker（1207 → 974）

三个库共 164 个文件搬入，剩余错误从 78 降到 5。

### 20.1 Curios 先整体移出（19 个文件）

这三个库里 Curios 集成很重（`l2tabs/compat/*` 整个包、`l2screentracker/compat/CuriosTrackCompatImpl`），
模组自身也有 9 个文件用它。Curios 要换成 Trinkets，属于独立工程，**先按 JEI 的处理方式移出源码集**，
放在 `port/held-back/curios/`，等 Trinkets 适配层做完再接回。

例外：`l2tabs/init/L2Tabs.java` 是库的初始化入口（63 行），其中只有 4 行与 Curios 有关，
所以**保留并剥掉那 4 行**（`TabCuriosCompat.onStartup()`、`CuriosApi.MODID` 判断与监听注册），
留一行注释说明。否则其它 l2tabs 文件会连带 7 个"找不到 L2Tabs"的错误。

### 20.2 补齐事件目录的一小批（这批的主要产出）

| 新增 | 说明 |
|---|---|
| `event.TickEvent` | `Phase` + `PlayerTickEvent`/`LevelTickEvent`/`ServerTickEvent`/`ClientTickEvent` |
| `event.entity.living.LivingEvent` | 含 `LivingTickEvent` |
| `event.entity.player.PlayerEvent` | `PlayerLoggedInEvent`/`PlayerLoggedOutEvent`/`Clone`/`StartTracking` |
| `event.entity.player.EntityItemPickupEvent` | 拾取事件 |
| `event.entity.player.ItemTooltipEvent` | 含无玩家的 `of(...)` 便捷构造 |
| `client.event.ScreenEvent` | `Init.Post` / `MouseButtonPressed.Pre` |
| `client.event.InputEvent` | `Key` / `MouseButton.Pre` / `MouseScrollingEvent` |
| `client.event.Register{KeyMappings,GuiOverlays,ClientReloadListeners}Event` | 注册期事件，写入 `ClientRegistration` 的三张表 |
| `client.gui.overlay.{IGuiOverlay,ForgeGui,VanillaGuiOverlay}` | HUD 叠加层；`VanillaGuiOverlay` 的 id 与 Forge 对齐 |
| `fml.ModLoadingContext` | `registerConfig` 直接转 `ForgeConfigRegistry`（FCAP 的 API），`getActiveContainer()` 返回当前 modid |
| `common.ForgeMod` | `BLOCK_REACH`/`ENTITY_REACH` 直接取 `ReachEntityAttributes.REACH/ATTACK_RANGE`，不另注册一套 |
| `network.NetworkHooks` → `porting_lib.util.NetworkHooks` | 改了 10 个文件的 import（Porting Lib 的 `openScreen` 三个重载完全一致） |

另外修了 `ForgeGui`：`DeltaTracker` / `LayeredDraw` 是 **1.20.2+** 的类，1.20.1 没有，已去掉。

### 20.3 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 1000 | **785** |
| registrate | 110 | **109** |
| l2library | 97 | **75** |
| 三个库 | 78 | **5** |
| 合计 | 1207 | **974** |

### 20.4 剩余

| 缺口 | 条数 |
|---|---|
| **danmaku_api**（121 文件，`CardHolder` 等） | ~250 |
| 模组自身的 Forge 事件处理器（`event/**`） | ~120 |
| registrate 残余 | 109 |
| l2library 内部（`PlayerSlot`/`Ticker`/`BaseTank` 收尾） | 75 |

下一批按收益是 **danmaku_api**，但它是最后一块大库（121 文件、四层结构：
api / content.spell / content.entity / init.registrate），建议单独开一轮、按子包推进。

---

## 21. 弹幕三件套（974 → 447）

一次性搬入三个库共 232 个文件：`danmaku_api`(121)、`fast_projectile_api`(38)、`l2damagetracker`(73)。

### 21.1 改 import

`IEntityAdditionalSpawnData` / `PartEntity` → Porting Lib 的同名接口（8 个文件）。

### 21.2 新增的事件与钩子

| 类 | 说明 |
|---|---|
| `client.event.RenderLevelStageEvent` | 含 `Stage` 枚举（SKY/AFTER_ENTITIES/AFTER_TRANSLUCENT_BLOCKS…），与 Fabric `WorldRenderEvents` 对齐 |
| `entity.living.LivingAttackEvent` / `LivingHurtEvent` / `LivingDamageEvent` | 伤害三阶段，`@Cancelable` 与可变 amount 各自正确 |
| `entity.player.CriticalHitEvent` / `AttackEntityEvent` | 暴击倍率可改、攻击可取消 |
| `common.ForgeHooks` | `onLivingHurt` / `onLivingDamage` / `onLivingUseTotem`：作为桥接入口，**投递对应事件到游戏总线** |
| `entity.living.MobEffectEvent` | 含 `Applicable`（可取消）/`Added`/`Remove`/`Expired` |
| `client.model.data.{ModelData,ModelProperty}` | Forge 的模型数据袋，1.20.1 无对应；不可变 map + 默认值 property |

### 21.3 又一次"可选兼容"清理

`l2damagetracker` 的残留错误全来自**它自己对外部 mod 的兼容层**：
`L2DamageTypes`（Ars Nouveau / Iron's Spellbooks）、`L2DamageTracker`（Ars）、
`ArsEventCompat`、`TotemHelper`（Curios）。四个文件移到 `port/held-back/damage-compat/`。

### 21.4 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 785 | **228** |
| registrate | 109 | **109** |
| l2library | 75 | **64** |
| 三个新库 + 其它 | 5 | **46** |
| 合计 | 974 | **447** |

弹幕类一到，模组侧的 `CardHolder`（77）、`ItemBulletEntity`（19）、`ActualSpellCard`（13）等整片消失。

### 21.5 现在剩下什么

| 缺口 | 条数 | 代表 |
|---|---|---|
| registrate 残余 | 109 | `ProviderType`(13)、`AbstractBuilder`(10)、`BlockModelBuilder`(11) |
| 模组事件处理器 | ~90 | `MiscEventHandlers`(11)、`DollEventHandlers`(10)、`GLMetaEventHandlers`(9) |
| l2library 收尾 | 64 | `BaseRecipeCategory`(13)、`PlayerSlot`、`Ticker` |
| 三个新库残余 | 46 | `AttackEventHandler`、`DanmakuClient`、`DamageTypeAndTagsGen` |
| 其它垫片缺口 | ~20 | `LivingDeathEvent`(9)、`OnDatapackSyncEvent`(6)、`ExistingFileHelper`(7)、`DeferredRegister`(10) |

下一批建议：**registrate 残余 + 零散垫片**（`LivingDeathEvent`、`OnDatapackSyncEvent`、`DeferredRegister`、
`ExistingFileHelper`、`BlockModelBuilder` 这几个一补就能清掉近百条），再回头收 l2library。

---

## 22. registrate 残余 + 零散垫片（447 → 338）

### 22.1 一个必须说清的事实：Lombok 没有为 Registrate 生成成员

扫描结果里反复出现 `variable log` 与 `method getModid()`——都是 Lombok 应当生成的成员。
单独用同一份 classpath 测 `@Getter` 是正常的，所以不是"Lombok 没上"，
而是这批源文件上的注解处理没有产出（原因未查明，不值得继续追）。

处理方式改为**手写等价成员**，并把对应注解去掉（避免将来重复生成）：

| 类 | 手写内容 |
|---|---|
| `AbstractRegistrate` | `private static final Logger log` + `public String getModid()` |
| `AbstractBuilder` | 五参构造器 + `getOwner/getParent/getName/getCallback/getRegistryKey` |

这样构建对 Lombok 的依赖只剩 `RegistryEntry` 的 `@Delegate` 等少数点，风险面缩小。

### 22.2 新增/补齐的垫片

| 类 | 说明 |
|---|---|
| `event.entity.living.LivingDeathEvent` | 死亡事件 |
| `event.OnDatapackSyncEvent` | `getPlayers()` / `getPlayer()`（null 表示全服） |
| `registries.DeferredRegister` | 两段式注册：`register(bus)` 立即 flush 到原版/自建注册表，`RegistryObject` 同步回填 |
| `common.util.NonNullFunction` / `Lazy` | Forge 的这两个类型在 `common.util` 下，代码按这个包名引用 |
| `GatherDataEvent.getPackOutput()` | 显式抛异常并在消息里说明"本移植不含 datagen" |

`ProviderType` 里 10 处 `e.getGenerator().getPackOutput()` 改为 `e.getPackOutput()`——
1.20.1 的 `DataGenerator` 没有这个 getter（Forge 打了补丁）。这些 lambda 只在跑 datagen 时执行，
所以抛异常不会影响游戏。

### 22.3 改 import（11 个文件）

`BlockModelBuilder` / `ItemModelBuilder` / `ExistingFileHelper` → Porting Lib 同构实现。

### 22.4 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 228 | **185** |
| registrate | 109 | **54** |
| l2library | 64 | **60** |
| 其它（三个库） | 46 | **39** |
| 合计 | 447 | **338** |

### 22.5 剩余

| 缺口 | 条数 | 代表 |
|---|---|---|
| 模组 | 185 | 事件处理器（`MiscEventHandlers`、`DollEventHandlers`…）、方块类 |
| l2library | 60 | `BaseRecipeCategory`、`PlayerSlot`、`Ticker` |
| registrate | 54 | `getDelegate()`(4)、`IIngredientSerializer`(3)、`RegisterColorHandlersEvent`(2)、`BuildCreativeModeTabContentsEvent`(2) |
| 三个库 | 39 | `AttackEventHandler`、`DanmakuClient` |

---

## 23. 扫尾第二批（338 → 241）

### 23.1 垫片优先：补齐剩余的三组包

| 新增 | 内容 |
|---|---|
| `event.level.*` | `BlockEvent`（含 `BreakEvent`/`EntityPlaceEvent`）、`LevelEvent`（Load/Unload/Save）、`ChunkEvent`（含 `ChunkWatchEvent`）、`ExplosionEvent.Detonate` |
| `common.crafting.conditions.*` | `ICondition` / `IConditionSerializer` / `ConditionContext` / `ModLoadedCondition`（用 `FabricLoader#isModLoaded` 判定） |
| `client.extensions.common.*` | `IClientFluidTypeExtensions`（贴图/tint，按 FluidType 注册）、`IClientItemExtensions`（BEWLR/字体钩子） |

### 23.2 能复用 Porting Lib 的一律改 import

`IGlobalLootModifier` / `LootModifier` → `porting_lib.loot.*`；
`MultiPartBlockStateBuilder` / `ConfiguredModel` → `porting_lib.models.generators.*`。

`SeparateTransformsModelBuilder` **Porting Lib 没有对应实现**，且只用于 datagen 生成 JSON
（五处 `builder.customLoader(SeparateTransformsModelBuilder::begin)`），
生成的 JSON 已提交——因此把这三处链式调用删成注释，并在注释里写明原因。

### 23.3 又清掉两批"可选兼容"

| 移出内容 | 去向 |
|---|---|
| `GLBiomeModifierGen`（Forge `BiomeModifiers` 数据生成） | `port/held-back/worldgen/` |
| 8 个文件（Display Delight / Farmer's Delight / JEI / Youkais' Homecoming） | `port/held-back/optional-compat/` |

### 23.4 一次差点误判的假数字

删 `customLoader` 链后，扫描突然报 **1 个错误**——不是"快完成了"，而是残留的 `builder;`
不是合法语句表达式，**语法错误让 javac 提前投降**。修掉后是 321。
（这已是第二次遇到同一模式，见 §19.3。）

### 23.5 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 185 | **122** |
| registrate | 54 | **53** |
| l2library | 60 | **27** |
| 三个库 | 39 | **39** |
| 合计 | 338 | **241** |

### 23.6 剩余

| 缺口 | 条数 | 说明 |
|---|---|---|
| 模组 | 122 | 事件处理器、方块类、少量渲染钩子 |
| registrate | 53 | `getDelegate()`、`IIngredientSerializer`、`RegisterColorHandlersEvent` 等零散 |
| 三个库 | 39 | `AttackEventHandler`、`DanmakuClient` |
| l2library | 27 | `PlayerSlot`、`Ticker` 等 |

---

## 24. 联动登记册 + 继续扫尾（241 → 235）

### 24.1 新增：联动/兼容登记册

按要求把"预留联动"做成可追溯文档，而不是散落在提交历史里：

| 文件 | 作用 |
|---|---|
| `docs/04-compat-registry.md` | 每条联动一行：上游依赖、Fabric 侧现状、被移出的文件、目录、**恢复条件**、验收标准 |
| `port/held-back/README.md` | 暂存区说明 + 文件名压平规则 + 复原命令示例 |

登记册分两部分：

1. **被移出的可选兼容（文件级）**：Curios（19 文件，待 Trinkets 适配）、JEI（8）、菜谱联动（8）、
   Ars/Irons 伤害联动（4）、Forge `BiomeModifier` 数据生成（1）；
2. **还没接线的桥（运行时）**：B1 伤害桥、B2 能力持久化验证、B3 玩家同步、B4 HUD、B5 按键、
   B6 资源重载、B7 方块实体能力、B8 容器菜单。每条都写了"接法 + 验收"。

### 24.2 本批修掉的东西

| 修复 | 说明 |
|---|---|
| `RegistryEntry.getDelegate()` | Lombok `@Getter` 未生成的补写 |
| `AbstractRegistrate.Registration` 的四个 getter | 该类用 Lombok `@Value`，同样未生成；去掉 `@Value` 手写 `getName/getType/getCreator/getDelegate` |
| `builtInRegistryHolder()` | Forge 把它补丁到 `Item/Block/Fluid/EntityType`；新增 `BuiltInRegistryHolder.of(...)` 并替换 **10 处**调用（含 `BEDS[ordinal()].get()` 这类复合接收者）。复扫确认该符号错误归零 |

### 24.3 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 122 | **122** |
| registrate | 53 | **47** |
| l2library | 27 | **27** |
| 三个库 | 39 | **39** |
| 合计 | 241 | **235** |

这一批降得少，因为主要精力在登记册；但 `builtInRegistryHolder`（10 处）与 `Registration`（8 处）
这两类属于"清干净一类"，后续不会再反复出现。

---

## 25. 登记册顺序推进：B1 伤害桥 + 继续扫尾（235 → 221）

### 25.1 B1：伤害桥已接上（登记册条目 B1）

新增 `LivingEntityDamageMixin`，在四个点接管：

| 注入点 | 事件 | 语义 |
|---|---|---|
| `LivingEntity#hurt` HEAD（可取消） | `LivingAttackEvent` | 取消则整次受击作废，返回 false |
| `hurt` 的伤害参数（`@ModifyVariable` ordinal=1） | `LivingHurtEvent` | 修改值即修改实际伤害 |
| `actuallyHurt` 的伤害参数 | `LivingDamageEvent` | 减血前的最后一改 |
| `die` HEAD（可取消） | `LivingDeathEvent` | 取消可阻止死亡 |

**已记录的偏差**：Forge 是在护甲/吸收减免**之后**发 `LivingHurtEvent`，而原版把减免放在
`actuallyHurt` 内部，所以这里 handler 看到的是**减免前**的数值。三个事件的先后顺序不变，
精确切分需要真机比对真实伤害数值——已写进 `docs/04-compat-registry.md` 的 B1 备注。

`port/check-mixins.py` 同步扩展：现在也检查 `@ModifyVariable`/`@Redirect`/`@WrapOperation`
的 `method=` 目标，并支持 `render*` 这类前缀选择器。**31/31 全部通过**。

### 25.2 B2 为什么这轮做不了

B2 是"能力持久化真机验证"，必须先 `runServer`——而编译还有 221 条错误，跑不起来。
登记册里已保持 B2 未勾选。

### 25.3 本批扫掉的编译错误

| 修复 | 说明 |
|---|---|
| `NetworkHooks` 残留 import | `fastprojectileapi/SimplifiedEntity` 改为 Porting Lib |
| `L2DamageTypes` | 上游版本继承 datagen 类并引用 Ars/Irons；重建为**只保留 tag 常量**的轻量版（`MATERIAL_MUX`/`MAGIC`/`BYPASS_MAGIC`/`DIRECT`），不再拖入无 Fabric 版的可选 mod |
| `RegisterItemDecorationsEvent` + `IItemDecorator` | 新增：注册项记入静态表，供客户端桥回放 |
| `RegisterParticleProvidersEvent` | 同上，含 `registerSpriteSet` 形式 |

### 25.4 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 122 | **118** |
| registrate | 47 | **47** |
| 三个库 | 39 | **29** |
| l2library | 27 | **27** |
| 合计 | 235 | **221** |

---

## 26. B4–B6 客户端三桥 + 入口点接正（221 → 221）

### 26.1 三桥一次做完

新增 `dev.xkmc.gensokyolegacy.client.GLClientBridges`：

| 桥 | 实现 |
|---|---|
| **B5 按键** | `ClientRegistration.KEYS` → `KeyBindingHelper.registerKeyBinding` |
| **B4 HUD** | `ClientRegistration.OVERLAYS` → `HudRenderCallback.EVENT`；每帧用 `ForgeGui` 包 `minecraft.gui`，按记录的 id 顺序 `render`；单个 overlay 抛异常只记日志，不拖垮整个 HUD |
| **B6 资源重载** | `ClientRegistration.RELOAD_LISTENERS` → `ResourceManagerHelper`；用 `Identified` 记录包装器补 `getFabricId()` |

`fabric.mod.json` 增加 `client` 入口点 `GLClientFabric`。

### 26.2 顺带修掉一个必然的启动崩溃

`fabric.mod.json` 的 `main` 入口点一直指向 `dev.xkmc.gensokyolegacy.init.GensokyoLegacy`——
**但它没有实现 `ModInitializer`**，Fabric 加载到这个入口点就会失败。已改为：

```java
public class GensokyoLegacy implements net.fabricmc.api.ModInitializer {
    public GensokyoLegacy() { }          // Forge 用构造器，Fabric 先构造再 onInitialize
    @Override public void onInitialize() {
        ...原构造器里的全部注册链...
        var context = FMLJavaModLoadingContext.get();
        context.fireRegistries();        // Registrate 的 RegisterEvent 监听在这里 flush
        context.fireCommonSetup();       // 原 @SubscribeEvent commonSetup 的内容
    }
}
```

这一点很关键：**B4–B6 依赖"main 先于 client 注册完"**，而 Registrate 的条目又依赖
`RegisterEvent` 被真正投递——`fireRegistries()` 就是那个投递点。

### 26.3 数字

221 → 221（新增代码本身 0 错误）。这一批的价值是**运行时可用性**：
客户端三张表有了消费者，入口点也变成 Fabric 认得的形状。

登记册同步更新：B4/B5/B6 标为"已接线"，并补了"顺序前提"小节。

---

## 27. 冲 0 第一轮（221 → 164）

### 27.1 补齐的事件类（这批的主要来源）

| 新增 | 说明 |
|---|---|
| `PlayerInteractEvent` | 含 `Result`（DENY/DEFAULT/SUCCESS/PASS）与 `RightClickBlock`/`RightClickItem`/`LeftClickBlock`/`LeftClickEmpty`/`EntityInteract`/`EntityInteractSpecific` |
| `LivingEntityUseItemEvent` | `Start`/`Tick`/`Stop`/`Finish`（Finish 可改结果栈） |
| `ClientPlayerNetworkEvent` | `LoggingIn`/`LoggingOut`/`Clone` |
| `ViewportEvent.RenderFog` | 雾距离可改 |
| `ChunkWatchEvent` | 从 `ChunkEvent` 内部的嵌套类**提为顶层类**（模组按顶层名 import） |
| `RegisterColorHandlersEvent` | `BlockColors`/`ItemColors` 记录到静态表 |
| `BuildCreativeModeTabContentsEvent` | `accept(stack, visibility)`，按 tab 记录插入项 |
| `AnvilUpdateEvent` / `ShieldBlockEvent` / `PlayerRespawnEvent` | 铁砧、盾牌、重生 |
| `EntityJoinLevelEvent` / `EntityTravelToDimensionEvent` | 放在 `event.entity`（与上游包名一致） |

### 27.2 Registrate 的四处结构性问题

| 问题 | 处理 |
|---|---|
| `IEventBus` 没有 Forge 的 `addListener(Consumer<T>)` 重载（Forge 靠 lambda 类型推断） | 三处调用改为显式 `addListener(RegisterEvent.class, ...)` / `addListener(BuildCreativeModeTabContentsEvent.class, ...)` |
| `DataGenerator#addProvider` **在原版 1.20.1 根本不存在**（Forge 打的补丁） | `AbstractRegistrate.onData` 改为显式抛异常并注明"本移植不含 datagen" |
| `TagsProvider` 构造器要 `CompletableFuture<HolderLookup.Provider>` | 5 处 `e.getLookupProvider()` 包成 `CompletableFuture.completedFuture(...)` |
| `builtInRegistryHolder()` 的类型推断 | 三处 tag provider 改成带类型的 `BuiltInRegistryHolder.of((Block) x)` |

### 27.3 数字

| 项 | 上一批 | 本批 |
|---|---|---|
| 错误数 | 221 | **164** |
| 涉及文件 | 101 | **96** |

### 27.4 剩下的长尾（164 条 / 96 文件）

| 热点 | 条数 | 说明 |
|---|---|---|
| `AbstractRegistrate` | 8 | `DatagenModLoader`、`naming`、`CreativeModeTab.Builder` 的 `builder()` 签名、`getTabKey/hasPermissions/getFlags` |
| `BaseIngredient`（l2library） | 5 | 需要 `IIngredientSerializer` 与 Forge 的 `AbstractIngredient` 垫片 |
| `RegistrateLootTableProvider` | 5 | 原版 `BlockLootSubProvider`/`EntityLootSubProvider` 的构造器差异 |
| 其余 93 个文件 | ~146 | 基本是 1–4 条/文件：缺方法、缺重载、Forge 扩展 API |

结论：**这一轮没能到 0**。剩余是典型的"长尾"，一次扫描只降 50–60 条，预计还需 3–4 轮；
每轮之间用 `port/group-wall.py` 按文件聚合，优先处理 5 条以上的文件。

---

## 28. 冲 0 第二轮（221 → 148）+ 新增"垫片状态台账"

### 28.1 新增 `docs/05-shim-status.md`

回答一个必须回答的问题：**编译归零 ≠ 移植完成**。台账把垫片分三级：

- **A 等价替换**（Porting Lib / Fabric API 同构）——低风险；
- **B 自建实现**（能力、网络、伤害、流体搬运、三桥）——**必须真机验证**，与登记册 B1–B8 对应；
- **C 占位桩**（只记录不消费）——**上线前必须补**，否则表现为静默失效：
  `ColorHandlers`、`ItemDecorations`、`ParticleProviders`、`CreativeTabContents`、`ICondition`、
  `ModelData`、`RegisterCapabilitiesEvent`。

### 28.2 本轮修掉的

| 修复 | 说明 |
|---|---|
| `DatagenModLoader` | 原版无此类；`doDatagen` 固定为 `false` |
| `Registry#register(ResourceLocation, T)` | Forge 补丁方法；改为原版静态 `Registry.register(registry, id, value)` |
| `CreativeModeTab.builder()` | Forge 的无参重载；改为 `builder(Row.TOP, 0)` |
| `FMLEnvironment.naming` | 补字段（开发环境 `mojang`，正式 `intermediary`） |
| `BuildCreativeModeTabContentsEvent` | 补 `getTabKey()`/`getFlags()`/`hasPermissions()`（Forge 对 tab 的补丁） |
| `ToolAction`/`ToolActions`/`TierSortingRegistry` | 4 个文件改 Porting Lib |

### 28.3 数字

| 项 | 上一批 | 本批 |
|---|---|---|
| 错误数 | 221 | **148** |
| 模组 | 118 | **66** |
| registrate | 47 | **30** |
| 三个库 | 29 | **27** |
| l2library | 27 | **25** |
| 文件数 | 96 | 90 左右 |

### 28.4 下一轮的重点

`BrainBuilder`（Forge 对 `Brain` 的大补丁，`SmartBrain` 依赖它的可变构造器）、
`IIngredientSerializer`/`AbstractIngredient`（`BaseIngredient`）、
`RegistrateLootTableProvider`（原版 `BlockLootSubProvider` 构造器差异）。

---

## 29. 冲 0 第三轮（148 → 112）

### 29.1 一个比"移出"更好的选择：剥掉 Curios 但保留内容

帽子/翅膀这类**角色装扮**只做了 Curios 集成，却被 `GLAttackListener`、`MiscEventHandlers`、
`MobEffectEventHandlers` 三处事件处理器依赖（`getEquippedHats` / `instanceof TouhouHatItem`）。
把它们整体移出会**连玩法内容一起丢**。

因此改为：从 `held-back/curios/` 取回 `TouhouHatItem`、`WingItem`，**只剥掉 3 处 Curios 接触点**
（`implements ICurioItem`、`curioTick(SlotContext,…)`、`CuriosManager.getCurioHats(le)`），
`getEquippedHats` 退化为"只查原版头盔槽"并留注释指向登记册。
子类（`FairyWingsItem`/`IceWingsItem`/`KoishiHatItem`/`StrawHatItem`/`SuwakoHatItem`）随之全部通过。

> 原则：**能留下内容就不要整文件移出**；移出只用于确实无法编译的可选 mod 集成。

### 29.2 本轮新增的垫片

| 类 | 说明 |
|---|---|
| `event.RegisterCommandsEvent` | `getDispatcher()` / `getEnvironment()` / `getBuildContext()` |
| `event.AddReloadListenerEvent` | 服务端重载监听收集 |
| `common.extensions.IForgeMenuType` | `create(MenuSupplier)` |
| `client.event.EntityAttributeCreationEvent` | 属性注册记录表 |
| `client.event.EntityRenderersEvent.RegisterRenderers` | 实体渲染器记录表 |
| `client.event.RenderHandEvent` / `InteractionKeyMappingTriggered` / `RenderBlockScreenEffectEvent` / `ComputeFovModifierEvent` | 客户端渲染/输入钩子 |
| `common.ForgeSpawnEggItem` | 用 `Supplier<EntityType>` 的刷怪蛋 |

同时补齐注册表访问器：`IForgeRegistry.getRegistryKey()`、`RegistryObject.getRegistryKey()`、
以及 `RegistryEntry` 的 `isPresent/getId/getKey/ifPresent/map/orElseGet`（都是 Lombok `@Delegate` 该生成的）。

### 29.3 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 52 | **44** |
| registrate | 30 | **25** |
| 三个库 | 24 | **22** |
| l2library | 25 | **21** |
| 合计 | 148 | **112** |

### 29.4 遗留（下一轮）

- `BaseIngredient`（`IIngredientSerializer` / `AbstractIngredient` 垫片）
- `BrainBuilder`（Forge 对 `Brain` 的大补丁，需 `@Accessor` mixin 暴露私有字段）
- `L2DamageTracker` 主类（被移出后仍有 `MODID` 引用）→ 重建轻量版
- `OneTimeEventReceiver`（`EventBus` / `EventListenerHelper`）
- `MenuBuilder` 的 `IForgeMenuType.create` 用法、`ProviderType` 的 `key()` 推断

---

## 30. "9 条错误"是假象：真实 574 → 452（靠 access widener）

### 30.1 先纠正一个错误判断

上一轮报告"12 条错误 / 7 个文件"是**误读**。复扫后发现：`RegistrateTagsProvider` 的
`super(...)` 一直传了 Forge 才有的 `ExistingFileHelper` / `modid` 参数，该类**从未编译通过**；
它一旦失败，所有依赖 tag provider 的类全部降级为 `cannot find symbol`，而 javac 在
部分场景下只报首层错误，于是出现了"错误数骤降到个位数"的假象。

真实数字：**574 条 / 199 文件**。这是本项目第三次踩"错误数暴跌"的坑（§19.3、§23.4），
以后**看到骤降先跑第二遍扫描确认**。

### 30.2 关键手段：把 Forge 放宽的访问权限补回来

Forge 用 AT 放开了大量原版成员的可见性，移植必须用 access widener 等价补上。
本轮建立 `src/main/resources/gensokyolegacy.accesswidener`（Loom `loom{}` + `fabric.mod.json` 双向登记），内容：

| 目标 | 原因 |
|---|---|
| `NoiseBasedChunkGenerator` | **extendable**：模组的区块生成器继承它，原版是 final |
| `IntrinsicHolderTagsProvider$IntrinsicTagAppender` | **accessible** + `tag(...)` 方法：datagen 标签助手在包外链式调用 |
| `TagsProvider$TagAppender.add` 两个重载 | 同上 |
| `SimpleParticleType(boolean)` | 模组声明简单粒子，原版构造器 protected |
| `ShapedRecipeBuilder` / `ShapelessRecipeBuilder` 的 `advancement`/`group`/`result` 字段 | 模组的配方 DSL 子类直接读写 |

**单这一项就消掉 122 条**（574 → 452），是效率最高的一批。

### 30.3 顺带修掉的结构性错误

| 修复 | 说明 |
|---|---|
| `RegistrateTagsProvider` | `super(...)` 去掉 Forge 专有的 `ExistingFileHelper` 与 `modid` 参数（原版签名只有 `(output, key, lookup[, keyExtractor])`） |
| `DataGenContext` | `@Value` 未生成构造器与 `getName/getId`，手写补齐 |
| `RegisterColorHandlersEvent` | 嵌套类名 `Item`/`Block` 与 `net.minecraft.world.item.Item` 撞名，签名内改用全限定名 |
| `CreativeModeTabModifier` | `getFlags()` 返回 `Set`，改为传 `FeatureFlags.VANILLA_SET` |
| `MenuBuilder` / `FluidBuilder` / `BlockBuilder` | `IForgeMenuType.create` 双参形式、`unsafeRunWhenOn`、渲染层改 Architectury `RenderTypeRegistry` |
| `NBTIngredient` / `ServerHolder` / `ICondition.IContext` | 新增垫片（配方 NBT 匹配、服务端句柄、条件上下文嵌套类型） |

### 30.4 现状

| 归属 | 条数 |
|---|---|
| 模组 | 182 |
| l2library | 127 |
| 三个库 | 98 |
| registrate | 34 |
| forge 垫片 | 11 |
| **合计** | **452** |

主要聚类：
`GLItems`(15，残留 `SeparateTransformsModelBuilder` 与粒子 lambda)、`GLParticles`(13)、
`BlockFoods`(10，引用已移出的菜谱联动类)、`L2Library`(10，配方/条件序列化器注册)。

---

## 31. Trinkets 落地 + access widener 自动化（453 → 348）

### 31.1 先纠正自己的判断：Trinkets 支持确实是"几行代码"

上一轮我把 Curios→Trinkets 估成"独立工程"，这是低估了。实际做法：

| 文件 | 内容 |
|---|---|
| `compat/trinkets/GLTrinkets` | 55 行：遍历 `TrinketComponent.getInventory()`（group → slot → inventory）拿到全部已装备物品，另加 `hasItem` / `firstOf` / 槽位名常量 |
| `compat/curios/CuriosManager` | 保留上游 API（`getWings`/`getCurioHats`/`getEquippedTalismans`/`hasItem`），内部改为"扫描 + 过滤"，不再依赖固定槽位名 |
| `TouhouHatItem` / `WingItem` / `TalismanCurioItem` | 各加约 12 行：`implements Trinket`，`canEquip` 限定 `hat`/`back`/`ring` 槽，`tick` 复用已有的 tick 路径，`getModifiers` 复用已有属性表 |
| `GensokyoLegacy#registerTrinkets` | 遍历物品注册表，把三类饰品注册进 Trinkets（Trinkets 查自己的表，不认接口） |

槽位映射用的是 Trinkets 自带的数据：`head/hat`、`chest/back`、`hand/ring`，
不需要额外写 datapack。**这条联动现在是真的可用，不是占位。**

仍暂存的是**界面**部分（`l2tabs/compat/*` 的 Curios 槽位列表页、`l2screentracker` 的追踪），
那需要换 Trinkets 自带界面或重写一页，属另一件事，已在登记册注明。

### 31.2 另外两个"不糊弄"的决定

| 问题 | 处理 |
|---|---|
| `BlockFoods` 引用已移出的菜谱联动类 | 删掉 FD/Youkais/Display Delight/Kaleidoscope/Sandwich 的注册分支，并写注释说明"这些 mod 没有 Fabric 1.20.1 版，恢复方式=移回文件+重加一行注册" |
| `SeparateTransformsModelBuilder` | **没有**再"删掉调用"，而是真正实现了一个：继承 Porting Lib 的 `CustomLoaderBuilder`，输出与 Forge 相同的 `forge:separate_transforms` JSON（`base` + `perspectives`） |

顺带修的：`FoodProperties.Builder#effect` 在 1.20.1 收 `MobEffectInstance`（不是 `Supplier`）；
`RegisterParticleProvidersEvent` 补 `registerSpriteSet`/`registerSprite`/`registerSpecial` 与
`SpriteSet` 类型（推迟到图集拼接后再建 provider）；`CraftingHelper` 补配方/条件序列化器注册表。

### 31.3 新工具：`port/aw-from-wall.py`

Forge 用 AT 放开的大量私有成员，逐个手写 access widener 太慢。这个脚本：

1. 从 `wall.err` 收集 `X has private access in Y` / `X is not public in Y`；
2. 用 `javap` 反查真实描述符（javac 只给简名，脚本按 jar 里的类名建简名索引）；
3. 生成 `accessible field|method owner name desc` 行，`--append` 直接追加到 widener。

一轮生成 20+ 条，widener 从 12 行涨到 63 行，**单这一项把 409 降到 350**。

### 31.4 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 183 | **131** |
| 三个库 | 98 | **91** |
| l2library | 127 | **79** |
| registrate | 34 | **33** |
| forge 垫片 | 11 | **14** |
| 合计 | 453 | **348** |

---

## 32. 按聚类做实（348 → 296）

这一轮的原则是"每一类都做到能用"，不再只是消错误。逐类记录：

### 32.1 创造模式页签（`L2Registrate`）

- `CreativeModeTab.builder()` 是 Forge 的无参重载 → 改为原版 `builder(Row.TOP, 0)`；
- `withTabsBefore/After` **Fabric 没有对应机制**，删掉调用，`TabSorter` 保留登记顺序
  （它仍决定同一页签内的插入顺序），并加注释说明"页签之间的顺序=注册顺序"；
- **补上真正的消费者**：`BuildCreativeModeTabContentsEvent.bridgeToFabric(modBus)`
  在初始化时对每个已注册页签发一次事件，把收集到的物品通过
  `ItemGroupEvents.modifyEntriesEvent(key)` 交给 Fabric —— 这样页签里**真的有内容**，
  而不是"收集了没人用"。

### 32.2 渲染层与流体渲染

- `ItemBlockRenderTypes.setRenderLayer` 是 Forge 补丁 → 方块用 Fabric 官方
  `BlockRenderLayerMap.INSTANCE.putBlock`；
- 流体的渲染层在 Fabric 里不是"层"，而是 `FluidRenderHandler`。因此
  `FluidBuilder#registerRenderType` 改为给 `FluidRenderHandlerRegistry` 注册一个
  `SimpleFluidRenderHandler`，贴图与着色取自 `IClientFluidTypeExtensions`。

### 32.3 语言提供器（`RegistrateLangProvider`）

Forge 的 `LanguageProvider` 接受 `Supplier`，我们的垫片只收了实体。补齐
`addBlock/addItem/addEntityType(Supplier, String)` 三个重载（委托到实体重载），
并去掉 `getSide()` 的 `@Override`（原版 `DataProvider` 没这个方法）。

### 32.4 `ForgeMod` 的属性与流体类型

- `SWIM_SPEED` / `ENTITY_GRAVITY` / `STEP_HEIGHT_ADDITION` 直接取
  `PortingLibAttributes` 的同名属性（不再自建一套）；
- `LAVA_TYPE` 是 **supplier** 而不是常量：Porting Lib 通过 `FluidStateExtension#getFluidType()`
  解析流体类型，这样数据包替换岩浆时也能正确识别。

### 32.5 通用工具物品（`GenericAxe/Hoe/Pickaxe/Shovel/SwordItem`）

这五个类本来重写的是 Forge 给 `Item` 打的补丁方法。逐项落到原版可用的形态：

| Forge 钩子 | 本移植实现 |
|---|---|
| `damageItem(stack, amount, entity, onBroken)` | 保留为普通方法，供模组自己的耐久路径调用（原版 `hurtAndBreak` 无物品级钩子） |
| `canBeDepleted()` | 保留为普通方法，语义写进注释 |
| `getSweepHitBox(stack, player, target)` | 改为返回 `target.getBoundingBox()`（与 Forge 默认实现一致） |
| `getAttributeModifiers(slot, stack)` | 改到原版入口 **`getDefaultAttributeModifiers(slot)`**，config 钩子照旧生效 |
| `getDestroySpeed(stack, state)` | 保留 stack 版本 + 重写原版 `getDestroySpeed(state)`，注释写明原版拿不到 stack |

### 32.6 其他

- `BaseTank`：`FluidStack` 的 amount 是 `long`，而 Forge 的 handler 契约是 `int` →
  新增 `clamp(long)` 饱和转换（不是隐式截断），5 处使用；
- `ForgeHooks.onLivingDeath(LivingEntity, DamageSource)` 实现：投递 `LivingDeathEvent` 并返回是否被取消；
  调用方的 `isAddedToWorld()`（Forge 补丁）改为 `!isRemoved()`；
- `DamageTypeAndTagsGen`：datagen 入口改为空实现并删掉只为它存在的 `TagsProvider` 子类
  （原版 1.20.1 没有 `DatapackBuiltinEntriesProvider`，也没有 `DataGenerator#addProvider`）；
- `Inventory` / `LivingEntity` 等被 Forge 放宽的私有成员，用 `port/aw-from-wall.py` 批量补进 widener。

### 32.7 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 合计 | 348 | **296** |

---

## 33. 按聚类做实（二）（296 → 271）

### 33.1 屏幕几何（`MenuLayoutConfig`）

Forge 给 `AbstractContainerScreen` 补了 `getGuiLeft/getGuiTop/getXSize/getYSize`。本移植用
access widener 打开原版的四个 `protected` 字段（`leftPos`/`topPos`/`imageWidth`/`imageHeight`），
调用点直接读字段——比造四个 getter 更接近原版。

### 33.2 配方尺寸（`AbstractShapedRecipe`）

`getRecipeWidth/getRecipeHeight` 是 Forge 的命名，原版是 `ShapedRecipe#getWidth/getHeight`，直接改名。

### 33.3 护甲物品（`GenericArmorItem`）

与工具同一套处理：属性钩子落到原版 `getDefaultAttributeModifiers(slot)`；
`damageItem` / `onArmorTick` 变成普通方法并注明"原版无物品级钩子 / 原版只走 inventoryTick"。

### 33.4 大脑（`SmartBrain` + `BrainBuilder`）——本轮最实质的一块

原来的 `BrainBuilder` 只是 `Brain` 的**只读视图**（`keySet()` 之类），而 `SmartBrain.Builder`
需要往里 `addAll/putAll`，所以根本跑不通。现在改成：

- `BrainBuilder` **自己持有可变副本**（memoryTypes / sensorTypes / behaviorsByPriority /
  schedule / activityRequirements / coreActivities / activeActivities / defaultActivity），
  构造时从 `BrainAccessor` 读出并在 `copyFrom` 里复制；
- 新增 `applyTo(Brain)`：把副本写回新建的大脑（原版这些集合是 final 但**不冻结**，
  `clear + addAll` 合法）；
- `makeBrain` 改为 `Brain.provider(...)` + `applyTo`；
- `SmartBrain.createBuilder()` 去掉 `@Override`（原版 `Brain` 没有这个方法，是 Forge 补的），
  `copyFromBuilder` 换成 `applyTo`。

这样"重建大脑时保留行为表与活动调度"这条路径**是有实现支撑的**，不是空转。

### 33.5 饰品槽的"点击打开菜单"：明确不做，而不是造假实现

`TabCuriosCompat` 与 `L2CuriosCompat` 的职责是"点 Curios 槽 → 打开该物品的菜单"。
Trinkets 没有这套槽位菜单协议（它自带一页饰品界面），写一个 no-op 门面只会让功能静默失效。
因此把这两个类整体移入 `port/held-back/curios/`，并从 `L2ScreenTracker` 删掉调用，
登记册里写明"饰品槽菜单未移植，Trinkets 用一个自带界面替代"。

### 33.6 registrate 收尾

| 问题 | 处理 |
|---|---|
| `BlockLootSubProvider#generate` 原版是 `public abstract` | `protected` → `public` |
| `createPotFlowerItemTable` 原版 `public final` | 删掉多余的 `@Override`（本来就可达） |
| `canHaveLootTable` 是 Forge 补丁 | 删掉该 `@Override` 与转发 |
| `OneTimeEventReceiver` | 恢复 `seenModBus` 守卫（我早前误删），`addListener` 改用本移植的三参签名 |
| `RegistrateRecipeProvider#buildRecipes` 原版 `public` | 提为 `public` |
| `DataIngredient#getId()` | Lombok `@Getter` 没生成，补上；`safeName(DataIngredient)` 恢复为委托到 `getId()`（此前我的临时改法会造成无限递归，已修） |

### 33.7 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 131 | **116** |
| 三个库 | 91 | **71** |
| l2library | 79 | **55** |
| registrate | 33 | **15** |
| forge 垫片 | 14 | 14 |
| 合计 | 296 | **271** |

---

## 34. 按聚类做实（三）（271 → 188）

### 34.1 实体持久数据（Forge `getPersistentData`）

Forge 给每个实体挂了一个自由 `CompoundTag`。本移植把它做成**真正的字段**而不是旁路缓存：

- 新增 `dev.xkmc.gensokyolegacy.mixin.ForgeDataHolder`（取 tag 的接口）；
- `CapabilityEntityMixin` 实现它：`@Unique` 字段 + 在既有 `saveWithoutId`/`load` 注入点里
  读写 `ForgeData`（与 Forge 同 NBT 键，存档与 Forge 版互通）；
- 新增 `net.minecraftforge.common.ForgeData.of(entity)`，9 处调用点从 `getPersistentData()` 改过来。

比"用 WeakHashMap 糊一个"强的地方：**存档往返是真的**。

### 34.2 合成剩余物（`getCraftingRemainingItem`）

Forge 的 `Item#craftingRemainingItem` 是物品级字段（原版 1.20.1 没有，1.20.5 才有数据驱动版）。
原来的 `ItemAccessor` mixin 访问的是 Forge 补出来的字段——**在 Fabric 上必然崩**。改为：

- 新增 `net.minecraftforge.common.CraftingRemainingItems`（物品→剩余物表）；
- `GensokyoLegacy` 初始化时登记 `POTION`/`SPLASH_POTION`/`LINGERING_POTION`/`HONEY_BOTTLE`/`DRAGON_BREATH` → `GLASS_BOTTLE`；
- 删掉 `ItemAccessor` mixin；炼金锅 3 处调用改走这张表。

### 34.3 其它落到原版接口的修改

| 位置 | 处理 |
|---|---|
| `Entity#isAddedToWorld()`（Forge 补丁） | 全量改为 `!isRemoved()`（5 个文件） |
| `Holder#key()` | 改为 `unwrapKey().orElseThrow()` / `value()`（Mojang 映射下 `get()` 叫 `value()`） |
| `ForgeMod` 属性 `.get()` | 统一改 `.value()`（3 个文件） |
| `ItemTags/BlockTags.create(id)` | 改为 `TagKey.create(Registries.ITEM/BLOCK, id)`（8 个文件） |
| `KeyMapping#isActiveAndMatches` | 改为原版 `matches(key.getValue(), -1)`（3 个文件） |
| `GatherDataEvent#getPackOutput` | 恢复方法但显式抛异常（datagen 不在本移植范围） |
| `IForgeRegistry#getCodec()` | 实现为 `registry.byNameCodec()` |
| `IClientFluidTypeExtensions` | 补 `of(Fluid)` 与 `getTintColor(FluidStack)`/`getStillTexture(FluidStack)` 重载 |
| `ScreenEvent.BackgroundRendered` | 补 `getGuiGraphics()`（原版事件要带图形上下文） |
| 工具/护甲 `getDestroySpeed` | `DiggerItem` 本来就有 `(ItemStack, BlockState)` 重载，恢复 `super` 调用 |
| `ShapedRecipeBuilder.Result`/`key` | 用 access widener 打开（配方构建子类需要） |
| 炼金锅流体量 | `FluidStack` 是 `long`、`FluidUtil` 是 `int`，新增饱和转换 |

### 34.4 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 103 | **78** |
| 三个库 | 47 | **39** |
| l2library | 53 | **42** |
| registrate | 15 | 15 |
| forge 垫片 | 14 | 14 |
| 合计 | 271 | **188** |

### 34.5 剩余形态

188 条 / 约 150 文件，**平均每文件 1.2 条**，已从"类级缺口"进入"点级缺口"：
每个文件的错误都是独立的（某个 Forge 补丁方法、某个签名细微差异）。
下一轮继续按"每文件逐条落到原版接口"推进，目标仍是先到 0 再 `runServer`。

---

## 35. 点级缺口清理（188 → 127）

### 35.1 用工具去掉"假错误"

`@Override` 落在 Forge 补丁方法上会产生 21 条纯编译期错误（方法本身不一定要改）。
写脚本按 `wall.err` 的 `method does not override` 逐行删掉那 21 个注解——**不改方法体**，
所以运行期行为不变；连带 registrate 少 8 条。这是唯一一种"可以机械处理"的错误类型。

### 35.2 修掉我自己引入的两处回归

| 回归 | 修法 |
|---|---|
| 炼金锅两处 `if (s)` / `if (s.isEmpty() \|\| s)`（批量替换造成） | 还原为 `CraftingRemainingItems.has(s)` |
| `RegistrateRecipeProvider.safeName(DataIngredient)` 自我递归 | 恢复 `safeName(source.getId())` |

### 35.3 关键实体/物品接口落地

| 位置 | 处理 |
|---|---|
| `BushBlock#mayPlaceOn` | 原版是 `public`，4 个方块类由 `protected` 改 `public` |
| `LivingEntity#hurtCurrentlyUsedShield` | 原版是 `public`，`DollEntity` 由 `protected` 改 `public` |
| `Entity#setPosRaw` | 原版 **final**，无法重写；改成 `clampSetPos(...)` 供自身 tick 路径调用 |
| `ItemStack#getFoodProperties(x)` | 改 `stack.getItem().getFoodProperties()`（原版无 stack 版本） |
| `BoneMealItem.applyBonemeal` | 改原版 `growCrops` |
| `KeyMapping#isActiveAndMatches` | 改 `matches(key.getValue(), -1)` |
| `GateBehavior.behaviors` / `Behavior.entryCondition` | access widener（描述符按 `ShufflingList` 修正） |
| `LivingEntity.activeEffects` / `StatePropertiesPredicate.Builder.matchers` | access widener |
| `NoiseBasedChunkGenerator.globalFluidPicker` | `mutable field`（子类要复制父类建好的 picker） |
| `GeneralCapabilityHolder` 泛型边界 | 我先加的 `E extends ICapabilityProvider` 是错的（本移植里原版实体不是 provider），已回退，并把序列化器的边界一并去掉 |

### 35.4 其它

- `IClientFluidTypeExtensions` 补 `getFrustum` 之外的事件缺口：`RenderLevelStageEvent` 现在带 `Frustum`；
- `InputEvent.InteractionKeyMappingTriggered` 补 `setSwingHand`；
- `BlockEvent.BreakEvent` 补 5 参重载（调用方不传 exp）；
- `ClientPlayerNetworkEvent#getNewPlayer`、`PlayerEvent.StopTracking#getTarget`；
- `DistExecutor.unsafeRunForDist` 补上（Proxy 用它按侧返回不同值）；
- `GLTrinkets` 用原版 `getContainerSize/getItem`（`size/getStack` 是 Yarn 名）；
- 把 Iris、Curios 界面、`OpenCurioHandler` 等仍依赖无 Fabric 版 API 的文件移入 held-back。

### 35.5 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 78 | **44** |
| 三个库 | 39 | **32** |
| l2library | 42 | **30** |
| registrate | 15 | **8** |
| forge 垫片 | 14 | **13** |
| 合计 | 188 | **127** |

---

## 36. 按符号分组（127 → 104）

### 36.1 换了打法：先按符号聚合，再动手

上一轮是按文件逐个修，效率低。这轮先统计"同一符号被引用几次"：

| 符号 | 次数 | 处理 |
|---|---|---|
| `getKey()`（KeyMapping） | 6 | 原版是 `getTranslatedKeyMessage()`，改过去 |
| `getPackOutput()` | 5 | datagen 走事件的输出，`event.getGenerator()` 没有这个方法 |
| `ensureValid(id)` | 5 | Forge 的配方 id 校验，原版无对应，删调用并注释 |
| `unwrapKey()` | 3 | 我早前的批量替换误伤了模块自己的 `key()`，改回 |
| `fromNamespaceAndPath` | 2 | 1.21 API，改 `new ResourceLocation(ns, path)` |
| `getFoodProperties(stack)` | 2 | 改 `stack.getItem().getFoodProperties()` |
| `RecipeType.simple(id)` | 2 | 改匿名 `RecipeType`（并修正泛型参数） |

单这一轮的分组修法把 127 降到 104。

### 36.2 又一次误伤与修复（记录教训）

上一轮我用一次全局替换处理 `Holder#key()`，把模块自己的 `StructureHomeHolder#key()` 也改成了
`unwrapKey().orElseThrow()`。这类"按名字替换"必须限定接收者类型——本次已改回并验证。
同类教训已出现三次，写进结论里。

### 36.3 现状与剩余结构

104 条 / 约 85 文件，其中 **77 个文件只有 1 条**。
按根因聚合后约 45 个不同根因。

已完成的静态验证：

| 检查 | 结果 |
|---|---|
| mixin `@Inject`/`@ModifyVariable` 目标是否存在 | **31/31 通过** |
| access widener 是否被 Loom 接受 | 通过（`dumpCompileClasspath` 能跑说明配置阶段解析成功） |
| 入口点是否为 Fabric 认识的类型 | 通过（`ModInitializer` / `ClientModInitializer`） |

---

## 37. 内嵌 Porting Lib + 接正 ForgeConfigAPIPort（104 → 89）

### 37.1 Porting Lib 现在内嵌在产物里

```groovy
def embedded = fileTree(dir: 'libs', include: [
        'porting_lib_*.jar', 'mixinextras-fabric-*.jar', 'reach-entity-attributes-*.jar'])
embedded.each { jar ->
    modImplementation files(jar)
    include files(jar)      // ← Loom 把它塞进 META-INF/jars
}
```

这些 jar 都带自己的 `fabric.mod.json`，加载器会把它们挂成嵌套模组，玩家不需要单独安装
Porting Lib。**注意**：`include` 的实际产物要等编译通过、`jar` 任务跑起来才能验证；
目前只能确认 Loom 接受该配置（`dumpCompileClasspath` 成功）。

### 37.2 配置全部交给 ForgeConfigAPIPort

- `ForgeConfigSpec` / `ForgeConfigSpec.Builder` **不自己实现**，直接用 FCAP 自带的
  `net.minecraftforge.common.ForgeConfigSpec`；
- `ModLoadingContext.registerConfig` 的两个重载都转发到
  `fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry.INSTANCE.register(...)`，
  其中两参重载按 Forge 的规则生成 `"<modid>-<type>.toml"`；
- FCAP 还提供 `ModConfigEvents`（loading/reloading/unloading）。目前模组没有监听
  `ModConfigEvent`，等真要动态重载时接这里，而不是自己再造一套事件。

这样"配置"这一整块（spec、注册、TOML 读写、重载）都不在本移植的实现范围内。

### 37.3 两处结构性修复（原方案不可行）

| 问题 | 原方案 | 为什么不行 | 现在的做法 |
|---|---|---|---|
| `NoiseBasedChunkGenerator.globalFluidPicker` 是 `final` | access widener `mutable field` | Loom 的 AW 在**编译期**没有把字段变成可写，javac 仍报 final | 新增 `ChunkGeneratorFluidPickerAccessor`（`@Mutable @Accessor`）mixin，运行时写入 |
| `AttributeModifier.nameGetter`（Forge 补丁字段） | 直接赋值 | 原版根本没有这个字段 | 新增 `ClientAttributeNames`（UUID → 名字 supplier 的表），同步包写入、tooltip 读取 |

### 37.4 其它补齐

| 补充 | 说明 |
|---|---|
| `ChunkWatchEvent#getLevel()` | Forge 把 level 放在事件上 |
| `CriticalHitEvent#get/setDamageModifier` | Forge 的旧命名，转发到 multiplier |
| `IForgeRegistry#getHolder(T)` | 属性/标签查询需要 Holder 视图 |
| `SeparateTransformsModelBuilder` | 输出模型**路径**（Porting Lib 的 `ModelFile` 没有 `toJson()`） |
| 生命周期事件构造器 | 用具名 `DIRECT` 执行器常量，避开三元式的函数式类型推断问题 |
| 流体量 `long → int` | 4 处改为饱和转换 |

### 37.5 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 32 | **26** |
| 三个库 | 30 | **25** |
| l2library | 24 | **22** |
| registrate | 5 | 5 |
| forge 垫片 | 11 | 11 |
| 合计 | 104 | **89** |

---

## 38. 按符号分组（二）（89 → 63）

### 38.1 又一个 access widener 能力被验证

`Sensor#tick` 在原版是 **final**，而模组的 `DynamicSensor` 要重写它来降低扫描频率。
试了 class tweaker 的另一种动作：

```
extendable method net/minecraft/world/entity/ai/sensing/Sensor tick (L...ServerLevel;L...LivingEntity;)V
```

**Loom 接受了。** 结论：`mutable class` 不被支持，但 `extendable method`（去掉方法 final）可用。
这条和之前 `globalFluidPicker`（字段 final 不行、只能用 `@Mutable @Accessor`）合起来，
把"哪些 final 能改"的边界摸清了：

| 目标 | 可用手段 |
|---|---|
| **类** final（不能继承） | `extendable class` ✓ |
| **方法** final（不能重写） | `extendable method` ✓ |
| **字段** final（不能赋值） | AW 无效 → `@Mutable @Accessor` mixin |

### 38.2 本轮按符号消掉的组

| 符号/问题 | 次数 | 处理 |
|---|---|---|
| `addListener(Class<? super T>, …)` 名字冲突 | 3 | 撤回我加的重载，改在调用点强转 |
| 生命周期事件 `executor == null ? … : …` | 3 | 参数是 `Runnable`、父类要 `Executor`；加 `executorOf(Runnable)` 帮助方法 |
| `ICondition` 缺 `getSerializer()` | 5 | 条件类（与上游逐字一致）不重写它；把 `getSerializer()` 改成**默认方法**，按 id 查 `CraftingHelper.CONDITIONS` |
| `post(...)` 返回事件而非 boolean | 2 | 改为 `post(event); return event.isCanceled();` |
| `KeyMapping#getKey()` | 5（上轮） | 原版 `getTranslatedKeyMessage()` |
| `BakedModel#getQuads` 五参 | 2 | 原版三参 |
| `LiquidBlock`/`BucketItem` 构造器引用 | 2 | 工厂改成 `(fluid, props) -> new …` |
| `Val.Deferred` 类型推断 | 2 | 显式 `RegistryEntry<H>` 局部变量 |
| `ForgeGui#getGuiTicks` / `setupOverlayRenderState` | 3 | 自增 tick 计数（由 `ClientTickEvents` 推进）+ 渲染状态空实现（原版 HUD 已是该状态） |
| `ItemStack#getFoodProperties(x)` | 2 | `stack.getItem().getFoodProperties()` |
| `ForgeHooks.getBurnTime` | 1 | 查 `AbstractFurnaceBlockEntity.getFuel()`，再退回 `ItemStack#getBurnTime` |
| `Entity#addNewEntityWithoutEvent` / `onAddedToWorld` | 2 | 原版 `addNewEntity` / `onAddedToLevel` |
| datagen 输出路径 | 2 | 不再伪造路径：`Path.of(".")` + 注释说明 JSON 已提交 |
| `ConfigTracker`/条件上下文注册表参数 | 2 | `getElement` 显式带 registry key |

### 38.3 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 26 | **22** |
| 三个库 | 25 | **21** |
| l2library | 22 | **11** |
| registrate | 5 | **4** |
| forge 垫片 | 11 | **5** |
| 合计 | 89 | **63** |

---

## 39. 逐点清零（63 → 44）

这一轮几乎全是单点判断，按"这个 Forge 钩子在原版对应什么"逐条落地：

| 位置 | Forge 的做法 | 原版/本移植的做法 |
|---|---|---|
| `ExtraToolConfig` 耐久钩子 | `Item#damageItem` | 直接调 `getExtraConfig().damageItem(...)`（原版 `hurtAndBreak` 无物品级钩子） |
| `isMultipartEntity()` | Forge 的实体分段标记 | `instanceof Porting Lib PartEntity` |
| 玩家/实体加入世界 | `onAddedToWorld` / `addNewEntityWithoutEvent` | `addNewEntity`；`onAddedToLevel` 由原版自己在加入时调用 |
| `NetworkHooks.getEntitySpawningPacket` | 生成自定义生成包 | 返回 null：Fabric 用 `IEntityAdditionalSpawnData` 写载荷 |
| `EntityLootSubProvider` | Forge 多一个 `Set<EntityType>` 参数 | 原版只有 `FeatureFlagSet`，已知类型走 `getKnownEntityTypes()` |
| 生命周期事件执行器 | `Runnable` 直接塞进 `Executor` 形参 | `(Executor) work::run` |
| `KeyMapping#getKey()` | 返回绑定的键 | `getTranslatedKeyMessage()` |
| 条件记录类 | 不重写 `getSerializer()`（与上游一致） | `ICondition.getSerializer()` 改成默认方法，按 id 查注册表 |
| `MobEffectEvent.Remove` | 3 个参数 | 传 `(entity, effect, null)` |
| 枚举常量里的 `List.of(...)` | — | 变长参数不能传 List，直接传元素 |
| `L2Tabs` 的 Curios 包 | 注册 `OpenCuriosPacket` | 移除该包；`gatherData` 改为显式抛异常 |
| `AttributeScreen`/`AttributeDisplayConfig` | Curios 时代的属性界面 | 界面随 Curios 一起移出，点击标签为空实现并注明去向 |
| `TabInventory` | `event::addListener` | `widget -> event.getScreen().addRenderableWidget(widget)` |
| `TabManager` 的 `tx::getGuiLeft` | Forge 给 Screen 的 getter | 从 `AbstractContainerScreen` 的 `leftPos`/`topPos` 读 |
| `SR`/`RLClassHandler` 泛型 | — | 显式类型参数（`RegistryObject<H>`、`RLClassHandler<Tag, E>`） |

### 数字

| 归属 | 上一批 | 本批 |
|---|---|---|
| 模组 | 21 | **17** |
| 三个库 | 21 | **11** |
| l2library | 11 | **10** |
| registrate | 4 | **2** |
| forge 垫片 | 4 | **4** |
| 合计 | 63 | **44** |

---

## 40. 编译归零 + 三项验证

### 40.1 编译：0 错误

`port/scan-wall.sh` 最终输出 `javac exit=0 / total errors: 0`。
从最初的 6761 条到 0，`docs/03-error-wall.md` 记录了全过程。

### 40.2 验证一：内嵌 Porting Lib

`./gradlew build` 成功，产物 `build/libs/gensokyolegacy-fabric-1.20.1-futo-1.0.7.2-futo.1.jar`（7.3 MB）：

| 检查 | 结果 |
|---|---|
| `META-INF/jars/` 下的嵌套 jar | **37 个**（36 个 Porting Lib 模块 + reach-entity-attributes） |
| `fabric.mod.json` | id `gensokyolegacy`、version `1.0.7.2-futo.1`、client 入口点齐全 |
| `gensokyolegacy.mixins.json` | 5 个 mixin 全部登记 |
| `gensokyolegacy.accesswidener` | 76 行，且**已重映射为 intermediary**（生产可用） |

过程中查清的一个关键约束：**Loom 1.15 不能嵌套裸文件依赖**（要求 maven 坐标 + capabilities）。
解决办法是把这些 jar 用脚本发布成本地 maven 仓库 `libs-maven/`（坐标 `gl.embedded:<modid>:<version>`），
再按坐标 `include`。`port/embedded-repo.txt` 记录这 36 个坐标。
`mixinextras` 是独立库模组、不是 Porting Lib 的一部分，改为 `depends` 声明。

### 40.3 验证二：mixin 目标

`port/check-mixins.py` → **checked=31 failed=0**。

### 40.4 验证三：`runServer`

```
Loading 93 mods
Preparing level "world"
Preparing start region for dimension minecraft:overworld
Done (6.134s)! For help, type "help"
```

服务器**完整启动**。过程中修掉的真实运行时问题（全部是编译期看不到的）：

| 问题 | 原因 | 修法 |
|---|---|---|
| `ForgeDataHolder` / `ChunkCaps` 无法加载 | 普通类放进了 mixin 专属包，Mixin 拒绝直接引用 | 移到 `compat` 包 |
| `@ModifyVariable ordinal=1` 注入失败 | `hurt`/`actuallyHurt` 里只有一个 float 参数，序号是 0 | 改 `ordinal = 0` |
| 服务端加载 `FluidRenderHandler` 崩溃 | `FluidBuilder` 直接引用客户端流体渲染类 | 抽到客户端专用 `FluidRendering`，只在客户端分支调用 |
| 服务端加载 `RemotePlayer`/`AbstractClientPlayer` 崩溃 | `@OnlyIn(CLIENT)` 不阻止 dev 类加载器；方法体里的类型引用就够触发 | 按类名判断 + 改用 side-safe 的 `Proxy.getPlayer()` |
| 注册期 `Registry entry not present` | Forge 在构造期就初始化所有注册类；本移植按需加载，效果类晚于 MOB_EFFECT 刷新 | `fireRegistries()` 前显式 `Class.forName` 初始化注册类 |
| 注册表刷新顺序 | Forge 依赖注册表创建顺序；效果/物品构造时要读属性 | `RegisterEvent.all()` 按显式顺序（ATTRIBUTE → MOB_EFFECT → … → ITEM） |

### 40.5 仍然存在的已知问题（不阻塞启动）

`No data fixer registered for <entity>` 共 27 条：原版对没有 DataFixer 的实体类型会打 ERROR，
Forge 自动补了一个。本移植未提供，实体功能正常，属日志噪音，记入待办。


---

## 41. 客户端启动后的功能补齐

### 41.1 物品栏崩溃（真实根因）

崩溃栈指向 `SpawnEggItem.requiredFeatures()` 的 NPE：我们的 `ForgeSpawnEggItem` 按 Forge 的方式
`super(null, ...)` 构造，但原版 `defaultType` 是 private final 且被 `requiredFeatures()` 直接解引用。
Forge 能这么干是因为它打了补丁，原版不能。

修法：`SpawnEggItemAccessor`（`@Mutable @Accessor("defaultType")`）+ 在 `fireRegistries()` 之后
统一解析所有刷怪蛋的类型，并同步维护原版的 `BY_ID` 索引（构造函数把蛋登记在 null 键下）。
启动日志新增 `Spawn eggs resolved: N (unresolved: M)` 便于验证。

### 41.2 客户端三类"只记录不消费"的注册表补上桥

| 注册表 | 桥 |
|---|---|
| `RegisterColorHandlersEvent` | → `ColorProviderRegistry.BLOCK/ITEM` |
| `RegisterItemDecorationsEvent` | → Porting Lib `ItemDecorationsCallback`（其 `render` 是 default，不能当函数式接口） |
| `RegisterParticleProvidersEvent` | → `ParticleFactoryRegistry`，sprite-set 形式用 `PendingParticleFactory` |

### 41.3 `ScreenEvent` 从未投递（系统性缺口）

整个工程的 `ScreenEvent` 处理器（l2tabs 面板、l2screentracker 点击、模组屏幕逻辑）**都不会执行**。
新增 `ScreenEventsMixin`：`init` TAIL、`renderBackground` TAIL、`mouseClicked`/`mouseReleased`/
`mouseScrolled` HEAD，分别投递 Init.Post（带 widget 加法器）、BackgroundRendered、
MouseButtonPressed.Pre（可取消）、MouseButtonReleased、MouseScrolled。

配套：`SimpleEventBus.registerAnnotated` 现在按事件类型选择总线（`IModBusEvent` → mod 总线，
其余 → 游戏总线），否则生命周期监听器收不到事件。

### 41.4 恢复被误移出的通用 UI

`L2TabsClient`（剥掉一行 Curios）与 `AttributeScreen` 是**通用 UI**，不是 Curios 专属，之前整批移出是过头的。
现在恢复：属性页签点开可用，背包页签用 `TabRegistry` 注册的 token，`FMLClientSetupEvent`
由客户端入口点主动投递以完成页签注册。

### 41.5 修掉一个我自己制造的视觉回归

`OverlayUtil` 的 tooltip 背景曾被我替换成空操作（无背景，只有文字）。已按原版样式补回
（深色填充 + 紫蓝渐变边框）。

---

## 42. 资源缺失：所有物品显示占位符

### 42.1 根因

`src/main/resources` 里**只有** `fabric.mod.json` / mixins / accesswidener，一个资源文件都没有。
上游 Forge 工程的资源分两处：

- 手写资源：`src/main/resources`（1028 个文件，贴图、声音、语言）
- 数据生成产物：`src/generated/resources`（2965 个 JSON，模型、方块状态、配方、战利品表、标签）

两者都从未进入本移植工程，所以游戏能启动但**所有物品都是缺失模型**。

### 42.2 修法

把两处资源都并入 `src/main/resources`：

| 来源 | 内容 |
|---|---|
| `src/generated/resources/{assets,data}` | 2965 个生成 JSON |
| `src/main/resources/{assets,data,logo.png}` | 贴图 / 声音 / 语言 |
| 新建 `pack.mcmeta` | `pack_format: 15`（1.20.1），去掉 Forge 的 `forge:*` 键 |

结果：资源目录 3206 个 JSON + 703 张 PNG，jar 从 7.3 MB 涨到约 19.6 MB（展开量）。
jar 内确认：物品模型 405、物品贴图 166、语言 4、`data/gensokyolegacy` 1776。

### 42.3 另有 24 个模型用了 Forge 专属加载器

这些模型写着 `"loader": "forge:separate_transforms"`（帽子、手套、锚一类：世界里用立体模型，
GUI 里用平面图标）。Porting Lib **不提供**这个加载器，Fabric 会当成未知模型 → 仍然是占位符。

实现（三个类 + 一个 mixin）：

| 组件 | 作用 |
|---|---|
| `SeparateTransformsLoader`（`ModelLoadingPlugin`） | Fabric 的 `ModelResolver` 只能拿到模型 id、拿不到 JSON，所以插件自己扫描 `models/**`，把用该 loader 的模型 `addModels` 认领下来并解析 |
| `SeparateTransformsUnbakedModel` | 解析 `base` 与 `perspectives`，分别 bake |
| `SeparateTransformsBakedModel` | 除指定视角外全部委托给 base；提供 `modelFor(context)` |
| `ItemRendererModelMixin` | 原版 `BakedModel` 看不到显示上下文，所以在 `ItemRenderer.render` 头部按上下文换模型 |

启动日志确认：`Claimed 24 forge:separate_transforms models`，24 与 JSON 数一致。
Porting Lib 仍会打一条 `Model loader 'forge:separate_transforms' not found` 的 WARN——那是它自己的
预扫描，抢在认领之前，可忽略。

---

## 43. 进存档报 "Errors in currently selected data packs"

### 43.1 表象与真实原因

进存档被拦下，日志里几百条：

```
Failed to parse gensokyolegacy:worldgen/configured_feature/xxx.json
Caused by: Unknown registry key [minecraft:worldgen/feature]: gensokyolegacy:template
```

即：数据包里的配置特性引用了 `gensokyolegacy:*` 特性类型，而这些**特性类型一条都没注册进游戏**。
没有任何启动报错——因为注册代码"看起来成功"了。

### 43.2 根因：延迟注册器在错误时机 flush

```java
// 旧实现
public void register(IEventBus bus) { flush(); }
```

`DeferredRegister.register(bus)` 是在 `SR.of(...)` **创建时**调用的，那一刻 `entries` 还是空的；
之后 `reg("template", ...)` 才往里加条目，而 flush 再也不会发生。

更糟的是 `flush()` 里 `if (registry != null) Registry.register(...)` 之后**无条件**
`entry.object().updateReference(value)`，于是条目被标记成"已注册"，`isPresent()` 返回 true，
直到数据包按名字去查才暴露。

修法：

| 改动 | 说明 |
|---|---|
| 在 `RegisterEvent` 里 flush | `register(bus)` 改为订阅 `RegisterEvent`，键匹配时才 flush——这就是 Forge 的时机 |
| 注册表查找回退 | `registry()` 先查 `RegistryManager.ACTIVE`，再回退到 `BuiltInRegistries.REGISTRY`；都查不到时**打 WARN 而不是静默跳过** |

验证：`worldgen/feature size=61 → 73`，`hasTemplate=true`。

### 43.3 连带修掉的两个问题

1. **专用服务器启动崩溃**：`BasePacketHandler.registerPackets` 直接引用
   `ClientPlayNetworking`（客户端类），服务端链接时抛 `BootstrapMethodError`。
   客户端一半改为 `DistExecutor.unsafeRunWhenOn(CLIENT, ...)` 包裹。
2. **服务端刷屏**：`SubscriberRegistry` 会尝试加载纯客户端订阅器并失败。
   现在按 `@Mod.EventBusSubscriber` 的 `Dist` 过滤，只在对应侧注册。

### 43.4 验证方式（无 GUI）

把用户存档**复制一份**给专用服务器加载（`level-name=world-datatest`）：

```
Preparing level "world-datatest"
Done (2.018s)! For help, type "help"
```

`Failed to parse` / `Errors in registry` 计数 **0**，验证后已删除副本并复位 `server.properties`。

---

## 44. "物品没有逻辑"的真因：事件订阅器只注册了一半

### 44.1 现象

物品、方块都在创造模式页签里，但右击/攻击/进入维度等行为没反应——像是只有壳没有逻辑。

### 44.2 根因

Forge 通过扫描 `@EventBusSubscriber` 注解来注册处理类。注解有两种写法：

```java
@EventBusSubscriber(modid = GensokyoLegacy.MODID)      // 短名（import 后使用）
@Mod.EventBusSubscriber(modid = GensokyoLegacy.MODID)  // 全名
```

我们的 `SubscriberRegistry` 生成脚本只匹配了**全名**，于是所有用短名的处理类（`MiscEventHandlers`、
`GLCommonEvents`、`GLClientEventHandlers`、`DollEventHandlers`、`StabEventHandlers` …）都没被注册，
它们的 `@SubscribeEvent` 方法从未执行。**代码在、编译过、但永远不跑。**

### 44.3 修法

`port/gen-subscribers.py` 现在同时匹配两种写法，生成清单从 **21 → 38** 个类。
启动日志新增 `Registered N event subscribers` 便于核对（客户端实测 38/38）。

### 44.4 资源侧的实测结论（供对账）

| 项 | 数量 |
|---|---|
| 物品模型 | 404 |
| 方块模型 | 672 |
| 方块状态 | 281 |
| 方块贴图 / 物品贴图 | 372 / 148 |
| 模型引用但缺失的贴图 | **0** |
| 客户端模型加载错误 | **0** |

也就是说：资源与模型加载层面没有缺口；若某个物品仍显示占位符，说明它的注册 id 与模型文件名
不一致（或走了自定义模型路径），需要用具体 id 定位，而不是整批修。

---

## 45. 进世界崩溃：setup 事件发得太早

### 45.1 崩溃

```
NoClassDefFoundError: Could not initialize class terrablender.api.Regions
  at terrablender.worldgen.noise.InitialLayer.<init>
  at ... LevelUtils.initializeOnServerStart
Caused by: NullPointerException: Cannot read field "vanillaOverworldRegionWeight"
           because "terrablender.core.TerraBlender.CONFIG" is null
```

首次失败的真正位置在更早的日志里：我们的 `commonSetup` lambda 调 `GLBiomeGen.register()`
→ 触发 `Regions.<clinit>` → 读 TerraBlender 的 `CONFIG`，而它还没初始化。

### 45.2 根因：在我们的入口点里就发 Forge 生命周期事件

Forge 的 `FMLCommonSetupEvent` 是在**所有 mod 构造完成之后**才分发的。移植里我把它放在自己的
`onInitialize()` 里直接 `fireCommonSetup()`，等于在自己的"构造函数"里就跑了别人的 setup——
TerraBlender 的入口点还没执行，配置自然是 null。同理 `FMLClientSetupEvent` 也太早，
导致 `DanmakuClient` 里 `DanmakuItems` 还是 AIR（物品尚未注册完成）。

### 45.3 修法

把 setup 事件推迟到"所有模组入口点都跑完、但还没有任何世界"的时机：

| 触发点 | 覆盖 |
|---|---|
| `ServerLifecycleEvents.SERVER_STARTING` | 专用服务器 + 客户端内置服务器 |
| `ClientTickEvents.START_CLIENT_TICK`（仅首次） | 客户端 |

两者都通过 `DistExecutor.unsafeRunWhenOn(CLIENT, ...)` 注册，避免服务端链接到客户端类
（上一版直接引用 `ClientTickEvents`，专用服务器当场 `Cannot load class`）。
`fireRegistries()` 仍留在入口点内——注册必须在初始化阶段完成。

顺带把 `danmakuapi.init.registrate.DanmakuItems` 加进"注册前强制初始化"清单。

### 45.4 验证

用用户存档副本跑专用服务器（等价于客户端内置服务器路径）：

```
Deferred mod setup finished
Preparing level "world-tb"
Done (1.918s)! For help, type "help"
```

`Could not initialize class` / `ExceptionInInitializerError` 计数 **0**，数据包错误 **0**。

---

## 46. 内容侧对账：材质、手册、页签

### 46.1 材质：文件层面没有缺口

| 检查 | 结果 |
|---|---|
| 已注册物品 | 369 |
| 有 `models/item/<id>.json` 或有 `blockstates/<id>.json` 的物品 | **369 / 369** |
| 模型引用但磁盘上不存在的贴图 | **0** |
| PNG 数量（对比上游） | **702 = 702**（完全一致） |
| 客户端模型加载错误 | **0** |

所以“缺材质”不是文件缺失。剩下的视觉差异只可能来自：`forge:separate_transforms` 变体
（手套/锚/伞/帽子共 24 个模型，已由自写加载器接管）、以及需要自定义渲染器的物品。
要定位必须给出具体物品 id。

### 46.2 帕秋莉手册：数据在，配方被条件挡掉了

`guide_book` 的物品模型与 `patchouli_books/tools_guide/` 数据都在，Patchouli 也能读到
（`preloaded 116 jsons`），但合成配方：

```json
"conditions": [{ "type": "forge:mod_loaded", "modid": "patchouli" }]
```

Fabric 不认识 `forge:mod_loaded`，条件求值失败 → 配方未注册 → 玩家拿不到手册。

修法：删掉这处 Forge 条件（Patchouli 已是硬依赖），并把 `patchouli` 写进 `fabric.mod.json`
的 `depends`。数据里一共只有 2 处 `forge:mod_loaded`，都已清理。

### 46.3 多出来的 geckolib 页签

`geckolib:geckolib_examples` 是 GeckoLib 自己注册的示例页签（启动日志里的 `creative tabs:` 可证），
不是本模组创建的。

### 46.4 仍未解决

- `gensokyolegacy:has_quest_completed` 这类自家条件在 Fabric 侧**不求值**，带条件的配方目前一律加载
  （垫片台账 C6）。
- `forge:` 标签目录尚未迁移到 `c:`/common 标签。
- 35 个没有对应物品的模型里，34 个是模式变体（手套/锚/伞/扇），`guide_book` 由 Patchouli 使用。

---

## 47. 用户点名物品的根因（两个 bug）

### 47.1 `forge:separate_transforms` 认领的 id 全错

用户点名的 `ibuki_gourd`、`doll_glove`、`doll_lance`、`mini_shield`、`koishi_hat`、
`iron_dagger`、`dagger_glove`、`strange_glasses`、`ibuki_gourd` 以及那个页签图标，
**全部**是 `forge:separate_transforms` 模型。

加载器里这样算 id：

```java
String path = file.getPath();
ResourceLocation id = new ResourceLocation(ns, path.substring(MODELS.length(), path.length() - JSON.length()));
```

`listResources("models", …)` 返回的路径**可能已经不含** `models/` 前缀；此时 `substring(7)` 会把
`item/ibuki_gourd` 砍成 `ibuki_gourd`→ 少 7 个字符，得到不存在的 id。于是：

- `addModels` 认领的是假 id；
- 真正使用该 loader 的模型没人接管 → 落到缺失模型；
- 数量仍是 24，所以日志的 `Claimed 24` 看起来"正常"，掩盖了问题。

修法：只在存在前缀时才剥离，并打印认领到的 id 列表。
验证日志：`Claimed 24 ... : [gensokyolegacy:item/ibuki_gourd, ...]`（id 现在正确）。

### 47.2 `Item#initializeClient` 从未被调用

Forge 在客户端启动时对每个物品调用 `Item#initializeClient`；本移植里帽子类仍然声明了这个方法
（`SuwakoHatItem`、`StrawHatItem` 通过它提供头部模型），但**没人调用**，于是
`IClientItemExtensions.of(stack)` 永远返回空默认值——帽子戴在头上不渲染、声明了自定义渲染器的物品
在 GUI 里画不出东西。这就是 `suwako_hat` 之类"缺模型"的原因。

修法：新增 `ClientExtensions.registerAll()`，在客户端入口点遍历注册表，反射调用该方法
（原版 `Item` 没有这个方法可重写）。启动日志：`Initialised client extensions for N items`。

### 47.3 页签标题是英文

不是 bug：开发环境默认语言是 `en_us`。`zh_cn.json` 里
`itemGroup.gensokyolegacy.ingredients` / `.building_blocks` 都有对应中文。

---

## 48. 页签图标 / 点名单品没材质，以及 178 个 danmaku_api 模型缺失

### 48.1 页签图标 = `doll_glove`

`GLItems.TAB` 的图标是 `DOLL_GLOVE`，它正好是 `forge:separate_transforms` 模型之一，
所以图标空白与物品缺材质是同一个根因。

### 48.2 认领 id 算错（第二次修正）

上一版修了前缀剥离，但**没有解决渲染**。真正的结构是：

```json
{ "base": { ...GUI 图标模型（含 textures 与 overrides）... },
  "perspectives": { "firstperson_righthand": { ...手持立体模型... } } }
```

`base` 才是 GUI 显示的东西，`perspectives` 是各手持视角的立体件。我之前把 `perspectives.gui`
当成 GUI 模型，而这些文件根本没有 `gui` 这一项 → 写出的模型只有 `parent` 没有 `textures`，
于是仍然空白。

### 48.3 决定：放弃自定义 loader，直接落地为普通模型

Forge 的 per-perspective 渲染需要 `BakedModel` 能感知当前视角，原版没有这个能力；
我之前写的 loader + `ItemRenderer` mixin 两轮都没跑通。这次改为**数据侧一次性转换**
（`port/` 之外的脚本，结果已提交）：

对 24 个模型，按优先级取：

1. `perspectives.gui` 有 `textures` → `minecraft:item/generated` + 该贴图；
2. 否则 `base.textures` → `minecraft:item/generated` + 该贴图；
3. 否则 `base.parent`（3D 或方块模型）。

并保留 `overrides` 与 `gui_light`。随后删除 loader、`ItemRendererModelMixin` 与其注册。

代价（已记录）：这 24 件物品在手持时显示的是图标而非原版立体件——要恢复必须实现按视角的
`BakedModel`，列为后续工作。

### 48.4 178 个 `danmaku_api:*` 模型根本不存在

客户端日志里 178 条 `Unable to load model: danmaku_api:...`。这些资源原本在**独立模组的 jar** 里，
我们的工程只移植了它的源码。上游工程目录里就有那个 jar：

```
_src201/GensokyoLegacy-backport/libs/danmaku_api-3.0.6+1.20.1.jar
```

抽出其中 `assets/**`（220 个文件，含 178 个物品模型）与 `data/**`（27 个）到本工程。
贴图（`item/bullet/<shape>/<color>`）不随包提供，由该模组的 `BulletTextureLoader`
在资源重载时动态生成——它监听 `RegisterClientReloadListenersEvent`，由 §41 的桥接负责注册。

验证：客户端 `Unable to load model` 警告 **178 → 0**。

---

## 49. 生物"完全没有被注册"与帽子头顶模型

### 49.1 根因：Forge 的实体注册事件从未投递

上游 `GLClient` 等类监听这些 mod-bus 事件来填表：

| 事件 | 作用 |
|---|---|
| `EntityRenderersEvent.RegisterRenderers` | 实体渲染器 |
| `EntityRenderersEvent.RegisterLayerDefinitions` | 自定义模型层（Rumia / 黑球 / 两种帽子 / 青蛙帽） |
| `EntityAttributeCreationEvent` | 生物默认属性 |

移植里这三张表**有记录、没人投递事件、也没人消费**：

- 没有渲染器 → 生物完全看不见（看起来就是"没注册"）；
- 没有属性 → 一刷怪就在 `Entity` 构造里报错；
- 没有模型层 → 帽子/翅膀/自定义模型无从烘焙。

### 49.2 修法

1. `runDeferredSetup()` 里主动投递 4 个事件（属性两侧都要，渲染/模型层/tooltip 仅客户端）；
2. 新增 `client/EntityBridges`：把三张表分别刷进
   `EntityRendererRegistry`、`EntityModelLayerRegistry`、`FabricDefaultAttributeRegistry`、
   `TooltipComponentCallback`；
3. 恢复 `client/GLClient`（上游 `init.GLClient` 的 Fabric 版）：物品属性、HUD、tooltip 工厂、
   模型层定义；
4. 图层挂载改用 Fabric 的 `LivingEntityFeatureRendererRegistrationCallback`
   （Forge 的 `AddLayers` 直接给渲染器表，Fabric 是逐个回调），帽子/翅膀/青蛙帽在此添加。

启动日志实测：

```
Registered 39 event subscribers
Registered 26 entity renderers
Registered 5 entity model layers
Registered 4 tooltip component factories
Registered 15 entity attribute supplies
```

### 49.3 帽子头顶模型

链路四段缺一不可：`SuwakoHatModel` 模型层（✅ 5 个已注册）、`TouhouHatLayer` 挂到人类渲染器
（✅ 回调）、`IClientItemExtensions.getHumanoidArmorModel`（✅ `initializeClient` 已调用）、
`HatModel` 用 `bakeLayer` 取头部部件（代码在）。

---

## 50. 帽子在头上被渲染两次

### 50.1 现象

戴帽子时，头上同时出现**立体帽子模型**和**扁平的物品图标**（截图里图标表现为一圈白色方块）。

### 50.2 原因

移植后帽子是**头部护甲物品**（原版上游用的是 Curios 头部槽，没有护甲层），于是两条渲染路径同时生效：

| 路径 | 画什么 |
|---|---|
| `HumanoidArmorLayer`（原版护甲层） | 物品模型，即扁平图标 |
| `TouhouHatLayer`（§49 新挂上的图层） | 真正的立体帽子模型 |

Forge 的做法是在护甲层里改用 `IClientItemExtensions.getHumanoidArmorModel` 提供的模型；
1.20.1 原版护甲层没有这个补丁，所以只能二选一。

### 50.3 修法

保留立体模型那条路径，让护甲层对帽子物品**直接跳过**：

```java
@Mixin(HumanoidArmorLayer.class)
@Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true)
// stack.getItem() instanceof TouhouHatItem -> ci.cancel()
```

`check-mixins` 校验通过（36/36），启动无 `Mixin apply failed`。

---

## 51. 许可协议

上游 `_src201/GensokyoLegacy-backport/LICENSE` 与 `_src/GensokyoLegacy-main/LICENSE` 逐字节相同，
均为 **LGPL-2.1**（504 行）。

本仓库的处理：

| 文件 / 配置 | 内容 |
|---|---|
| `LICENSE` | 与上游**逐字节一致**的 LGPL-2.1 全文（`diff` 校验通过） |
| `NOTICE` | 移植来源说明、许可覆盖范围（移植代码 **以及** 取自上游的 assets/data）、内嵌与运行时依赖各自的许可 |
| `README.md` | 简述工程、构建方式、许可指向 |
| `build.gradle` | jar 内打包 `LICENSE-gensokyolegacy` / `NOTICE-gensokyolegacy`，manifest 写 `License: LGPL-2.1` |

内嵌库的许可按各自 `fabric.mod.json` 的 `license` 字段核对后列入 `NOTICE`：
Porting Lib 各模块 LGPL、Forge Config API Port MPL-2.0（内含 Night Config LGPL-3.0）、
Reach Entity Attributes 与 MixinExtras 为 MIT；运行时另需 TerraBlender(LGPL-3.0)、
Patchouli(CC BY-NC-SA 3.0)、GeckoLib(MIT)、Trinkets 与 Cardinal Components(MIT) 等。

构建验证：`BUILD SUCCESSFUL`，jar 内确认存在这两份文件，manifest 属性为 `License: LGPL-2.1`。

---

## 52. 帽子重复渲染（第二版：两条路径互斥）

### 52.1 上一版为什么没修好

上一版只是让护甲层对 `TouhouHatItem` 一律 `ci.cancel()`。但帽子分两类，取消后另一类就没人画了，
而且显示上仍然像是"两种一起出现"：

| 类别 | 期望渲染者 |
|---|---|
| 有 `IClientItemExtensions` 人形模型（`straw_hat`、`suwako_hat`） | 应由护甲层用该模型 + 护甲贴图绘制 |
| 用物品模型头顶视角呈现（`koishi_hat`，`isModeledHat()==true`） | 应由 `TouhouHatLayer` 用 `HeadItemRenderer` 绘制 |

### 52.2 现在的规则

1. `HumanoidArmorLayerMixin`
   - `@ModifyVariable(argsOnly)`：物品有客户端人形模型时，把它替换进护甲层的 `model` 参数；
   - `@Inject(HEAD, cancellable)`：物品**没有**客户端模型时取消护甲层。
2. `TouhouHatLayer.render`：物品**有**客户端模型时直接返回（护甲层负责）。
3. `TouhouHatRenderer.renderHat`：既没有客户端模型、`isModeledHat()` 又为 false 时，
   回退到 `HeadItemRenderer`（用物品模型头顶视角画），避免出现"两边都不画"的空白。

三类帽子各自只被一条路径绘制。`check-mixins` 37/37 通过，构建通过，客户端启动无
`Mixin apply failed`；测试实例已按 PID 清理（本工程 java 进程 = 0）。

---

## 53. 帽子渲染：回到"单一渲染者"（并记录踩过的坑）

### 53.1 目前的实现

| 层 | 对帽子物品的行为 |
|---|---|
| `HumanoidArmorLayerMixin` | 头部槽物品是 `TouhouHatItem` 时**取消护甲层** |
| `TouhouHatLayer`（唯一渲染者） | `TouhouHatRenderer.renderHat(...)`：`isModeledHat()` → `HeadItemRenderer`；否则用 `IClientItemExtensions.getHumanoidArmorModel` 的模型 + `getArmorTexture` 贴图绘制；两者都没有时回退到 `HeadItemRenderer` |
| `CustomHeadLayer` | **不处理帽子**：它只渲染 `BlockItem`（头颅/方块），`javap -c` 已确认 |
| `HatModel` | 烘焙失败时记录一次错误并返回 null，不再把整个实体渲染拖崩 |

### 53.2 已验证的事实（避免再猜）

- `IClientItemExtensions` 注册表实测内容：
  `Initialised client extensions for 2 items: [gensokyolegacy:straw_hat, gensokyolegacy:suwako_hat]`
  → `initializeClient` 钩子确实生效；
- `CustomHeadLayer` 的字节码只对 `BlockItem` 渲染，帽子是 `ArmorItem`，与该层无关；
- 模型层 `gensokyolegacy:suwako_hat` / `straw_hat` 均已注册（5 个模型层）。

### 53.3 新增诊断

`TouhouHatRenderer` 在第一次绘制某个帽子时打印：

```
hat render <item>: modeled=<bool> clientModel=<bool>
```

这一行能区分三条分支（物品模型 / 客户端模型 / 回退），下次若仍不正确，按这一行就能定位到具体路径。

---

## 54. 帽子双渲染：对照上游后的结论

### 54.1 上游到底怎么画的

```java
public class TouhouHatItem extends Item implements Equipable, ICurioItem { ... }
...
CuriosRendererRegistry.register(GLItems.SUWAKO_HAT.get(), TouhouHatRenderer::new);
```

- 帽子**不是** `ArmorItem`，所以原版 `HumanoidArmorLayer` 根本不会画它
  （字节码确认：`renderArmorPiece` 里先 `instanceof ArmorItem` 才继续）；
- 原版 `CustomHeadLayer` 只画 `BlockItem`（头颅/方块），与帽子无关；
- 唯一的渲染者是 **Curios 渲染器** `TouhouHatRenderer`。

我们的移植在类型上已经对齐（`TouhouHatItem extends Item implements Equipable, Trinket`），
**缺的是"给饰品槽注册渲染器"这一步**：上游有 `CuriosRendererRegistry.register(...)`，我们只有
`TrinketsApi.registerTrinket(...)`。没有 `TrinketRenderer` 时，Trinkets 会退化成**用物品模型
（扁平图标）画在实体身上** —— 这就是那第二个渲染。

### 54.2 修法

| 改动 | 说明 |
|---|---|
| 新增 `HatTrinketRenderer implements TrinketRenderer` | 转调 `TouhouHatRenderer.renderHat(...)`，即上游 curios 渲染器的等价物 |
| `GLClient.clientSetup` 为每个 `TouhouHatItem` 注册该渲染器 | 实测 `Registered 3 hat trinket renderers` |
| 删除 `HumanoidArmorLayerMixin` | 死代码：帽子不是 `ArmorItem`，该注入永远不会命中 |

### 54.3 图层清单（实测，用于排除重复）

```
[TrinketFeatureRenderer, HumanoidArmorLayer, PlayerItemInHandLayer, ArrowLayer, Deadmau5EarsLayer,
 CapeLayer, CustomHeadLayer, ElytraLayer, ParrotOnShoulderLayer, SpinAttackEffectLayer,
 BeeStingerLayer, TouhouHatLayer, IceWingsLayer]
```

`TouhouHatLayer` 只有一个，其它层都不会画帽子。

---

## 55. 帽子双渲染的最终结论（有截图证据）

### 55.1 真凶：`CustomHeadLayer`

之前我误读字节码，断言这一层"只画 `BlockItem`"，于是把它排除了。完整看引用表才发现它依赖
`ItemInHandRenderer` / `ItemDisplayContext` / `ArmorItem`——1.20.1 的逻辑是：

> 头部槽里的物品，只要**不是 `ArmorItem`**，就用 `ItemInHandRenderer` 平铺画在头上。

我们的帽子是 `Item implements Equipable`（与上游一致，上游也是靠 Forge 补丁跳过这类可装备物品），
所以它被这一层画成了扁平图标，叠在 `TouhouHatLayer` 的立体模型上。

### 55.2 修法

`CustomHeadLayerMixin`：`render` HEAD 处，头部槽物品是 `TouhouHatItem` 就 `ci.cancel()`。

### 55.3 证据（自建可复现流程）

新增开发自检（默认关闭，靠 Gradle 参数开启）：

```
./gradlew runClient -Pquickplay=HatTest -Pglshot [-Pglnohatlayer]
```

- `-Pquickplay=<存档名>` → `--quickPlaySingleplayer` 直接进存档；
- `-Pglshot` → 进入世界后第 120 tick 自动第三人称截图到 `run/screenshots/hattest.png`；
- `-Pglnohatlayer` → 关掉 `TouhouHatLayer`，用于排除法。

截图对比：修复前头顶是"立体帽子 + 扁平图标"；修复后**只有立体帽子**。

### 55.4 顺便排除的错误方向

| 猜测 | 结论 |
|---|---|
| `HumanoidArmorLayer` | 字节码要求 `instanceof ArmorItem`，帽子不是，永不命中（对应 mixin 已删） |
| Trinkets 默认渲染 | 只影响饰品槽；用户是戴在护甲头盔槽，已补 `HatTrinketRenderer` 但仍非本次原因 |
| 图层重复添加 | 图层清单里 `TouhouHatLayer` 只有一个 |

测试实例已清理，临时存档与截图均已删除，本工程 java 进程 = 0。

---

## 56. 反复刷屏的 `Cannot get config value before config is loaded`

### 56.1 表面与根因

```
error invoking AttackEventHandler.onAttackPre
Caused by: IllegalStateException: Cannot get config value before config is loaded.
  at L2DamageTrackerConfig... LogEntry.<init>(LogEntry.java:61)
```

三个层次的问题叠在一起：

1. **`L2DamageTrackerConfig.init()` 从未被调用**——它是唯一漏掉的配置入口，所以
   `COMMON.printDamageTrace` 这类值永远没有配置对象可读；
2. **合并进来的库模块整体没有被实例化**。上游每个库都是 `@Mod` 类，配置注册/包处理器/屏幕追踪
   全在**构造函数**里（`new L2Tabs()` → `L2TabsConfig.init()` …）。移植里没人 `new` 它们，
   于是这些库的初始化整块缺失；
3. **配置文件名冲突**：库代码用 `ModLoadingContext.get().getActiveContainer().getModId()` 拼路径，
   而合并后活动容器恒为 `gensokyolegacy`，所有库都会写到同一个 `gensokyolegacy-common.toml`。

### 56.2 修法

| 改动 | 说明 |
|---|---|
| 在入口依次 `new L2Library() / L2Tabs() / L2ScreenTracker() / L2ItemSelector() / DanmakuAPI()` | 复现 Forge 的"构造所有 @Mod 类" |
| 补调 `L2DamageTrackerConfig.init()` | 该库没有构造函数入口 |
| 各库配置路径改用自身 `MODID` | 文件变回 `l2_configs/l2damagetracker-common.toml` 等 |

### 56.3 顺带修掉的回归

`SubscriberRegistry` 为读注解而 `Class.forName` 客户端订阅器，导致**专用服务器在加载入口类时**
解析客户端类型而崩溃（`Cannot load class ... EntityRenderer in environment type SERVER`）。改为
**生成期按侧分表**：`registerAll()`（22 个）与 `registerClient()`（17 个），后者只在客户端入口调用；
同时把客户端桥接抽到 `ClientSetupHooks`，公共入口只经 `DistExecutor` 引用它。

### 56.4 验证

服务端启动后生成的配置（此前只有 `gensokyolegacy-*`）：

```
run/config/l2_configs/l2damagetracker-common.toml
run/config/l2_configs/l2itemselector-common.toml
run/config/l2_configs/l2library-common.toml
run/config/l2_configs/l2screentracker-common.toml
run/config/l2_configs/l2tabs-common.toml
```

`Done (1.479s)`，`Cannot get config value` 计数 **0**；客户端 `Registered 22 event subscribers` +
`Registered 17 client event subscribers`，入口失败 **0**。

---

## 57. `summon` 报 "Unable to summon entity"：19 个 mixin 没登记

### 57.1 根因

`gensokyolegacy.mixins.json` 里只登记了 **8** 个 mixin，而 `dev/xkmc/gensokyolegacy/mixin`
包下有 **27** 个类。漏掉的包括 `BrainAccessor`——实体创建（`Brain` 构造）会用到它，于是：

```
Mixin transformation of dev.xkmc.gensokyolegacy.mixin.BrainAccessor failed
IllegalClassLoadError: IllegalClassLoadError: ... BrainAccessor is missing from
gensokyolegacy.mixins.json ... and the mixin has not been applied
```

`EntityType.create` 抛异常 → `SummonCommand` 返回 "Unable to summon entity"。

### 57.2 修法

按包内文件重新生成 `mixins.json`：**20 个**通用 + **7 个**客户端（凡引用
`net.minecraft.client.*` 的放 `client` 表，否则专用服务器会因目标类不存在而报错）。

同时 `LivingEntityMixin` 的重力 `@WrapOperation` 目标在 1.20.1 不存在，标为 `require = 0`，
避免它让整个类转换失败。

### 57.3 验证

RCON 实测：

```
> summon gensokyolegacy:cirno 0 -60 0
Summoned new Cirno
```

### 57.4 由此暴露的下一个 bug（未修）

```
ClassCastException: CompoundPath cannot be cast to java.util.List
  at ItemPickupTask.trackNext
```

诊断日志：

```
MEM registered: path=false items=false regSize=97 sensor=false
flush minecraft:memory_module_type entries=10 registry=Registry[...memory_module_type...]
```

即：`DeferredRegister.flush()` 确实跑了（10 个记忆、6 个传感器），但注册表里查不到；
`MEM_PATH.get()`/`MEM_ITEMS.get()` 都拿到 `minecraft:dummy`（`MemoryModuleType` 注册表的默认值），
两者变成同一个对象，于是路径被写进"附近物品"记忆，读出来就类型不匹配。

影响：妖怪/妖精的 AI 记忆全乱（拾取、寻路、 prey 等都不可靠）。

### 57.5 椅子与潜行

- 椅子：创建骑乘实体走的是 `EntityType.create`，与 57.1 同一根因，**需在修复后重新验证**；
- 潜行：`run/options.txt` 里 `key_key.sneak` 仍绑定 `key.keyboard.left.shift`；本模组注册了
  一个默认键为左 Shift 的 `L2Keys.SHIFT`（"Hold Selection"），但代码里没有任何地方消费或清除
  Shift 状态，**尚未定位**到原因。

---

## 58. 三个游玩 bug 的定位与修复（均有自检证据）

### 58.1 潜行失效：`KeyMapping.set` 只更新一个映射

原版实现（`javap -c`）：

```java
public static void set(InputConstants.Key key, boolean pressed) {
    KeyMapping mapping = MAP.get(key);   // 一个键只对应一个映射
    if (mapping != null) mapping.setDown(pressed);
}
```

本模组把 `L2Keys.SHIFT`（"Hold Selection"）默认绑到左 Shift，注册后 `MAP` 中该键的条目被它占据，
**原版潜行映射再也收不到按键**——所以只有把潜行改绑其他键才正常。

Forge 的补丁是改成"更新所有同键映射"。移植新增 `KeyMappingMixin` 做同样的事
（配合 AW 打开 `KeyMapping.ALL` 与 `setDown`）。

自检（`-Dgl.keytest`，进存档后程序化置位按键）：

```
keytest: mappingDown=true playerCrouching=true pose=CROUCHING
```

顺带把 `RegisterKeyMappingsEvent` 接上：原先**从未投递**，模组按键根本没注册进 Fabric
（Fabric 要求在 `GameOptions` 之前注册，所以在客户端入口直接调用模组的注册回调）。

### 58.2 椅子不能坐：实体创建失败的连带后果

`SummonCommand` 修好后（见 §57），自检在内置服务器线程上用真实 `ServerPlayer` 调用椅子方块：

```
chairtest: block=Block{gensokyolegacy:oak_chair} result=SUCCESS
           vehicle=ChairEntity['Dining Chair'/165, ...] seats=1
```

玩家成功坐上去。该问题与"summon 失败"同根因：mixin 未登记 → `Brain` 构造失败 → 生成立 seat 实体时抛异常。

### 58.3 生物 AI 记忆全坏：默认值注册表把"未注册"当成"已注册"

```
ClassCastException: CompoundPath cannot be cast to java.util.List at ItemPickupTask
MEM registered: path=false items=false regSize=97 sensor=false
```

根因在 `RegistryObject.lookup()`：它用 `Registry#get(id)`。`memory_module_type` 是**带默认值**的注册表，
未知 id 会返回默认项 `minecraft:dummy`，于是 `isPresent()` 对每个记忆/传感器都返回 true，
`DeferredRegister.flush()` 直接 `continue` 跳过——所有记忆、传感器、活动都没注册，
取用时全部指向同一个 `dummy` 对象。

修法：`lookup()` 先 `registry.containsKey(id)` 再 `get(id)`。修复后：

```
MEM registered: path=true items=true regSize=107 sensor=true
CompoundPath 异常计数: 0
```

### 58.4 回归修正

- 新启用的 `LocalPlayerMixin` 引用 Porting Lib 的 `canSwimInFluidType` 调用点不存在，
  标 `require = 0`（否则整个 `LocalPlayer` 类转换失败，客户端起不来）；
- mixin 生成脚本在 Windows 下用 `/` 切分路径，导致类名带 `mixin\` 前缀（`ClassNotFoundException`），
  改用 `os.path.basename`。

### 58.5 自检开关（默认关闭，仅开发环境）

```
./gradlew runClient -Pquickplay=<存档> [-Pglshot] [-Pglkeytest] [-Pglchairtest] [-Pglnohatlayer]
```

- `-Pglshot`：进世界后第 120 tick 第三人称截图到 `run/screenshots/hattest.png`
- `-Pglkeytest`：程序化按下潜行键并打印映射/姿态
- `-Pglchairtest`：在内置服务器上放置椅子并模拟右键，打印 `vehicle` 与椅子实体数

---

## 59. 椅子已验证可用；结构不生成生物仍在查；新增事件审计工具

### 59.1 椅子：真实点击路径验证通过

自检改为"服务端放方块 → 客户端 `gameMode.useItemOn`（与右键同一条包）→ 服务端回读"：

```
chairtest: placed Block{gensokyolegacy:oak_chair}
chairtest(client click at BlockPos{x=-7, y=-60, z=-6}): result=SUCCESS clientBlock=Block{gensokyolegacy:oak_chair}
chairtest(server after click): vehicle=ChairEntity['Dining Chair'/165, ...] seats=1
```

大椅子（双格、`isSeatPos` 只认座位半边）同样通过：

```
chairtest: placed Block{gensokyolegacy:oak_large_chair}[color=none,facing=north,half=bottom]
chairtest(server after click): vehicle=ChairEntity['Dining Chair'/167, ...] seats=1
```

两种椅子都能坐上，说明 §57.1 的 mixin 修复同时修好了骑乘。若仍复现，需要用户确认跑的是新构建。

### 59.2 结构不生成生物：已排除方块实体 tick

床的自检（`-Dgl.bedtest`）：

```
bedtest: placed Block{gensokyolegacy:reimu_bed}[facing=north,part=foot] be=YoukaiBedBlockEntity@...
bedtick YoukaiBedBlockEntity at BlockPos{x=-7, y=-60, z=-6}   (5048 次)
```

方块实体 ticker **正常**。因此访客不生成的瓶颈在 `IHomeHolder.find` / `StructureHomeHolder.of`
必须能按结构定位"家"；下一步是在测试世界里用 `locate structure` 找到真实结构、传送过去，
检查床的 `key` 是否被链接（`LocatedBlockEntity.tick` 会每 100 tick 重试链接）。

### 59.3 新工具：`port/audit-events.py`

统计"有处理器监听、但代码里从未构造（即从未投递）"的事件：

```
listened event types : 77
never constructed    : 67
```

包括 `LivingHurtEvent`、`LivingDamageEvent`、`CriticalHitEvent`、`AttackEntityEvent`、
`EntityJoinLevelEvent`、`ChunkEvent.Load`、`LevelEvent.Unload`、`MobEffectEvent.*`、
`LivingEntityUseItemEvent.*`、`AnvilUpdateEvent`、`EntityItemPickupEvent`、`PlayerEvent.*` 等。

这是"很多功能做了但不生效"的系统性根因：Forge 的事件必须由补丁点投递，移植里这些点尚未补齐。
后续按簇补齐（战斗 → 实体/世界 → 客户端输入），每补一簇用该脚本复验数量下降。

---

## 60. 椅子真正的原因：座位实体从未发给客户端

`SimplifiedEntity`（座位/弹幕等实体的基类）里：

```java
public final Packet<ClientGamePacketListener> getAddEntityPacket() {
    return null;   // ← 实体永远不发给客户端
}
```

于是服务端生成 `ChairEntity` 并让玩家骑上（服务端玩家位置被固定在椅子上），客户端**根本没有这个实体**，
玩家可以自由走动；走出一定距离后，服务端仍认为玩家在椅子上，`useItemOn` 的距离校验失败，
表现就是"椅子范围外的方块交互被阻止，Shift 站起后恢复"。

修法：返回 `new ClientboundAddEntityPacket(this)`（`NetworkHooks.getEntitySpawningPacket` 同样修复）。

真实点击路径验证（服务端放方块 → 客户端 `gameMode.useItemOn` → 回读两侧状态）：

```
chairtest(client after click): vehicle=ChairEntity['Dining Chair'/165, l='ClientLevel', ...] pos=(-6.5,-59.6,-5.5)
chairtest(server after click): vehicle=ChairEntity['Dining Chair'/165, l='ServerLevel[New World]', ...] seats=1
```

客户端与服务端现在都认为玩家在骑乘。

## 61. 结构不生成生物：datamap 从未加载

诊断链（全部来自运行时日志）：

```
linkassign ...: home=StructureKey[structure=gensokyolegacy:cirno_nest, ...] bed=null supported=false
```

- 结构本身存在（`nearest=BlockPos{x=2864, y=0, z=3392}`，`pieces=1`，`valid=true`）；
- 床方块实体在 tick（`bedtick` 5048 次），`IHomeHolder.find` 也能定位到结构；
- 但 `BedData.of(block)` 返回 null → 床永远不 `link` → `VisitScheduler` 没有家可访 → 不生成生物。

`BedData` 来自 **datamap**（`DataMapReg` → l2library 的 config reload listener），而该 listener 依赖
Forge 的 `AddReloadListenerEvent`——移植里**从未投递**，所以配置/datamap 一直是空的。

修法：新增 `ServerDataReloadBridge`，把每个 `PacketHandlerWithConfig` 的 config 监听器用 Fabric 的
`ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(...)` 注册；且必须在
**入口初始化阶段**注册（Fabric 在下次重载才应用，服务端加载数据早于延迟 setup）。

验证：

```
Registered 4 server data reload listeners
structtest: at=... locatedBlocks=2 linked=2 youkaiNearby=1     ← 床已链接，且结构已生成妖怪
```

顺带修复：结构标签文件（`tags/worldgen/structure/*.json`，6 个）此前缺失，已从上游补齐并逐字节核对。

---

## 62. 对话系统：代码齐全，卡在数据包解码时机

### 62.1 现状盘点

上游 29 个对话相关文件（`content/rpg/dialog`、`content/rpg/handle`、`content/rpg/network`、
`content/ui/dialog`、`ServerCharacterDialogManager` 等）在本移植里**全部存在且已编译**，
数据包也已在 `GLPackets` 注册。所以不是"没移植"，而是"运行时不通"。

### 62.2 根因：缓冲区在解码前就被释放

客户端接收器原来是：

```java
ClientPlayNetworking.registerGlobalReceiver(CHANNEL_NAME, (client, handler, buf, responder) -> {
    int id = buf.readVarInt();
    LoadedPacket<?> packet = byId.get(id);
    client.execute(() -> packet.handleClient(buf));   // ← 延迟到主线程再解码
});
```

Fabric/Netty 在接收回调返回时就释放 `buf`，主线程执行到解码时 `refCnt == 0`：

```
IllegalReferenceCountException: refCnt: 0
  at FriendlyByteBuf.readByte
  at PacketContext.fetchRealClass
  at PacketCodec.from
  at BasePacketHandler$LoadedPacket.handleClient
```

于是**所有被延迟解码的包**都可能静默失败（对话、同步、状态推送等），而服务端方向同理。

### 62.3 修法

网络线程先解码，主线程只做处理：

```java
Object decoded = packet.decode(buf);              // 在回调内立即解码
client.execute(() -> packet.handleClientDecoded(decoded));
```

服务端方向 `handleServerDecoded(decoded, player)` 同样处理。

### 62.4 验证（`-Dgl.dialogtest` 自检：召唤琪露诺 → 服务端右键 → 客户端点击选项）

```
dialogtest: interact=CirnoEntity[...] result=SUCCESS
dialogtest: client screen=dev.xkmc.gensokyolegacy.content.ui.dialog.FirstDialogScreen
dialogclick index=0 screen=FirstDialogScreen
packettrace send(client) DialogClickToServer via gensokyolegacy:main
dialogtest: after click screen=...FirstDialogScreen      ← 服务端处理后回送了新的对话界面
```

完整闭环：右键 → 服务端发起会话 → 客户端开屏 → 点选项 → 客户端发包 → 服务端处理 → 再回送界面。

### 62.5 影响面

这个解码 bug 是所有远程调用失败的公共原因，修复后同样受益的还有角色数据同步、任务/交易状态、
结构边界同步等 40+ 个已注册数据包。

---

## 63. 全局战利品修正器解码失败（不是噪音，是功能缺失）

日志：

```
Could not decode GlobalLootModifier with json id gensokyolegacy:cirno_frozen_frog_warm
  - error: Unknown registry key in ResourceKey[minecraft:root / porting_lib:global_loot_modifier_serializers]:
    gensokyolegacy:add_item
```

含义：`data/gensokyolegacy/loot_modifiers/*.json` 引用的 `gensokyolegacy:add_item` 序列化器没进
Porting Lib 的注册表 → **这些"额外掉落"从不生效**。

### 63.1 三层原因

1. 我们的 shim 键写的是 `forge:global_loot_modifier_serializers`，而 Porting Lib 读的是
   `porting_lib:global_loot_modifier_serializers` —— 键对不上；
2. 改键后仍然失败，日志给出决定性证据：

   ```
   could not register gensokyolegacy:add_item into porting_lib:global_loot_modifier_serializers
   java.lang.IllegalStateException: Registry is already frozen
   ```

   即 Porting Lib 在**自己的初始化方法里**就 flush 并冻结了这个注册表，任何"延迟注册"都太晚；
3. `PortingLibLoot.DEFERRED_GLOBAL_LOOT_MODIFIER_SERIALIZERS` 是包私有，外部无法追加。

### 63.2 修法

`PortingLibLootMixin`：注入 `PortingLibLoot.onInitialize` 的 **HEAD**，在其冻结之前把本模组的 codec
写进 `GLOBAL_LOOT_MODIFIER_SERIALIZERS`：

```java
@Mixin(targets = "io.github.fabricators_of_create.porting_lib.loot.PortingLibLoot")
@Inject(method = "onInitialize", at = @At("HEAD"))
```

同时把 shim 键指向 Porting Lib 的 `GLOBAL_LOOT_MODIFIER_SERIALIZERS_KEY`，
并给 `DeferredRegister` 增加 `flushAll()`（所有 mod 初始化完后再补一次刷写）。

### 63.3 验证

```
loottest: 3 global loot modifiers loaded
loottest:  AddItemModifier (×3)
解码失败计数: 0
```

3 个修正器（`cirno_frozen_frog_cold/warm/temperate`）全部成功解码，额外掉落恢复生效。

---

## 64. 生产环境无法启动：缺依赖 + 早期静态初始化

崩溃存档（`minecraft-exported-crash-info-2026-11-27T00-21-55.zip`）：

```
Could not execute entrypoint stage 'main' ... provided by 'gensokyolegacy'
Suppressed: NoClassDefFoundError: terrablender/api/Region
  at GLMisc.<clinit>(GLMisc.java:40)
  at PortingLibLoot.handler$beb000$gensokyolegacy$registerLootSerializer(...)
```

该整合包装了 101 个模组，**没有 TerraBlender、Trinkets、GeckoLib**（日志里三个名字 0 次出现），
有 Patchouli 与 ForgeConfigAPIPort。

### 64.1 两个独立问题

1. **战利品 mixin 触发了过早的类初始化**：它直接调用 `GLMisc.registerLootSerializers()`，
   而 `GLMisc` 的静态初始化会拉起配置/菜单/生物群系注册等一大片代码——在 Porting Lib 的
   初始化阶段做这件事太早，任何缺失依赖都会在这里炸。
2. **硬依赖没有声明**：`TouhouHatItem implements Trinket`、`IceWingsAnimatable implements GeoAnimatable`
   等 47 处引用 GeckoLib、6 处引用 Trinkets，缺一个都是 `NoClassDefFoundError`；
   但 `fabric.mod.json` 里只声明了 patchouli，加载器无法提前给出"缺少模组"提示。

### 64.2 修法

| 改动 | 说明 |
|---|---|
| 新增 `compat/LootSerializers` | 只依赖 Porting Lib 与 codec；mixin 改为调用它，不再触碰 `GLMisc` |
| 新增 `TerraBlenderCompat` | 唯一引用 `terrablender.api.*` 的类；调用处用 `isModLoaded("terrablender")` 守卫 |
| `fabric.mod.json` | `depends` 增加 `geckolib >=4.8.5`、`trinkets >=3.7.2`；`recommends` 增加 `terrablender >=3.0.1` |

TerraBlender 变成**可选**：没有它时只是不注册主世界生物群系区域（幻想乡维度独立，不受影响），
而不是整个游戏无法启动。

### 64.3 验证

开发环境（三个依赖都在）：客户端正常启动，`loottest: 3 global loot modifiers loaded`，
战利品修正器解码无警告。

生产环境需要安装：**GeckoLib 4.8.5+、Trinkets 3.7.2+（含 Cardinal Components）、
Patchouli 1.20.1-85-FABRIC**；TerraBlender 3.0.1+ 建议安装（否则主世界不生成幻想乡群系）。

---

## 65. `fabric.mod.json` 依赖清单对齐上游 `mods.toml`

上游 `META-INF/mods.toml` 的强制依赖与本移植的对应关系：

| 上游 modId | 上游版本范围 | 本移植 | 说明 |
|---|---|---|---|
| `forge` | `[47.1.28,)` | `fabricloader` / `fabric-api` | 平台替换 |
| `minecraft` | `[1.20.1,1.21)` | `~1.20.1` | 同 |
| `l2library` | `[2.5.7,)` | 无 | 已源码并入本 jar |
| `geckolib` | `[4.4,)` | `geckolib >=4.4` | 硬依赖（47 处 `GeoAnimatable`/`GeoModel`） |
| `terrablender` | `[3.0,4)` | `terrablender >=3.0 <4` | 硬依赖（主世界群系区域） |
| `patchouli` | `[1.20,)` | `patchouli >=1.20` | 手册 |
| `curios` | `[5.10,)` | `trinkets >=3.7` | Fabric 等价物 |

上游的可选兼容（`mandatory = false`）放进 `suggests`：
`farmersdelight`、`youkaisfeasts`、`displaydelight`、`kaleidoscope_cookery`、
`someassemblyrequired`、`jei`。

### 65.1 验证（故意加一个不存在的依赖后跑客户端）

```
Mod resolution failed
Immediate reason: [HARD_DEP_NO_CANDIDATE gensokyolegacy ... {depends definitely_missing_mod @ [*]}]
Incompatible mods found!
 - 安装 definitely_missing_mod，任意版本
 - 模组 'Gensokyo Legacy: Futo' (gensokyolegacy) 1.0.7.2-futo.1 需要
   definitely_missing_mod 或 更高版本，但未安装
```

即：缺依赖时给出**可读的"缺哪个模组"提示**，而不是初始化到一半崩溃。临时依赖已移除，重新构建后
jar 内 `depends` 与本表一致。

### 65.2 与代码的可选化如何共存

`TerraBlenderCompat` 仍保留 `isModLoaded("terrablender")` 守卫：声明为必需是为了对齐上游并给出
清晰提示；守卫只是让"真的没有 TerraBlender"时也只退化为不注册主世界群系，而不是 `NoClassDefFoundError`。

---

## 66. 生产环境传送进 alice_home 崩溃：接口重声明原版方法

崩溃（服务端 + 客户端各一份，同一根因）：

```
AbstractMethodError: Receiver class AliceEntity does not define or inherit an implementation of
the resolved method 'net.minecraft.class_2945 getEntityData()' of interface YoukaiEating/YoukaiBaseImpl
  at YoukaiEating.getEatTicks -> getEntityData()
  at GiftModule.tickClient -> YoukaiBaseImpl.getFlag -> getEntityData()
```

### 66.1 根因：Fabric 的映射只改原版类，不改我们接口里的声明

我们的接口这样写：

```java
public interface YoukaiBaseImpl {
    SynchedEntityData getEntityData();   // 原版 Entity 也有同名方法
}
```

开发环境用 named 映射，`Entity#getEntityData` 与接口声明同名，JVM 认为类"继承实现"了接口；
**生产环境**里 Loom 只把"覆盖了原版方法"的声明重映射为 `method_5841`，我们接口里的声明不是覆盖，
**保持 `getEntityData` 名字**。于是运行时接口要求 `getEntityData`，而类里只有 `method_5841`
→ `AbstractMethodError`。

这也是这个 bug 只在生产出现、开发完全复现不了的原因。

### 66.2 修法

接口不再"声明"原版方法，改成 **default 转发**：

```java
default SynchedEntityData getEntityData() {
    return ((Entity) this).getEntityData();   // 编译期引用原版方法，会被正确重映射
}
```

改了 `YoukaiBaseImpl` 与 `DollBaseImpl` 两处。

字节码验证（从构建产物中提取、反编译）：

```
public default net.minecraft.class_2945 getEntityData();
   4: invokevirtual  // Method net/minecraft/class_1297.method_5841:()Lnet/minecraft/class_2945;
```

两个接口都变成 default 且调用的是重映射后的 `method_5841`，运行时不再依赖名字匹配。

### 66.3 顺带审计

扫了全部接口里"声明了原版同名方法"的位置（9 处），逐一确认实现者是否**自己声明**了该方法：

- `DanmakuBullet.getName`、`IExtendedRecipe.getType`、`IHomeHolder.tick`、`IBlockSet.getName`、
  `TickableBlockEntity.tick`、`ScheduleTickBlockMethod.tick`、`BlockEntityBlockMethod.getType`、
  `ClientObjectCache.tick`、`YoukaiCombatManager.tick` —— 实现者都自带声明，名字一致，安全。

规则记在这里：**我们的接口绝不要声明和原版同名的方法，需要调用就写 default 转发到原版类。**

---

## 67. 对话分支缺失：动态注册表从未被创建

### 67.1 现象

客户端收到的对话是 `options=0`、`body=null`，界面里只有立绘，没有话题/选项框
（上游截图里爱丽丝有两个选项）。注意：琪露诺、翠香**本来就没有**对话选项，只有灵梦、魔理沙、
爱丽丝三人有——这一点由数据决定，不是缺陷。

### 67.2 根因：`DataPackRegistryEvent` 从未投递，且垫片没转发

对话/任务/交易的数据放在**动态（datapack）注册表**里：

```
gensokyolegacy:dialog          22 个
gensokyolegacy:dialog_starter  35 个
gensokyolegacy:quest           27 个
gensokyolegacy:trade           63 个
```

这些注册表由 Forge 的 `DataPackRegistryEvent.NewRegistry` 声明。移植里：

- 事件**从未被 post**，所以 `Reg.dataReg(...)` 注册的监听器不会执行；
- 垫片 `DataPackRegistryEvent` 只把请求塞进 `PENDING`，注释里写着"由 Porting Lib 桥接"，
  实际上**没有任何代码消费** `PENDING`。

结果：注册表不存在 → 服务端 `getInitialConversation` 找不到任何 starter/quest → 选项恒为 0。

### 67.3 修法

1. 垫片的 `dataPackRegistry(key, codec, networkCodec)` 直接转调 Fabric 的动态注册表 API：

   ```java
   DynamicRegistries.registerSynced(key, codec, networkCodec);  // 或 register(key, codec)
   ```

2. 在入口初始化阶段 post 一次 `DataPackRegistryEvent.NewRegistry`，让 `Reg.dataReg` 的监听器跑起来。

### 67.4 验证

进世界后注册表内容：

```
dynreg dialog -> 22      dynreg dialog_starter -> 35
dynreg quest  -> 27      dynreg trade -> 63
```

在 `alice_house` 传送到爱丽丝身边并右键：

```
dialogstruct: interact=AliceEntity result=SUCCESS
handletrace FirstDialog: options=2 body=null character=316
```

**两个分支选项已正常下发**（与上游截图一致）。点击选项的往返链路此前已在 §62 验证过
（`DialogClickToServer` → 服务端处理 → 回送新界面）。

### 67.5 数据路径说明

这些 JSON 位于 `data/gensokyolegacy/gensokyolegacy/<registry>/...`（上游 datagen 的布局），
实测 Fabric 的加载器能正确加载（注册表条目数如上），无需移动文件。

---

## 68. 铜币抛出崩溃：合并进来的库，其 mixin 从未登记

### 68.1 崩溃

```
java.lang.ClassCastException: ServerLevel cannot be cast to
    dev.xkmc.fastprojectileapi.mixin.ServerLevelAccessor
  at SectionCache.ofServer(SectionCache.java:28)
  at BaseProjectile.tick
```

`fastprojectileapi` 的 `SectionCache` 把 `ServerLevel` 强转成它自己的 `@Accessor` 接口，
说明这些访问器 mixin **从未被应用**。

### 68.2 根因

本移植把 `fastprojectileapi` / `l2library` / `l2damagetracker` / `l2screentracker` / `l2tabs`
的源码合并了进来，但 `fabric.mod.json` 里只登记了 `gensokyolegacy.mixins.json` 一个配置；
这四个包的 mixin 在**上游是各自 jar 里的独立配置**，合并后没有任何配置引用它们。

### 68.3 修法

按包生成 5 个配置并登记：

| 配置 | mixin 数 |
|---|---|
| `fastprojectileapi.mixins.json` | 4（含 `ServerLevelAccessor` / `ClientLevelAccessor`） |
| `l2damagetracker.mixins.json` | 3 |
| `l2library.mixins.json` | 3 + `MixinPlugin` |
| `l2screentracker.mixins.json` | 4 |
| `l2tabs.mixins.json` | 1 |

库里的注入目标有些不适配 1.20.1（如 `PlayerMixin` 的 `attack` 钩子 0/1 命中），
统一标成 `require = 0`：它们此前从未生效，降级不改变现有行为，也不会阻断启动。

### 68.4 连带暴露的第二个 bug：`ResourceKey` 不能进自然序 `TreeMap`

启用 `l2damagetracker` 后，任何伤害都会崩：

```
ClassCastException: ResourceKey cannot be cast to Comparable
  at TreeMap.getEntry
  at CreateSourceEvent.<init>            // DamageTypeRoot.ROOTS.get(original)
```

`DamageTypeRoot.ROOTS` 是 `new TreeMap<>()`（自然序），而 `ResourceKey` 未实现 `Comparable`。

修法：显式比较器，保持确定性顺序：

```java
new TreeMap<>(Comparator.comparing((ResourceKey<DamageType> k) -> k.location().toString()));
```

### 68.5 验证

```
accessorcheck: clientLevel=true serverLevel=true     ← 访问器已应用
damagetest: ok hurt=false health=20.0                ← 构造 mobAttack 伤害源不再抛异常
check-mixins: checked=37 failed=0
```

`DamageSources#source → CreateSourceEvent.<init>` 正是原崩溃路径，现在正常返回。

---

## 70. 弹幕/铜币"有实体无画面"：事件投递到了错误的总线

### 70.1 现象

实体存在、渲染器被调用、F3+B 可见碰撞箱，但画面上什么都没有——即渲染队列从未被 flush。

### 70.2 根因：注册与投递用了不同的总线

`SubscriberRegistry` 用 `SimpleEventBus.registerAnnotated` 注册 `@SubscribeEvent`，其实现按事件类型分流：

```java
boolean modBus = IModBusEvent.class.isAssignableFrom(eventType);
IEventBus bus = modBus ? FMLJavaModLoadingContext.get().getModEventBus()
                       : MinecraftForge.EVENT_BUS;
```

`TickEvent.LevelTickEvent`、`RenderLevelStageEvent` 都**不是** `IModBusEvent`，所以它们的监听器注册在
**全局总线**上；而桥接里我 post 到 **mod 总线**，监听器一个都收不到。

后果：
- `ProjectileRenderHelper.clientTick`（弹幕渲染缓存 tick）不执行；
- `ProjectileRenderHelper.renderLate`（真正 flush 渲染队列的地方）不执行 ⇒ 只入队、永不绘制。

### 70.3 修法

`LevelTickBridge`、`RenderStageBridge` 改为向 `MinecraftForge.EVENT_BUS` 投递（非 mod 总线事件）。

### 70.4 验证

```
latetrace stage=AFTER_ENTITIES queue=true
flushtrace queued=1
starttrace tex=gensokyolegacy:textures/item/currency/coin.png count=1
队列非零帧数: 19
```

铜币按正确贴图进入渲染队列并被 flush（约 19 帧，等于飞行寿命），不再是"只有碰撞箱"。

### 70.5 教训

往哪个总线 post 取决于事件类型是否实现 `IModBusEvent`：

| 事件 | 总线 |
|---|---|
| `RegisterRenderers` / `FMLClientSetupEvent` / `EntityAttributeCreationEvent` 等 mod 生命周期事件 | mod 总线 |
| `TickEvent.*`、`RenderLevelStageEvent`、`LivingHurtEvent` 等游戏事件 | `MinecraftForge.EVENT_BUS` |

---

## 71. `/gensokyo` 指令全量移植：注册事件缺失 + 专用服务端回归

### 71.1 现状

命令实现本身是完整的上游副本（`content/command/GLCommands.java`，1134 行，
`character` / `quest` / `trade` / `visit` / `party` 等分支与上游逐字一致），
但游戏里 `/gensokyo` **根本不存在**。

### 71.2 根因：`RegisterCommandsEvent` 从未投递

`GLCommands.register(RegisterCommandsEvent)` 依赖 Forge 的注册事件，移植里该事件只有定义、
没有人 post。补 `CommandRegistrationBridge`：

```java
CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) ->
        MinecraftForge.EVENT_BUS.post(new RegisterCommandsEvent(dispatcher, environment, context)));
```

（它是游戏事件，不是 `IModBusEvent`，所以投递到全局总线。）

顺带修复：`LevelTickBridge` 曾把客户端 tick 注册写在公共类里，导致**专用服务端**
启动时报 `Cannot load class net.minecraft.client.multiplayer.ClientLevel`；客户端部分已移入
`GLClientFabric`。

### 71.3 验证（`-Dgl.cmdtest`，以 op 权限逐条执行）

`/help gensokyo` 已能列出完整树：

```
/gensokyo character <character> (info|reset|reputation|quest|trade|completeAll|restockAll)
/gensokyo quest <player> <quest> (info|start|complete|reset|progress)
/gensokyo trade <player> (<offer>|restockAll)
/gensokyo completeAll <player>
/gensokyo resetAll <player>
/gensokyo visit (end|info|<character>)
/gensokyo party <player> (preview|send|end|info)
```

实际执行结果（20 条通过）：

```
OK character gensokyolegacy:cirno info / reputation set|add|setCap|reset
OK character gensokyolegacy:kirisame_marisa quest info|start|complete|reset
OK character ... trade info|restock
OK character ... completeAll / restockAll / reset
OK quest <player> <quest> info
OK trade <player> restockAll = 63
OK completeAll <player> = 27
OK resetAll <player> = 1
OK visit info（在结构内）
OK visit gensokyolegacy:cirno（强制访客生成）
```

在结构内实测强制访客：

```
visitcmd scan: entity.gensokyolegacy.cirno at ... visiting=true dist=23.1
```

### 71.4 两个按设计的限制（与上游一致）

1. `visit end` 只扫描玩家周围 **16 格**；结构较大时访客可能站得更远，需走近再执行。
2. `party preview/send` 需要**准星对着餐桌**（`sp.pick` 命中 `#gensokyolegacy:large_table`）；
   客户端每 tick 上报自身视角会覆盖服务端设置的朝向，因此只能由玩家实际瞄准。

### 71.5 建议的 id 写法

`character` 参数是**实体类型 id**（`gensokyolegacy:cirno`、`gensokyolegacy:kirisame_marisa`），
写成裸 `cirno` 会被解析为 `minecraft:cirno` 并报 "Unknown character entity type"。

---

## 72. P0 接线：Tick / 交互 / 自然生成

### 72.1 Tick 三事件

`ServerTickEvent`、`PlayerTickEvent`、`ClientTickEvent` 从未投递 → 调度器（结构修复队列）、
`CooldownClock`（物品冷却加速）、八卦炉菜单 tick、`PendingItemStorage` 回退投递、客户端效果 tick 全部失效。

新增 `TickBridge`（服务端）+ 客户端入口的 tick 回调：START 时 post `ServerTickEvent(START)` 与每个在线
玩家的 `PlayerTickEvent(START)`，END 时反序。实测 100 tick 内 `server=104 player=181 client=158`。

### 72.2 交互簇

`PlayerInteractEvent` 六种变体从未投递 → 眩晕系统（禁止攻击/跳跃/用物品/交互）、锚的左键投掷、
娃娃点击处理全部失效。

新增 `InteractBridge`：`UseBlockCallback`→`RightClickBlock`、`UseItemCallback`→`RightClickItem`、
`UseEntityCallback`→`EntityInteractSpecific`+`EntityInteract`、`AttackBlockCallback`→`LeftClickBlock`；
`LeftClickEmpty` 由客户端在攻击键上升沿且射线未命中时投递（原版每帧用真实键态覆盖 `KeyMapping`，
脚本无法伪造，仅代码审查）。Forge 的 `Result` 映射：`DENY→FAIL`、`SUCCESS→SUCCESS`、`DEFAULT/PASS→PASS`。

实测：`rightBlock=2 rightItem=1 leftBlock=2 entity=2`（客户端+服务端各一次）。

### 72.3 自然生成

上游用 Forge `BiomeModifier` 加刷新，移植只搬了 JSON、没搬代码 → 妖精/野鬼从不自然刷新。

新增 `GLBiomeSpawns`，在 `fireRegistries()` 之后（需要实体类型实例）调用 `BiomeModifications.addSpawn`：

```java
BiomeModifications.addSpawn(ctx -> ctx.hasTag(GLBiomeGen.PLAIN_FAIRY_SPAWN), MobCategory.CREATURE, fairy, 10, 3, 3);
BiomeModifications.addSpawn(ctx -> ctx.getBiomeKey().equals(MyourenTempleBarrensBiomeGen.KEY), MobCategory.CREATURE, ghost, 10, 1, 1);
```

实测：`biomes with plain_fairy=19 stray_ghost=1`。

---

## 73. P1 接线：玩家生命周期与追踪同步

### 73.1 投递点

| Forge 事件 | Fabric 来源 |
|---|---|
| `PlayerEvent.PlayerLoggedInEvent` | `ServerPlayConnectionEvents.JOIN` |
| `PlayerEvent.PlayerLoggedOutEvent` | `ServerPlayConnectionEvents.DISCONNECT` |
| `PlayerEvent.Clone` | `ServerPlayerEvents.COPY_FROM`（`wasDeath = !alive`） |
| `PlayerEvent.PlayerRespawnEvent` | `ServerPlayerEvents.AFTER_RESPAWN` |
| `PlayerEvent.StartTracking` | `EntityTrackingEvents.START_TRACKING` |
| `PlayerEvent.StopTracking` | `EntityTrackingEvents.STOP_TRACKING` |
| `ClientPlayerNetworkEvent.LoggingIn` | `ClientPlayConnectionEvents.JOIN` |
| `ClientPlayerNetworkEvent.LoggingOut` | `ClientPlayConnectionEvents.DISCONNECT` |
| `ClientPlayerNetworkEvent.Clone` | 客户端 tick 检测本地玩家实例变化（重生/维度切换） |

### 73.2 防 NPE 的具体措施

1. 每个回调先取 `handler.getPlayer()` / 参数，**为空直接 return**，不构造半成品事件；
2. `PlayerRespawnEvent` 的 `oldPlayer` 为空时回退成 `newPlayer`（shim 里 `getOldPlayer()` 是可空的，
   而 `DollEventHandlers.onRespawn` 会直接 `getOrCreate(sp)`）；
3. `PlayerEvent.Clone` 与客户端 `Clone` 都要求新旧玩家**同时非空**才投递；
4. `ClientPlayerNetworkEvent.LoggingOut` 允许玩家为空（断开时玩家可能已卸载），已确认唯一监听者
   `GLClientEventHandlers.onClientLogout` 只清缓存、不读玩家；
5. 追踪事件要求实体与玩家都非空（Fabric 侧本身保证，仍显式检查）。

### 73.3 验证（`-Dgl.p1test`）

```
p1test join: login=1 tracking=84
p1test tracking: start=85 stop=1
p1test client: LoggingIn=1 Clone=1 LoggingOut=0
p1test respawn: clone=1 respawn=1 start=168 stop=85
p1test server: PlayerLoggedOutEvent posted for Player19
p1test client: LoggingOut posted (player=LocalPlayer[...])
NPE 次数: 0
```

覆盖：登录、实体追踪开始、重生（服务端副本 + 客户端玩家替换）、优雅退出（服务端登出 + 客户端登出）。

---

## 74. P2 接线：战斗 / 药水 / 物品 / 区块

### 74.1 实现方式

| Forge 事件 | 挂载点 | 说明 |
|---|---|---|
| `AttackEntityEvent` | `Player#attack` HEAD（可取消） | 取消即不攻击 |
| `CriticalHitEvent` | `Player#attack` 里的 `1.5F` 常量（`@ModifyConstant`） | 该常量只在暴击分支被执行，因此命中即代表暴击；可改倍率或取消（返回 1.0） |
| `ShieldBlockEvent` | `Player#hurt` + `LivingEntity#hurt` HEAD 谓词 | 被格挡的命中不会进入 `LivingEntity.hurt`（`Player.hurt` 自己处理），所以两条路径都要挂 |
| `MobEffectEvent.Applicable` | `LivingEntity#addEffect(instance, source)` HEAD | 处理器 `setResult(DENY)` 时不施加 |
| `MobEffectEvent.Expired` | `LivingEntity#onEffectRemoved` HEAD | 仅当 `duration <= 0` 视为自然到期 |
| `EntityItemPickupEvent` | `ItemEntity#playerTouch` HEAD（可取消） | 取消则物品留在地上 |
| `AnvilUpdateEvent` | `AnvilMenu#createResult` HEAD | 处理器设置输出后直接写入结果槽与费用 |
| `LivingExperienceDropEvent` | `LivingEntity#dropExperience` 的 `ExperienceOrb.award` 重定向 | 可改经验量或取消 |
| `ItemTooltipEvent` | Fabric `ItemTooltipCallback` | 传入同一个 tooltip 列表，处理器可直接追加 |
| `ChunkEvent.Load` | `ServerChunkEvents.CHUNK_LOAD` + `ClientChunkEvents.CHUNK_LOAD` | 两侧都投递 |
| `ChunkWatchEvent.Watch/UnWatch` | 每个 tick 比较玩家所在区块（视野半径窗口差分） | Fabric 没有逐区块观察事件；只在跨区块时计算 |
| `LevelEvent.Unload` | `ServerLifecycleEvents.SERVER_STOPPED` | 对每个世界补发一次（Forge 是逐世界卸载） |
| `OnDatapackSyncEvent` | `ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS` | 进入世界与 `/reload` 后都会触发 |
| `AnvilMenu` 玩家字段 | `ItemCombinerMenuAccessor`（`@Accessor("player")`） | 继承字段无法 `@Shadow`，改用访问器 mixin |

### 74.2 验证（`-Dgl.p2test`）

```
p2test combat: attack=1 crit=1 shield=1 xpDrop=1 hurtSeen=10
p2test world: chunkLoad=841 watch=625 unwatch=0 datapack=1 unload=0
p2test misc: applicable=1 expired=1 pickup=19 anvil=5 tooltip=1392
```

- 战斗：攻击 / 暴击（模拟下落）/ 盾牌格挡（真实僵尸攻击）/ 击杀经验掉落 全部触发；
- 世界：区块加载 841 次、进入世界时观察 625 个区块、数据包同步 1 次；
- 物品/效果：效果施加与到期、拾取、铁砧重建（5 次）、tooltip（1392 次）。

`unwatch=0`、`unload=0` 是本轮场景没触发（未跨区块、服务器未停止），不是未接线。

### 74.3 已知取舍

1. `ShieldBlockEvent` 目前**只观察不可取消**（树内没有处理器取消它）；
2. `ChunkWatchEvent` 是按视野窗口的近似，与 Forge 的逐区块跟踪在边界情况下可能差一两个区块；
3. `MobEffectEvent.Expired` 用 `duration <= 0` 区分"自然到期"和"提前移除"；
4. `CriticalHitEvent` 的 `originalDamage` 传 0（该注入点拿不到未加成伤害；树内处理器只读倍率）。

---

## 75. REI 联动（替代上游的 JEI）

### 75.1 为什么用 REI

上游用 JEI 写了 8 个类、约 1000 行。Fabric 1.20.1 上 REI 更常见，且用户整合包自带
`RoughlyEnoughItems-12.1.785-fabric.jar`，因此改为 REI 实现，JEI 仍然不引入。

### 75.2 依赖处理

- 编译期：`modCompileOnly` REI + `compileOnly` architectury / cloth-config / basic-math
  （`me.shedaniel.math.Point/Rectangle` 在 **basic-math** 里，既不在 REI 也不在 cloth-config 根包里）；
- 开发运行时：`modLocalRuntime` REI / architectury / cloth-config + `runtimeOnly` basic-math；
- 发布 jar **不内嵌**这些依赖：`fabric.mod.json` 只加 `rei_client` 入口点与 `suggests`，没有 REI 也能启动。

### 75.3 实现

| 文件 | 作用 |
|---|---|
| `compat/rei/GensokyoLegacyIds` | 六个 `CategoryIdentifier` |
| `compat/rei/ReiDisplay` | 通用 `BasicDisplay`：输入/输出 + 文本行 |
| `compat/rei/ReiCategories` | 六个分类，共用一套布局（输入槽 → 箭头 → 输出槽 → 三行文本） |
| `compat/rei/GLReiPlugin` | `REIClientPlugin`：注册分类与展示，数据源与上游 JEI 相同 |

数据源：炼金配方表、`CodecRegistry.TRADE/QUEST` 动态注册表、`GLMeta.PARTY_TASTE`/`GIFT_PREFERENCE`/
`MORICHIKA_OFFER` 数据表、`EntityInteractions` 页面、`#gensokyolegacy:morichika_offers` 物品标签。

### 75.4 验证

```
reitest: registered 6 categories, total=26
reitest: registered 135 displays (was 3232)
reishot: opened=true          ← 打开炼金分类
```

截图确认（自开自截）：**Alchemy Pot** 页显示原料槽、时间、流体量；**Trade** 页显示硬币/材料 → 产出，
以及 "From Alica Margatroid"、"Stock: 1 / 24000t"。

### 75.5 与 JEI 版的差异

1. 角色类页面（任务/宴会礼物/交互）用 REI 的 `Widgets.createDrawableWidget` **画实体立绘**
   （`InventoryScreen.renderEntityInInventoryFollowsMouse`），同时保留刷怪蛋条目便于检索；
2. 数字（时间/流体/价格/库存/任务标题）用文本行呈现；
3. 六个分类都注册了 **workstation**（右键炼金锅/硬币/书/请柬/饼干/货架可直接打开对应分类）；
4. 六个分类齐全（炼金、交易、任务、宴会礼物、交互、货架），共 135 条展示。

截图确认：Party Gifts 页显示 Alice / Cirno 立绘 + 偏好物品 + Weight/Reputation 文本。

---

## 76. Trinkets：组件在、槽位为空

### 76.1 现象

饰品栏不显示、饰品也装不上。用户判断"trinkets 联动未被注册"，但实测注册是成功的。

### 76.2 诊断

```
trinkettest: registered=true trinket=suwako_hat
trinkettest: slotLoader=[head, feet, chest, legs, offhand, hand]
trinkettest: entitySlots=[] playerSlots=[]      ← 关键
trinkettest: component=true groups=[]
```

- 物品确实通过 `TrinketsApi.registerTrinket` 注册成功；
- `SlotLoader` 也读到了槽位**类型**；
- 但 `EntitySlotLoader` 的 **entity → 槽位映射为空**，于是 `TrinketComponent` 一个组都建不出来。

查 Trinkets 3.7.2 的 `EntitySlotLoader.prepare`：它只扫描 **`trinkets` 命名空间**
（`data/trinkets/entities/*.json`）里的文件，而 Trinkets 自己的 jar **不含任何 entities 文件** ——
这份映射必须由使用方提供。

### 76.3 修法

新增 `data/trinkets/entities/gensokyolegacy.json`：

```json
{
  "slots": ["head/hat", "chest/back", "hand/ring"],
  "entities": ["minecraft:player"]
}
```

三个槽位与 `GLTrinkets.HAT/BACK/RING` 以及帽子/翅膀/符纸的 `canEquip` 一一对应。

### 76.4 验证

```
trinkettest: entitySlots=[head, chest, hand] playerSlots=[head, chest, hand]
trinkettest: groups=[head, chest, hand]
trinkettest: slot head/hat size=1
trinkettest: slot chest/back size=1
trinkettest: slot hand/ring size=1
trinkettest: server groups=[head, chest, hand]
```

客户端与服务端都有三个槽组；背包界面左侧出现三个饰品槽按钮（截图确认）。

### 76.5 槽位看得见但放不进去：`trinkets:tag` 谓词

补上 entity 映射后槽位出现了，但物品仍放不进去。原因在槽位定义本身：

```json
// data/trinkets/slots/head/hat.json
{ "icon": "trinkets:gui/slots/hat", "validator_predicates": ["trinkets:tag"] }
```

`trinkets:tag` 的实现（`TrinketsApi` 静态块里的 `lambda$static$3`）是：

```
TagKey.create(Registries.ITEM, new ResourceLocation("trinkets", group + "/" + slot))
→ stack.is(thatTag)
```

即：物品必须位于 **`#trinkets:<group>/<slot>`** 标签里，否则 `TrinketSlot.canInsert` 直接返回 false，
**连 `Trinket.canEquip` 都不会被调用**。

修法：补三个标签文件（命名空间必须是 `trinkets`）：

| 文件 | 内容 |
|---|---|
| `data/trinkets/tags/items/head/hat.json` | `straw_hat`、`suwako_hat`、`koishi_hat` |
| `data/trinkets/tags/items/chest/back.json` | `ice_wings`、`fairy_wings` |
| `data/trinkets/tags/items/hand/ring.json` | `folded_paper_talisman`、`talisman_pocket` |

验证：

```
trinkettest: canInsert hat=true trinket=suwako_hat
trinkettest: equipped=true
```

截图确认：角色头上戴着诹访子帽，HUD 出现 `Native God Bless 00:01`（帽子效果），说明饰品槽不仅放得进去，
tick/效果链路也通了。

> 以后新增帽子/翅膀/符纸类饰品，除了 `registerTrinket`，还要把物品 id 加进对应标签，否则放不进去。

---

## 77. 属性页：无译名、紫黑块、内容为空

### 77.1 三个独立原因

| 现象 | 原因 | 修法 |
|---|---|---|
| 页签显示 `menu.tabs.attribute` | l2tabs 的 `assets/l2tabs/lang/*` 从未搬入（上游由 datagen 生成） | 新增 `en_us.json` / `zh_cn.json`（键取自 `L2TabsLangData`） |
| 内容区紫黑块 | `AttributeScreen` 用 `l2tabs:textures/gui/empty.png`，我们没有 | 生成一张 176×166 的面板贴图 |
| 一行属性都不显示 | **配置被命名空间守卫丢掉**（见下） | 白名单 + 补配置数据 |

### 77.2 关键：配置被 `ModList.isLoaded` 挡掉

`PacketHandlerWithConfig.ConfigReloadListener.apply`：

```java
if (!ModList.get().isLoaded(k.getNamespace())) return;   // 不是独立 mod 就跳过
```

本移植把 `l2tabs`/`l2library`/`l2damagetracker` 等**源码合并**进了同一个 jar，它们不是独立 mod，
所以 `l2tabs:attribute_entry/...` 这类配置**全部被静默丢弃**——这就是属性页空白的原因。

修法：加一个合并命名空间白名单（`l2library`、`l2tabs`、`l2screentracker`、`l2itemselector`、
`l2damagetracker`、`l2modularblock`、`danmaku_api`、`fastprojectileapi`），并补上上游 datagen 的配置：

`data/l2tabs/l2tabs_config/attribute_entry/vanilla.json` —— 与 `AttributeConfigGen` 的条目一一对应
（最大生命、护甲、韧性、击退抗性、速度、攻击伤害、攻速、方块范围、实体范围、幸运）。

### 77.3 顺带：Reach 显示 0

Forge 通过玩家属性默认值给出 4.5 / 3.0；Fabric 的 reach 库只注册属性、不给玩家默认值，
于是显示 0、实际触及也变短。在 `PlayerSyncBridge` 的 JOIN / AFTER_RESPAWN 里补：

```java
setIfZero(player, ForgeMod.BLOCK_REACH.value(), 4.5);
setIfZero(player, ForgeMod.ENTITY_REACH.value(), 3.0);
```

### 77.4 验证

截图（自开自截）：属性页十行齐全且无紫黑块：

```
20 Max Health / 0 Armor / 0 Armor Toughness / 0 Knockback Resistance / 0.1 Speed
1 Attack Damage / 4 Attack Speed / 4.5 Reach / 3 Attack Range / 0 Luck
```

### 77.5 百分比属性缺失（已补齐）

现象：暴击率、暴击伤害、弹射物/爆炸/火焰伤害不显示——这些属性在注册表里，但**没有任何实体拥有**。

**先查了 Porting Lib**：`porting_lib_attributes` 只有 `PortingLibAttributes` 自己的四个属性，
以及一个向 `LivingEntity#createLivingAttributes` 的 builder 追加属性的 mixin；**没有**
`EntityAttributeModificationEvent` 的等价 API。

试过的两条路都不行：

1. 照抄 Porting Lib 的 `createLivingAttributes` 注入 → 该 builder 在**引导阶段**（`DefaultAttributes` 静态初始化）
   就被构造，那时本模组的 registry entry 还不存在，直接 `Registry entry not present: l2damagetracker:crit_rate`；
2. 在 `LivingEntity` 构造器尾部注入 → 引用 `AttributeMapAccessor` 会在类初始化期间触发 Mixin 变换，失败。

最终做法：

- `AttributeMapAccessor`：`@Mixin(AttributeMap.class)` + `@Accessor("attributes")`，拿到实体自己的属性表；
- `DamageAttributes.apply(LivingEntity)`：把八个 `WrappedAttribute` 逐个放进属性表（已存在则跳过），
  `AttributeInstance` 的变更回调留空；
- 挂载点：`ServerEntityEvents.ENTITY_LOAD` 与 `ClientEntityEvents.ENTITY_LOAD`，
  两侧都在实体进世界时补齐（晚于注册表，早于任何读取）。

另外补了 `assets/l2damagetracker/lang/{en_us,zh_cn}.json`：属性名由 registrate 的 `addRawLang` 提供，
而那是**数据生成器**的产物，运行时不生效，所以之前显示 `attribute.l2damagetracker.crit_rate` 原始键。

验证（自开自截）：属性页 15 行齐全：

```
20 Max Health / 0 Armor / 0 Armor Toughness / 0 Knockback Resistance / 0.1 Speed
1 Attack Damage / 4 Attack Speed / 4.5 Reach / 3 Attack Range / 0 Luck
0% Weapon Crit Rate / 50% Weapon Crit Damage / 100% Projectile Strength
100% Explosion Damage / 100% Fire Damage
```

与上游 Forge 截图逐项一致。

---

## 78. 植物渲染成实心大 X：`render_type` 没有落到方块渲染层

### 78.1 现象

扫帚草、蕨菜等十字模型植物渲染成**实心的大 X**（透明像素被画成不透明），用户判断"别的应该也有"。

### 78.2 根因

模型本身是对的（实测烘焙后 4 个 quad，范围 0..1），贴图也有 alpha（0/255 两档）。
问题在**渲染层**：

- 模型 JSON 里写的是 `"render_type": "minecraft:cutout"`，这是 **Forge 的扩展键**，Forge 在烘焙模型时读它；
- Fabric 的区块渲染器不看模型，而是查 `BlockRenderLayerMap` 里该方块属于哪一层；
- 我们从未往 `BlockRenderLayerMap` 注册任何方块 → 全部按 **solid** 画，透明像素被填成不透明，
  于是十字模型变成实心大 X。

裁剪模型/树叶/半透明方块都受同一问题影响。

### 78.3 修法

新增 `client/BlockRenderTypeBridge`，在**第一次 client tick**（资源已加载）时自动推导：

1. 遍历本模组（含 `danmaku_api`、`l2modularblock`）注册的所有方块；
2. 读 `assets/<ns>/blockstates/<id>.json`，取第一个 variant / multipart 的 `model`；
3. 沿 `parent` 链找 `render_type`；
4. `RenderTypeUtil.get(id)` 转成 Fabric 的 `RenderType`，`BlockRenderLayerMap.INSTANCE.putBlock(block, type)`。

从 JSON 推导而不是手写清单，新方块只要模型写了 `render_type` 就自动正确。

```
Registered 188 block render layers from render_type
```

### 78.4 验证

自开自截：在测试世界放下 `broom_grass`、`bracken`、`star_flower`、`tower_grass_small` 后截图，
四者都恢复成**带透明的细十字/草丛**，不再是实心色块。

---

## 79. 宴会第三方菜肴：Farmer's Delight + Kaleidoscope Cookery

### 79.1 与上游的差异（Fabric 构建）

| 上游（Forge） | Fabric 构建里的实际情况 | 处理 |
|---|---|---|
| `vectorwing.farmersdelight.common.block.FeastBlock` | **包名不同**：`com.nhoryzon.mc.farmersdelight.block.FeastBlock` | 直接引用 |
| `feast.getServingItem(state)` | 没有 getter，只有 `public final Item servingItem` | 读字段 |
| `pie.getPieSliceItem()` | 没有 getter，只有 `public final Item pieSlice` | 读字段 |
| KC `FoodBiteRegistry.FoodData.blockFood()` | **1.0.1 没有**这个方法；新版才有 | 反射，缺失时回退到菜品物品的 food |
| KC `PlateBlock` / `PlateRegistry` | **1.0.1 没有**；新版才有 | 反射 + `available()` 类存在性判断 |

KC 的两个处理器全部走反射，因此同一份代码能在 1.0.1 与 1.4.x 之间工作。

### 79.2 注册

`BlockFoods.register()` 里按模组存在性追加（顺序在 `BlockItemFood` 兜底之前）：

```java
if (loaded(FD)) { register(new FeastFood()); register(new PieFood()); }
if (loaded(KC)) { register(new BiteFood()); if (PlateFood.available()) register(new PlateFood()); }
```

依赖：`modCompileOnly` FD（Loom 会把它重映射到 named，直接 `compileOnly` 会因为 jar 是 intermediary 而报
`cannot access class_2248`），`modLocalRuntime` FD + KC 1.0.1 便于开发测试。

### 79.3 顺带修掉的分份计算错误

`AbstractCountdownFood.serves` 对"数咬了几口"（count-up）的方块用了 `value + 1`，
导致 FD 派只剩 1 份（应为 4）。改为 `maximum - value + 1`；`consume` 同步修正。
验证：`apple_pie -> PieFood serves=4`。

### 79.4 另一个问题：KC 1.0.1 要求 Fabric Loader ≥ 0.16.14

开发环境原本是 0.15.7，KC 直接拒绝加载（"requires Fabric Loader 0.16.14"）。
把 `gradle.properties` 的 `loader_version` 提到 `0.16.14` 后正常。生产整合包同理需要不低这个版本。

### 79.5 验证

```
foodtest: claimed=160 by={FeastFood=5, PieFood=3, BiteFood=22, BlockItemFood=130}
foodtest:  farmersdelight:roast_chicken_block -> FeastFood serves=4 serving=roast_chicken food=14pt
foodtest:  farmersdelight:apple_pie -> PieFood serves=4 serving=apple_pie_slice food=3pt
foodtest:  kaleidoscope_cookery:dark_cuisine -> BiteFood serves=3 serving=dark_cuisine food=1pt
```

`BlockItemFood` 的 130 条是兜底（`handles` 恒真），真正可吃与否由 `food()` 是否为 null 决定，
`stove`/`pot` 等 `food=null`，不会被当作菜。

### 79.6 未能运行验证的一项

新版 KC（1.4.1.4）的 jar 用 **Loom 1.17.19** 构建，本工程是 Loom 1.15.5，
无法作为 mod 依赖载入开发环境（`Mod was built with a newer version of Loom`）。
`PlateFood` 因此只做了**静态核对**（javap 确认 `PlateBlock`、`PlateRegistry.PLATE_DATA_MAP`、
`PlateData.getServingItems()` 均存在），代码按"类存在才注册"实现；装上新版 KC 时会自动生效。

---

## 80. 奇怪眼镜：佩戴、渲染与效果

### 80.1 原来缺什么

- `StrangeGlassesRenderer`（上游 Curios 渲染器）一直躺在 `port/held-back/curios/`；
- 物品只覆写了 `getEquipmentSlot(ItemStack)`，**没有实现 `Equipable`**，右键戴不上；
- 物品模型是 `forge:separate_transforms` 生成的：HEAD 视角用 `custom/strange_glasses_head`，其它视角用平面图标。
  我们早已放弃那个 loader，于是**所有视角都是平面图标**——戴在头上也只是把 2D 图贴在脸上；
- `isWearing` 只查头盔栏，Trinkets 的 `head/face` 槽即使戴上也无效果。

### 80.2 修法

| 项 | 处理 |
|---|---|
| 佩戴 | `StrangeGlassesItem implements Equipable`（`getEquipmentSlot()` = HEAD），右键即可戴到头盔栏 |
| 饰品槽 | 同时 `implements Trinket`，`canEquip` 只接受 `face`；`registerTrinkets()` 纳入该物品 |
| 槽位数据 | `data/trinkets/entities/gensokyolegacy.json` 增加 `head/face`；新增 `data/trinkets/tags/items/head/face.json`（必须，否则 `trinkets:tag` 谓词拒绝放入） |
| 头上渲染 | 把 `models/item/strange_glasses.json` 改成 3D 模型：`parent = gensokyolegacy:custom/strange_glasses_head`，并补 `gui`/`ground`/`fixed`/第一/第三人称的 display。头盔栏由原版 `CustomHeadLayer` 用 HEAD 视角绘制（我们的 mixin 只对帽子取消它） |
| 饰品槽渲染 | 新增 `client/StrangeGlassesRenderer implements TrinketRenderer`，内部调用 `HeadItemRenderer.render`；在 `GLClient` 里与帽子一起注册 |
| 效果判定 | `isWearing` 改为"头盔栏 **或** 任意饰品槽"，白色发光与封印锅边框两条链路都跟着生效 |

### 80.3 验证（`-Dgl.glassestest`）

```
Registered 3 hat and 1 glasses trinket renderers
glassestest head slot: wearing=true
glassestest face slot: wearing=true
```

自开自截（第三人称正面，抬高 3 格避开草丛）：

- 头盔栏：玩家脸上出现眼镜框，全身带白色描边（发光效果生效）；
- `head/face` 饰品槽：同样显示眼镜且 `wearing=true`，说明 `TrinketRenderer` 与 `isWearing` 的饰品分支都通了。

### 80.4 说明

上游用 `separate_transforms` 保留"GUI 平面图标 + HEAD 3D 模型"的差异；本移植的模型系统没有该 loader，
因此改为**同一个 3D 模型 + 各视角 display 变换**。代价是背包里看到的是小 3D 眼镜而不是平面图标，
行为上更接近原版"可戴头盔物品"的观感。
