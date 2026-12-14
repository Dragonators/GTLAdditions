package com.gtladd.gtladditions.client.gui

import com.gregtechceu.gtceu.api.GTValues
import com.gregtechceu.gtceu.api.capability.recipe.IO
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.GTRecipeType
import com.gregtechceu.gtceu.common.data.GTMaterials
import com.gregtechceu.gtceu.utils.FormattingUtil
import com.gtladd.gtladditions.common.machine.multiblock.controller.TaixuTurbidArray
import com.gtladd.gtladditions.utils.ComponentExtensions.literal
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup
import com.lowdragmc.lowdraglib.jei.IngredientIO
import com.lowdragmc.lowdraglib.side.fluid.FluidStack
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import org.gtlcore.gtlcore.common.data.GTLMaterials
import org.gtlcore.gtlcore.utils.TextUtil

class ChaosWeaveRecipeUI(recipeType: GTRecipeType) : HarmonyRecipeTypeUI(recipeType, 176, 34) {

    override fun addRecipeSlots(template: WidgetGroup) {
        template.groupFrame(102, 5, 60, 24)
        template.recipeSlot(ItemRecipeCapability.CAP, IO.IN, 0, 14, 8)
        template.progress(44, 7)
        template.recipeSlot(ItemRecipeCapability.CAP, IO.OUT, 0, 76, 8)
    }

    override fun appendJEIUI(recipe: GTRecipe, widgetGroup: WidgetGroup) {
        super.appendJEIUI(recipe, widgetGroup)
        with(widgetGroup) {
            legendIcon(BONUS_ICON, 106, 11)
            bonusFluid(GTLMaterials.UuAmplifier.getFluid(1), 122, UXV_TIER, TaixuTurbidArray.OUTPUT_1_BASE)
            bonusFluid(GTMaterials.UUMatter.getFluid(1), 140, MAX_TIER, TaixuTurbidArray.OUTPUT_2_BASE)
            infoLine(1, "gtladditions.recipe.chaos_weave.durations".toComponent)
            infoLine(
                2,
                "gtladditions.recipe.chaos_weave.power".toComponent(FormattingUtil.formatNumbers(TaixuTurbidArray.RECIPE_EU_MULTIPLIER))
            )
            voltageTag(UEV_PLUS)
        }
    }

    private fun WidgetGroup.bonusFluid(fluid: FluidStack, x: Int, unlockTier: Component, maxAmount: Int) {
        virtualTank(
            fluid,
            x,
            8,
            IngredientIO.OUTPUT,
            listOf(
                "gtladditions.recipe.chaos_weave.bonus".toComponent(unlockTier).withStyle(ChatFormatting.AQUA),
                "gtladditions.recipe.chaos_weave.bonus.amount".toComponent(FormattingUtil.formatNumbers(maxAmount))
                    .withStyle(ChatFormatting.GRAY),
                "gtladditions.recipe.chaos_weave.bonus.scaling".toComponent.withStyle(ChatFormatting.GRAY),
                "gtladditions.recipe.chaos_weave.bonus.boost".toComponent.withStyle(ChatFormatting.GRAY)
            )
        ).setShowAmount(false)
    }

    companion object {
        private val UEV_PLUS: Component = (GTValues.VN[GTValues.UEV] + "+").literal.withStyle(TextUtil.`GTL_CORE$VC`[GTValues.UEV])
        private val UXV_TIER: Component = GTValues.VN[GTValues.UXV].literal.withStyle(TextUtil.`GTL_CORE$VC`[GTValues.UXV])
    }
}
