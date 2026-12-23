package com.gtladd.gtladditions.api.machine.logic.concurrent

import com.gregtechceu.gtceu.api.capability.recipe.EURecipeCapability
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.chance.logic.ChanceLogic
import com.gregtechceu.gtceu.api.recipe.content.Content
import com.gtladd.gtladditions.api.machine.IGTLAddMultiRecipeMachine
import com.gtladd.gtladditions.api.machine.IWirelessElectricMultiblockMachine
import com.gtladd.gtladditions.api.machine.trait.IWirelessNetworkEnergyHandler
import com.gtladd.gtladditions.mixin.gtceu.api.machine.trait.RecipeLogicAccessor
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.Tag
import net.minecraft.resources.ResourceLocation
import org.gtlcore.gtlcore.api.machine.ISuspendableMachine
import org.gtlcore.gtlcore.api.machine.trait.IRecipeStatus
import org.gtlcore.gtlcore.api.recipe.IAdvancedContentModifier
import org.gtlcore.gtlcore.api.recipe.IGTRecipe
import org.gtlcore.gtlcore.api.recipe.IParallelLogic
import org.gtlcore.gtlcore.api.recipe.RecipeExtensionCopier
import org.gtlcore.gtlcore.api.recipe.RecipeResult
import org.gtlcore.gtlcore.api.recipe.RecipeRunnerHelper
import org.gtlcore.gtlcore.utils.datastructure.Int128
import java.math.BigInteger

class ConcurrentRecipeEngine(val logic: RecipeLogic, private val host: IConcurrentRecipeLogic) {

    private val processes = arrayOfNulls<ConcurrentProcess>(MAX_PROCESSES)
    private val activeRecipes = Object2IntOpenHashMap<ResourceLocation>()
    private var lookupPending = true

    var activeCount = 0
        private set

    val isActive: Boolean
        get() = activeCount > 0

    val isEnabled: Boolean
        get() = isActive || host.isConcurrentEnabled() && !isNormalRunning

    private val isNormalRunning: Boolean
        get() = logic.lastRecipe != null && logic.duration > 0 && !logic.isIdle

    fun getProcess(index: Int): ConcurrentProcess? = processes[index]

    fun isRecipeActive(id: ResourceLocation): Boolean = activeRecipes.getInt(id) > 0

    private fun addProcess(slot: Int, process: ConcurrentProcess) {
        processes[slot] = process
        activeRecipes.addTo(process.recipe.id, 1)
        activeCount++
    }

    /** Negative draws, positive feeds. */
    fun totalEUt(): BigInteger {
        var total = BigInteger.ZERO
        if (logic.isSuspend) return total

        for (process in processes) {
            if (process == null || process.state != ConcurrentProcess.State.WORKING) continue
            total = if (process.wirelessEut != null) total + process.wirelessEut else total - BigInteger.valueOf(process.wiredEut)
        }
        return total
    }

    fun actualParallel(): Int128 {
        val total = Int128()
        if (!logic.isWorking) return total

        for (process in processes) {
            if (process?.state == ConcurrentProcess.State.WORKING) total.add(process.parallel)
        }
        return total
    }

    // ========================================
    // TICK
    // ========================================

    /** Returns true while the recipe logic should stay subscribed. */
    fun serverTick(): Boolean {
        if (logic.isSuspend) return false

        val machine = logic.machine
        var runMask = 0L
        if (isActive) {
            var wirelessMask = 0L
            var wirelessEutSum = BigInteger.ZERO
            for (i in processes.indices) {
                val process = processes[i] ?: continue
                val wirelessEut = process.wirelessEut
                if (wirelessEut != null && !process.recipe.hasTick()) {
                    process.state = ConcurrentProcess.State.WORKING
                    wirelessEutSum = if (wirelessMask == 0L) wirelessEut else wirelessEutSum.add(wirelessEut)
                    wirelessMask = wirelessMask or (1L shl i)
                } else if (host.handleConcurrentTickRecipe(process)) {
                    process.state = ConcurrentProcess.State.WORKING
                    runMask = runMask or (1L shl i)
                } else {
                    process.state = ConcurrentProcess.State.WAITING
                }
            }

            if (wirelessMask != 0L) {
                val paidMask = if (host.consumeConcurrentWirelessEnergy(wirelessEutSum)) {
                    wirelessMask
                } else {
                    fallbackWirelessEnergy(wirelessMask)
                }
                runMask = runMask or paidMask
            }
        }

        val progressed = runMask != 0L
        var anyFinished = false
        if (progressed) {
            if (!machine.onWorking()) {
                interrupt()
                return false
            }

            var mask = runMask
            while (mask != 0L) {
                val i = mask.countTrailingZeroBits()
                mask = mask and (mask - 1L)
                val process = processes[i]!!
                if (++process.progress < process.duration) continue

                if (!anyFinished) {
                    machine.afterWorking()
                    anyFinished = true
                }

                RecipeRunnerHelper.handleRecipeOutput(machine, process.recipe)
                processes[i] = null
                if (activeRecipes.addTo(process.recipe.id, -1) == 1) activeRecipes.removeInt(process.recipe.id)
                activeCount--
                runMask = runMask and (1L shl i).inv()
            }
        }

        val beforeLookup = activeCount
        val suspendable = machine as? ISuspendableMachine
        if (suspendable?.`gtlcore$isSuspendAfterFinish`() == true) {
            if (activeCount == 0) {
                suspendable.`gtlcore$setSuspendAfterFinish`(false)
                logic.status = RecipeLogic.Status.SUSPEND
                return false
            }
        } else if (activeCount < processes.size &&
            (anyFinished || (lookupPending && (activeCount == 0 || machine.self().offsetTimer % targetBatchDuration().toLong() == 0L)))
        ) {
            if (host.isConcurrentEnabled()) findAndHandleRecipes()
        }

        // setStatus calls updateTickSubscription on transitions, which would re-arm lookupPending.
        val pending = lookupPending
        // Summarize from surviving processes after completions and replenishment; newly started processes enter as WORKING.
        when {
            activeCount == 0 -> logic.status = RecipeLogic.Status.IDLE
            runMask != 0L || activeCount > beforeLookup -> logic.status = RecipeLogic.Status.WORKING
            else -> logic.setWaiting(RecipeResult.FAIL_NO_ENOUGH_EU_IN.reason())
        }
        if (!pending) lookupPending = false
        // Process progress and slots are saved via custom NBT outside LDLib's managed field dirty scan.
        if (progressed || activeCount > beforeLookup) logic.onChanged()

        return isActive || (anyFinished && !host.isConcurrentEnabled())
    }

