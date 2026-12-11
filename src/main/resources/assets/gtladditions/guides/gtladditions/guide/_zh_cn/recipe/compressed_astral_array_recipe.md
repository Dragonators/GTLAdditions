---
navigation:
  title: 星阵压缩配方
  parent: recipe/recipe_index.md
  position: 16
categories:
  - 配方
item_ids:
  - gtladditions:compressed_astral_array
---

# 星阵压缩配方

<Column gap="15" fullWidth={true}>

<Column gap="2" fullWidth={true}>

* 这是 <ItemLink id="gtladditions:arcanic_astrograph" /> 独有配方。
* 压缩配方只在基础材料与启动氢氦条件满足后启动，随后从已绑定的无线电网一次性抽取 9,223,372,036,854,775,807 EU 作为启动耗能。
* 在 30 秒的压缩窗口内，投入宇宙渲染区域的普通 <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> 实体会被收束。每完整 1024 个星阵尝试产出 1 个 <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} />；若压缩配方连续接上下一轮，未凑整的星阵会继续保留。
* 若下一次检测未能继续运行压缩配方、机器被暂停，或输出条件无法继续接收压缩结果，暂存的星阵和未能输出的结果都会湮灭。
* 产出概率基础为 30%，并在嵌入 42,432 个星阵时达到 100%。公式为：

<Latex math = "产出概率 = \min(100\%, 30\% + 70\% \cdot (\frac{count}{42,432})^{1.5})" />

<Recipe id="gtladditions:compressed_astral_array/compressed_astral_array" />

</Column>

<Column gap="2" fullWidth={true}>

## 奥法注入

* <ItemLink id="gtladditions:arcanic_astrograph" /> 连接至运行中的 <ItemLink id="gtladditions:arcanic_armillary" /> 模块后，在运行星阵压缩期间，浑天仪可通过自身输入启动固定 10 秒一轮的奥法注入，继承主机的最大并行上限与压缩星阵产出概率。

<Recipe id="gtladditions:arcanic_astral_injection/arcanic_astral_injection" />

</Column>

<Column gap="2" fullWidth={true}>

## 并发模式

* 将 1 个 <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} /> 放入 <ItemLink id="gtladditions:thread_modifier_hatch" /> 的压缩星阵槽，兼容的多方块机器会自动升级为并发模式；
* 将其放入 <ItemLink id="gtladditions:taixu_turbid_array" /> 主机内部槽位也可在保留 100% 成功率的同时开启并发模式。
* 最多 64 条配方各占一个并发进程，独立异步运行。
* 详细规则见 <ItemLink id="gtladditions:thread_modifier_hatch" />。

</Column>

</Column>
