---
navigation:
  title: Arcanic Astrograph
  icon: arcanic_astrograph
  parent: machine/controller/multiblock_controller.md
  position: 22
categories:
  - multiblock controller
item_ids:
  - gtladditions:arcanic_astrograph
---

# Arcanic Astrograph

<BlockImage id="gtladditions:arcanic_astrograph" scale="8"/>

<Column gap="15" fullWidth={true}>

<Column gap="2" fullWidth={true}>

* <ItemLink id="gtladditions:arcanic_astrograph" /> is a denser miniature universe than <ItemLink id="gtceu:eye_of_harmony" />, with 2048 base parallel.
* The machine follows <ItemLink id="gtceu:eye_of_harmony" /> consumption rules: <ItemLink id="kubejs:quantum_chromodynamic_charge" />, <FluidLink id="gtceu:cosmic_element" />, and Cosmos Simulation startup EU all scale with parallel (startup EU along a concave power curve, see below), while startup Hydrogen and Helium consumption remains constant.
* Once formed, the UI shows the Arcanic Armillary connection, embedded <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> count, current maximum parallel, and Compressed Astral Array output chance. A standalone Astrograph also estimates the Cosmos Simulation startup chance from its stored gases, hidden during Astral Array Compression.
* Inserting <ItemLink id="gtladditions:create_data" /> into the controller GUI slot replaces all base outputs per parallel with 15,728,640 mB of <FluidLink id="gtceu:raw_star_matter_plasma" />.
* The startup EU shown in the UI estimates the Cosmos Simulation startup cost from the current circuit 1~4, maximum parallel, and Arcanic Armillary status; while Astral Array Compression is running, it shows that recipe's fixed startup cost instead.

</Column>

<Column gap="2" fullWidth={true}>

### Hydrogen/Helium Overflow and Armillary Injection

* When operating standalone, the machine drains <FluidLink id="gtceu:hydrogen" /> and <FluidLink id="gtceu:helium" /> from its fluid input hatches into its internal cache every 20 ticks (up to `2,147,483,647` mB per gas per cycle, stopping once stored gas reaches `34,359,738,352` mB).
* Cosmos Simulation or Astral Array Compression can start once both gases reach at least `1,024,000,000` mB, **consuming the entire internal Hydrogen and Helium cache** on startup.
* **Astral Array Compression** consumes the entire cache; excess Hydrogen and Helium go to waste.
* **Cosmos Simulation** has a `100%` startup chance with `1,024,000,000` mB of each gas. Overfilling either gas reduces the startup chance according to the following formula.

<Latex math = "P = \exp\left(-\left((30 \cdot r_H)^2 + (30 \cdot r_{He})^2\right)\right), \quad r = \frac{stored}{1,024,000,000} - 1" />

* When **Cosmos Simulation** fails the gas overflow check, the cycle produces only <FluidLink id="gtceu:spacetime" /> at completion, in the amount of **86,400 mB × startup chance × actual parallel**.
* With a powered <ItemLink id="gtladditions:arcanic_armillary" /> installed, both recipes instead draw exactly `1,024,000,000` mB of Hydrogen and Helium from the Armillary's fluid input hatches at startup.
* Cosmos Simulation then maintains a fixed `100%` startup chance, and Astral Array Compression avoids wasting gas.

</Column>

<Column gap="2" fullWidth={true}>

### Astral Array Bonus, 3 Extra Parallel Tiers, and Cosmic Bonus Drops

* <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> or <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} /> can be embedded by shift-right-clicking the controller; in addition, before each work cycle starts, the Arcanic Astrograph automatically absorbs all Astral Arrays and Compressed Astral Arrays from its input hatches.
* Parallel is calculated as:

<Latex math = "Maximum\ parallel = 2048 + 2^{\lfloor \log_{1.7}(8 \cdot count) \rfloor} \cdot 128" />

* In the formula, count is the current number of embedded <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} />. Each <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} /> counts as 1024.
* Standalone maximum parallel is capped at `2,147,483,647` (`Int.MAX_VALUE`, exponent tier 24); concentrically connecting a ready <ItemLink id="gtladditions:arcanic_armillary" /> unlocks 3 additional power-of-2 parallel tiers (up to exponent tier 27, `17,179,871,232`, reached at `208,464` embedded arrays).
* While a ready <ItemLink id="gtladditions:arcanic_armillary" /> is connected, every successful Cosmos Simulation cycle independently rolls **Cosmic Bonus Drops** once per cycle (unaffected by base parallel; still active with <ItemLink id="gtladditions:create_data" link={false} />). Arrays embedded beyond tier 24 (`42,432` arrays) smoothly boost every bonus drop chance from its base value `p₀` up to `100%` once embedded arrays reach `1,004,730,555,790` (where the unclamped parallel formula reaches `Long.MAX_VALUE`):

