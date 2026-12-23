---
navigation:
  title: 奥术星图
  icon: arcanic_astrograph
  parent: machine/controller/multiblock_controller.md
  position: 22
categories:
  - 多方块结构主机
item_ids:
  - gtladditions:arcanic_astrograph
---

# 奥术星图

<BlockImage id="gtladditions:arcanic_astrograph" scale="8"/>

<Column gap="15" fullWidth={true}>

<Column gap="2" fullWidth={true}>

* <ItemLink id="gtladditions:arcanic_astrograph" /> 是比 <ItemLink id="gtceu:eye_of_harmony" /> 更加致密的微缩宇宙，基础并行为 2048。
* 机器沿用 <ItemLink id="gtceu:eye_of_harmony" /> 的消耗逻辑：<ItemLink id="kubejs:quantum_chromodynamic_charge" />、<FluidLink id="gtceu:cosmic_element" /> 与宇宙模拟启动耗能均会随并行增加（启动耗能按凹幂增长，见下文），启动用的氢氦消耗量不变。
* 成型后，界面显示奥法浑天仪连接状态、已嵌入的 <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> 数量、当前最大并行数和压缩星阵产出概率。独立运行时还会根据缓存中的氢氦量预估宇宙模拟启动成功率，星阵压缩期间隐藏这项预估。
* 在主机 GUI 中的槽位放入 <ItemLink id="gtladditions:create_data" /> 后，每并行的基础产物全部替换为 31,457,280 mB <FluidLink id="gtceu:raw_star_matter_plasma" />。
* 界面中的启动耗能按当前 1~4 号电路、最大并行数与奥法浑天仪状态预估；运行星阵压缩时显示其固定启动耗能。

</Column>

<Column gap="2" fullWidth={true}>

### 氢氦溢流机制与奥法浑天仪注入

* 独立运行时，机器每 20 tick 会从自身流体输入仓向内部缓存抽入 <FluidLink id="gtceu:hydrogen" /> 与 <FluidLink id="gtceu:helium" />（每种气体单次最多抽取 2,147,483,647 mB，储量达到 34,359,738,352 mB 后停止继续抽入）。
* 当两者储量均达到至少 1,024,000,000 mB 时方可启动宇宙模拟或星阵压缩，并在启动瞬间**一次性清空全部内部氢氦缓存**。
* **星阵压缩**会消耗全部缓存，多余的氢氦会被浪费。
* **宇宙模拟**在氢、氦各为 1,024,000,000 mB 时启动成功率为 100%。任一种气体超量都会按下式降低启动成功率。

<Latex math = "P = \exp\left(-\left((30 \cdot r_H)^2 + (30 \cdot r_{He})^2\right)\right), \quad r = \frac{储量}{1,024,000,000} - 1" />

* **宇宙模拟**因氢氦溢流判定失败时，整轮结束后仅产出 <FluidLink id="gtceu:spacetime" />，数量为 **86,400 mB × 启动成功率 × 本轮实际并行数**。
* 安装 <ItemLink id="gtladditions:arcanic_armillary" /> 并为其供能后，两种配方启动时都会转而从浑天仪上的流体输入仓各精确抽取 1,024,000,000 mB 氢和氦。
* 此时宇宙模拟的启动成功率固定为 100%，星阵压缩也能避免浪费。

</Column>

<Column gap="2" fullWidth={true}>

### 星阵加成、三挡并行扩展与星渊奇珍掉落

* 可手持 <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> 或 <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} /> 潜行右键主机嵌入；此外，奥术星图每次工作开始前也会自动吸收自身输入舱室中的星阵与压缩星阵。
* 并行计算公式为：

<Latex math = "最大并行 = 2048 + 2^{\lfloor \log_{1.7}(8 \cdot count) \rfloor} \cdot 128" />

