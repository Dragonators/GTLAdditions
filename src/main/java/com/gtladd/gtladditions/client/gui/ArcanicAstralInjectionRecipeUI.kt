package com.gtladd.gtladditions.client.gui

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability
import com.gregtechceu.gtceu.api.capability.recipe.IO
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.gui.GuiTextures
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.GTRecipeType
import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.common.machine.multiblock.MultiBlockMachine
import com.gtladd.gtladditions.common.machine.multiblock.controller.module.ArcanicArmillary
import com.gtladd.gtladditions.common.recipe.GTLAddRecipesTypes
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup
import com.lowdragmc.lowdraglib.jei.IngredientIO
import net.minecraft.ChatFormatting
import org.gtlcore.gtlcore.utils.NumberUtils

class ArcanicAstralInjectionRecipeUI(recipeType: GTRecipeType) : HarmonyRecipeTypeUI(recipeType, 176, 66) {

    override fun addRecipeSlots(template: WidgetGroup) {
        template.groupFrame(10, 7, 62, 48)
        template.groupFrame(92, 35, 24, 24)
        template.groupFrame(136, 19, 24, 24)
        for (i in 0 until 3) template.recipeSlot(ItemRecipeCapability.CAP, IO.IN, i, 14 + i * 18, 11)
        for (i in 0 until 2) template.recipeSlot(FluidRecipeCapability.CAP, IO.IN, i, 23 + i * 18, 33)
        template.progress(94, 9)
        template.recipeSlot(ItemRecipeCapability.CAP, IO.OUT, 0, 139, 22)
    }

    override fun appendJEIUI(recipe: GTRecipe, widgetGroup: WidgetGroup) {
        super.appendJEIUI(recipe, widgetGroup)
        if (recipe.id == STARTUP_GAS_ENTRY.id) {
            appendStartupGasEntry(widgetGroup)
            return
        }
        with(widgetGroup) {
            virtualSlot(
                listOf(MultiBlockMachine.ARCANIC_ASTROGRAPH.asStack()),
                95,
                38,
                IngredientIO.CATALYST,
                listOf(
                    "gtladditions.recipe.arcanic_astral_injection.host".toComponent.withStyle(ChatFormatting.AQUA),
                    "gtladditions.recipe.arcanic_astral_injection.host.0".toComponent.withStyle(ChatFormatting.GRAY)
                )
            )
            infoLine(
                1,
                "gtladditions.recipe.arcanic_astral_injection.wireless_eut"
                    .toComponent(NumberUtils.formatLong(Long.MAX_VALUE))
                    .append(maxAmperageSuffix(Long.MAX_VALUE.toDouble()))
            )
            infoLine(2, "gtladditions.recipe.compressed_astral_array.chance.range".toComponent)
            voltageTag(MAX_TIER)
        }
    }

    private fun appendStartupGasEntry(widgetGroup: WidgetGroup) = with(widgetGroup) {
        clearAllWidgets()
        groupFrame(28, 29, 60, 24)
        startupGases(
            32,
            35,
            48,
            32,
            listOf("gtladditions.recipe.arcanic_astral_injection.startup_gas".toComponent.withStyle(ChatFormatting.GRAY))
        )
        addWidget(ImageWidget(96, 31, 20, 20, GuiTextures.PROGRESS_BAR_ARROW.getSubTexture(0.0, 0.0, 1.0, 0.5)))
        groupFrame(124, 29, 24, 24)
        virtualSlot(listOf(MultiBlockMachine.ARCANIC_ASTROGRAPH.asStack()), 127, 32, IngredientIO.RENDER_ONLY, emptyList())
        infoLine(1, "gtladditions.recipe.arcanic_astral_injection.armillary".toComponent)
        infoLine(
            2,
            "gtladditions.recipe.arcanic_astral_injection.standby_eu"
                .toComponent(NumberUtils.formatLong(ArcanicArmillary.UPKEEP_EUT))
                .append(maxAmperageSuffix(ArcanicArmillary.UPKEEP_EUT.toDouble()))
        )
        voltageTag(MAX_TIER)
    }

    companion object {
        /** XEI-only synthetic entry; never registered in the recipe manager. */
        val STARTUP_GAS_ENTRY: GTRecipe by lazy {
            GTLAddRecipesTypes.ARCANIC_ASTRAL_INJECTION.recipeBuilder(GTLAdditions.id("startup_gas"))
                .addData("hide_duration", true)
                .buildRawRecipe()
        }
    }
}
