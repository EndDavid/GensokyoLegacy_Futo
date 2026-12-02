# H（专服 + 真实客户端）：加入路径调查与修复

> 日期：2026-12-01｜状态：**修复完成并实测加入成功**
>
> **2026-12-02 更新：本文 §3 的"改 local registry"是临时方案，已被
> [N-dialog-crash-fix.md](N-dialog-crash-fix.md) 取代** —— 现有方案是 `LazyDialogHolder`
> + 恢复 synced，客户端并能正常拿到 quest/trade/dialog 数据。本文其余内容仍有效。
> 证据：`client-join2.log`（修复前，登录包解码失败）、`client-join4.log`（修复后 `jointest: level=minecraft:overworld players=1 server=127.0.0.1:25565`）、`server-join2.log`（`Player185 logged in` / `joined the game`）、截图 `run/evidence/dedicated_join.png`、`run/evidence/event_water_screen_effect.png`

## 1. 现象（修复前）

`runServer` + `runClient -Pgljoin=127.0.0.1:25565`：客户端能连上，但登录包解码时断开：

```
io.netty.handler.codec.DecoderException: Failed to decode:
  Registry does not exist: ResourceKey[minecraft:root / gensokyolegacy:dialog]; ...
  at net.minecraft.network.protocol.game.ClientboundLoginPacket.<init>
  at net.minecraft.network.FriendlyByteBuf.readWithCodec
```

## 2. 根因

- 上游用 Forge 的 `DataPackRegistryEvent.NewRegistry#dataPackRegistry(key, codec, codec)` 注册 **4 个同步 datapack registry**：`dialog` / `dialog_starter` / `quest` / `trade`。
- 移植版的 shim（`DataPackRegistryEvent`）把它们转给 Fabric `DynamicRegistries.registerSynced(...)`。Fabric 1.20.1 会把同步 registry 塞进 vanilla `RegistrySynchronization` 的 `NETWORKABLE_REGISTRIES`，于是**登录包**会带上这些 registry 的数据。
- 客户端解码时用 `RegistryFileCodec` 解元素，而 dialog/quest/trade 的 codec 会引用**自身 registry**（`Holder`/自引用结构），Fabric 在解码该批次时还没把 registry 放进 `RegistryOps`，于是 `"Registry does not exist: …dialog"`，客户端在进入世界前被踢。
- 简言之：**Fabric 1.20.1 的自定义 datapack registry 同步不支持这种自引用 codec**；而单机（同一进程）不走这条包路径，所以一直没暴露。

## 3. 修复

把 4 个 datapack registry 注册为 **local（不同步）**：`DatapackReg#onRegister` 改调 `event.dataPackRegistry(key, codec)`。
两端都从 mod jar 里的 datapack JSON 自行加载，数据一致；代价是**服务端专属 datapack 对这些 registry 的修改不会下发给客户端**（已写入 `DatapackReg` javadoc 作为已知限制）。上游 Forge 的 synced 语义若将来必须保留，需要给这些 registry 提供不自引用的 network codec。

## 4. 实测（修复后）

```
# 客户端
jointest: level=minecraft:overworld players=1 server=127.0.0.1:25565
jointest: screenshot captured
EXITCODE=0

# 服务端
Player185[/127.0.0.1:61704] logged in with entity id 3 at (5.5, -60.0, 0.5)
Player185 joined the game
Player185 lost connection: Disconnected   ← 客户端 harness 主动 client.stop()，正常退出
```

- 专服启动仍满足既有断言：`Registered 22 event subscribers`、`magical_forest` region、`Done`。
- 客户端侧 `-Pglevent` 计数（在专服加入前单独验证）：`scroll=1 renderHand=360 screenEffect=177 renderFog=498 fov=60 inWater=true` —— 5/6 客户端事件已证明从真实 hook 触发；`interaction=0` 是因为无法用 harness 模拟物理按键（需要真实输入），mixin 注入本身在启动时无错误。

## 5. 附带发现

- 用 `localhost:25565` 连接会在本机（断网环境）一直卡在 `Connecting`（authlib 拉 Yggdrasil key 超时 + localhost 解析）；`127.0.0.1:25565` 正常。这是**环境问题**，非模组问题；CI/实机测试建议直接写 `127.0.0.1`。
- 新增 run 配置：`build.gradle` 的 `-Pgljoin=host:port`（自动追加 `--quickPlayMultiplayer` 与 `-Dgl.join=true`）。

## 6. 改动文件

| 文件 | 改动 |
|---|---|
| `compat/l2lib/DatapackReg.java` | synced → local datapack registry（含原因/限制 javadoc） |
| `client/GLClientFabric.java` | `-Dgl.join` 加入验证 harness（60 tick 后报告 level/players/server、截图、退出） |
| `build.gradle` | `gljoin` run 参数 |
| `docs/audit/L-dedicated-join.md` | 本报告 |
