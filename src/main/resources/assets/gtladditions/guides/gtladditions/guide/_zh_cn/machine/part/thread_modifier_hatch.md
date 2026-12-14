---
navigation:
  title: Ω-天球分歧引擎
  icon: thread_modifier_hatch
  parent: machine/part/machine_part_index.md
  position: 19
categories:
  - 机器仓室
item_ids:
  - gtladditions:thread_modifier_hatch
  - gtladditions:astral_array
---

# Ω-天球分歧引擎

<Column gap="15" fullWidth={true}>

<BlockImage id="gtladditions:thread_modifier_hatch" scale="8" />

<Column gap="2" fullWidth={true}>

* Ω-天球分歧引擎提供线程修改能力。
* 它同时支持兼容的非跨配方模式控制器和兼容的跨配方模式控制器。
* 安装到兼容的非跨配方模式控制器后，该机器会获得跨配方并行能力。
* 安装到兼容的跨配方模式控制器后，该机器会获得额外线程。

</Column>

<Column gap="2" fullWidth={true}>

## 星阵

* GUI 右侧有两个相互独立的槽位，可同时使用：上方槽位放入普通 <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} />，最多 64 个，提供额外线程；下方槽位放入 <ItemLink id="gtladditions:compressed_astral_array" />，最多 1 个，仅用于开启并发模式，不提供线程。
* 每个 <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> 提供 64 基础线程。
* 额外线程总数按以下公式计算，其中 `n` 为 <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> 数量，`m` 为当前线程倍率：

<Latex math = "额外线程总数 = n * 64 * m" />

* 当前线程倍率由安装目标决定，会显示在该仓室 GUI 中。
* 对非跨配方模式控制器，这个额外线程总数就是启用跨配方并行后的线程数。
* 对已有跨配方模式的控制器，这个额外线程总数会追加到机器原有线程上。

</Column>

<Column gap="2" fullWidth={true}>

## 并发模式

* 在压缩星阵槽放入 1 个 <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} /> 后，兼容的机器自动进入并发模式。
* 压缩星阵本身不提供线程，普通星阵槽中的 <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> 照常提供额外线程。
* 并发模式最多同时运行 64 个并发进程，每条配方最多占用 1 个进程（<ItemLink id="gtladditions:heart_of_the_cosmos" /> 和 <ItemLink id="gtladditions:taixu_turbid_array" /> 除外）。
* 各进程独立异步推进执行。
* 每个进程都拥有原跨配方模式下机器的总并行数。其中 `P` 为机器并行，`T` 为当前生效线程（机器原有线程加上普通星阵提供的额外线程）：

<Latex math = "单进程并行 = P * T" />

* 有线供电时，所有进程共享整机的剩余功率，在 `Long.MAX_VALUE` 以内同时提供**无损超频**与**无损 1toc**。
* 无线供电直接从无线电网扣能，按 1 tick 跑满一轮单进程并行（`P × T`）所需功率分两档：
  * 未达到 `Long.MAX_VALUE` 时，同样提供**无损超频**与**无损 1toc**，额外并行最高吃到 `Long.MAX_VALUE`；
  * 超出 `Long.MAX_VALUE` 时，功率仍可突破 `Long.MAX_VALUE`，但**只提供无损超频**（把一轮 `P × T` 无损压至 1 tick），不再因功率继续增加并行。
* 为了减少高频结算，每个进程都会自动开启批处理（取机器设置的最短耗时），不改变实际速率。与原跨配方并行不同的是，每个进程不再强制跑满最短耗时（可至 1 tick）。可配置维护仓的耗时倍率原样生效。
* <ItemLink id="gtladditions:exotic_chemical_complex" />、<ItemLink id="gtladditions:nexus_satellite_factory_mk1" /> 系列模块、<ItemLink id="gtceu:advanced_infinite_driller" />、已废弃的旧版机器，以及已有 GTLAdditions 上位替代或规划替换的 GTLCore 机器（渔场、大型温室、石化工厂、木化工厂、冷却塔、进阶集成矿石处理厂、PCB工厂、超级冶炼炉、进阶熔炉、压缩核聚变 MK-V、超级粒子对撞机、创造之门、创造聚合仪及已被枢纽卫星工厂覆盖的大型加工机）均不支持并发模式；在不支持并发模式的机器上放入压缩星阵时，仓室 GUI 会给出提示。

</Column>

<Column gap="2" fullWidth={true}>

> 该仓室不可共享。移除机器时，内部的星阵与压缩星阵会被清理掉落。

</Column>

</Column>