* 公式中的 count 是当前已嵌入的 <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> 数量；每个 <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} /> 按 1024 个计入。
* 独立运行时最大并行上限为 2,147,483,647（Int.MAX_VALUE，对应指数 24 挡）；连接 <ItemLink id="gtladditions:arcanic_armillary" /> 后，最大并行上限再开放三个指数挡位（至指数 27 挡，即 17,179,871,232，于嵌入 208,464 颗星阵时达到）。
* 连接运行中的 <ItemLink id="gtladditions:arcanic_armillary" /> 且宇宙模拟成功启动时，每轮额外独立判定一次**星渊奇珍**掉落（不随基础并行倍增；放入 <ItemLink id="gtladditions:create_data" link={false} /> 时照常判定）。超出 24 挡（42,432 颗星阵）后的星阵会按对数立方进度将所有掉落概率从基础值 p₀ 平滑提升至 100%（在嵌入达到 1,004,730,555,790 颗星阵，即原始并行公式触及 Long.MAX_VALUE 时全员达到 100%）：

<Latex math = "u = \operatorname{clamp}\left(\frac{\log_{1.7}(8 \cdot count) - 24}{56 - 24},\ 0,\ 1\right), \quad p(count) = p_0^{1 - u^3}" />

* 星渊奇珍掉落池与基础单轮概率 p₀：
  * <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} />：0.8%（1 / 125）
  * <ItemLink id="expatternprovider:fishbig" link={false} />：0.4%（1 / 250）
  * <ItemLink id="sgjourney:reaction_chamber" link={false} />：0.016%（1 / 6,250）
  * <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} />：0.008%（1 / 12,500）
  * <ItemLink id="gtlcore:ultimate_tea" link={false} />：0.004%（1 / 25,000）
  * <ItemLink id="sgjourney:classic_stargate_ring_block" link={false} />：0.0008%（1 / 125,000）
  * <ItemLink id="sgjourney:classic_stargate_chevron_block" link={false} />：0.0005%（1 / 200,000）
  * <ItemLink id="sgjourney:classic_stargate_base_block" link={false} />：0.00004%（1 / 2,500,000）
* 已嵌入的星阵数量会直接保存在奥术星图主机中；拆掉主机时不再将星阵散落到地面。

</Column>

<Column gap="2" fullWidth={true}>

### 宇宙模拟启动耗能

* 每轮宇宙模拟启动时，从已绑定的无线电网一次性扣除启动耗能。单倍启动耗能（即式中的 E_base）沿用 <ItemLink id="gtceu:eye_of_harmony" /> 规则，1 号电路为 5,277,655,810,867,200 EU，每升 1 挡电路 ×8；实际扣除量再乘以随本轮实际并行数 P 凹幂增长的倍率：

<Latex math = "E = E_{base} \cdot 2^{17} \cdot \left(\frac{P}{2048}\right)^{k}, \quad k=\begin{cases}0.70\quad(\text{奥法浑天仪就绪且 }P>2048)\\ 0.90\quad(\text{其他情况})\end{cases}" />

* 指数小于 1，因此并行越高，单位并行的启动耗能越低。连接供能就绪的 <ItemLink id="gtladditions:arcanic_armillary" /> 后，并行超过 2048 时指数由 0.90 降至 0.70。
* 星阵压缩的启动耗能固定为 9,223,372,036,854,775,807 EU，不随并行变化。

</Column>

<Column gap="2" fullWidth={true}>

### 星阵压缩

* 压缩配方只在基础材料与启动氢氦条件匹配后启动，随后从已绑定的无线电网一次性抽取 9,223,372,036,854,775,807 EU 作为启动耗能。氢氦超量只会浪费多余气体。
* 在 30 秒的压缩窗口内，投入宇宙渲染区域的普通 <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> 实体会被收束。
* 每完整 1024 个星阵尝试产出 1 个 <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} />；若压缩配方连续接上下一轮，未凑整的星阵会继续保留。
* 在本轮星阵压缩运行期间，所连 <ItemLink id="gtladditions:arcanic_armillary" /> 还可同步执行 10 秒一轮的奥法注入，通过常规输入总线高并行量产 <ItemLink id="gtladditions:compressed_astral_array" /> 与 <ItemLink id="gtladditions:create_data" />。
* 若下一次检测未能继续运行压缩配方、机器被暂停，或输出条件无法继续接收压缩结果，暂存的星阵和未能输出的结果都会湮灭。
* 产出概率基础为 30%，并在嵌入 42,432 个星阵时达到 100%。公式为：

<Latex math = "产出概率 = \min(100\%, 30\% + 70\% \cdot (\frac{count}{42,432})^{1.5})" />

<Recipe id="gtladditions:compressed_astral_array/compressed_astral_array" />

</Column>

</Column>