    fun handleTickRecipe(process: ConcurrentProcess): Boolean {
        val recipe = process.recipe
        if (recipe.hasTick() && !logic.handleTickRecipe(recipe).isSuccess) return false
        val eut = process.wirelessEut ?: return true
        return host.consumeConcurrentWirelessEnergy(eut)
    }

    fun consumeWirelessEnergy(energy: BigInteger): Boolean {
        val handler = wirelessHandler() ?: return false
        return handler.isOnline && (energy.signum() == 0 || handler.consumeEnergy(energy))
    }

    private fun fallbackWirelessEnergy(wirelessMask: Long): Long {
        if (wirelessMask and (wirelessMask - 1L) == 0L) {
            processes[wirelessMask.countTrailingZeroBits()]!!.state = ConcurrentProcess.State.WAITING
            return 0L
        }

        var paidMask = 0L
        var mask = wirelessMask
        while (mask != 0L) {
            val i = mask.countTrailingZeroBits()
            mask = mask and (mask - 1L)
            val process = processes[i]!!
            if (host.consumeConcurrentWirelessEnergy(process.wirelessEut!!)) {
                paidMask = paidMask or (1L shl i)
            } else {
                process.state = ConcurrentProcess.State.WAITING
            }
        }
        return paidMask
    }

    // ========================================
    // RECIPE SETUP
    // ========================================

    private fun findAndHandleRecipes() {
        clearClassicLastRecipe()
        val status = logic as IRecipeStatus
        status.recipeStatus = null
        val wirelessHandler = wirelessHandler()
        if (!logic.machine.hasProxies() || !(wirelessHandler?.isOnline ?: (overclockVoltage() > 0)) || !host.canStartConcurrent()) {
            lookupPending = false
            return
        }

        val scope = if (wirelessHandler != null) {
            var remaining = wirelessHandler.maxAvailableEnergy
            for (process in processes) {
                if (process == null) continue
                val eut = process.wirelessEut ?: continue
                if (eut.signum() < 0) remaining += eut.multiply(BigInteger.valueOf((process.duration - process.progress).toLong()))
            }
            ConcurrentLookupScope(this, host, 0L, remaining)
        } else {
            var remaining = overclockVoltage()
            for (process in processes) {
                if (process != null) remaining -= process.wiredEut
            }
            ConcurrentLookupScope(this, host, remaining, null)
        }

        host.startConcurrentProcesses(scope)

        // Unmatched candidates and optional fluid probes overwrite recipeStatus during lookup.
        if (isActive) status.recipeStatus = null
        // Paying inputs and outputs notified the hatches; those changes are this lookup's own.
        lookupPending = false
    }

