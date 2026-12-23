---
navigation:
  title: 超时空装配线磁共振电路组装模块
  icon: suprachronal_assembly_resonatic_circuit_assembly_module
  parent: machine/controller/multiblock_controller.md
  position: 48
categories:
  - 多方块结构主机
item_ids:
  - gtladditions:suprachronal_assembly_resonatic_circuit_assembly_module
---

# 超时空装配线磁共振电路组装模块

<BlockImage id="gtladditions:suprachronal_assembly_resonatic_circuit_assembly_module" scale="8" />

<Column gap="15" fullWidth={true}>

<Column gap="2" fullWidth={true}>

* <ItemLink id="gtladditions:suprachronal_assembly_resonatic_circuit_assembly_module" /> 是 <ItemLink id="gtceu:suprachronal_assembly_line" /> 的模块机器，用来以更低成本批量生产 ULV 至 UIV 级磁共振电路（每次产出 5 个）。
* 需安装在 <ItemLink id="gtceu:suprachronal_assembly_line" /> 的模块位，并行上限由主机的并行控制仓决定；模块结构不需要也不接受 <ItemLink id="gtceu:data_receiver_hatch" />。
* 共享主机的 <ItemLink id="gtladditions:thread_modifier_hatch" />，随主机同步进入跨配方并行与并发模式。
* 机器支持激光仓输入、无损超频与批处理，且配方耗时减少 60%（0.4 倍）；进入跨配方模式后，模块自身安装 <ItemLink id="gtladditions:wireless_energy_network_input_terminal" /> 即可利用全部的无线电网。

</Column>

</Column>
