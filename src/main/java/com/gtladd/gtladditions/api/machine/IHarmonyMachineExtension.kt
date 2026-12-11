package com.gtladd.gtladditions.api.machine

import com.gregtechceu.gtceu.api.recipe.GTRecipe
import org.gtlcore.gtlcore.api.recipe.RecipeExtensionCopier
import java.math.BigInteger

interface IHarmonyMachineExtension {

    fun applyCreateDataOutput(recipe: GTRecipe): GTRecipe = recipe.copy().also {
        RecipeExtensionCopier.copy(recipe, it)
    }

    fun shouldDisplayInternalGasStorage(): Boolean = true

    fun getDisplayStartupEnergy(): BigInteger

    companion object {
        const val CREATE_DATA_PLASMA = 15_728_640L
    }
}