    internal fun startMatchingRecipes(scope: ConcurrentLookupScope) {
        val status = logic as IRecipeStatus
        /*
         * Streaming lookup keeps advancing RecipeIterator after a matched candidate fails to start;
         * preserve its start failure so later unmatched probes (shared ingredients or partial stacks)
         * cannot overwrite it with FAIL_INPUT.
         */
        var startFailure: RecipeResult? = null
        val allowRepeats = host.allowsConcurrentRecipeRepeats()
        val candidates = host.getConcurrentRecipes()
        while (activeCount < processes.size && candidates.hasNext()) {
            val recipe = candidates.next()
            if (!allowRepeats && isRecipeActive(recipe.id)) continue
            do {
                status.recipeStatus = null
                val process = host.startConcurrentProcess(recipe, scope)
                if (process == null) {
                    if (startFailure == null) {
                        startFailure = status.recipeStatus?.takeIf { !it.isSuccess && it.reason() != null }
                    }
                    break
                }

                registerProcess(process, scope)
                // The previous payment may have exhausted the active input handler.
            } while (allowRepeats && activeCount < processes.size && RecipeRunnerHelper.matchRecipeInput(logic.machine, recipe))
        }

        if (!isActive && startFailure != null) status.recipeStatus = startFailure
    }

    internal fun registerProcess(process: ConcurrentProcess, scope: ConcurrentLookupScope) {
        addProcess(processes.indexOfFirst { it == null }, process)
        scope.consumeEnergy(process)
    }

    fun buildRecipe(prepared: GTRecipe, parallel: Long, duration: Int, wiredEut: Long?): GTRecipe =
        rollRecipeOutputs(prepareRecipe(prepared, parallel, duration, wiredEut))

    internal fun prepareRecipe(prepared: GTRecipe, parallel: Long, duration: Int, wiredEut: Long?): GTRecipe {
        val copy = RecipeExtensionCopier.copy(prepared, prepared.copy(IAdvancedContentModifier.preciseMultiplier(parallel), false))
        IGTRecipe.of(copy).realParallels = parallel
        // Keep non-EU tick contents (e.g. CWU) unscaled; EU is replaced with the planned per-tick draw.
        copy.tickInputs.clear()
        copy.tickOutputs.clear()
        for ((capability, contents) in prepared.tickInputs) {
            if (capability !== EURecipeCapability.CAP) copy.tickInputs[capability] = contents
        }
        for ((capability, contents) in prepared.tickOutputs) {
            if (capability !== EURecipeCapability.CAP) copy.tickOutputs[capability] = contents
        }
        if (wiredEut != null) {
            val chance = ChanceLogic.getMaxChancedValue()
            copy.tickInputs[EURecipeCapability.CAP] = listOf(Content(wiredEut, chance, chance, 0, null, null))
        }
        copy.duration = duration
        return copy
    }

    internal fun rollRecipeOutputs(recipe: GTRecipe): GTRecipe {
        val rolled = IParallelLogic.getRecipeOutputChance(logic.machine, recipe)
        IGTRecipe.of(rolled).setHasTick(rolled.tickInputs.isNotEmpty() || rolled.tickOutputs.isNotEmpty())
        return rolled
    }

    internal fun targetBatchDuration(): Int =
        ((logic.machine as? IGTLAddMultiRecipeMachine)?.getLimitedDuration() ?: 20).coerceAtLeast(1)

    // ========================================
    // LIFECYCLE
    // ========================================

    fun markLookupPending() {
        lookupPending = true
    }

    fun onConcurrentStateChanged() {
        if (isEnabled) clearClassicLastRecipe()
        logic.updateTickSubscription()
    }

    fun setProgress(progress: Int) {
        for (process in processes) process?.progress = progress
    }

    private fun interrupt() {
        clear()
        if (!logic.isSuspend) logic.status = RecipeLogic.Status.IDLE
    }

    fun clear() {
        val hadActive = isActive
        reset()
        if (hadActive) logic.onChanged()
    }

    private fun reset() {
        processes.fill(null)
        activeRecipes.clear()
        activeCount = 0
        lookupPending = true
    }

    // ========================================
    // PERSISTENCE
    // ========================================

    fun save(tag: CompoundTag) {
        if (activeCount == 0) return

        val list = ListTag()
        for (process in processes) {
            process?.save()?.let(list::add)
        }
        if (list.isNotEmpty()) tag.put("concurrentProcesses", list)
    }

    fun load(tag: CompoundTag) {
        reset()
        val list = tag.getList("concurrentProcesses", Tag.TAG_COMPOUND.toInt())
        for (i in list.indices) {
            if (activeCount >= processes.size) break
            val process = ConcurrentProcess.load(list.getCompound(i)) ?: continue
            addProcess(activeCount, process)
        }
        if (isActive) clearClassicLastRecipe()
    }

    // ========================================
    // HELPERS
    // ========================================

    private fun overclockVoltage(): Long = (logic.machine.self() as WorkableElectricMultiblockMachine).overclockVoltage

    private fun wirelessHandler(): IWirelessNetworkEnergyHandler? =
        (logic.machine as? IWirelessElectricMultiblockMachine)?.getWirelessNetworkEnergyHandler()

    private fun clearClassicLastRecipe() {
        // The finished classic recipe stays as lastRecipe and would read as this machine's output.
        if (logic.lastRecipe != null) (logic as RecipeLogicAccessor).setLastRecipeField(null)
    }

    companion object {
        const val MAX_PROCESSES = Long.SIZE_BITS
    }
}
