package com.gtladd.gtladditions.api.machine.logic.concurrent

import com.gregtechceu.gtceu.api.machine.MetaMachine
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.RecipeHelper
import com.gtladd.gtladditions.api.machine.IConcurrentMachine
import it.unimi.dsi.fastutil.longs.LongLongPair
import java.math.BigInteger

interface IConcurrentRecipeLogic {

    fun getConcurrentEngine(): ConcurrentRecipeEngine

    fun isConcurrentEnabled(): Boolean = (getConcurrentEngine().logic.machine as? IConcurrentMachine)?.isConcurrentEnabled() == true

    fun getConcurrentRecipes(): Iterator<GTRecipe>

    fun canStartConcurrent(): Boolean = true

    fun allowsConcurrentRecipeRepeats(): Boolean = false

    /**
     * Returns `(maxInputParallel, baseMachineParallel)` for [recipe]:
     *
     * - First: max parallels the input hatches can supply.
     * - Second: machine parallel of one process (`Long.MAX_VALUE` = uncapped).
     */
    fun getConcurrentParallels(recipe: GTRecipe): LongLongPair

    fun getConcurrentEUt(recipe: GTRecipe): Long = RecipeHelper.getInputEUt(recipe)

    fun getConcurrentEnergyReduction(): Double

    fun getConcurrentDurationReduction(): Double

    fun startConcurrentProcesses(scope: ConcurrentLookupScope) = getConcurrentEngine().startMatchingRecipes(scope)

    fun startConcurrentProcess(recipe: GTRecipe, scope: ConcurrentLookupScope): ConcurrentProcess? = scope.startProcess(recipe)

    fun consumeConcurrentWirelessEnergy(energy: BigInteger): Boolean = getConcurrentEngine().consumeWirelessEnergy(energy)

    fun handleConcurrentTickRecipe(process: ConcurrentProcess): Boolean = getConcurrentEngine().handleTickRecipe(process)

    companion object {
        @JvmStatic
        fun of(machine: MetaMachine?): IConcurrentRecipeLogic? {
            if (machine !is IMultiController || !machine.isFormed) return null
            val logic = (machine as? IRecipeLogicMachine)?.recipeLogic as? IConcurrentRecipeLogic ?: return null
            return logic.takeIf { it.getConcurrentEngine().isEnabled }
        }
    }
}
