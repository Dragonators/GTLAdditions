---
navigation:
  title: Eye of Harmony and Arcanic Astrograph
  parent: modify/modify_index.md
  position: 1
categories:
  - modify
item_ids:
  - gtceu:eye_of_harmony
  - gtladditions:create_data
---

# Eye of Harmony and Arcanic Astrograph

<Column gap="15" fullWidth={true}>

<Row>
    <BlockImage id="gtceu:eye_of_harmony" scale="4" />

    <BlockImage id="gtladditions:arcanic_astrograph" scale="4" />
</Row>

<Column gap="2" fullWidth={true}>

* <ItemLink id="gtceu:eye_of_harmony" /> retains its default Hydrogen and Helium caching behavior without an artificial internal storage cap.
* When running standalone, excess Hydrogen or Helium in the internal cache of <ItemLink id="gtladditions:arcanic_astrograph" /> lowers the startup chance for **Cosmos Simulation** (yielding only Spacetime on failure), and both internal buffers are always completely emptied on startup.
* Once formed, the display shows the bound wireless energy network, startup energy cost, stored hydrogen, and stored helium.

</Column>

<Column gap="2" fullWidth={true}>

* Insert <ItemLink id="gtladditions:create_data" /> into the internal slot to convert all outputs of the base recipe into 31,457,280 mB of <FluidLink id="gtceu:raw_star_matter_plasma" />. The item is not consumed.

</Column>

<Row>
<Recipe id="gtladditions:world_data_scanner/creative_data" />
<Recipe id="gtladditions:arcanic_astral_injection/create_data" />
</Row>

</Column>
