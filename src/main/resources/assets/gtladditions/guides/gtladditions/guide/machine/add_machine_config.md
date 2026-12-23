---
navigation:
  title: GTLAdditions Machine Settings
  parent: machine/machine_index.md
  position: 4
categories:
  - machine
---

# GTLAdditions Machine Settings

<Column gap="20" fullWidth={true}>

<Column gap="2" fullWidth={true}>

This page describes the fixed processing settings used by GTLAdditions machines with cross-recipe, multi-recipe, or special parallel behavior. Even distribution mode and greedy mode are not player-selectable config options; they are fixed by machine registration and recipe logic.

Two settings can be adjusted in-game: **minimum recipe duration** in the GUI of supported cross-recipe machines, and **Concurrent Mode** when a <ItemLink id="gtladditions:compressed_astral_array" /> is inserted into an <ItemLink id="gtladditions:thread_modifier_hatch" /> (or the internal slot of <ItemLink id="gtladditions:taixu_turbid_array" />) on compatible machines. Actual parallel is also affected by machine parallel, thread hatches, coils, modules, wireless energy, or machine-specific state.

Machines that do not natively have cross-recipe mode (including several GTLAdditions machines and most external machines modified by this mod) require an <ItemLink id="gtladditions:thread_modifier_hatch" /> before their even distribution or greedy cross-recipe mode is enabled; see [Cross-Recipe Parallel Modifications](../modify/cross_recipe_parallel_modifications.md) for the external modification list.

</Column>

<Column gap="2" fullWidth={true}>

## Minimum Recipe Duration Setting

> Some GTLAdditions cross-recipe machines can adjust this through the minimum recipe duration button in the GUI.\
> Default value is 20t, with a minimum of 10t and a maximum of 200t.\
> It only controls the minimum duration of the final combined recipe (or the batching target duration for each process in Concurrent Mode, without forcing processes to run the full duration). It does not decide whether the machine belongs to the even distribution setting, greedy setting, or special setting.

</Column>

<Column gap="2" fullWidth={true}>

## Even Distribution Mode

> Machines in even distribution mode attempt to process every recipe that can currently run.\
> When assigning parallel, the machine tries to spread available parallel as evenly as possible across each runnable recipe.\
> The total parallel limit is usually determined by machine parallel and thread count; some machines override base threads, base parallel, or per-recipe limits through their own mechanics.

GTLAdditions-owned machines:

<Row>
    <BlockImage id="gtladditions:lucid_etchdreamer" scale="3" />
    <BlockImage id="gtladditions:astral_convergence_nexus" scale="3" />
    <BlockImage id="gtladditions:nebula_reaper" scale="3" />
    <BlockImage id="gtladditions:arcane_cache_vault" scale="3" />
    <BlockImage id="gtladditions:biological_simulation_laboratory" scale="3" />
</Row>

<Row>
    <BlockImage id="gtladditions:quantum_syphon_matrix" scale="3" />
    <BlockImage id="gtladditions:fuxi_bagua_heaven_forging_furnace" scale="3" />
    <BlockImage id="gtladditions:antientropy_condensation_center" scale="3" />
    <BlockImage id="gtladditions:taixu_turbid_array" scale="3" />
    <BlockImage id="gtladditions:inferno_cleft_smelting_vault" scale="3" />
</Row>

<Row>
    <BlockImage id="gtladditions:dimension_focus_infinity_crafting_array" scale="3" />
    <BlockImage id="gtladditions:primordial_evolution_nexus" scale="3" />
    <BlockImage id="gtladditions:biosphere_iii" scale="3" />
    <BlockImage id="gtladditions:garden_of_hermes" scale="3" />
</Row>

External machines changed by this mod to use even distribution mode:

<Row>
    <BlockImage id="gtceu:fishing_ground" scale="3" />
    <BlockImage id="gtceu:large_greenhouse" scale="3" />
</Row>

Notes:

* <ItemLink id="gtladditions:biological_simulation_laboratory" /> unlocks cross-recipe even distribution when holding a <ItemLink id="gtceu:nan_certificate" />; <ItemLink id="gtladditions:taixu_turbid_array" /> unlocks cross-recipe even distribution with embedded Astral Arrays and uses a fixed 20t duration.
* <ItemLink id="gtladditions:garden_of_hermes" /> is centrally powered by <ItemLink id="gtladditions:biosphere_iii" />, inheriting host coil parallel and threads while processing Greenhouse and Fishing Ground recipes together.

</Column>

<Column gap="2" fullWidth={true}>

## Greedy Mode

