package com.gtladd.gtladditions.common.machine.multiblock.controller

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.api.machine.MetaMachine
import com.gregtechceu.gtceu.api.machine.feature.IDropSaveMachine
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.GTRecipeType
import com.gregtechceu.gtceu.api.sound.AutoReleasedSound
import com.gregtechceu.gtceu.common.data.GTMaterials
import com.gregtechceu.gtceu.common.data.GTRecipeTypes.DUMMY_RECIPES
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder
import com.gregtechceu.gtceu.utils.FormattingUtil
import com.gregtechceu.gtceu.utils.FormattingUtil.DECIMAL_FORMAT_2F
import com.gtladd.gtladditions.api.machine.IAstralArrayInteractionMachine
import com.gtladd.gtladditions.api.machine.IHarmonyMachineExtension
import com.gtladd.gtladditions.common.items.GTLAddItems
import com.gtladd.gtladditions.common.machine.multiblock.MultiBlockMachine
import com.gtladd.gtladditions.common.machine.multiblock.controller.module.ArcanicArmillary
import com.gtladd.gtladditions.common.machine.trait.ArcanicBonusDropTrait
import com.gtladd.gtladditions.common.machine.trait.AstralArrayCompressionTrait
import com.gtladd.gtladditions.common.modify.GTLAddSoundEntries
import com.gtladd.gtladditions.common.recipe.GTLAddRecipesTypes
import com.gtladd.gtladditions.mixin.gtlcore.machine.HarmonyMachineAccessor
import com.gtladd.gtladditions.utils.ComponentExtensions.literal
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.gtladd.gtladditions.utils.Constants
import com.gtladd.gtladditions.utils.recipe.MachineUtil
import com.gtladd.gtladditions.utils.recipe.RecipeCalculationHelper
import com.hepdd.gtmthings.api.misc.WirelessEnergyManager
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder
import it.unimi.dsi.fastutil.objects.Object2LongMaps
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet
import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.gtlcore.gtlcore.api.machine.ISuspendableMachine
import org.gtlcore.gtlcore.api.machine.multiblock.IModularMachineHost
import org.gtlcore.gtlcore.api.machine.multiblock.IModularMachineModule
import org.gtlcore.gtlcore.api.machine.multiblock.IParallelInfo
import org.gtlcore.gtlcore.api.machine.trait.IRecipeCapabilityMachine
import org.gtlcore.gtlcore.api.machine.trait.IRecipeStatus
import org.gtlcore.gtlcore.api.recipe.IGTRecipe
import org.gtlcore.gtlcore.api.recipe.IParallelLogic
import org.gtlcore.gtlcore.api.recipe.RecipeResult
import org.gtlcore.gtlcore.api.recipe.RecipeRunnerHelper.handleRecipeOutput
import org.gtlcore.gtlcore.api.recipe.RecipeRunnerHelper.matchConsumedRecipeInput
import org.gtlcore.gtlcore.api.recipe.RecipeRunnerHelper.matchRecipe
import org.gtlcore.gtlcore.api.recipe.RecipeRunnerHelper.matchRecipeInput
import org.gtlcore.gtlcore.api.recipe.RecipeRunnerHelper.matchRecipeOutput
import org.gtlcore.gtlcore.common.data.GTLMaterials
import org.gtlcore.gtlcore.common.data.GTLRecipeTypes.COSMOS_SIMULATION_RECIPES
import org.gtlcore.gtlcore.common.machine.multiblock.electric.HarmonyMachine
import org.gtlcore.gtlcore.integration.monitor.IMonitorRecipeType
import org.gtlcore.gtlcore.utils.MachineIO
import org.gtlcore.gtlcore.utils.NumberUtils
import org.gtlcore.gtlcore.utils.datastructure.ModuleRenderInfo
import java.math.BigDecimal
import java.math.BigInteger
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow

