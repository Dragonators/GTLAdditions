package com.gtladd.gtladditions.api.machine.gui

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.network.chat.MutableComponent
import net.minecraft.world.item.ItemStack
import net.minecraftforge.fluids.FluidStack
import org.gtlcore.gtlcore.api.recipe.ingredient.LongIngredient
import kotlin.math.roundToInt

internal data class MultiUnitOutput(
    val item: ItemStack,
    val fluid: FluidStack,
    val amount: Long
) {
    fun toTag(): CompoundTag = CompoundTag().apply {
        if (item.isEmpty) {
            putString("kind", "fluid")
            put("fluid", fluid.writeToNBT(CompoundTag()))
        } else {
            putString("kind", "item")
            put("item", item.save(CompoundTag()))
        }
        putLong("amount", amount)
    }

    companion object {
        fun of(tag: CompoundTag): MultiUnitOutput = if (tag.getString("kind") == "fluid") {
            MultiUnitOutput(ItemStack.EMPTY, FluidStack.loadFluidStackFromNBT(tag.getCompound("fluid")), tag.getLong("amount"))
        } else {
            MultiUnitOutput(ItemStack.of(tag.getCompound("item")), FluidStack.EMPTY, tag.getLong("amount"))
        }
    }
}

internal object MultiUnitDisplay {

    const val ROW_OUTPUTS = 6

    fun progressLabel(progress: Int, duration: Int): MutableComponent = if (duration < 20) {
        "gtceu.jade.progress_tick".toComponent(progress, duration)
    } else {
        "gtceu.jade.progress_sec".toComponent((progress / 20f).roundToInt(), (duration / 20f).roundToInt())
    }

    fun outputs(recipe: GTRecipe): List<MultiUnitOutput> = buildList {
        collectOutputs(recipe, Int.MAX_VALUE) { add(it) }
    }

    fun writeOutputs(recipe: GTRecipe, preview: ListTag): Int = collectOutputs(recipe, ROW_OUTPUTS) { preview.add(it.toTag()) }

    // A preview still needs the total count. Copy only the stacks its caller will actually use.
    private inline fun collectOutputs(
        recipe: GTRecipe,
        limit: Int,
        add: (MultiUnitOutput) -> Unit
    ): Int {
        var count = 0

        for (content in recipe.getOutputContents(ItemRecipeCapability.CAP)) {
            val ingredient = ItemRecipeCapability.CAP.of(content.content)
            val stack = ingredient.items.firstOrNull { !it.isEmpty } ?: continue
            val amount = when (ingredient) {
                is LongIngredient -> ingredient.actualAmount
                is SizedIngredient -> ingredient.amount.toLong()
                else -> stack.count.toLong()
            }
            if (amount <= 0) continue

            if (count < limit) add(MultiUnitOutput(stack.copyWithCount(1), FluidStack.EMPTY, amount))
            count++
        }

        for (content in recipe.getOutputContents(FluidRecipeCapability.CAP)) {
            val ingredient = FluidRecipeCapability.CAP.of(content.content)
            val stack = ingredient.getStacks().firstOrNull { !it.isEmpty } ?: continue
            val amount = ingredient.amount
            if (amount <= 0) continue

            if (count < limit) add(MultiUnitOutput(ItemStack.EMPTY, FluidStack(stack.fluid, 1, stack.tag), amount))
            count++
        }

        return count
    }
}