> Machines in greedy mode attempt to spend the remaining parallel on the first matched recipe that can actually accept inputs.\
> Only when the current recipe cannot accept more parallel, or lacks inputs, does the machine continue to later recipes.\
> This mode is not meant to spread work evenly; it concentrates work into one or a few recipes whenever possible.

GTLAdditions-owned machines:

<Row>
    <BlockImage id="gtladditions:draconic_collapse_core" scale="3" />
    <BlockImage id="gtladditions:titan_crip_earthbore" scale="3" />
    <BlockImage id="gtladditions:skeleton_shift_rift_engine" scale="3" />
    <BlockImage id="gtladditions:apocalyptic_quantum_warp_matrix" scale="3" />
    <BlockImage id="gtladditions:heart_of_the_cosmos" scale="3" />
</Row>

<Row>
    <BlockImage id="gtladditions:suprachronal_assembly_resonatic_circuit_assembly_module" scale="3" />
</Row>

External machines changed by this mod to use the greedy setting:

<Row>
    <BlockImage id="gtceu:a_mass_fabricator" scale="3" />
    <BlockImage id="gtceu:dimensionally_transcendent_mixer" scale="3" />
    <BlockImage id="gtceu:suprachronal_assembly_line" scale="3" />
    <BlockImage id="gtceu:nano_core" scale="3" />
</Row>

<Row>
    <BlockImage id="gtceu:uev_compressed_fusion_reactor" scale="3" />
    <BlockImage id="gtceu:petrochemical_plant" scale="3" />
    <BlockImage id="gtceu:pcb_factory" scale="3" />
    <BlockImage id="gtceu:advanced_integrated_ore_processor" scale="3" />
    <BlockImage id="gtceu:advanced_neutron_activator" scale="3" />
</Row>

<Row>
    <BlockImage id="gtceu:component_assembly_line" scale="3" />
    <BlockImage id="gtceu:atomic_energy_excitation_plant" scale="3" />
    <BlockImage id="gtceu:huge_incubator" scale="3" />
    <BlockImage id="gtceu:advanced_sps_crafting" scale="3" />
    <BlockImage id="gtceu:wood_distillation" scale="3" />
</Row>

<Row>
    <BlockImage id="gtceu:advanced_rare_earth_centrifugal" scale="3" />
    <BlockImage id="gtceu:gravitation_shockburst" scale="3" />
    <BlockImage id="gtceu:super_particle_collider" scale="3" />
    <BlockImage id="gtceu:matter_fabricator" scale="3" />
</Row>

GTLCore multi-recipe machines whose structure or thread hatch support is extended by this mod:

<Row>
    <BlockImage id="gtceu:cooling_tower" scale="3" />
    <BlockImage id="gtceu:mega_distillery" scale="3" />
    <BlockImage id="gtceu:holy_separator" scale="3" />
    <BlockImage id="gtceu:field_extruder_factory" scale="3" />
    <BlockImage id="gtceu:mega_canner" scale="3" />
</Row>

<Row>
    <BlockImage id="gtceu:mega_wiremill" scale="3" />
    <BlockImage id="gtceu:mega_presser" scale="3" />
    <BlockImage id="gtceu:mega_extractor" scale="3" />
    <BlockImage id="gtceu:mega_fluid_heater" scale="3" />
    <BlockImage id="gtceu:advanced_multi_smelter" scale="3" />
    <BlockImage id="gtceu:super_blast_smelter" scale="3" />
</Row>

Notes:

* <ItemLink id="gtladditions:heart_of_the_cosmos" /> uses greedy allocation in normal cross-recipe mode with a fixed 20t duration; at tier 3 in Concurrent Mode, the same recipe may occupy up to 64 spacetime-resonance processes.
* <ItemLink id="gtladditions:apocalyptic_quantum_warp_matrix" /> uses greedy allocation in finite mode; after reaching 4 hours of runtime, full Astral Arrays, and binding to a running <ItemLink id="gtladditions:time_space_distorter" />, it enters infinite mode with independent infinite parallel per recipe.
* <ItemLink id="gtladditions:suprachronal_assembly_resonatic_circuit_assembly_module" /> shares its host <ItemLink id="gtceu:suprachronal_assembly_line" />'s <ItemLink id="gtladditions:thread_modifier_hatch" />: it uses greedy allocation (minimum duration 20t) when the host has the hatch, and switches into Concurrent Mode when the host's hatch holds a <ItemLink id="gtladditions:compressed_astral_array" />.

</Column>

<Column gap="2" fullWidth={true}>

## Independent Parallel And Special Settings

> These machines are not just total-parallel even distribution or greedy assignment.\
> They calculate runnable recipes based on each recipe, module host state, wireless energy, special hatches, or machine-specific conditions.\
> Some of them behave as special infinite-parallel machines, while still being limited by input, output, energy, or machine state.

