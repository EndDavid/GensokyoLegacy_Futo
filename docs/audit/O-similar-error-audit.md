# O：同类错误排查报告（reach / dialog 事件之后）

> 日期：2026-12-02｜触发原因：连续两个用户可见 bug 都来自"移植层语义/注册表差异"（reach 属性被算两遍、对话崩溃于缺失的 quest 注册表），于是按同样的失败模式对全仓库做一次系统排查。
> 结论：**没有发现新的同类功能性 bug**。本次额外加了两处防御性加固（客户端注册表缺失时不再崩溃）和 3 处注释，避免以后有人把同类 codec 塞回注册表 codec 里。

## 0. "同类错误"的定义与排查方法

| # | 失败模式 | 检查方式 |
|---|---|---|
| 1 | 客户端需要服务端 datapack 注册表，但注册表未同步/不存在 → `Missing registry` / `registryOrThrow` 崩溃 | grep 全部 `registryOrThrow(...)`、`registryAccess().registry(...)`，逐条判断 side 与注册表来源；核对所有 `DataPackRegistryEvent`/`makeDatapackRegistry` 注册 |
| 2 | Forge 与 Fabric 库的默认值/语义不同（如 reach 的 `base+value`） | 对照 Forge 47.4.10 与 PortingLib/reach-entity-attributes 的默认值、调用点 |
| 3 | shim 查注册表只查 `BuiltInRegistries`，漏掉 mod 自建注册表 | grep `BuiltInRegistries.REGISTRY.get(`，检查 `RegistryObject`/`RegistryManager`/`ForgeRegistries`/`DeferredRegister` |
| 4 | 注册的 `MenuType` 与打开方式不匹配（`ExtendedScreenHandlerType` vs vanilla） | 列出所有 menu 注册、所有 `NetworkHooks.openScreen`/`openMenu`，并逐一实机打开 |
| 5 | 新写的客户端专用类被 common 代码直接引用（专服 `Cannot load class`） | 专服启动日志 + grep 新类引用 |
| 6 | 序列化 codec 在解码时要求注册表存在（自引用/跨注册表引用） | grep `RegistryFileCodec`/`RegistryFixedCodec`，检查是否出现在任何 datapack registry 的元素 codec 中 |

## 1. 逐项结果

