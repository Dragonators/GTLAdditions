package com.gtladd.gtladditions.api.machine.logic

import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gtladd.gtladditions.api.machine.multiblock.GTLAddWorkableElectricMultipleRecipesMachine
import java.util.function.Predicate

open class GTLAddMultipleTypeRecipesLogic(
    machine: GTLAddWorkableElectricMultipleRecipesMachine,
    beforeWorking: Predicate<IRecipeLogicMachine>? = null
) : GTLAddMultipleRecipesLogic(machine, beforeWorking) {
    override fun matchingRecipes(): Iterator<GTRecipe> = machine.recipeTypes.asSequence()
        .flatMap { it.lookup.getRecipeIterator(machine, this::checkRecipe).asSequence() }
        .iterator()

    override fun concurrentLookupRecipes(): Iterator<GTRecipe> = machine.recipeTypes.asSequence()
        .flatMap { it.lookup.getRecipeIterator(machine, ::checkConcurrentCandidate).asSequence() }
        .iterator()

    override fun findLockRecipe(): GTRecipe? =
        machine.recipeTypes.firstNotNullOfOrNull { it.lookup.find(machine, this::checkRecipe) }
}
