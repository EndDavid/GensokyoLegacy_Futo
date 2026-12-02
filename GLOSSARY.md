# GensokyoLegacy Fabric 移植

本上下文是把上游 Forge 1.20.1 的 GensokyoLegacy 原样移植到 Fabric 1.20.1 这件事：目标不是重写玩法，而是让同一批内容在缺少 Forge 语义的平台上保持等价行为。下面的词围绕"什么被搬过来、以什么方式搬、搬完之后还算不算等价"展开。

## 两侧环境

**整合服 / 单机（integrated server）**：
在客户端进程内部运行的服务器；"单机可玩"指的是**客户端**与**整合服**这一侧。
_Avoid_: 单人服务器、本地服、local server

**专用服务器（dedicated server）**：
独立进程运行、不加载任何客户端类的服务器，与**整合服**相对，是另一条独立的验收路径。
_Avoid_: 独立服、纯服务端、正式服

## 移植件

**垫片（shim）**：
为上游 Forge API 提供同名同包签名的本地兼容类，使上游代码不改 import 即可编译；它保证符号存在，不保证 Forge 语义。
_Avoid_: stub、polyfill、兼容层、mock

**桥（bridge）**：
把**垫片**收到的 Forge 注册与事件转投到 Fabric 或 PortingLib 原生机制的适配层，是"能编译"与"运行时会执行"之间的那段接线。
_Avoid_: adapter、hook、wrapper、分发器

**内嵌（embed / include）**：
把第三方库放进本模组成品 jar，使玩家不必单独安装；与"只声明依赖"相对。
_Avoid_: shade、打包、捆绑、bundled

**held-back（暂扣不移植）**：
上游有、但有意没有移植的源码；它们按类别归档保留并登记恢复条件，与**等价替换**相对。
_Avoid_: 删除、缺失、missing、TODO

**等价替换（equivalent replacement）**：
上游文件没有原样搬运，但用新平台上的另一实现重建了同一行为；与 **held-back** 的区别是行为仍在。
_Avoid_: 替代、重写、等价移植

**辅助物品（helper item / hidden model holder）**：
为了让视觉补偿有模型可挂而注册的隐藏物品，只作渲染载体，不进入正常玩法与创造页签。
_Avoid_: 占位物品、假物品、dummy item

## 状态与口径

**P0–P3（priority P0–P3）**：
缺口优先级四档：P0 阻断可发布、P1 行为缺失、P2 卫生与验证、P3 可选低风险；引用数字时必须说明按哪一档。
_Avoid_: 严重度、bug 等级、编译阶段编号

**事件缺口（event gap）**：
上游监听、本平台也有对应事件可投递，但移植版从未构造或投递该事件的状态；与"事件已被**等价替换**"不同。
_Avoid_: 事件缺失、未支持事件、missing event

**语义回退（semantic regression）**：
内容、注册、编译都正常，但运行时行为已经偏离上游语义的状态（数据被覆盖、钩子失配、注入点不存在等）。
_Avoid_: bug、功能缺失、兼容性问题

**组合口径（content vs runtime completion）**：
把内容保真度与运行时语义完成度分开报告、不合成单一百分比的做法；两个口径之间的差距本身就是待办清单。
_Avoid_: 总完成度、综合百分比、加权完成度

**审计基线（audit baseline）**：
判定"还差多少"时唯一采信的事实来源——上游源码与成品 jar 加上专项审计报告；每条结论必须带证据，或明确标为推断。
_Avoid_: 旧文档结论、聊天记录、印象
