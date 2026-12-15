---
navigation:
  title: 鸿蒙之眼与奥术星图
  parent: modify/modify_index.md
  position: 1
categories:
  - 魔改
item_ids:
  - gtceu:eye_of_harmony
  - gtladditions:create_data
---

# 鸿蒙之眼与奥术星图

<Column gap="15" fullWidth={true}>

<Row>
    <BlockImage id="gtceu:eye_of_harmony" scale="4" />

    <BlockImage id="gtladditions:arcanic_astrograph" scale="4" />
</Row>

<Column gap="2" fullWidth={true}>

* <ItemLink id="gtceu:eye_of_harmony" /> 保持原版氢、氦输入缓存逻辑，无额外内部上限。
* <ItemLink id="gtladditions:arcanic_astrograph" /> 独立运行时，内部氢氦缓存超量会降低**宇宙模拟**的启动成功率（失败时仅产出时空），并始终在启动时全部清空。
* 成型后机器显示屏会显示当前绑定无线电网、启动耗能、氢储量和氦储量。

</Column>

<Column gap="2" fullWidth={true}>

* 在内部槽位放入 <ItemLink id="gtladditions:create_data" />，以使基础配方的全部产物转换为 15,728,640 mB <FluidLink id="gtceu:raw_star_matter_plasma" />。该物品不会被消耗。

</Column>

<Row>
<Recipe id="gtladditions:world_data_scanner/creative_data" />
<Recipe id="gtladditions:arcanic_astral_injection/create_data" />
</Row>

</Column>
