---
navigation:
  title: Ω-Spheres Divergence Engine
  icon: thread_modifier_hatch
  parent: machine/part/machine_part_index.md
  position: 19
categories:
  - machine part hatch
item_ids:
  - gtladditions:thread_modifier_hatch
  - gtladditions:astral_array
---

# Ω-Spheres Divergence Engine

<Column gap="15" fullWidth={true}>

<BlockImage id="gtladditions:thread_modifier_hatch" scale="8" />

<Column gap="2" fullWidth={true}>

* Ω-Spheres Divergence Engine provides thread modification capability.
* It supports both compatible non-cross-recipe controllers and compatible cross-recipe controllers.
* When installed on a compatible non-cross-recipe controller, that machine gains cross-recipe parallelization capability.
* When installed on a compatible controller that already has cross-recipe mode, that machine gains extra threads.

</Column>

<Column gap="2" fullWidth={true}>

## Astral Arrays

* The GUI has two independent slots on the right that can be used together: the upper slot takes ordinary <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} />, up to 64, which provide extra threads; the lower slot takes <ItemLink id="gtladditions:compressed_astral_array" />, up to 1, which only enables Concurrent Mode and provides no threads.
* Each <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> provides 64 base threads.
* The total extra threads are calculated by the following formula, where `n` is the number of <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> and `m` is the current thread multiplier:

<Latex math = "Extra\ threads = n * 64 * m" />

* The current thread multiplier is determined by the installation target and is displayed in this hatch's GUI.
* For non-cross-recipe controllers, this extra thread total becomes the thread count after cross-recipe parallelization is enabled.
* For controllers that already have cross-recipe mode, this extra thread total is added to the machine's original threads.

</Column>

<Column gap="2" fullWidth={true}>

## Concurrent Mode

* With 1 <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} /> in the compressed array slot, compatible machines enter Concurrent Mode automatically.
* The Compressed Astral Array adds no threads, while the <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> in the ordinary slot keep providing extra threads.
* Concurrent Mode supports up to 64 simultaneous processes. Each recipe can use at most one process, except in the <ItemLink id="gtladditions:heart_of_the_cosmos" /> and the <ItemLink id="gtladditions:taixu_turbid_array" />.
* Each process advances and executes independently and asynchronously.
* Each process gets the machine's full parallel from the original cross-recipe mode, where `P` is the machine parallel and `T` is the current effective threads (the machine's original threads plus the extra threads from ordinary arrays):

<Latex math = "Process\ parallel = P * T" />

* With wired power, all processes share the machine's remaining power, providing both **lossless overclocking** and **lossless 1toc** within `Long.MAX_VALUE`.
* With wireless power, energy is drawn directly from the wireless network in two tiers based on the power needed to finish one round of `P × T` in 1 tick:
  * Below `Long.MAX_VALUE`, it provides both **lossless overclocking** and **lossless 1toc**, scaling extra parallel up to `Long.MAX_VALUE`;
  * Above `Long.MAX_VALUE`, power can exceed `Long.MAX_VALUE`, but it provides **lossless overclocking only** (compressing one round of `P × T` to 1 tick) and does not add further parallel from extra power.
* To avoid frequent small batches, every process automatically enables batching (using the machine's configured minimum duration) without changing actual throughput. Unlike the original cross-recipe mode, processes are no longer forced to run the full minimum duration (down to 1 tick). Configurable maintenance hatch duration multipliers apply as usual.
* <ItemLink id="gtladditions:exotic_chemical_complex" />, <ItemLink id="gtladditions:nexus_satellite_factory_mk1" /> series modules, <ItemLink id="gtceu:advanced_infinite_driller" />, discontinued legacy machines, and GTLCore machines superseded by GTLAdditions upgrades (Fishing Ground, Large Greenhouse, Petrochemical Plant, Wood Distillation Plant, Cooling Tower, Advanced Integrated Ore Processor, PCB Factory, Super Blast Smelter, Advanced Multi Smelter, UEV Compressed Fusion Reactor, Super Particle Collider, Door of Creation, Creative Aggregator, and the mega processing machines covered by Nexus Satellite Factories) do not support Concurrent Mode; inserting a Compressed Astral Array on a machine without Concurrent Mode support shows a notice in the hatch GUI.

</Column>

<Column gap="2" fullWidth={true}>

> This hatch cannot be shared. When the machine is removed, the internal Astral Arrays and Compressed Astral Array are cleared and dropped.

</Column>

</Column>