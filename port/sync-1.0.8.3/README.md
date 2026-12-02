# 1.0.8.3 同步分析产物

本目录是 `docs/09-sync-1.0.8.3-plan.md` 的原始数据，可用离线方式重新生成。

## 数据来源

- 旧上游：`_ref+lib_mods/gensokyolegacy-1.0.7.2-1.20.1.jar`（当前移植基线）
- 新上游：`_ref+lib_mods/gensokyolegacy-1.0.8.3-1.20.1.jar`（本次目标）
- **上游源码（权威）**：`../_src183/`（GitHub `Signifier-Dollhouse/GensokyoLegacy` 的 `backport` 分支，commit `6ca3207 1.0.8.3 release`，mod_version=1.0.8.3+1.20.1；代理 7897 拉取）
- **精确源码 diff**：`upstream-source-diff/1.0.7.2-to-1.0.8.3-java.patch`（`git diff 289b466 6ca3207 -- src/main/java`，384 文件，+15703/−2097）
- 资源路径 diff：`upstream-source-diff/resource-name-status.txt`（A460 / M228 / D74）
- 反编译源码：`_ref+lib_mods/decompiled-1.0.8.3/`（vineflower 生成，gitignore 内，不提交；用于核对 jar 行为/资源）

## 文件说明

| 文件 | 内容 |
|---|---|
| `jar-diff.json` | 两个 jar 的完整文件清单差异（added / removed / changed） |
| `new-classes.txt` / `removed-classes.txt` / `changed-classes.txt` | class 级差异清单 |
| `changed-stats.json` | 每个变更 class 的反编译源码增删行数，按变更量排序 |
| `diffs/` | 变更 class 的 unified diff（old 1.0.7.2 → new 1.0.8.3） |
| `new-forge-imports.txt` | 1.0.8.3 新出现的 `net.minecraftforge.*` import（需要新增 shim/桥的候选） |
| `new-registrations.json` | 从反编译源码 + 资源提取的新增/移除注册项（items / entities / menus / particles / blocks） |
| `lang-diff.json` | en_us / zh_cn 的 added / removed / changed key |
| `resource-summary.md` | 主要资源类别的数量变化 |
| `analyze.py` | 重新生成以上产物的脚本（依赖本地两个 jar、vineflower、可选反编译树） |

## 重新生成

```bash
cd GensokyoLegacy_Futo
python port/sync-1.0.8.3/analyze.py
```

脚本会：
1. 对两个 jar 做 sha1 索引，输出新增/删除/修改；
2. 若 `_ref+lib_mods/decompiled-*` 不存在则用 vineflower 反编译；
3. 对变更 class 生成 diff 与统计；
4. 汇总新增 Forge import。