<Latex math = "u = \operatorname{clamp}\left(\frac{\log_{1.7}(8 \cdot count) - 24}{56 - 24},\ 0,\ 1\right), \quad p(count) = p_0^{1 - u^3}" />

* Cosmic Bonus Drop table and base per-cycle probabilities `p₀`:
  * <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} />: `0.8%` (1 / 125)
  * <ItemLink id="expatternprovider:fishbig" link={false} />: `0.4%` (1 / 250)
  * <ItemLink id="sgjourney:reaction_chamber" link={false} />: `0.016%` (1 / 6,250)
  * <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} />: `0.008%` (1 / 12,500)
  * <ItemLink id="gtlcore:ultimate_tea" link={false} />: `0.004%` (1 / 25,000)
  * <ItemLink id="sgjourney:classic_stargate_ring_block" link={false} />: `0.0008%` (1 / 125,000)
  * <ItemLink id="sgjourney:classic_stargate_chevron_block" link={false} />: `0.0005%` (1 / 200,000)
  * <ItemLink id="sgjourney:classic_stargate_base_block" link={false} />: `0.00004%` (1 / 2,500,000)
* The embedded Astral Array count is saved directly on the Arcanic Astrograph controller; breaking the controller no longer spills arrays onto the ground.

</Column>

<Column gap="2" fullWidth={true}>

### Cosmos Simulation Startup EU

* Each Cosmos Simulation cycle draws a one-time startup cost from the bound wireless energy network. The single startup cost (`E_base` below) follows <ItemLink id="gtceu:eye_of_harmony" /> rules: `5,277,655,810,867,200` EU with circuit 1, multiplied by 8 per circuit tier. The actual charge is then multiplied by a factor that grows concavely with the cycle's actual parallel `P`:

<Latex math = "E = E_{base} \cdot 2^{17} \cdot \left(\frac{P}{2048}\right)^{k}, \quad k=\begin{cases}0.70\quad(\text{Armillary ready and }P>2048)\\ 0.90\quad(\text{otherwise})\end{cases}" />

* Because the exponent is below 1, higher parallel costs less startup EU per parallel. With a ready <ItemLink id="gtladditions:arcanic_armillary" /> connected, the exponent drops from `0.90` to `0.70` above `2048` parallel.
* Astral Array Compression keeps its fixed `9,223,372,036,854,775,807` EU startup cost regardless of parallel.

</Column>

<Column gap="2" fullWidth={true}>

### Astral Array Compression

* The compression recipe starts only once the base materials and startup Hydrogen/Helium conditions are met, drawing a one-time 9,223,372,036,854,775,807 EU startup cost from the bound wireless energy network. Excess Hydrogen and Helium simply go to waste.
* During the 30-second compression window, ordinary <ItemLink id="gtladditions:astral_array" link={false} linkColor={true} /> item entities thrown into the cosmic render area are absorbed.
* Every complete 1024 arrays attempts to produce 1 <ItemLink id="gtladditions:compressed_astral_array" link={false} linkColor={true} />; if the compression recipe continues immediately into the next cycle, leftover arrays carry over.
* During an Astral Array Compression cycle, a connected <ItemLink id="gtladditions:arcanic_armillary" /> can simultaneously run 10-second Arcanic Injection cycles to mass-produce <ItemLink id="gtladditions:compressed_astral_array" /> and <ItemLink id="gtladditions:create_data" /> in high parallel through regular input buses.
* If the next recipe check cannot continue compression, the machine is paused, or the output can no longer accept compressed results, stored arrays and failed outputs are annihilated.
* The output chance starts at 30% and reaches 100% at 42,432 embedded arrays. Formula:

<Latex math = "Output\ chance = \min(100\%, 30\% + 70\% \cdot (\frac{count}{42,432})^{1.5})" />

<Recipe id="gtladditions:compressed_astral_array/compressed_astral_array" />

</Column>

</Column>
