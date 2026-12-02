# G. 文档资产：领域词汇表、ADR 与现状入口

> 执行者：docs-model（team task-7）
> 时间：2026-11-30 22:20（Asia/Shanghai）
> 范围：`GensokyoLegacy_Futo/` 的文档层；**只写文档**，未改代码/资源；未运行 gradle、未联网。
> 依据：`docs/07-progress-20261130.md`、`docs/audit/{A,B,C,D}.md`、`docs/04-compat-registry.md`、`docs/05-shim-status.md`、`docs/readme_agents.md`，格式取自 domain-modeling 的 `GLOSSARY-FORMAT.md` / `ADR-FORMAT.md`。

---

## 0. 结论

按 grill 的 Q5 结论落地：**1 份词汇表 + 2 条 ADR + 1 份本报告**；给 3 份旧文档加"历史记录"横幅；把 `readme_agents.md` 的 Status 改成 07/audit 口径。**现状唯一入口 = `docs/07-progress-20261130.md` + `docs/audit/`**，旧文档只保留为历史记录。ADR 0001 拒绝"只发客户端"的备选，与 Q2=B（专服可发布、视觉 3D 暂缓）一致。全部术语与决策都取自已决议结论（含证据指针），没有新增未验证断言，也没有把文档写成 spec。

## 1. 创建的文件

| 文件 | 说明 |
|---|---|
| `GLOSSARY.md` | 13 个已决议术语，分"两侧环境 / 移植件 / 状态与口径"三组；每个含中文名 + 英文 key + 一句定义 + `_Avoid_`，只做词汇约定，不含实现细节与验收标准。 |
| `docs/adr/0001-dedicated-server-client-class-leaks.md` | 决策：专服 client 类泄漏走"拆 client 类 + `DistExecutor` + mixin 分段"保守路线，**不复刻 Forge `@OnlyIn` 剥离**；记录 4 类实测失败、4 个备选（构建期剥离/全面 DistExecutor/只发客户端/选定方案）、后果与 `runServer` 验证断言。 |
| `docs/adr/0002-embedded-forge-compat-libs.md` | 决策：PortingLib **35 模块全量内嵌、不裁剪**（14/35 被引用、模块间无 depends、裁剪需双端验证）；FCAP 从裸 `files()` 改为**嵌入或 `depends` 声明**；含体积/升级路径后果与 jar 内 36 个嵌套 jar 的验证断言。 |
| `docs/audit/G-docs.md` | 本报告：创建/修改清单与一致性检查（本文件）。 |

## 2. 修改的文件

| 文件 | 修改 | 说明 |
|---|---|---|
| `docs/03-error-wall.md` | 顶部加 1 行横幅 | ⚠️ 历史记录，2026-11-30 现状以 `docs/07-progress-20261130.md` + `docs/audit/` 为准；已知过时点见 `07 §4`。正文未动。 |
| `docs/06-port-gap-audit.md` | 顶部加 1 行横幅 | 同上；正文未动。 |
| `port/event-audit.txt` | 首行加横幅 + 空行 | 同上；原 77/55 数据未动（07 §4 已说明复跑为 21 种）。 |
| `docs/readme_agents.md` | 重写 `## Status` 段 | 客户端 = **basically playable**；专用服务器 = **boots but not production-ready**（见 07 §2 与 `docs/audit/`）；旧日志/审计明确标为历史记录。 |

## 3. 一致性检查

- 术语数 **13**（10–14 区间内）；三组分布：两侧环境 2、移植件 6、状态与口径 5。
- ADR 编号从 `0001` 连续递增；`docs/adr/` 为本次首次创建（此前不存在），符合"lazily 创建"。
- 术语均可在审计报告里追到证据：整合服/专服 = 07 表格口径；shim = A §4；bridge = D §5.3/GLClientBridges；held-back/等价替换 = A §1；辅助物品 = B §3.4；P0–P3 = 07 §2 / D §6.2；事件缺口 = D §4；语义回退 = B §3.2；组合口径 = D §6.1 的"口径说明"；审计基线 = 07 开头约定（已确认/推断）。
- `readme_agents.md` 新 Status 与 07 §4 "旧说法"那一行自洽，不再出现"boots on both"的旧结论。
- 旧文档仅加横幅、未重写正文，符合"不重写历史"的要求。

## 4. 边界与留给后续的事

- **已知命名冲突（未在正文修）**：`docs/03-error-wall.md` 里的 "P3 l2serial" 指编译推进的阶段编号，与现在的缺口优先级 P0–P3 不是同一套语义。已在 `GLOSSARY.md` 的 `P0–P3` 条 `_Avoid_` 中标注"编译阶段编号"，历史正文按"不动历史"处理。
- 不在本任务范围、仍保留旧口径的文档：`docs/01-porting-lib-assessment.md`、`docs/04-compat-registry.md`、`docs/05-shim-status.md`（其中 C5 等已被 07 §4 点名过时）。
- 本任务未验证任何运行时行为（纯文档），因此 G 报告不提供新证据；所有断言均引用既有审计。
