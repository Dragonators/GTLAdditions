package com.gtladd.gtladditions.api.machine.logic.concurrent

import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gtladd.gtladditions.utils.recipe.ConcurrentBatch
import org.gtlcore.gtlcore.api.machine.trait.IRecipeCapabilityMachine
import org.gtlcore.gtlcore.api.recipe.RecipeResult
import org.gtlcore.gtlcore.api.recipe.RecipeRunnerHelper
import java.math.BigDecimal
import java.math.BigInteger
import kotlin.math.roundToLong
import kotlin.math.sign

class ConcurrentLookupScope internal constructor(
    private val engine: ConcurrentRecipeEngine,
    private val host: IConcurrentRecipeLogic,
    private var remainingWiredEUt: Long,
    private var remainingWirelessEu: BigInteger?
) {

    fun startProcess(recipe: GTRecipe): ConcurrentProcess? {
        val rawEut = host.getConcurrentEUt(recipe)
        // Without power left, skip input queries of every remaining candidate that draws power.
        val wireless = remainingWirelessEu
        if (rawEut > 0 && (wireless?.signum() ?: remainingWiredEUt.sign) <= 0) {
            RecipeResult.of(engine.logic.machine, RecipeResult.FAIL_NO_ENOUGH_EU_IN)
            return null
        }

        val parallels = host.getConcurrentParallels(recipe)
        val maxInputParallel = parallels.firstLong()
        val machineParallel = parallels.secondLong()
        if (maxInputParallel <= 0 || machineParallel <= 0) return null

        val eut = if (rawEut > 0) (rawEut * host.getConcurrentEnergyReduction()).roundToLong().coerceAtLeast(1L) else 0L
        val duration = (recipe.duration * host.getConcurrentDurationReduction()).coerceAtLeast(1.0)
        val durationMultiplier = maintenanceMultiplier()
        val targetBatchDuration = engine.targetBatchDuration()

        val batch = if (wireless != null) {
            ConcurrentBatch.calculateWireless(maxInputParallel, machineParallel, eut, duration, durationMultiplier, targetBatchDuration, wireless)
        } else {
            ConcurrentBatch.calculateWired(maxInputParallel, machineParallel, eut, duration, durationMultiplier, targetBatchDuration, remainingWiredEUt)
        }
        if (batch == null) {
            RecipeResult.of(engine.logic.machine, RecipeResult.FAIL_NO_ENOUGH_EU_IN)
            return null
        }
        return startProcess(recipe, batch.parallel, batch.duration, batch.eut)
    }

    fun startProcess(prepared: GTRecipe, parallel: Long, duration: Int, eut: BigInteger): ConcurrentProcess? {
        val wireless = remainingWirelessEu != null
        val noEnergy = eut.signum() <= 0
        val machine = engine.logic.machine
        val multiplied = engine.prepareRecipe(prepared, parallel, duration, if (wireless || noEnergy) null else eut.toLong())
        if (!RecipeRunnerHelper.matchConsumedRecipeInput(machine, multiplied)) return null

        val builtRecipe = engine.rollRecipeOutputs(multiplied)
        if (!RecipeRunnerHelper.matchRecipeOutput(machine, builtRecipe) ||
            !machine.beforeWorking(builtRecipe) ||
            !RecipeRunnerHelper.handleRecipeInput(machine, builtRecipe)
        ) {
            return null
        }

        return when {
            noEnergy -> ConcurrentProcess(builtRecipe, 0L, null)
            wireless -> ConcurrentProcess(builtRecipe, 0L, eut.negate())
            else -> ConcurrentProcess(builtRecipe, eut.toLong(), null)
        }
    }

    fun hasEnoughEnergy(eut: BigInteger, duration: Int): Boolean {
        if (eut.signum() <= 0) return true
        return remainingWirelessEu?.let { eut.multiply(BigInteger.valueOf(duration.toLong())) <= it } ?: (eut <= BigInteger.valueOf(remainingWiredEUt))
    }

    internal fun consumeEnergy(process: ConcurrentProcess) {
        val wireless = remainingWirelessEu
        if (wireless != null) {
            val eut = process.wirelessEut
            if (eut != null && eut.signum() < 0) remainingWirelessEu = wireless.add(eut.multiply(BigInteger.valueOf(process.duration.toLong())))
        } else {
            remainingWiredEUt -= process.wiredEut
        }
    }

    private fun maintenanceMultiplier(): BigDecimal =
        (engine.logic.machine as IRecipeCapabilityMachine).maintenanceMachine?.durationMultiplier?.toBigDecimal() ?: BigDecimal.ONE
}