| # | 检查项 | 结果 | 证据/说明 |
|---|---|---|---|
| 1a | 4 个 RPG datapack registry（dialog / dialog_starter / quest / trade） | ✅ 全部已恢复 **synced**；客户端使用点（DialogScreen / QuestInfoScreen / QuestStatusToClient / TradeScreen）都有数据 | `client-rpg-join.log` 加入成功；`h-rpg2.log` `questReg=true tradeReg=true dialogReg=true` |
| 1b | 是否存在其他自定义 datapack registry | ✅ 没有。全仓库只有 `CodecRegistry` 的 4 个 `dataReg(...)`；`AbstractRegistrate.makeDatapackRegistry` 无调用方 | grep `dataPackRegistry\|makeDatapackRegistry\|dataReg(` |
| 1c | 客户端 `registryOrThrow` 的防御 | ✅ 已加固：`DialogScreen`、`QuestInfoScreen`、`QuestStatusToClient` 改为 `registry(...)` 可选 + 缺注册表时直接返回（不会崩，只是不显示侧栏） | 本次改动；编译通过 |
| 1d | 服务端 `registryOrThrow`（commands/quests/tasks） | ✅ 服务端 datapack 加载先于任何命令/任务；无早于加载的使用 | grep 全仓库 18 处，逐条确认 |
| 2a | reach 属性语义 | ✅ 已修（base 0 = 原版；老存档迁移；属性页 intrinsic 4.5/3.0） | `h-reach2.log`：`blockBase=0.0 attackBase=0.0 pickBase6=6.0 attackBase3=3.0` |
| 2b | 其他 Forge↔PortingLib 属性 | ✅ 默认值一致：`ENTITY_GRAVITY=0.08`、`SWIM_SPEED=1.0`、`STEP_HEIGHT_ADDITION=0.0`（反编译 PortingLibAttributes 确认，与 Forge 相同）；`WrappedAttribute` 把 base 重置回默认是上游 L2 设计，不是移植 bug | 反编译 `porting_lib_attributes`；`ForgeMod.java` |
| 3a | 自建 registry 条目绑定 | ✅ 已修 `RegistryObject#lookup`（BuiltIn + `RegistryManager.OWN`）；全仓库仅 `RegistryManager` 自己用 `BuiltInRegistries.REGISTRY.get`（它本来就有 OWN 分支），无第二处同类漏查 | `h-menu7.log`：`item_source own=true values=2`、`IS_INVENTORY` 正常 |
| 3b | `ForgeRegistries`/`DeferredRegister` | ✅ 只映射 built-in 注册表；自建注册表走 Registrate/`RegistryManager`，无漏网 | grep |
| 4a | 4 个 registrate menu 的注册/打开匹配 | ✅ Hakkero、Talisman = vanilla `openMenu`（vanilla MenuType）；Trade、Doll = `NetworkHooks.openScreen` + 附加数据（`ExtendedScreenHandlerType`） | 代码核对 |
| 4b | 4 个菜单实机打开 | ✅ 全部打开成功：`HakkeroScreen` / `TalismanPocketScreen` / `DollLoadoutScreen` / **`TradeScreen`** | `h-menu7.log`（本次补测 Trade） |
| 5 | 新增客户端类不泄漏到专服 | ✅ `RpgClientRegistryAccess` 只经 `DistExecutor` 访问；专服日志没有 `Cannot load class`（除 4 条既有 PortingLib client-target 警告） | `server-rpg.log` |
| 6a | 自引用/跨注册表 codec | ✅ 只有 `Dialog.HOLDER` 出现在注册表元素 codec 中，已改为懒解码；`Quest.HOLDER`/`DialogStarter.HOLDER`/`TradeOffer.HOLDER` 目前**没有任何调用方**，已加 javadoc 警告，防止未来被误用 | `Dialog.java`、`LazyDialogHolder`、3 处新 javadoc |
| 6b | 懒 holder 的服务端/客户端解析 | ✅ 服务端：对话可打开（Reimu 对话 + 选项推进）；客户端：强制选中带任务的选项，`renderQuestInfo` 正常渲染（原崩溃点） | `h-rpg2.log`：`forcing quest option 0 (gensokyolegacy:reimu/local_food)`、`EXITCODE=0` |
| 6c | 数据包 JSON 兼容 | ✅ `next` 字符串 id / 内联对象两种写法都与原 `RegistryFileCodec` 编码一致；服务端启动无 datapack 解析错误 | `server-rpg.log` |
| 7 | 其他工作绕过（local registry、extended menu 等）是否还有残留 | ✅ `L-dedicated-join` 的 local 方案已被 N 报告取代；没有其他"只在单端生效"的 workaround | docs grep |

## 2. 本次顺手做的加固

1. **客户端注册表缺失防御**（3 处）：
   - `DialogScreen#renderQuestInfo`
   - `QuestInfoScreen`
   - `QuestStatusToClient.ClientHandler#setQuest`

   从 `registryOrThrow` 改成 `registry(...)` 可选 + 提前返回：以后即使客户端连到版本不匹配的服务端（没有同步注册表），也只是缺任务侧栏，不会再整屏崩溃。
2. **未使用 codec 注释**：`Quest.HOLDER`/`DialogStarter.HOLDER`/`TradeOffer.HOLDER` 加了"不要在注册表元素 codec 里使用；万一需要请用 `LazyDialogHolder` 模式"的 javadoc。

## 3. 已知限制（不是 bug，记录备查）

- **客户端连旧版服务端**：不会崩（有防御），但任务侧栏/交易图标等会缺数据；跨版本联机本就需要同版本 mod。
- **`/reload` 期间**：已打开的 dialog session 持有的懒 holder 仍指向旧注册表；因 reload 时会话通常被关闭，暂不处理。
- **reach 属性 tooltip**：主界面汇总显示 4.5（含 intrinsic），tooltip 的 "Base value" 仍显示原始 0.0（另有 "Intrinsic Value: 4.5" 行）；纯显示细节，行为正确。
- **QuestInfoScreen 未单独截图**：只验证了 quest 注册表存在 + Dialog 侧栏渲染；任务页本身逻辑未改。

## 4. 证据汇总

- `h-rpg2.log`：`screen=FirstDialogScreen`、`questReg=true tradeReg=true dialogReg=true`、`forcing quest option 0 (...)`、`EXITCODE=0`；截图 `run/evidence/reimu_dialog_fixed.png`
- `h-menu7.log`：4 个菜单全部命中，含 `TradeScreen`
- `client-rpg-join.log`：专服加入 `players=1`，无解码错误
- `server-rpg.log`：无新增 client 类加载错误
- 编译：`./gradlew compileJava --offline` 通过（后续 `build` 亦通过）
