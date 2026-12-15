package com.gtladd.gtladditions.utils.recipe

import com.google.common.collect.AbstractIterator
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.machine.trait.MachineTrait
import com.gtladd.gtladditions.common.machine.multiblock.part.MESuperPatternBufferPartMachine
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient
import org.gtlcore.gtlcore.api.machine.trait.IRecipeHandlePart
import org.gtlcore.gtlcore.api.machine.trait.MEPatternRecipeHandlePart

class SuperPatternPriorityIterator(
    private val patterns: List<MEPatternRecipeHandlePart>,
    private val firstIndex: Int,
    private val cached: Iterator<IRecipeHandlePart>
) : AbstractIterator<IRecipeHandlePart>() {

    private var index = firstIndex

    override fun computeNext(): IRecipeHandlePart? {
        if (index == firstIndex) {
            index++
            return patterns[firstIndex]
        }

        while (index < patterns.size) {
            val part = patterns[index++]
            if (isSuperPattern(part)) {
                return part
            }
        }

        while (cached.hasNext()) {
            val part = cached.next()
            if (part !is MEPatternRecipeHandlePart || !isSuperPattern(part)) {
                return part
            }
        }

        return endOfData()
    }

    companion object {
        @JvmStatic
        fun isSuperPattern(part: MEPatternRecipeHandlePart): Boolean {
            val capability = part.getMECapability<Ingredient, ItemStack>(ItemRecipeCapability.CAP)
            return capability is MachineTrait && capability.machine.self() is MESuperPatternBufferPartMachine
        }
    }
}
