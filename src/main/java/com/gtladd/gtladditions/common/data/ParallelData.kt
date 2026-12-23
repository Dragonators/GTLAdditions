package com.gtladd.gtladditions.common.data

import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gtladd.gtladditions.integration.gtlcore.monitor.BatchMonitorInputs
import com.lowdragmc.lowdraglib.side.fluid.FluidStack
import net.minecraft.world.item.ItemStack
import org.gtlcore.gtlcore.common.machine.trait.MultipleRecipesLogic
import org.gtlcore.gtlcore.utils.NumberUtils

/**
 * Data structure for parallel recipe processing.
 * Contains a list of recipes and their corresponding parallel counts.
 *
 * @param originRecipeList The list of recipes to be processed in parallel
 * @param parallels  Array of parallel counts for each recipe, matching the order in recipeList
 */
@Suppress("ArrayInDataClass")
data class ParallelData(
    val originRecipeList: List<GTRecipe>,
    val parallels: LongArray,
    val shouldProcess: Boolean = true,
    val processedRecipeList: List<GTRecipe>? = null
) {
    private val monitorInputs = BatchMonitorInputs()
    private var actualParallel = 0L

    fun addProcessed(recipe: GTRecipe, parallel: Long) {
        monitorInputs.addInputs(recipe.inputs)
        actualParallel = NumberUtils.saturatedAdd(actualParallel, parallel)
    }

    fun addInput(item: ItemStack) = monitorInputs.addInput(item)

    fun addInput(fluid: FluidStack) = monitorInputs.addInput(fluid)

    fun bind(recipe: GTRecipe): BatchMonitorInputs {
        recipe.data.putLong(MultipleRecipesLogic.ACTUAL_PARALLELS_KEY, actualParallel)
        return monitorInputs.bind(recipe)
    }
}
