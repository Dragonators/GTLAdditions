package com.gtladd.gtladditions.common.machine.multiblock.controller

import com.google.common.collect.Iterators
import com.google.common.collect.PeekingIterator
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability
import com.gregtechceu.gtceu.api.capability.recipe.IO
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.data.chemical.material.Material
import com.gregtechceu.gtceu.api.gui.fancy.ConfiguratorPanel
import com.gregtechceu.gtceu.api.gui.fancy.TabsWidget
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.api.machine.feature.IDropSaveMachine
import com.gregtechceu.gtceu.api.machine.feature.IMachineLife
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.content.Content
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient
import com.gregtechceu.gtceu.utils.FormattingUtil
import com.gtladd.gtladditions.api.machine.feature.IStructureTierMachine
import com.gtladd.gtladditions.api.machine.feature.StructureTierSpec
import com.gtladd.gtladditions.api.machine.feature.TierCondition
import com.gtladd.gtladditions.api.machine.feature.TierCost
import com.gtladd.gtladditions.api.machine.feature.TierRequirement
import com.gtladd.gtladditions.api.machine.gui.StructureTierPage
import com.gtladd.gtladditions.api.machine.logic.concurrent.ConcurrentLookupScope
import com.gtladd.gtladditions.api.machine.logic.concurrent.ConcurrentProcess
import com.gtladd.gtladditions.api.machine.logic.concurrent.ConcurrentRecipeEngine
import com.gtladd.gtladditions.api.machine.logic.concurrent.IConcurrentRecipeLogic
import com.gtladd.gtladditions.api.machine.multiblock.GTLAddWorkableElectricMultipleRecipesMachine
import com.gtladd.gtladditions.api.machine.trait.IWirelessNetworkEnergyHandler
import com.gtladd.gtladditions.api.recipe.ChanceParallelLogic
import com.gtladd.gtladditions.api.recipe.WirelessGTRecipe
import com.gtladd.gtladditions.common.data.ParallelData
import com.gtladd.gtladditions.common.data.StructureRenderType
import com.gtladd.gtladditions.common.items.GTLAddItems
import com.gtladd.gtladditions.common.machine.multiblock.controller.HeartOfTheUniverse.Companion.HeartOfTheUniverseLogic
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.HeartBlockLayout
import com.gtladd.gtladditions.common.machine.trait.StructureModifyTrait
import com.gtladd.gtladditions.common.machine.trait.StructureTierTrait
import com.gtladd.gtladditions.common.material.GTLAddMaterial
import com.gtladd.gtladditions.utils.ComponentExtensions.literal
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.gtladd.gtladditions.utils.recipe.MachineUtil
import com.gtladd.gtladditions.utils.recipe.RecipeCalculationHelper
import com.lowdragmc.lowdraglib.side.fluid.FluidStack
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced
import com.lowdragmc.lowdraglib.syncdata.annotation.DropSaved
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder
import it.unimi.dsi.fastutil.longs.LongArrayList
import it.unimi.dsi.fastutil.objects.ObjectArrayList
import it.unimi.dsi.fastutil.objects.ObjectLongPair
import it.unimi.dsi.fastutil.objects.Reference2IntArrayMap
import it.unimi.dsi.fastutil.objects.Reference2IntMap
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import org.gtlcore.gtlcore.api.machine.IGTLRenderDisabled
import org.gtlcore.gtlcore.api.recipe.IParallelLogic
import org.gtlcore.gtlcore.api.recipe.RecipeExtensionCopier
import org.gtlcore.gtlcore.api.recipe.RecipeResult
import org.gtlcore.gtlcore.api.recipe.RecipeRunnerHelper
import org.gtlcore.gtlcore.common.data.GTLMaterials.DimensionallyTranscendentResidue
import org.gtlcore.gtlcore.common.data.GTLMaterials.ExcitedDtec
import org.gtlcore.gtlcore.common.data.GTLMaterials.ExcitedDtsc
import org.gtlcore.gtlcore.common.data.GTLMaterials.Miracle
import java.math.BigDecimal
import java.math.BigInteger
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToLong

class HeartOfTheCosmos(holder: IMachineBlockEntity) :
    HeartOfTheUniverse(holder),
    IStructureTierMachine,
    IDropSaveMachine,
    IMachineLife {

    private val structureModify = StructureModifyTrait(this, StructureRenderType.HEART) {
        structureTierTrait.onStructureRestored()
    }

    @field:Persisted
    @field:DescSynced
    override val structureTierTrait: StructureTierTrait =
        StructureTierTrait(this, HeartBlockLayout.tiers, structureModify, onTierSynced = { onConcurrentStateChanged() })

    @field:Persisted
    @field:DropSaved
    var annihilatedPlanes = 0L

    val structureTier: Int
        get() = structureTierTrait.structureTier

    // ========================================
    // Core overrides
    // ========================================

    override fun createRecipeLogic(vararg args: Any): RecipeLogic = HeartOfTheCosmosLogic(this)

    override fun getRecipeLogic(): HeartOfTheCosmosLogic = super.getRecipeLogic() as HeartOfTheCosmosLogic

    override fun checkPattern(): Boolean = structureTierTrait.checkPattern()

    override fun supportsConcurrentMode(): Boolean = true

    override fun isConcurrentEnabled(): Boolean = structureTier == 3 && super.isConcurrentEnabled()

    // ========================================
    // Structure tier
    // ========================================

    override fun tierRequirement(tier: Int): TierRequirement? = TIER_SPEC.requirement(tier)

    class PlaneCountCondition(private val threshold: Long) : TierCondition {
        override fun test(machine: IStructureTierMachine): Boolean = (machine as HeartOfTheCosmos).annihilatedPlanes >= threshold

        override fun describe(machine: IStructureTierMachine): Component =
            "gtladditions.structure_tier.condition.planes".toComponent(
                FormattingUtil.formatNumbers((machine as HeartOfTheCosmos).annihilatedPlanes),
                FormattingUtil.formatNumbers(threshold)
            )

        override fun describeRequirement(): Component =
            "gtladditions.structure_tier.condition.planes.required".toComponent(FormattingUtil.formatNumbers(threshold))
    }

    // ========================================
    // Lifecycle
    // ========================================

    override fun onStructureFormed() {
        super.onStructureFormed()
        structureTierTrait.onStructureFormed()
    }

    override fun onStructureInvalid() {
        super.onStructureInvalid()
        structureTierTrait.onStructureInvalid()
    }

    override fun onMachineRemoved() {
        structureTierTrait.onMachineRemoved()
    }

    // ========================================
    // Persistence
    // ========================================

    override fun saveBreak(): Boolean = structureTierTrait.hasDropData || annihilatedPlanes > 0

    override fun savePickClone(): Boolean = false

    override fun getFieldHolder(): ManagedFieldHolder = MANAGED_FIELD_HOLDER

    // ========================================
    // GUI
    // ========================================

    override fun attachConfigurators(configuratorPanel: ConfiguratorPanel) {
        super.attachConfigurators(configuratorPanel)
        IGTLRenderDisabled.attachConfigurator(configuratorPanel, this as IGTLRenderDisabled)
    }

    override fun attachSideTabs(sideTabs: TabsWidget) {
        super.attachSideTabs(sideTabs)
        sideTabs.attachSubTab(StructureTierPage(this))
    }

    override fun addDisplayText(textList: MutableList<Component?>) {
        super.addDisplayText(textList)
        textList.add(
            "gtladditions.structure_tier.display"
                .toComponent(structureTier, structureTierTrait.layout.maxTier)
                .withStyle(ChatFormatting.AQUA)
        )
        textList.add(
            "gtladditions.structure_tier.planes"
                .toComponent(FormattingUtil.formatNumbers(annihilatedPlanes))
                .withStyle(ChatFormatting.DARK_RED)
        )
        IConcurrentRecipeLogic.of(this)?.let {
            val active = it.getConcurrentEngine().activeCount
            textList.add(
                "gtladditions.genesis_engine.resonance.power"
                    .toComponent("%.2f".format(Locale.ROOT, getResonancePowerMultiplier(active)).literal.withStyle(ChatFormatting.GOLD))
                    .withStyle(ChatFormatting.GRAY)
            )
            textList.add(
                "gtladditions.genesis_engine.resonance.fluid"
                    .toComponent("%.1f".format(Locale.ROOT, getAuxiliaryFluidMultiplier(active) * 100).literal.withStyle(ChatFormatting.AQUA))
                    .withStyle(ChatFormatting.GRAY)
            )
        }
    }

    // ========================================
    // Recipe logic
    // ========================================

    companion object {
        val MANAGED_FIELD_HOLDER = ManagedFieldHolder(
            HeartOfTheCosmos::class.java,
            GTLAddWorkableElectricMultipleRecipesMachine.MANAGED_FIELD_HOLDER
        )

        private const val SEED_CHANCE = 8000
        const val AUXILIARY_PER_PLANE = 100L

        /** Best first: the array map iterates in insertion order. Values are the output chance out of 10000. */
        val RECOVERY_FLUIDS: Reference2IntArrayMap<Material> by lazy {
            Reference2IntArrayMap<Material>(3).apply {
                put(ExcitedDtsc, 9500)
                put(ExcitedDtec, 8500)
                put(DimensionallyTranscendentResidue, 7000)
            }
        }

        /** Best first; values are the power multiplier. */
        val POWER_FLUIDS: Reference2IntArrayMap<Material> by lazy {
            Reference2IntArrayMap<Material>(3).apply {
                put(Miracle, 8)
                put(GTLAddMaterial.PHONON_MEDIUM, 4)
                put(GTLAddMaterial.PROTO_MATTER, 2)
            }
        }

        private fun planeLevel(planes: Long): Int = when {
            planes >= 1L shl 22 -> 3
            planes >= 1L shl 21 -> 2
            planes >= 1L shl 20 -> 1
            else -> 0
        }

        private fun getResonancePowerMultiplier(active: Int): Double {
            val progress = (active - 1).coerceAtLeast(0) / (ConcurrentRecipeEngine.MAX_PROCESSES - 1).toDouble()
            return 64.0.pow(progress)
        }

        private fun getAuxiliaryFluidMultiplier(active: Int): Double {
            val progress = (active - 1).coerceAtLeast(0) / (ConcurrentRecipeEngine.MAX_PROCESSES - 1).toDouble()
            return 1.0 - 0.9 * progress.pow(2)
        }

        val TIER_SPEC = StructureTierSpec(
            HeartBlockLayout.tiers.minTier,
            HeartBlockLayout.tiers.maxTier,
            listOf(
                TierRequirement(
                    listOf(
                        TierCost.of("gtmthings:creative_energy_hatch", 16),
                        TierCost.of("gtmthings:creative_laser_hatch", 16),
                        TierCost.of("gtlcore:max_field_generator", 64),
                        TierCost.of("gtladditions:astral_array", 16),
                        TierCost.of("gtladditions:heliothermal_plasma_fabricator", 1),
                        TierCost.of("gtlcore:create_casing", 64),
                        TierCost.of("gtladditions:wireless_energy_network_output_terminal", 16),
                        TierCost.of("gtladditions:super_parallel_hatch", 4),
                        TierCost.of("gtladditions:spacetime_lens", 16),
                        TierCost.of("gtladditions:primary_soc_wafer", 64)
                    ),
                    listOf(PlaneCountCondition(1L shl 16))
                ),
                TierRequirement(
                    listOf(
                        TierCost.of("gtladditions:compressed_astral_array", 2),
                        TierCost.of("gtladditions:arcanic_astrograph", 8),
                        TierCost.of("kubejs:create_aggregatione_core", 32),
                        TierCost.of("kubejs:two_way_foil", 128),
                        TierCost.of("kubejs:cosmic_singularity", 64),
                        TierCost.of("gtceu:cosmic_nanoswarm", 64),
                        TierCost.of("gtladditions:relativistic_heat_capacitor", 16),
                        TierCost.of("gtladditions:create_data", 16),
                        TierCost.of("gtladditions:heliofusion_exoticizer", 1)
                    ),
                    listOf(PlaneCountCondition(1L shl 18))
                )
            )
        )

        class HeartOfTheCosmosLogic(private val heart: HeartOfTheCosmos) : HeartOfTheUniverseLogic(heart) {
            private var neededStructureTier = 0

            override fun getGTRecipe(): GTRecipe? {
                neededStructureTier = 0
                val recipe = super.getGTRecipe()
                if (recipe == null && neededStructureTier > 0) {
                    RecipeResult.of(machine, RecipeResult.fail("gtladditions.structure_tier.recipe".toComponent(neededStructureTier)))
                }

                return recipe
            }

            override fun allows(recipe: GTRecipe): Boolean {
                val tier = recipe.data.getInt(IStructureTierMachine.RECIPE_TIER)
                if (tier <= heart.structureTier) return true
                if (neededStructureTier == 0 || tier < neededStructureTier) neededStructureTier = tier
                return false
            }

            override fun getMaxParallel(recipe: GTRecipe, limit: Long): Long =
                ChanceParallelLogic.getMaxParallel(heart, applyBlackHoleSeedChance(recipe, planeLevel(heart.annihilatedPlanes)), limit)

            // Outputs are rolled in buildFinalWirelessRecipe, once the recovery fluid has set their chance.
            override fun paralleledRecipe(recipe: GTRecipe, parallel: Long): GTRecipe =
                RecipeCalculationHelper.multipleRecipe(applyBlackHoleSeedChance(recipe, planeLevel(heart.annihilatedPlanes)), parallel)

            private fun applyBlackHoleSeedChance(recipe: GTRecipe, planeLevel: Int): GTRecipe =
                if (heart.structureTier == 3 && recipe.id == ANNIHILATION_RECIPE) {
                    val seed = GTLAddItems.BLACK_HOLE_SEED.asStack()
                    withItemChance(recipe, IO.IN, SEED_CHANCE shr planeLevel) { ItemRecipeCapability.CAP.of(it.content).test(seed) }
                } else {
                    recipe
                }

            override fun buildFinalWirelessRecipe(
                parallelData: ParallelData,
                wirelessTrait: IWirelessNetworkEnergyHandler
            ): WirelessGTRecipe {
                val itemOutputs = ObjectArrayList<Content>()
                val fluidOutputs = ObjectArrayList<Content>()
                var eu = BigInteger.ZERO
                val tier = heart.structureTier
                val planeLevel = planeLevel(heart.annihilatedPlanes)

                for ((i, recipe) in parallelData.originRecipeList.withIndex()) {
                    val parallel = parallelData.parallels[i]
                    parallelData.addInputs(parallelData.processedRecipeList!![i].inputs)
                    val auxiliary = applyAuxiliaryFluids(
                        recipe,
                        AUXILIARY_PER_PLANE * parallel,
                        tier,
                        planeLevel,
                        onConsumed = parallelData::addInput
                    )

                    RecipeCalculationHelper.collectOutputs(
                        IParallelLogic.getRecipeOutputChance(machine, RecipeCalculationHelper.multipleRecipe(auxiliary.first(), parallel)),
                        itemOutputs,
                        fluidOutputs
                    )
                    eu += calculateWirelessEu(recipe, parallel, auxiliary.secondLong())
                    heart.annihilatedPlanes += parallel
                }

                return buildWirelessRecipe(itemOutputs, fluidOutputs, eu.negate())
            }

            // ========================================
            // Concurrent mode
            // ========================================

            override fun allowsConcurrentRecipeRepeats(): Boolean = true

            override fun startConcurrentProcesses(scope: ConcurrentLookupScope) {
                val engine = getConcurrentEngine()
                val existing = engine.activeCount
                val planeLevel = planeLevel(heart.annihilatedPlanes)
                val batch = matchConcurrentBatches(ConcurrentRecipeEngine.MAX_PROCESSES - existing, planeLevel) ?: return

                val activeCount = existing + batch.originRecipeList.size
                val resonanceMultiplier = getResonancePowerMultiplier(activeCount)
                val fluidMultiplier = getAuxiliaryFluidMultiplier(activeCount)
                val duration = limited.getLimitedDuration()
                val recoveryFluids = Iterators.peekingIterator(RECOVERY_FLUIDS.reference2IntEntrySet().iterator())
                val powerFluids = Iterators.peekingIterator(POWER_FLUIDS.reference2IntEntrySet().iterator())

                for ((i, recipeWithSeedChance) in batch.originRecipeList.withIndex()) {
                    val parallel = batch.parallels[i]
                    val auxiliaryFluids = ObjectArrayList<Content>(2)
                    val auxiliary = applyAuxiliaryFluids(
                        recipeWithSeedChance,
                        (AUXILIARY_PER_PLANE * parallel * fluidMultiplier).roundToLong(),
                        3,
                        planeLevel,
                        recoveryFluids,
                        powerFluids
                    ) {
                        auxiliaryFluids.add(RecipeCalculationHelper.guaranteedContent(FluidIngredient.of(it)))
                    }

                    val wirelessEut = calculateWirelessEu(recipeWithSeedChance, parallel, auxiliary.secondLong(), resonanceMultiplier, duration)
                    val processRecipe = engine.buildRecipe(auxiliary.first(), parallel, duration, null)
                    if (auxiliaryFluids.isNotEmpty()) {
                        // The monitor reads a process's consumed inputs from its recipe.
                        processRecipe.inputs[FluidRecipeCapability.CAP]?.let { auxiliaryFluids.addAll(0, it) }
                        processRecipe.inputs[FluidRecipeCapability.CAP] = auxiliaryFluids
                    }

                    engine.registerProcess(ConcurrentProcess(processRecipe, 0L, wirelessEut), scope)
                    heart.annihilatedPlanes += parallel
                }
            }

            private fun matchConcurrentBatches(freeSlots: Int, planeLevel: Int): ParallelData? {
                val threadParallel = parallel.maxParallel.toLong() * getMultipleThreads()
                val matchedRecipes = ObjectArrayList<GTRecipe>(freeSlots)
                val matchedParallels = LongArrayList(freeSlots)

                val candidates = super.getConcurrentRecipes()
                while (matchedRecipes.size < freeSlots && candidates.hasNext()) {
                    val recipe = candidates.next()
                    val recipeWithSeedChance = applyBlackHoleSeedChance(recipe, planeLevel)

                    while (matchedRecipes.size < freeSlots) {
                        val parallel = ChanceParallelLogic.getMaxParallel(heart, recipeWithSeedChance, threadParallel)
                        if (parallel <= 0L) break

                        // Simulated outputs count chanced contents in full: the most this process can produce.
                        val paralleled = RecipeCalculationHelper.multipleRecipe(recipeWithSeedChance, parallel)
                        if (!RecipeRunnerHelper.matchRecipeOutput(machine, paralleled) ||
                            !machine.beforeWorking(paralleled) ||
                            !RecipeRunnerHelper.handleRecipeInput(machine, paralleled)
                        ) {
                            break
                        }
                        matchedRecipes.add(recipeWithSeedChance)
                        matchedParallels.add(parallel)

                        // ChanceParallelLogic skips inventory checks when parallelAmount <= 1; recheck inputs before starting another process with 0 ordinary arrays.
                        if (matchedRecipes.size < freeSlots &&
                            threadParallel <= 1L &&
                            !RecipeRunnerHelper.matchRecipeInput(machine, recipe)
                        ) {
                            break
                        }
                    }
                }

                return if (matchedRecipes.isEmpty) null else ParallelData(matchedRecipes, matchedParallels.toLongArray(), false)
            }

            // ========================================
            // Helpers
            // ========================================

            private fun calculateWirelessEu(
                recipe: GTRecipe,
                parallel: Long,
                powerMultiplier: Long,
                resonanceMultiplier: Double = 1.0,
                divisor: Int = 1
            ): BigInteger = BigDecimal.valueOf(recipe.duration * euMultiplier * resonanceMultiplier / divisor)
                .multiply(BigDecimal.valueOf(getWirelessRecipeEut(recipe)))
                .multiply(BigDecimal.valueOf(parallel * powerMultiplier))
                .toBigInteger()

            private inline fun applyAuxiliaryFluids(
                recipe: GTRecipe,
                fluidAmount: Long,
                tier: Int,
                planeLevel: Int,
                recoveryFluids: PeekingIterator<Reference2IntMap.Entry<Material>>? = null,
                powerFluids: PeekingIterator<Reference2IntMap.Entry<Material>>? = null,
                onConsumed: (FluidStack) -> Unit
            ): ObjectLongPair<GTRecipe> {
                if (tier < 2 || recipe.id != ANNIHILATION_RECIPE) return ObjectLongPair.of(recipe, 1L)

                val recovery = recoveryFluids ?: Iterators.peekingIterator(RECOVERY_FLUIDS.reference2IntEntrySet().iterator())
                var adjustedRecipe = recipe
                consumeAuxiliaryFluid(recovery, fluidAmount, onConsumed)?.let { chance ->
                    adjustedRecipe = withItemChance(recipe, IO.OUT, chance) { it.chance < it.maxChance }
                }

                val powerMultiplier = if (tier == 3) {
                    val power = powerFluids ?: Iterators.peekingIterator(POWER_FLUIDS.reference2IntEntrySet().iterator())
                    (1L shl planeLevel) * (consumeAuxiliaryFluid(power, fluidAmount, onConsumed) ?: 1)
                } else {
                    1L
                }
                return ObjectLongPair.of(adjustedRecipe, powerMultiplier)
            }

            private inline fun consumeAuxiliaryFluid(
                fluids: PeekingIterator<Reference2IntMap.Entry<Material>>,
                amount: Long,
                onConsumed: (FluidStack) -> Unit
            ): Int? {
                while (fluids.hasNext()) {
                    val entry = fluids.peek()
                    val fluid = entry.key.getFluid(amount)
                    if (MachineUtil.inputFluid(heart, fluid)) {
                        onConsumed(fluid)
                        return entry.intValue
                    }
                    fluids.next()
                }
                return null
            }

            private fun withItemChance(recipe: GTRecipe, io: IO, chance: Int, matches: (Content) -> Boolean): GTRecipe =
                recipe.copy()
                    .also { RecipeExtensionCopier.copy(recipe, it) }
                    .apply {
                        (if (io == IO.IN) inputs else outputs)[ItemRecipeCapability.CAP]?.forEach {
                            if (matches(it)) it.chance = chance
                        }
                    }
        }
    }
}