class ArcanicAstrograph(holder: IMachineBlockEntity, vararg args: Any?) :
    HarmonyMachine(holder, *args),
    IAstralArrayInteractionMachine,
    IHarmonyMachineExtension,
    IParallelInfo,
    IMonitorRecipeType,
    IModularMachineHost<ArcanicAstrograph>,
    IDropSaveMachine {

    private val harmony: HarmonyMachineAccessor
        get() = this as HarmonyMachineAccessor

    private val modules = ReferenceOpenHashSet<IModularMachineModule<ArcanicAstrograph, *>>()

    @field:DescSynced
    override var astralArrayCount: Long = 0L
        private set

    val parallelAmount: Long
        get() {
            val parallel = calculateParallel(astralArrayCount)
            return if (readyArmillary() != null) parallel else parallel.coerceAtMost(Int.MAX_VALUE.toLong())
        }

    override fun getTheoreticalParallel(): Long = if (isFormed) parallelAmount else 0L

    override fun getActualParallel(): Long =
        recipeLogic.lastRecipe?.takeIf { recipeLogic.isWorking }?.let { IGTRecipe.of(it).realParallels } ?: 0L

    @field:Persisted
    val astralArrayCompression: AstralArrayCompressionTrait = AstralArrayCompressionTrait(this)

    val bonusDropTrait: ArcanicBonusDropTrait = ArcanicBonusDropTrait(this)

    override fun createRecipeLogic(vararg args: Any): RecipeLogic = ArcanicAstrographRecipeLogic(this)

    override fun getRecipeLogic(): ArcanicAstrographRecipeLogic = super.getRecipeLogic() as ArcanicAstrographRecipeLogic

    override fun getRecipeType(): GTRecipeType =
        if (recipeLogic.duration > 0 && !recipeLogic.isIdle) {
            recipeLogic.lastRecipe?.recipeType ?: COSMOS_SIMULATION_RECIPES
        } else {
            COSMOS_SIMULATION_RECIPES
        }

    override fun monitorRecipeTypeName(): Component =
        recipeType.registryName.toLanguageKey().toComponent

    override fun shouldDisplayInternalGasStorage(): Boolean = readyArmillary() == null

    // ========================================
    // Module connection
    // ========================================

    override fun getModuleSet(): Set<IModularMachineModule<ArcanicAstrograph, *>> = modules

    override fun getModuleScanPositions(): Array<BlockPos> =
        arrayOf(pos.relative(frontFacing, 22))

    // Two separate rigs facing each other across a 22-block aisle do not collide; require concentric same-facing alignment.
    override fun isValidModule(machine: MetaMachine?): Boolean =
        super.isValidModule(machine) && machine?.frontFacing == frontFacing

    override fun <M : IModularMachineModule<ArcanicAstrograph, M>> addModule(module: M) {
        super.addModule(module)
        recipeLogic.updateTickSubscription()
    }

    override fun <M : IModularMachineModule<ArcanicAstrograph, M>> removeModule(module: M) {
        super.removeModule(module)
        recipeLogic.updateTickSubscription()
    }

    @OnlyIn(Dist.CLIENT)
    override fun getModulesForRendering(): List<ModuleRenderInfo> = listOf(
        ModuleRenderInfo(
            BlockPos(0, 0, 22),
            Direction.SOUTH,
            Direction.UP,
            Direction.SOUTH,
            Direction.UP,
            MultiBlockMachine.ARCANIC_ARMILLARY
        )
    )

    fun connectedArmillary(): ArcanicArmillary? = modules.firstOrNull() as? ArcanicArmillary

    fun readyArmillary(): ArcanicArmillary? =
        connectedArmillary()?.takeIf { it.upkeepActive }

    fun isRunningAstralCompression(): Boolean =
        recipeLogic.isWorking && recipeLogic.lastRecipe?.recipeType == GTLAddRecipesTypes.COMPRESSED_ASTRAL_ARRAY

    // ========================================
    // Lifecycle
    // ========================================

    override fun onStructureFormed() {
        super.onStructureFormed()
        safeClearModules()
        scanAndConnectModules()
    }

    override fun onStructureInvalid() {
        super.onStructureInvalid()
        safeClearModules()
    }

    override fun onUnload() {
        // Armillary sits 22 blocks ahead; detach on partial chunk unload so it cannot read a frozen WORKING state.
        safeClearModules()
        super.onUnload()
    }

    override fun onMachineRemoved() {
        safeClearModules()
        super.onMachineRemoved()
    }

    override fun notifyStatusChanged(oldStatus: RecipeLogic.Status, newStatus: RecipeLogic.Status) {
        super.notifyStatusChanged(oldStatus, newStatus)
        if (recipeLogic.lastRecipe?.recipeType == GTLAddRecipesTypes.COMPRESSED_ASTRAL_ARRAY) {
            connectedArmillary()?.recipeLogic?.updateTickSubscription()
        }
    }

    override fun onWorking(): Boolean {
        if (!super.onWorking()) return false
        if (recipeLogic.lastRecipe?.recipeType == GTLAddRecipesTypes.COMPRESSED_ASTRAL_ARRAY &&
            recipeLogic.progress % 10 == 0
        ) {
            astralArrayCompression.handleCompressionWorking()
        }
        return true
    }

    override fun afterWorking() {
        if (recipeLogic.lastRecipe?.recipeType == GTLAddRecipesTypes.COMPRESSED_ASTRAL_ARRAY) {
            astralArrayCompression.finishCompression()
        }
        super.afterWorking()
    }

    override fun setWorkingEnabled(workingEnabled: Boolean) {
        if (!workingEnabled) astralArrayCompression.resetCompression()
        super.setWorkingEnabled(workingEnabled)
    }

    // ========================================
    // Persistence & Astral Arrays
    // ========================================

    override fun saveBreak(): Boolean = astralArrayCount > 0L

    override fun savePickClone(): Boolean = false

    override fun onDrops(list: MutableList<ItemStack>) = Unit

    // Custom NBT I/O instead of @Persisted: LDLib's LongPayload casts directly to LongTag, whereas v3.6.3Custom saved IntTag.
    override fun saveCustomPersistedData(tag: CompoundTag, forDrop: Boolean) {
        super.saveCustomPersistedData(tag, forDrop)
        if (!forDrop || astralArrayCount > 0L) {
            tag.putLong(ASTRAL_ARRAY_COUNT_KEY, astralArrayCount)
        }
    }

    override fun loadCustomPersistedData(tag: CompoundTag) {
        super.loadCustomPersistedData(tag)
        astralArrayCount = tag.getLong(ASTRAL_ARRAY_COUNT_KEY)
    }

    override fun increaseAstralArrayCount(amount: Int): Int =
        addAstralArrays(amount.toLong()).toInt()

    private fun addAstralArrays(delta: Long): Long {
        val added = delta.coerceIn(0L, Long.MAX_VALUE - astralArrayCount)
        if (added > 0L) {
            astralArrayCount += added
            onChanged()
        }
        return added
    }

    internal fun absorbAstralArrays() {
        for ((stack, probe) in ABSORBED_ARRAYS) {
            val equivalent = IAstralArrayInteractionMachine.getAstralArrayEquivalent(stack)
            val room = (Long.MAX_VALUE - astralArrayCount) / equivalent
            if (room <= 0L || !matchRecipeInput(this, probe)) continue

            val amount = IParallelLogic.getParallel(this, probe, room)
            if (amount > 0L && MachineUtil.inputItem(this, stack, amount)) {
                addAstralArrays(amount * equivalent)
            }
        }
        // Clear FAIL_INPUT left by unmatched array probes so idle controllers do not report missing Astral Arrays.
        getRecipeLogic().recipeStatus = null
    }

    // ========================================
    // Startup
    // ========================================

    override fun StartupUpdate() {
        if (offsetTimer % 20L == 0L && readyArmillary() == null) {
            drainStartupGases()
        }
    }

    private fun drainStartupGases() {
        val needH = harmony.hydrogen < 16L * Int.MAX_VALUE
        val needHe = harmony.helium < 16L * Int.MAX_VALUE
        if (!needH && !needHe) return

        val fluidMap = (this as IRecipeCapabilityMachine).sharedRecipeHandlePart
            ?.getSelfContent(FluidRecipeCapability.CAP, false)
        if (fluidMap.isNullOrEmpty()) return

        var drainH = 0L
        var drainHe = 0L
        for (entry in Object2LongMaps.fastIterable(fluidMap)) {
            val amount = entry.longValue
            if (amount <= 0L) continue
            when (entry.key.fluid) {
                GTMaterials.Hydrogen.fluid -> if (needH) {
                    drainH = minOf(Int.MAX_VALUE.toLong(), NumberUtils.saturatedAdd(drainH, amount))
                }
                GTMaterials.Helium.fluid -> if (needHe) {
                    drainHe = minOf(Int.MAX_VALUE.toLong(), NumberUtils.saturatedAdd(drainHe, amount))
                }
            }
        }

        if (drainH > 0L && MachineUtil.inputFluid(this, GTMaterials.Hydrogen.getFluid(drainH))) {
            harmony.hydrogen += drainH
        }
        if (drainHe > 0L && MachineUtil.inputFluid(this, GTMaterials.Helium.getFluid(drainHe))) {
            harmony.helium += drainHe
        }
    }

    internal fun checkStartupPrerequisites(requireOc: Boolean): Boolean {
        if (harmony.userid == null) return false
        if (requireOc) {
            harmony.oc = (1..4).firstOrNull { MachineIO.notConsumableCircuit(this, it) } ?: 0
            if (harmony.oc <= 0) {
                RecipeResult.of(this, RecipeResult.fail("gtladditions.recipe.fail.arcanic_astrograph.no_circuit".toComponent))
                return false
            }
        }
        if (readyArmillary() == null &&
            (harmony.hydrogen < STARTUP_GAS_REQUIRED || harmony.helium < STARTUP_GAS_REQUIRED)
        ) {
            RecipeResult.of(this, RecipeResult.fail("gtladditions.recipe.fail.arcanic_astrograph.insufficient_gas".toComponent))
            return false
        }
        return true
    }

    internal fun consumeStartup(recipe: GTRecipe, startupEu: BigInteger): GTRecipe? {
        val userId = harmony.userid ?: return null
        val armillary = readyArmillary()
        var successChance = 1.0
        var failureOutput: GTRecipe? = null
        if (armillary != null) {
            if (!armillary.consumeStartupGas()) {
                RecipeResult.of(this, RecipeResult.fail("gtladditions.recipe.fail.arcanic_astrograph.insufficient_gas".toComponent))
                return null
            }
        } else {
            if (recipe.recipeType == COSMOS_SIMULATION_RECIPES) {
                successChance = calculateGasSuccessChance(harmony.hydrogen, harmony.helium)
            }
            if (successChance < 1.0) {
                val amount = calculateFailureSpacetime(successChance, IGTRecipe.of(recipe).realParallels)
                if (amount > 0L) {
                    // Check both possible outcomes before charging or rolling, so a full hatch cannot reroll failures.
                    failureOutput = GTRecipeBuilder.ofRaw().outputFluids(GTLMaterials.SpaceTime.getFluid(amount)).buildRawRecipe()
                    if (!matchRecipeOutput(this, failureOutput)) return null
                }
            }
            harmony.hydrogen = 0L
            harmony.helium = 0L
        }

        if (!WirelessEnergyManager.addEUToGlobalEnergyMap(userId, startupEu.negate(), this)) {
            RecipeResult.of(this, RecipeResult.FAIL_NO_ENOUGH_EU_IN)
            return null
        }

        if (successChance >= 1.0 || (level?.random?.nextDouble() ?: 0.0) < successChance) return recipe

        recipe.outputs.clear()
        if (failureOutput != null) recipe.outputs.putAll(failureOutput.outputs)
        return recipe
    }

    // ========================================
    // GUI
    // ========================================

    override fun getDisplayStartupEnergy(): BigInteger {
        if (isRunningAstralCompression()) return Constants.LONG_MAX_BIG
        return calculateCosmosStartupEnergy(harmony.invokeGetStartupEnergy(), parallelAmount, readyArmillary() != null)
    }

    override fun addDisplayText(textList: MutableList<Component>) {
        super.addDisplayText(textList)
        if (!isFormed) return

        if (readyArmillary() == null && !isRunningAstralCompression()) {
            val startupChanceComponent = if (harmony.hydrogen >= STARTUP_GAS_REQUIRED && harmony.helium >= STARTUP_GAS_REQUIRED) {
                val chance = calculateGasSuccessChance(harmony.hydrogen, harmony.helium)
                val color = when {
                    chance >= 1.0 -> ChatFormatting.GREEN
                    chance >= 0.5 -> ChatFormatting.GOLD
                    else -> ChatFormatting.RED
                }
                (DECIMAL_FORMAT_2F.format(chance * 100.0) + "%").literal.withStyle(color)
            } else {
                "gtladditions.recipe.fail.arcanic_astrograph.insufficient_gas".toComponent.withStyle(ChatFormatting.GRAY)
            }
            textList.add("gtladditions.multiblock.arcanic_astrograph.startup_chance".toComponent(startupChanceComponent))
        }

        textList.add(
            (
                if (connectedArmillary() != null) {
                    "gtladditions.multiblock.arcanic_astrograph.armillary.connected"
                } else {
                    "gtladditions.multiblock.arcanic_astrograph.armillary.disconnected"
                }
                ).toComponent
        )

        textList.add(
            "tooltip.gtladditions.astral_array_count".toComponent(
                FormattingUtil.formatNumbers(astralArrayCount).literal.withStyle(ChatFormatting.GOLD)
            )
        )
        textList.add(
            "gtceu.multiblock.parallel".toComponent(
                FormattingUtil.formatNumbers(parallelAmount).literal.withStyle(ChatFormatting.GOLD)
            ).withStyle(ChatFormatting.GRAY)
        )
        bonusDropTrait.addDisplayText(textList)
        textList.add(
            "tooltip.gtladditions.compressed_astral_array_output_chance".toComponent(
                (DECIMAL_FORMAT_2F.format(astralArrayCompression.compressedAstralArrayOutputChance * 100) + "%")
                    .literal
                    .withStyle(ChatFormatting.AQUA)
            )
        )

        if (!recipeLogic.isWorking) {
            getRecipeLogic().recipeStatus?.reason?.copy()?.withStyle(ChatFormatting.RED)?.let {
                textList.add(it)
            }
        }
    }

    override fun getFieldHolder(): ManagedFieldHolder = MANAGED_FIELD_HOLDER

    companion object {
        private const val BASE_PARALLEL_AMOUNT = 2048L
        private const val ASTRAL_ARRAY_COUNT_KEY = "astralArrayCount"
        const val STARTUP_GAS_REQUIRED = 1_024_000_000L

        private val ABSORBED_ARRAYS by lazy {
            listOf(GTLAddItems.COMPRESSED_ASTRAL_ARRAY, GTLAddItems.ASTRAL_ARRAY).map { entry ->
                val stack = entry.asStack()
                stack to DUMMY_RECIPES.recipeBuilder(entry.id).inputItems(stack).buildRawRecipe()
            }
        }
        private val MANAGED_FIELD_HOLDER: ManagedFieldHolder = ManagedFieldHolder(
            ArcanicAstrograph::class.java,
            HarmonyMachine.MANAGED_FIELD_HOLDER
        )

        fun calculateFailureSpacetime(successChance: Double, parallel: Long): Long =
            (successChance * 86_400L * parallel).toLong()

        fun getSavedAstralArrayCount(stack: ItemStack): Long =
            stack.tag?.getLong(ASTRAL_ARRAY_COUNT_KEY) ?: 0L

        /** P = exp(-((30 * r_H)^2 + (30 * r_He)^2)), where r = stored / required - 1. */
        fun calculateGasSuccessChance(hydrogen: Long, helium: Long): Double {
            if (hydrogen < STARTUP_GAS_REQUIRED || helium < STARTUP_GAS_REQUIRED) return 0.0
            if (hydrogen == STARTUP_GAS_REQUIRED && helium == STARTUP_GAS_REQUIRED) return 1.0
            val tH = 30.0 * (hydrogen - STARTUP_GAS_REQUIRED).toDouble() / STARTUP_GAS_REQUIRED.toDouble()
            val tHe = 30.0 * (helium - STARTUP_GAS_REQUIRED).toDouble() / STARTUP_GAS_REQUIRED.toDouble()
            return exp(-(tH * tH + tHe * tHe))
        }

        fun astralExponent(count: Long): Double =
            if (count <= 0L) 0.0 else ln(8.0 * count.toDouble()) / ln(1.7)

        fun calculateParallelExponent(count: Long): Int =
            floor(astralExponent(count)).toInt()

        /**
         * 2048 + 128 * 2^min(tier, 27), where tier = floor(log_{1.7}(8 * count)).
         * - Tier 24 reaches 2^31; tier 27 caps Armillary scaling 3 tiers higher (2^34).
         */
        fun calculateParallel(count: Long): Long =
            if (count <= 0L) {
                BASE_PARALLEL_AMOUNT
            } else {
                BASE_PARALLEL_AMOUNT + (1L shl (minOf(calculateParallelExponent(count), 27) + 7))
            }

        /**
         * baseEu * 2^17 * (parallel / 2048)^k (k = 0.90 standalone, 0.70 with a ready Armillary above 2048).
         * - Below 2048, parallel / 2048 < 1 would invert the lower exponent into a penalty.
         */
        fun calculateCosmosStartupEnergy(baseEu: Long, parallel: Long, armillaryReady: Boolean): BigInteger {
            if (baseEu <= 0L || parallel <= 0L) return BigInteger.ZERO
            val exponent = if (armillaryReady && parallel > BASE_PARALLEL_AMOUNT) 0.70 else 0.90
            val multiplier = 131_072.0 * (parallel.toDouble() / BASE_PARALLEL_AMOUNT).pow(exponent)
            return BigDecimal.valueOf(baseEu).multiply(BigDecimal.valueOf(multiplier)).toBigInteger().max(BigInteger.ONE)
        }

        class ArcanicAstrographRecipeLogic(machine: ArcanicAstrograph) :
            RecipeLogic(machine),
            IRecipeStatus {
            override fun getMachine(): ArcanicAstrograph = super.getMachine() as ArcanicAstrograph

            @OnlyIn(Dist.CLIENT)
            override fun updateSound() {
                val astrograph = getMachine()
                val current = workingSound as? AutoReleasedSound
                val sound = if (isWorking && astrograph.shouldWorkingPlaySound()) {
                    GTLAddSoundEntries.ARCANIC_ASTROGRAPH
                } else {
                    null
                }

                if (current != null && current.soundEntry === sound && !current.isStopped) return

                current?.release()
                workingSound = sound?.playAutoReleasedSound(
                    {
                        val level = astrograph.level
                        astrograph.shouldWorkingPlaySound() &&
                            isWorking &&
                            !astrograph.isInValid &&
                            level != null && level.isLoaded(astrograph.pos) &&
                            getMachine(level, astrograph.pos) === astrograph
                    },
                    astrograph.pos,
                    true,
                    0,
                    1f,
                    1f
                )
            }

            override fun findAndHandleRecipe() {
                lastRecipe = null
                recipeStatus = null
                val match = getRecipe()
                val isCompress = match?.recipeType == GTLAddRecipesTypes.COMPRESSED_ASTRAL_ARRAY

                if (!isCompress) getMachine().astralArrayCompression.resetCompression()
                if (match == null) return

                RecipeResult.of(machine, RecipeResult.SUCCESS)
                setupRecipe(match)
            }

            override fun onRecipeFinish() {
                val astrograph = getMachine()
                val finishedCompressedRecipe = lastRecipe?.recipeType == GTLAddRecipesTypes.COMPRESSED_ASTRAL_ARRAY
                machine.afterWorking()
                lastRecipe?.let { handleRecipeOutput(machine, it) }

                val suspendableMachine = machine as? ISuspendableMachine
                if (suspendableMachine?.`gtlcore$isSuspendAfterFinish`() == true) {
                    if (finishedCompressedRecipe) astrograph.astralArrayCompression.resetCompression()
                    status = Status.SUSPEND
                    suspendableMachine.`gtlcore$setSuspendAfterFinish`(false)
                } else {
                    val nextRecipe = getRecipe()
                    if (finishedCompressedRecipe &&
                        nextRecipe?.recipeType != GTLAddRecipesTypes.COMPRESSED_ASTRAL_ARRAY
                    ) {
                        astrograph.astralArrayCompression.resetCompression()
                    }
                    nextRecipe?.let {
                        RecipeResult.of(machine, RecipeResult.SUCCESS)
                        setupRecipe(it)
                        // Consecutive cycles can switch recipe types without leaving WORKING.
                        if (finishedCompressedRecipe || it.recipeType == GTLAddRecipesTypes.COMPRESSED_ASTRAL_ARRAY) {
                            astrograph.connectedArmillary()?.recipeLogic?.updateTickSubscription()
                        }
                        return
                    }
                    status = Status.IDLE
                }
                progress = 0
                duration = 0
            }

            private fun getRecipe(): GTRecipe? {
                if (!machine.hasProxies()) return null
                val astrograph = getMachine()
                astrograph.absorbAstralArrays()
                return findCosmosSimulationRecipe(astrograph) ?: findCompressedAstralArrayRecipe(astrograph)
            }

            private fun findCompressedAstralArrayRecipe(astrograph: ArcanicAstrograph): GTRecipe? {
                if (!astrograph.checkStartupPrerequisites(requireOc = false)) return null
                val recipe = GTLAddRecipesTypes.COMPRESSED_ASTRAL_ARRAY.lookup.find(astrograph, this::checkRecipe)
                    ?: return null
                return astrograph.consumeStartup(recipe, Constants.LONG_MAX_BIG)
            }

            private fun findCosmosSimulationRecipe(astrograph: ArcanicAstrograph): GTRecipe? {
                if (!astrograph.checkStartupPrerequisites(requireOc = true)) return null
                val recipe = COSMOS_SIMULATION_RECIPES.lookup.find(astrograph, this::checkRecipe) ?: return null

                val harmonyRecipe = astrograph.applyCreateDataOutput(recipe).also {
                    it.duration = 4800 shr astrograph.harmony.oc
                }
                val parallel = IParallelLogic.getParallel(astrograph, harmonyRecipe, astrograph.parallelAmount)
                if (parallel <= 0L) return null

                val multiplied = RecipeCalculationHelper.multipleRecipe(harmonyRecipe, parallel)
                if (!matchConsumedRecipeInput(astrograph, multiplied)) return null

                val paralleled = IParallelLogic.getRecipeOutputChance(astrograph, multiplied)
                if (!matchRecipeOutput(astrograph, paralleled)) return null
                val startupEu = calculateCosmosStartupEnergy(
                    astrograph.harmony.invokeGetStartupEnergy(),
                    parallel,
                    astrograph.readyArmillary() != null
                )
                return astrograph.consumeStartup(paralleled, startupEu)
                    ?.also(astrograph.bonusDropTrait::appendBonusDrops)
            }

            private fun checkRecipe(recipe: GTRecipe): Boolean = matchRecipe(machine, recipe)
        }
    }
}
