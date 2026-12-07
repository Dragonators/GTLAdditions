package com.gtladd.gtladditions.api.machine.logic

import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.RecipeHelper
import com.gtladd.gtladditions.api.machine.IConcurrentMachine
import com.gtladd.gtladditions.api.machine.IThreadModifierMachine
import com.gtladd.gtladditions.api.machine.IWirelessElectricMultiblockMachine
import com.gtladd.gtladditions.api.machine.logic.concurrent.ConcurrentRecipeEngine
import com.gtladd.gtladditions.api.machine.logic.concurrent.IConcurrentRecipeLogic
import com.gtladd.gtladditions.api.machine.trait.IWirelessNetworkEnergyHandler
import com.gtladd.gtladditions.api.recipe.IWirelessGTRecipe
import com.gtladd.gtladditions.api.recipe.WirelessGTRecipe
import com.gtladd.gtladditions.common.data.ParallelData
import com.gtladd.gtladditions.integration.gtlcore.monitor.BatchMonitorInputs
import com.gtladd.gtladditions.utils.recipe.RecipeCalculationHelper
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder
import it.unimi.dsi.fastutil.longs.LongLongPair
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import org.gtlcore.gtlcore.api.machine.ISuspendableMachine
import org.gtlcore.gtlcore.api.machine.multiblock.ParallelMachine
import org.gtlcore.gtlcore.api.machine.trait.ILockRecipe
import org.gtlcore.gtlcore.api.machine.trait.IRecipeCapabilityMachine
import org.gtlcore.gtlcore.api.machine.trait.IRecipeStatus
import org.gtlcore.gtlcore.api.recipe.IGTRecipe
import org.gtlcore.gtlcore.api.recipe.IParallelLogic
import org.gtlcore.gtlcore.api.recipe.RecipeMultiplierTracker
import org.gtlcore.gtlcore.api.recipe.RecipeResult
import org.gtlcore.gtlcore.api.recipe.RecipeRunnerHelper
import org.gtlcore.gtlcore.integration.monitor.IMonitorRecipeInputs
import org.gtlcore.gtlcore.integration.monitor.MachineMonitorEntries
import org.gtlcore.gtlcore.utils.NumberUtils
import java.util.*
import java.util.function.BiPredicate
import kotlin.sequences.toCollection

