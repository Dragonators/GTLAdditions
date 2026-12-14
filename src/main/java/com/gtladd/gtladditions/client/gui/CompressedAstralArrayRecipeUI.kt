package com.gtladd.gtladditions.client.gui

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability
import com.gregtechceu.gtceu.api.capability.recipe.IO
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.GTRecipeType
import com.gregtechceu.gtceu.utils.FormattingUtil
import com.gtladd.gtladditions.api.machine.IAstralArrayInteractionMachine.Companion.COMPRESSED_ASTRAL_ARRAY_EQUIVALENT
import com.gtladd.gtladditions.common.items.GTLAddItems
import com.gtladd.gtladditions.common.machine.multiblock.MultiBlockMachine
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup
import com.lowdragmc.lowdraglib.jei.IngredientIO
import net.minecraft.ChatFormatting
import org.gtlcore.gtlcore.utils.NumberUtils

class CompressedAstralArrayRecipeUI(recipeType: GTRecipeType) : HarmonyRecipeTypeUI(recipeType, 176, 66) {

    override fun addRecipeSlots(template: WidgetGroup) {
        template.groupFrame(8, 1, 44, 64)
        template.groupFrame(67, 1, 24, 42)
        template.groupFrame(139, 10, 24, 24)
        template.groupFrame(97, 41, 60, 24)
        for (i in 0 until 4) template.recipeSlot(ItemRecipeCapability.CAP, IO.IN, i, 12 + i % 2 * 18, 4 + i / 2 * 18)
        template.recipeSlot(FluidRecipeCapability.CAP, IO.IN, 0, 21, 44)
        template.progress(105, 12)
    }

    override fun appendJEIUI(recipe: GTRecipe, widgetGroup: WidgetGroup) {
        super.appendJEIUI(recipe, widgetGroup)
        val batch = FormattingUtil.formatNumbers(COMPRESSED_ASTRAL_ARRAY_EQUIVALENT)
        with(widgetGroup) {
            startupGases(
                101,
                47,
                117,
                44,
                listOf(
                    "gtladditions.recipe.harmony.startup_gas".toComponent.withStyle(ChatFormatting.GRAY),
                    "gtladditions.recipe.compressed_astral_array.overflow".toComponent.withStyle(ChatFormatting.AQUA)
                )
            )
            virtualSlot(
                listOf(GTLAddItems.ASTRAL_ARRAY.asStack(COMPRESSED_ASTRAL_ARRAY_EQUIVALENT)),
                70,
                4,
                IngredientIO.CATALYST,
                listOf(
                    "gtladditions.recipe.compressed_astral_array.throw".toComponent.withStyle(ChatFormatting.AQUA),
                    "gtladditions.recipe.compressed_astral_array.throw.0".toComponent(batch).withStyle(ChatFormatting.GRAY)
                )
            )
            virtualSlot(
                listOf(MultiBlockMachine.ARCANIC_ARMILLARY.asStack()),
                70,
                22,
                IngredientIO.CATALYST,
                listOf(
                    "gtladditions.recipe.compressed_astral_array.armillary".toComponent.withStyle(ChatFormatting.AQUA),
                    "gtladditions.recipe.compressed_astral_array.armillary.0".toComponent.withStyle(ChatFormatting.GRAY)
                )
            )
            virtualSlot(
                listOf(GTLAddItems.COMPRESSED_ASTRAL_ARRAY.asStack()),
                142,
                13,
                IngredientIO.OUTPUT,
                listOf(
                    "gtladditions.recipe.compressed_astral_array.chance".toComponent.withStyle(ChatFormatting.AQUA),
                    "gtladditions.recipe.compressed_astral_array.chance.0".toComponent.withStyle(ChatFormatting.GRAY),
                    "gtladditions.recipe.compressed_astral_array.chance.1".toComponent.withStyle(ChatFormatting.GRAY),
                    "gtladditions.recipe.compressed_astral_array.chance.2".toComponent.withStyle(ChatFormatting.GRAY)
                )
            )
            infoLine(
                1,
                startupEuText(NumberUtils.formatLong(Long.MAX_VALUE))
                    .append(maxAmperageSuffix(Long.MAX_VALUE.toDouble() / recipe.duration))
            )
            infoLine(2, "gtladditions.recipe.compressed_astral_array.chance.range".toComponent)
            voltageTag(MAX_TIER)
        }
    }
}
