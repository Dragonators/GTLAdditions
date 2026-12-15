---
navigation:
  title: 奥法浑天仪
  icon: arcanic_armillary
  parent: machine/controller/multiblock_controller.md
  position: 49
categories:
  - 多方块结构主机
item_ids:
  - gtladditions:arcanic_armillary
---

# 奥法浑天仪

<BlockImage id="gtladditions:arcanic_armillary" scale="8"/>

<Column gap="15" fullWidth={true}>

<Column gap="2" fullWidth={true}>

* <ItemLink id="gtladditions:arcanic_armillary" /> 是同心环绕于 <ItemLink id="gtladditions:arcanic_astrograph" /> 外围的伴生模块，控制器位于星图控制器正前方 22 格处。
* 机器直接接入无线电网供能，放置时自动绑定放置者无线电网，也可手持闪存右击重绑、左击解绑。

</Column>

<Column gap="2" fullWidth={true}>

### 氢氦注入、并行扩展与星渊奇珍

* 每 tick 消耗 16A <Color color="#FF0000">**MAX**</Color>（34,359,738,368 EU/t）的注入维持功率。
* 维持供能运行（或正在执行奥法注入）期间，所连 <ItemLink id="gtladditions:arcanic_astrograph" /> 将进入注入强化模式：
  * 星图启动宇宙模拟或星阵压缩时不再使用自身内部氢氦缓存，改为在启动瞬间直接从 <ItemLink id="gtladditions:arcanic_armillary" /> 的流体输入仓精准抽取 1,024,000,000 mB <FluidLink id="gtceu:hydrogen" /> 与 1,024,000,000 mB <FluidLink id="gtceu:helium" />，固定保持 100% 启动成功率（免除溢流惩罚）；
  * 星图的最大并行上限由 2,147,483,647 再开放三个挡位至 17,179,871,232（嵌入 208,464 颗星阵满额）；
  * 星图宇宙模拟启动耗能的并行增长指数由 0.90 降至 0.70：2,147,483,647 并行的启动耗能仅为独立运行的 1/16（详见 <ItemLink id="gtladditions:arcanic_astrograph" /> 页面）；
  * 星图每轮宇宙模拟成功时额外独立判定一次**星渊奇珍**掉落（含星阵、鱼大、反应室、压缩星阵、茶及经典星门三种方块），继续嵌入星阵可按对数立方进度将其概率一路提升至 1,004,730,555,790 颗星阵时全员 100%（详见 <ItemLink id="gtladditions:arcanic_astrograph" /> 页面）。

</Column>

<Column gap="2" fullWidth={true}>

### 奥法注入

* 仅在所连 <ItemLink id="gtladditions:arcanic_astrograph" /> 正在执行星阵压缩配方期间，<ItemLink id="gtladditions:arcanic_armillary" /> 可运行固定耗时 10 秒（200 tick）的奥法注入配方。
* 单并行每 tick 消耗 9,223,372,036,854,775,807 EU/t（Long.MAX_VALUE EU/t）；继承所连 <ItemLink id="gtladditions:arcanic_astrograph" /> 的当前最大并行数。
* 每并行完成时尝试产出 1 个 <ItemLink id="gtladditions:compressed_astral_array" /> 或 <ItemLink id="gtladditions:create_data" />，产出概率直接继承所连 <ItemLink id="gtladditions:arcanic_astrograph" /> 的嵌入星阵加成（30% ~ 100%，嵌入 42,432 个星阵时达到 100%）。

<Row>
<Recipe id="gtladditions:arcanic_astral_injection/arcanic_astral_injection" />
<Recipe id="gtladditions:arcanic_astral_injection/create_data" />
</Row>

</Column>

</Column>