open class MutableRecipesLogic<T> :
    RecipeLogic,
    ILockRecipe,
    IWirelessRecipeLogic,
    IMonitorRecipeInputs,
    IRecipeStatus,
    IConcurrentRecipeLogic
    where T : WorkableElectricMultiblockMachine,
          T : IWirelessElectricMultiblockMachine,
          T : IThreadModifierMachine,
          T : IConcurrentMachine,
          T : ParallelMachine {

    @DescSynced
    private var useMultipleRecipes = false
    private var batchMonitorInputs: BatchMonitorInputs? = null
    private val concurrent = ConcurrentRecipeEngine(this, this)
    private val reductionEUt: Double
    private val reductionDuration: Double
    protected val recipeCheck: BiPredicate<GTRecipe, IRecipeLogicMachine>?

    constructor(machine: T) : this(machine, null, 1.0, 1.0)

    constructor(machine: T, reductionEUt: Double, reductionDuration: Double) :
        this(machine, null, reductionEUt, reductionDuration)

    constructor(
        machine: T,
        recipeCheck: BiPredicate<GTRecipe, IRecipeLogicMachine>?
    ) : this(machine, recipeCheck, 1.0, 1.0)

    constructor(
        machine: T,
        recipeCheck: BiPredicate<GTRecipe, IRecipeLogicMachine>?,
        reductionEUt: Double,
        reductionDuration: Double
    ) : super(machine) {
        this.recipeCheck = recipeCheck
        this.reductionEUt = reductionEUt
        this.reductionDuration = reductionDuration
    }

    @Suppress("UNCHECKED_CAST")
    override fun getMachine(): T = super.getMachine() as T

    override fun findAndHandleRecipe() {
        if (isConcurrentEnabled()) return
        if (useMultipleRecipes) {
            findAndHandleMultipleRecipe()
        } else {
            super.findAndHandleRecipe()
        }
        pruneMonitorInputs()
    }

    override fun onRecipeFinish() {
        if (useMultipleRecipes) {
            onMultipleRecipeFinish()
        } else {
            if (isConcurrentEnabled()) markLastRecipeDirty()
            super.onRecipeFinish()
        }
        pruneMonitorInputs()
    }

    private fun pruneMonitorInputs() {
        val pending = batchMonitorInputs ?: return
        val recipe = lastRecipe
        if (duration <= 0 || isIdle || recipe == null || !pending.matches(recipe)) batchMonitorInputs = null
    }

    override fun monitorInputs(): ListTag {
        pruneMonitorInputs()
        return batchMonitorInputs?.materializeCopy() ?: lastRecipe?.let(MachineMonitorEntries::inputs) ?: ListTag()
    }

    override fun setupRecipe(recipe: GTRecipe) {
        super.setupRecipe(recipe)
        pruneMonitorInputs()
    }

    override fun interruptRecipe() {
        batchMonitorInputs = null
        concurrent.clear()
        super.interruptRecipe()
    }

    override fun resetRecipeLogic() {
        batchMonitorInputs = null
        concurrent.clear()
        super.resetRecipeLogic()
    }

    override fun inValid() {
        batchMonitorInputs = null
        super.inValid()
    }

    override fun handleRecipeWorking() {
        if (useMultipleRecipes) {
            handleMultipleRecipeWorking()
        } else {
            super.handleRecipeWorking()
        }
    }

    // ========================================
    // MULTIPLE LOGIC
    // ========================================

    protected open fun findAndHandleMultipleRecipe() {
        lastRecipe = null
        recipeStatus = null
        val match = getRecipe()
        if (match != null) {
            if (RecipeRunnerHelper.matchRecipeOutput(machine, match)) {
                setupRecipe(match)
            }
        }
        recipeDirty = false
    }

    protected open fun onMultipleRecipeFinish() {
        machine.afterWorking()
        lastRecipe?.let { RecipeRunnerHelper.handleRecipeOutput(this.machine, it) }

        val suspendableMachine = machine as? ISuspendableMachine
        if (suspendableMachine?.`gtlcore$isSuspendAfterFinish`() == true) {
            status = Status.SUSPEND
            suspendableMachine.`gtlcore$setSuspendAfterFinish`(false)
        } else {
            // With a Compressed Astral Array the next tick switches to concurrent processes instead.
            if (!isConcurrentEnabled()) {
                getRecipe()?.takeIf { RecipeRunnerHelper.matchRecipeOutput(machine, it) }?.let {
                    setupRecipe(it)
                    return
                }
            }
            status = Status.IDLE
        }
        progress = 0
        duration = 0
    }

    protected open fun handleMultipleRecipeWorking() {
        assert(this.lastRecipe != null)

        val success = if (this.lastRecipe is IWirelessGTRecipe) {
            handleWirelessTickInput(this.lastRecipe as IWirelessGTRecipe)
        } else {
            this.handleTickRecipe(this.lastRecipe).isSuccess
        }

        if (success) {
            this.status = Status.WORKING
            if (!this.machine.onWorking()) {
                this.interruptRecipe()
                return
            }
            ++this.progress
            ++this.totalContinuousRunningTime
        } else {
            this.setWaiting(RecipeResult.FAIL_NO_ENOUGH_EU_IN.reason())
        }

        if (this.status == Status.WAITING) {
            this.doDamping()
        }
    }

    protected open fun getRecipe(): GTRecipe? {
        if (!checkBeforeWorking()) return null

        val parallelData = calculateParallels() ?: return null

        val wirelessTrait = getMachine().getWirelessNetworkEnergyHandler()
        val recipe = if (wirelessTrait != null) {
            buildFinalWirelessRecipe(parallelData, wirelessTrait)
        } else {
            buildFinalNormalRecipe(parallelData)
        }

        return recipe?.also { batchMonitorInputs = parallelData.monitorInputs.bind(it) }
    }

    protected open fun calculateParallels(): ParallelData? {
        val recipes = lookupRecipeSet()
        val totalParallel = getMachine().maxParallel.toLong() * getMultipleThreads()

        return RecipeCalculationHelper.calculateParallelsWithGreedyAllocation(
            recipes,
            totalParallel,
            machine,
            getParallelAndConsumption = { recipe, remaining -> calculateParallel(machine, recipe, remaining) }
        )
    }

    protected open fun buildFinalNormalRecipe(parallelData: ParallelData): GTRecipe? {
        val maxEUt = getMachine().overclockVoltage
        val (itemOutputs, fluidOutputs, totalEu) = RecipeCalculationHelper.processParallelDataNormal(
            parallelData,
            machine,
            maxEUt,
            euMultiplier,
            { getRecipeEut(it).toDouble() * it.duration }
        )

        if (!RecipeCalculationHelper.hasOutputs(itemOutputs, fluidOutputs)) {
            if (recipeStatus == null || recipeStatus.isSuccess) RecipeResult.of(this.machine, RecipeResult.FAIL_FIND)
            return null
        }

        val recipe = RecipeCalculationHelper.buildNormalRecipe(itemOutputs, fluidOutputs, totalEu, maxEUt, 20)
        RecipeMultiplierTracker.captureReduction(
            getMachine(),
            recipe,
            energyReductionMultiplier,
            durationReductionMultiplier
        )
        return recipe
    }

    protected open fun buildFinalWirelessRecipe(
        parallelData: ParallelData,
        wirelessTrait: IWirelessNetworkEnergyHandler
    ): WirelessGTRecipe? {
        if (!wirelessTrait.isOnline) return null

        val (itemOutputs, fluidOutputs, totalEu) = RecipeCalculationHelper.processParallelDataWireless(
            parallelData,
            machine,
            wirelessTrait.maxAvailableEnergy,
            euMultiplier,
            this::getRecipeEut
        )

        if (!RecipeCalculationHelper.hasOutputs(itemOutputs, fluidOutputs)) {
            if (recipeStatus == null || recipeStatus.isSuccess) RecipeResult.of(this.machine, RecipeResult.FAIL_FIND)
            return null
        }

        val recipe = RecipeCalculationHelper.buildWirelessRecipe(
            itemOutputs,
            fluidOutputs,
            20,
            totalEu
        )
        RecipeMultiplierTracker.captureReduction(
            getMachine(),
            recipe,
            energyReductionMultiplier,
            durationReductionMultiplier
        )
        return recipe
    }

    protected open fun checkBeforeWorking(): Boolean {
        if (!machine.hasProxies()) return false
        if (getMachine().overclockVoltage <= 0) return false
        if (getMachine().getWirelessNetworkEnergyHandler()?.isOnline == false) return false
        return true
    }

    protected open fun calculateParallel(
        machine: IRecipeLogicMachine,
        match: GTRecipe,
        remain: Long
    ): LongLongPair {
        val p = IParallelLogic.getMaxParallel(machine, match, remain)
        return LongLongPair.of(p, p)
    }

    open fun getMultipleThreads(): Int = if (getMachine().getAdditionalThread() > 0) getMachine().getAdditionalThread() else 1

    protected open val euMultiplier: Double
        get() {
            val maintenanceMachine = (machine as IRecipeCapabilityMachine).maintenanceMachine
            return if (maintenanceMachine != null) {
                maintenanceMachine.durationMultiplier * energyReductionMultiplier * durationReductionMultiplier
            } else {
                energyReductionMultiplier * durationReductionMultiplier
            }
        }

    protected open val energyReductionMultiplier: Double
        get() = reductionEUt

    protected open val durationReductionMultiplier: Double
        get() = reductionDuration

    protected open fun getRecipeEut(recipe: GTRecipe): Long = RecipeHelper.getInputEUt(recipe)

    protected open fun lookupRecipeSet(): Set<GTRecipe> = if (isLock) {
        when {
            lockRecipe == null -> {
                lockRecipe = machine.recipeType.lookup.find(machine, this::checkRecipe)
                lockRecipe?.let { Collections.singleton(it) } ?: emptySet()
            }
            checkRecipe(lockRecipe) -> Collections.singleton(lockRecipe)
            else -> emptySet()
        }
    } else {
        machine.recipeType.lookup.getRecipeIterator(machine, this::checkRecipe).asSequence()
            .toCollection(ObjectOpenHashSet())
    }

    protected open fun checkRecipe(recipe: GTRecipe): Boolean = RecipeRunnerHelper.matchRecipe(machine, recipe) &&
        IGTRecipe.of(recipe).euTier <= getMachine().tier &&
        recipe.checkConditions(this).isSuccess &&
        (recipeCheck == null || recipeCheck.test(recipe, machine))

    override fun getWirelessMachine(): IWirelessElectricMultiblockMachine = machine as IWirelessElectricMultiblockMachine

    fun setUseMultipleRecipes(useMultipleRecipes: Boolean) {
        this.useMultipleRecipes = useMultipleRecipes
    }

    fun isMultipleRecipeMode(): Boolean = this.useMultipleRecipes

    // ========================================
    // CONCURRENT MODE
    // ========================================

    override fun serverTick() {
        if (!concurrent.isEnabled) return super.serverTick()
        if (!concurrent.serverTick()) {
            subscription?.unsubscribe()
            subscription = null
        }
    }

    override fun updateTickSubscription() {
        concurrent.markLookupPending()
        super.updateTickSubscription()
    }

    override fun getConcurrentEngine(): ConcurrentRecipeEngine = concurrent

    override fun getConcurrentRecipes(): Iterator<GTRecipe> = if (isLock) {
        val locked = lockRecipe
        when {
            locked == null -> {
                val found = machine.recipeType.lookup.find(machine, this::checkRecipe)
                lockRecipe = found
                if (found != null && (allowsConcurrentRecipeRepeats() || !concurrent.isRecipeActive(found.id))) {
                    Collections.singleton(found).iterator()
                } else {
                    Collections.emptyIterator()
                }
            }

            checkConcurrentCandidate(locked) -> Collections.singleton(locked).iterator()
            else -> Collections.emptyIterator()
        }
    } else {
        machine.recipeType.lookup.getRecipeIterator(machine, ::checkConcurrentCandidate)
    }

    private fun checkConcurrentCandidate(recipe: GTRecipe): Boolean =
        (allowsConcurrentRecipeRepeats() || !concurrent.isRecipeActive(recipe.id)) && checkRecipe(recipe)

    override fun getConcurrentParallels(recipe: GTRecipe): LongLongPair {
        val budget = calculateParallel(machine, recipe, Long.MAX_VALUE)
        // Recipes left off the shared budget also run uncapped per process.
        val process = if (budget.secondLong() == 0L) {
            Long.MAX_VALUE
        } else {
            NumberUtils.saturatedMultiply(getMachine().maxParallel.toLong(), getMultipleThreads().toLong())
        }
        return LongLongPair.of(budget.firstLong(), process)
    }

    override fun getConcurrentEUt(recipe: GTRecipe): Long = getRecipeEut(recipe)

    override fun getConcurrentEnergyReduction(): Double = energyReductionMultiplier

    override fun getConcurrentDurationReduction(): Double = durationReductionMultiplier

    // ========================================
    // PERSISTENCE
    // ========================================

    override fun saveCustomPersistedData(tag: CompoundTag, forDrop: Boolean) {
        super.saveCustomPersistedData(tag, forDrop)
        if (!forDrop) concurrent.save(tag)
    }

    override fun loadCustomPersistedData(tag: CompoundTag) {
        super.loadCustomPersistedData(tag)
        concurrent.load(tag)
    }

    override fun getFieldHolder(): ManagedFieldHolder = MANAGED_FIELD_HOLDER

    companion object {
        val MANAGED_FIELD_HOLDER = ManagedFieldHolder(MutableRecipesLogic::class.java, RecipeLogic.MANAGED_FIELD_HOLDER)
    }
}
