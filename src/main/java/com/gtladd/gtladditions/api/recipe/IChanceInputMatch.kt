package com.gtladd.gtladditions.api.recipe

import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap

interface IChanceInputMatch {
    fun handleChanceInputs(
        recipe: GTRecipe,
        contents: Reference2ObjectOpenHashMap<RecipeCapability<*>, MutableList<Any>>,
        simulate: Boolean
    ): Boolean
}