GTLAdditions-owned machines:

<Row>
    <BlockImage id="gtladditions:space_scaling_instrument" scale="3" />
    <BlockImage id="gtladditions:forge_of_the_antichrist" scale="3" />
    <BlockImage id="gtladditions:heliofusion_exoticizer" scale="3" />
    <BlockImage id="gtladditions:helioflare_power_forge" scale="3" />
    <BlockImage id="gtladditions:heliofluix_melting_core" scale="3" />
</Row>

<Row>
    <BlockImage id="gtladditions:heliothermal_plasma_fabricator" scale="3" />
    <BlockImage id="gtladditions:heliophase_leyline_crystallizer" scale="3" />
    <BlockImage id="gtladditions:subspace_corridor_nexus_industrial_array" scale="3" />
    <BlockImage id="gtladditions:nexus_satellite_factory_mk1" scale="3" />
    <BlockImage id="gtladditions:nexus_satellite_factory_mk2" scale="3" />
</Row>

<Row>
    <BlockImage id="gtladditions:nexus_satellite_factory_mk3" scale="3" />
    <BlockImage id="gtladditions:nexus_satellite_factory_mk4" scale="3" />
    <BlockImage id="gtladditions:space_infinity_integrated_ore_processor" scale="3" />
    <BlockImage id="gtladditions:macro_atomic_resonant_fragment_stripper" scale="3" />
    <BlockImage id="gtladditions:subatomic_transmutatioon_core" scale="3" />
</Row>

<Row>
    <BlockImage id="gtladditions:exotic_chemical_complex" scale="3" />
</Row>

External machines with special handling added by this mod:

<Row>
    <BlockImage id="gtceu:integrated_ore_processor" scale="3" />
    <BlockImage id="gtceu:door_of_create" scale="3" />
    <BlockImage id="gtceu:create_aggregation" scale="3" />
    <BlockImage id="gtceu:molecular_assembler_matrix" scale="3" />
    <BlockImage id="gtceu:advanced_infinite_driller" scale="3" />
</Row>

Notes:

* At tier 1, only the Synthesis Nexus of the <ItemLink id="gtladditions:exotic_chemical_complex" /> runs, and all recipes count toward its even-distribution limit. At tier 2, all 12 outer units activate automatically, each with its own even-distribution limit that by default counts only UV and higher recipes. At tier 3, parallel is infinite by default, outer units can use manual limits, and all units can individually select Large Chemical Reactor, Deep Chemical Distortion, or PCB Factory recipes.
* <ItemLink id="gtladditions:subatomic_transmutatioon_core" /> converts blocks through the ME Transmutation Bus Hatch. Coil temperature and the installed card determine the conversion capacity per cycle; the card determines the cycle duration.
* Subspace Corridor Nexus modules use even distribution before the special state is unlocked; after that, they calculate each recipe independently and use special per-recipe parallel limits.
* Forge of the Antichrist and its modules calculate runnable recipes separately, with behavior affected by the host's output multiplier, wireless energy, and module rules (<ItemLink id="gtladditions:heliofusion_exoticizer" /> locks onto and runs a single recipe).
* Space Scaling Instrument, Space Infinity Integrated Ore Processor, and Macro Atomic Resonant Fragment Stripper calculate parallel independently for each recipe (Star Core Stripper on the Macro Atomic Resonant Fragment Stripper is capped by its calculated parallel, while Element Copying runs with independent infinite parallel per recipe).
* Dimension Focus Infinity Crafting Array itself belongs to even distribution; as a Molecular Assembler Matrix module, it enables special infinity crafting behavior for that host.
* Door of Creation, Creative Aggregator, Integrated Ore Processor, and Advanced Infinite Driller are special external-machine modifications and should not be read as either of the first two fixed cross-recipe allocation settings.

</Column>

<Column gap="2" fullWidth={true}>

## Relationship With Concurrent Mode

> Inserting a <ItemLink id="gtladditions:compressed_astral_array" /> into the compressed array slot of an <ItemLink id="gtladditions:thread_modifier_hatch" /> (or the internal slot of <ItemLink id="gtladditions:taixu_turbid_array" />) switches compatible machines into **Concurrent Mode**.\
> Concurrent Mode no longer draws from the shared even-distribution or greedy parallel pool. Instead, up to 64 processes advance asynchronously, and each process independently receives the machine's full cross-recipe parallel (`machine parallel × effective threads`).\
> See [Ω-Spheres Divergence Engine](part/thread_modifier_hatch.md) for power rules, batching behavior, and the list of machines that do not support Concurrent Mode.

</Column>

</Column>
