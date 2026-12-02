# held-back：暂存区

这里放的**不是废弃代码**，而是"暂缺对应 Fabric 依赖"或"需要重新接线"的上游文件。
每一条都在 `docs/04-compat-registry.md` 登记了目标依赖与恢复条件。

## 目录

| 目录 | 内容 | 恢复条件 |
|---|---|---|
| `curios/` | Forge Curios 的整套装备栏集成（模组 + l2tabs + l2screentracker） | 先写 Trinkets 适配层 |
| `jei/` | JEI 插件 | 引入 JEI Fabric 依赖 |
| `optional-compat/` | Farmer's Delight / Display Delight / Kaleidoscope / Youkais' Homecoming 的菜谱与食谱板 | 逐个确认 Fabric 版是否存在 |
| `damage-compat/` | Ars Nouveau / Iron's Spellbooks 的伤害联动 | 基本不恢复（无 Fabric 版） |
| `worldgen/` | Forge `BiomeModifier` 数据生成 | 翻译成 Fabric `BiomeModifications` 代码 |

## 文件名约定

路径被压平：`dev/xkmc/l2tabs/compat/CuriosWrapper.java` →
`dev__xkmc__l2tabs__compat__CuriosWrapper.java`。

恢复时把文件名里的 `__` 换回 `/`，即可得到原始路径：

```bash
# 例：恢复单个文件
src="port/held-back/curios/dev__xkmc__l2tabs__compat__CuriosWrapper.java"
dst="src/main/java/$(basename "$src" | sed 's/__/\//g')"
mkdir -p "$(dirname "$dst")" && mv "$src" "$dst"
```

## 注意

- `curios/dev__xkmc__l2tabs__init__L2Tabs.java` 是**原件**；源码集里那份已经剥掉了 Curios 的四行。
  恢复 Curios 时用这份原件覆盖。
- 移出任何新文件前，先在 `docs/04-compat-registry.md` 加一行；否则下个会话会不知道它为什么在这。
