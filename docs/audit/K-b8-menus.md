# H（B8）：菜单端到端验证 —— 执行报告与两个真实修复

> 日期：2026-12-01｜状态：**完成**（3 个菜单屏全部端到端打开）
> 计划：[docs/08-remaining-work-plan.md](../08-remaining-work-plan.md) §3.4｜日志：`h-menu2.log`（修复前）、`h-menu6.log`（修复后）

## 1. 做法

新增 dev harness `-Pglmenu=true`（`GLClientFabric` 内）：服务端依次用**真实 provider** 打开三个 `MenuLayoutConfigClient` 消费者菜单（Hakkero / TalismanPocket / DollItemLoadout），客户端逐个断言 `Minecraft.screen` 的类名并截图，最后自动退出：

```
menu: opened HakkeroProvider
menu: expected=HakkeroScreen actual=HakkeroScreen
menu: opened TalismanPocketProvider
menu: expected=TalismanPocketScreen actual=TalismanPocketScreen
menu: opened DollItemLoadoutProvider
menu: expected=DollLoadoutScreen actual=DollLoadoutScreen
```

截图：`run/screenshots/2026-12-01_13.16.16/17/19.png`（Hakkero 熔炉界面、TalismanPocket、DollLoadout）。

## 2. 端到端验证暴露的两个真实 bug（已修）

### Bug 1：mod 自建 registry 的条目永远"不存在"

- 现象：`menu: IS_INVENTORY failed: NPE: Registry entry not present: l2screentracker:inventory`；三个菜单全部打不开（`actual=null`）。
- 现场：`l2screentracker:item_source` 注册表本身存在且 values=2，但 `RegistryEntry.get()` 抛"not present"。
- 根因：`net.minecraftforge.registries.RegistryObject#lookup()` 只查 `BuiltInRegistries.REGISTRY`，而 mod 自建 registry 在 `RegistryManager.OWN` 里 → `updateReference(RegisterEvent)` 拿到 null，`RegistryEntry` 永不绑定。
- 修复：`RegistryObject.lookup()` 改走新的 `registryFor(key)`：先查 BuiltInRegistries，再查 `RegistryManager.ACTIVE.getRegistry(key)` 并 `SimpleForgeRegistry#unwrap()`。
- 影响面：所有通过 registrate `simple(...)`/`RegistryObject` 注册进自建 registry 的条目（本移植里是 l2screentracker 的 item_source / tracked_entry_type 等），即所有"点击物品打开追踪菜单"的路径。

### Bug 2：PortingLib 扩展打开包只认 `ExtendedScreenHandlerType`

- 现象：Doll Loadout 打开时客户端日志 `porting_lib_client: Received extended opening packet for non-extended screen handler 26`，界面不出现。
- 根因：registrate `MenuBuilder#createEntry()` 对所有菜单统一注册 vanilla `MenuType`；`DollItemLoadoutProvider`/`DollLoadoutProvider`/`TradeProvider` 用 PortingLib `NetworkHooks.openScreen(sp, provider, buf)` 发扩展包，PortingLib 客户端只有 `type instanceof ExtendedScreenHandlerType` 才创建屏。
- 修复：
  - `MenuBuilder`：区分是否带附加数据（`ForgeMenuFactory` 构造 = extended），extended 时注册 `net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType`，其余仍 vanilla `MenuType`。
  - `GLMisc`：Hakkero/Talisman 用 `sp.openMenu`（无附加数据）→ 注册为 vanilla 类型（显式 3 参 lambda）；Trade/Doll 保持 4 参（extended）。
- 结果：DollLoadoutScreen 正常打开；Hakkero/Talisman 未被破坏（`h-menu6.log`）。
- 未覆盖：Trade 菜单（extended）未单独实机打开（同一代码路径，风险低）；BorderUmbrella 管理界面、结构修复界面、对话/任务界面不在本 harness 范围。

## 3. 改动文件

| 文件 | 改动 |
|---|---|
| `net/minecraftforge/registries/RegistryObject.java` | `lookup()` 支持自建 registry（新增 `registryFor`） |
| `com/tterrag/registrate/builders/MenuBuilder.java` | extended 菜单用 `ExtendedScreenHandlerType` |
| `dev/xkmc/gensokyolegacy/init/registrate/GLMisc.java` | Hakkero/Talisman 显式 vanilla 菜单工厂 |
| `dev/xkmc/gensokyolegacy/client/GLClientFabric.java` | `-Pglmenu` harness |
| `build.gradle` | `glmenu` 属性 |

## 4. 验证命令

```bash
./gradlew runClient --offline -Pquickplay=GlassesTest -Pglmenu=true
# 期望：三次 "menu: expected=X actual=X"，日志无 server ERROR，自动退出 EXITCODE=0
```
