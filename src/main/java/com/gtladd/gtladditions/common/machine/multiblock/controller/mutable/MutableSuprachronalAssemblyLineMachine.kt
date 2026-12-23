package com.gtladd.gtladditions.common.machine.multiblock.controller.mutable

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.common.recipe.condition.ResearchCondition
import com.gtladd.gtladditions.api.machine.IConcurrentMachine
import com.gtladd.gtladditions.api.machine.IThreadModifierMachine
import com.gtladd.gtladditions.api.machine.IWirelessElectricMultiblockMachine
import com.gtladd.gtladditions.api.machine.feature.IThreadModifierPart
import com.gtladd.gtladditions.api.machine.logic.MutableRecipesLogic
import com.gtladd.gtladditions.common.machine.multiblock.controller.module.SuprachronalResonaticCircuitAssemblyModule
import org.gtlcore.gtlcore.api.machine.multiblock.ParallelMachine
import org.gtlcore.gtlcore.api.machine.trait.IRecipeCapabilityMachine
import org.gtlcore.gtlcore.api.recipe.RecipeResult
import org.gtlcore.gtlcore.common.machine.multiblock.electric.SuprachronalAssemblyLineMachine
import java.util.function.BiPredicate

class MutableSuprachronalAssemblyLineMachine(holder: IMachineBlockEntity, vararg args: Any?) :
    SuprachronalAssemblyLineMachine(holder, *args),
    IWirelessElectricMultiblockMachine,
    IThreadModifierMachine,
    IConcurrentMachine,
    ParallelMachine {
    private var threadPartMachine: IThreadModifierPart? = null

    override fun createRecipeLogic(vararg args: Any): RecipeLogic = MutableRecipesLogic(this, DATA_CHECK, 1.0, 0.4)

    @Suppress("UNCHECKED_CAST")
    override fun getRecipeLogic(): MutableRecipesLogic<MutableSuprachronalAssemblyLineMachine> = super.getRecipeLogic() as MutableRecipesLogic<MutableSuprachronalAssemblyLineMachine>

    override fun onStructureInvalid() {
        super.onStructureInvalid()
        threadPartMachine = null
        getRecipeLogic().setUseMultipleRecipes(false)
    }

    override fun onPartUnload() {
        super.onPartUnload()
        threadPartMachine = null
        getRecipeLogic().setUseMultipleRecipes(false)
        syncConnectedResonaticModules()
    }

    override fun onConcurrentStateChanged() {
        super.onConcurrentStateChanged()
        syncConnectedResonaticModules()
    }

    @Suppress("CAST_NEVER_SUCCEEDS")
    override fun getMaxParallel(): Int = (this as IRecipeCapabilityMachine).parallelHatch?.currentParallel ?: 1

    override fun setThreadPartMachine(threadModifierPart: IThreadModifierPart) {
        this.threadPartMachine = threadModifierPart
    }

    override fun getThreadPartMachine(): IThreadModifierPart? = this.threadPartMachine

    private fun syncConnectedResonaticModules() {
        for (module in moduleSet) {
            (module as? SuprachronalResonaticCircuitAssemblyModule)?.onConcurrentStateChanged()
        }
    }

    companion object {
        private val DATA_CHECK = BiPredicate { recipe: GTRecipe, recipeLogicMachine: IRecipeLogicMachine ->
            if (recipeLogicMachine is IRecipeCapabilityMachine) {
                val result = recipeLogicMachine.dataAccessHatch?.isRecipeAvailable(recipe)
                    ?: recipe.conditions.none { it is ResearchCondition }
                if (!result) RecipeResult.of(recipeLogicMachine, RecipeResult.FAIL_NO_FIND_RESEARCHED)
                return@BiPredicate result
            }
            false
        }
    }
}
