---
navigation:
  title: Astral Array Compression Recipe
  parent: recipe/recipe_index.md
  position: 16
categories:
  - recipe
item_ids:
  - gtladditions:compressed_astral_array
---

# Astral Array Compression Recipe

<Column gap="15" fullWidth={true}>

<Column gap="2" fullWidth={true}>

* This is an exclusive <ItemLink id="gtladditions:arcanic_astrograph" /> recipe.
* The compression recipe starts only once the base materials and startup Hydrogen/Helium conditions are met, drawing a one-time 9,223,372,036,854,775,807 EU startup cost from the bound wireless energy network.
* During the 30-second compression window, ordinary <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> item entities thrown into the cosmic render area are absorbed. Every complete 1024 arrays attempts to produce 1 <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} />; if the compression recipe continues immediately into the next cycle, leftover arrays carry over.
* If the next recipe check cannot continue compression, the machine is paused, or the output can no longer accept compressed results, stored arrays and failed outputs are annihilated.
* The output chance starts at 30% and reaches 100% at 42,432 embedded arrays. Formula:

<Latex math = "Output\ chance = \min(100\%, 30\% + 70\% \cdot (\frac{count}{42,432})^{1.5})" />

<Recipe id="gtladditions:compressed_astral_array/compressed_astral_array" />

</Column>

<Column gap="2" fullWidth={true}>

## Arcanic Injection

* Once an <ItemLink id="gtladditions:arcanic_astrograph" /> is connected to a running <ItemLink id="gtladditions:arcanic_armillary" /> module, the Armillary can start fixed 10-second Arcanic Injection cycles from its own inputs while the host runs Astral Array Compression, inheriting the host's maximum parallel cap and Compressed Astral Array output chance.

<Recipe id="gtladditions:arcanic_astral_injection/arcanic_astral_injection" />

</Column>

<Column gap="2" fullWidth={true}>

## Concurrent Mode

* Placing 1 <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} /> in the compressed array slot of the <ItemLink id="gtladditions:thread_modifier_hatch" /> automatically upgrades compatible multiblock machines to Concurrent Mode;
* Placing it in the internal controller slot of <ItemLink id="gtladditions:taixu_turbid_array" /> also enables Concurrent Mode while keeping 100% success rates.
* Up to 64 recipes each hold a concurrent process and run independently and asynchronously.
* See <ItemLink id="gtladditions:thread_modifier_hatch" /> for the detailed rules.

</Column>

</Column>
