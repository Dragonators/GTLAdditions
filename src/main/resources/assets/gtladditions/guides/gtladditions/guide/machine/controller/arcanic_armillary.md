---
navigation:
  title: Arcanic Armillary
  icon: arcanic_armillary
  parent: machine/controller/multiblock_controller.md
  position: 49
categories:
  - multiblock controller
item_ids:
  - gtladditions:arcanic_armillary
---

# Arcanic Armillary

<BlockImage id="gtladditions:arcanic_armillary" scale="8"/>

<Column gap="15" fullWidth={true}>

<Column gap="2" fullWidth={true}>

* <ItemLink id="gtladditions:arcanic_armillary" /> is a companion module installed concentrically around an <ItemLink id="gtladditions:arcanic_astrograph" />, with its controller placed 22 blocks directly in front of the Astrograph controller.
* Powered directly by the Wireless Energy Network; automatically binds to the placer on placement, and can be rebound with right-click or unbound with left-click using a data stick.

</Column>

<Column gap="2" fullWidth={true}>

### H/He Injection, Parallel Extension, and Cosmic Bonus Drops

* Consumes 16A <Color color="#FF0000">**MAX**</Color> (34,359,738,368 EU/t) of injection upkeep power per tick.
* While upkeep power is active (or while running Arcanic Injection), the connected <ItemLink id="gtladditions:arcanic_astrograph" /> enters injection-enhanced mode:
  * When starting Cosmos Simulation or Astral Array Compression, the Astrograph no longer uses its internal gas buffers and instead draws exactly 1,024,000,000 mB of <FluidLink id="gtceu:hydrogen" /> and 1,024,000,000 mB of <FluidLink id="gtceu:helium" /> directly from the <ItemLink id="gtladditions:arcanic_armillary" />'s fluid input hatches at startup, maintaining a `100%` startup chance (exempt from overflow penalties);
  * Extends the Astrograph's maximum parallel cap by 3 additional tiers from `2,147,483,647` to `17,179,871,232` (reached at `208,464` embedded arrays);
  * Lowers the parallel growth exponent of Cosmos Simulation startup EU from `0.90` to `0.70`: startup EU at `2,147,483,647` parallel is only `1/16` of standalone (see the <ItemLink id="gtladditions:arcanic_astrograph" /> page for details);
  * Unlocks per-cycle **Cosmic Bonus Drops** on every successful Cosmos Simulation cycle (Astral Array, Fishbig, Reaction Chamber, Compressed Astral Array, Ultimate Tea, and the 3 Classic Stargate blocks), scaling smoothly with further embedded arrays until all drops reach `100%` at `1,004,730,555,790` embedded arrays (see the <ItemLink id="gtladditions:arcanic_astrograph" /> page for details).

</Column>

<Column gap="2" fullWidth={true}>

### Arcanic Injection

* Only while the connected <ItemLink id="gtladditions:arcanic_astrograph" /> is running Astral Array Compression can <ItemLink id="gtladditions:arcanic_armillary" /> run the fixed 10-second (200-tick) Arcanic Injection recipe.
* Consumes 9,223,372,036,854,775,807 EU/t (`Long.MAX_VALUE` EU/t) per parallel; inherits the connected <ItemLink id="gtladditions:arcanic_astrograph" />'s current maximum parallel.
* Attempts to output 1 <ItemLink id="gtladditions:compressed_astral_array" /> or <ItemLink id="gtladditions:create_data" /> per parallel on completion, inheriting the connected <ItemLink id="gtladditions:arcanic_astrograph" />'s embedded array bonus (`30% ~ 100%`, reaching `100%` at `42,432` embedded arrays).

<Row>
<Recipe id="gtladditions:arcanic_astral_injection/arcanic_astral_injection" />
<Recipe id="gtladditions:arcanic_astral_injection/create_data" />
</Row>

</Column>

</Column>
