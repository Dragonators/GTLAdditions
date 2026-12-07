package com.gtladd.gtladditions.api.machine.logic

import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.content.Content
import com.gtladd.gtladditions.api.machine.wireless.GTLAddWirelessWorkableElectricMultipleRecipesMachine
import com.gtladd.gtladditions.api.recipe.WirelessGTRecipe
import com.gtladd.gtladditions.utils.recipe.RecipeCalculationHelper
import it.unimi.dsi.fastutil.objects.ObjectArrayList
import java.math.BigInteger
import java.util.function.BiPredicate

open class GTLAddMultipleTypeWirelessRecipesLogic : GTLAddMultipleWirelessRecipesLogic {
    constructor(parallel: GTLAddWirelessWorkableElectricMultipleRecipesMachine) : super(parallel)

    constructor(
        parallel: GTLAddWirelessWorkableElectricMultipleRecipesMachine,
        beforeWorking: BiPredicate<GTRecipe, IRecipeLogicMachine>?
    ) : super(parallel, beforeWorking)

    override fun buildWirelessRecipe(
        itemOutputs: ObjectArrayList<Content>,
        fluidOutputs: ObjectArrayList<Content>,
        totalEu: BigInteger
    ): WirelessGTRecipe = RecipeCalculationHelper.buildWirelessRecipe(
        itemOutputs,
        fluidOutputs,
        limited.getLimitedDuration(),
        totalEu,
        getMachine().recipeType
    )

    override fun matchingRecipes(): Iterator<GTRecipe> = machine.recipeTypes.asSequence()
        .flatMap { it.lookup.getRecipeIterator(machine, this::checkRecipe).asSequence() }
        .iterator()

    override fun concurrentLookupRecipes(): Iterator<GTRecipe> = machine.recipeTypes.asSequence()
        .flatMap { it.lookup.getRecipeIterator(machine, ::checkConcurrentCandidate).asSequence() }
        .iterator()

    override fun findLockRecipe(): GTRecipe? =
        machine.recipeTypes.firstNotNullOfOrNull { it.lookup.find(machine, this::checkRecipe) }
}
