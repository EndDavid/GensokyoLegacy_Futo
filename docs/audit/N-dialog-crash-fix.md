# Bugfix：与博丽灵梦对话崩溃（Missing registry: gensokyolegacy:quest）

> 日期：2026-12-02｜状态：**已修复并实测**（单机对话 + 专服加入都通过）
> 用户崩溃包：`minecraft-exported-crash-info-2026-12-02T15-01-43.zip`
> 证据：`h-rpg.log`、`client-rpg-join.log`、`run/evidence/reimu_dialog_fixed.png`

## 1. 崩溃

```
java.lang.IllegalStateException: Missing registry: ResourceKey[minecraft:root / gensokyolegacy:quest]
    at net.minecraft.core.RegistryAccess.registryOrThrow(RegistryAccess.java:26)
    at dev.xkmc.gensokyolegacy.content.ui.dialog.DialogScreen.renderQuestInfo(DialogScreen.java:628)
    at dev.xkmc.gensokyolegacy.content.ui.dialog.FirstDialogScreen.renderDialog(FirstDialogScreen.java:40)
```

客户端渲染对话界面时找不到 **quest 数据包注册表**，`DialogScreen#renderQuestInfo` 用 `registryOrThrow` 直接抛异常。

## 2. 根因

这是上一轮"专服登录包解码崩溃"修复的副作用：

- 上一次为绕开 `Registry does not exist: gensokyolegacy:dialog` 的登录解码崩溃，把 4 个 RPG 数据包注册表改成了 **local（不同步）**。
- local 注册表不会通过登录包发给客户端，于是单机客户端 `level.registryAccess()` 里没有 quest/trade/dialog，`DialogScreen#renderQuestInfo` 直接崩。
- 正确做法不是"不同步"，而是**让同步本身可用**。

Fabric 1.20.1 同步崩溃的真正原因：`Dialog` JSON 是自引用的——选项里的 `next` 指向另一个 dialog，用了 `RegistryFileCodec.create(Keys.DIALOG, ...)`；该 codec 在解码时**先要求 dialog 注册表已经存在**，而登录包解码时该注册表正在构建中，于是失败。Forge 的同步路径能容忍这种自引用，vanilla/Fabric 的不能。

## 3. 修复

1. 新增 `LazyDialogHolder`：`Dialog.HOLDER` 改为 `Codec.either(Dialog.CODEC, ResourceLocation.CODEC)` 的映射——
   - **内联 dialog** 仍编码成对象、解码成 `Holder.direct`；
   - **注册表引用** 解码成只存 id 的懒 holder，不要求注册表存在；
   - 首次 `value()` 时再通过 `RpgRegistryAccess` 解析（服务端用 `ServerHolder`，客户端用 `DistExecutor` 转到 `RpgClientRegistryAccess`）。
   - 数据包 JSON 格式不变（字符串 id / 内联对象），旧存档与外部 datapack 兼容。
2. **恢复 4 个数据包注册表为 synced**（`DatapackReg` 回到 `dataPackRegistry(key, codec, codec)`），客户端重新拿到 quest/trade/dialog 数据；服务端 datapack 的内容也会同步给客户端。
3. 这样既修好了单机对话崩溃，也保留了专服登录包可解码（懒 holder 让 dialog 自引用不再要求解码期注册表）。

## 4. 实测

### 4.1 单机：与灵梦对话（原崩溃路径）

新增 `-Pglrpg=true` harness：在玩家面前生成灵梦并直接触发交互。

```
rpgtest: spawned Reimu at BlockPos{...} result=SUCCESS
rpgtest: screen=FirstDialogScreen questReg=true tradeReg=true dialogReg=true
rpgtest: screenshot captured
EXITCODE=0
```

截图 `run/evidence/reimu_dialog_fixed.png`：对话框正常显示（立绘 + 正文 + 选项），无 `Missing registry`。

### 4.2 专服：客户端加入

```
jointest: level=minecraft:overworld players=1 server=127.0.0.1:25565
（服务端）Player477 logged in with entity id 3 / joined the game
```

专服启动日志无 `Failed to decode` / `Registry does not exist` / datapack 解析错误——懒 holder 让 4 个同步注册表都能在登录包中编码/解码。

## 5. 改动文件

| 文件 | 改动 |
|---|---|
| `content/rpg/dialog/LazyDialogHolder.java`（新） | 不依赖解码期注册表的 `Holder<Dialog>` |
| `util/RpgRegistryAccess.java`（新） | 服务端/客户端当前 RegistryAccess 获取 |
| `client/RpgClientRegistryAccess.java`（新） | 客户端半边（client level 的 registryAccess） |
| `content/rpg/dialog/Dialog.java` | `Dialog.HOLDER` 换成懒解码 codec |
| `compat/l2lib/DatapackReg.java` | 恢复 synced 注册 + 注释说明 |
| `client/GLClientFabric.java` | `-Pglrpg` 复现/验证 harness |
| `build.gradle` | `glrpg` 属性 |

## 6. 对上一轮结论的更正

- `docs/audit/L-dedicated-join.md` 中"4 个 datapack registry 改 local"是临时方案，**已被本报告取代**：现在保持 synced，客户端能正常拿到 quest/trade/dialog 数据，`DialogScreen`/QuestOverlay/TradeScreen 均恢复上游行为。
