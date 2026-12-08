package com.gtladd.gtladditions.client.gui

import com.gregtechceu.gtceu.api.GTValues
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability
import com.gregtechceu.gtceu.api.capability.recipe.IO
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.fluids.store.FluidStorageKeys
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.GTRecipeType
import com.gregtechceu.gtceu.common.item.IntCircuitBehaviour
import com.gregtechceu.gtceu.utils.FormattingUtil
import com.gtladd.gtladditions.common.items.GTLAddItems
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.lowdragmc.lowdraglib.gui.texture.ResourceTexture
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup
import com.lowdragmc.lowdraglib.jei.IngredientIO
import com.lowdragmc.lowdraglib.side.fluid.FluidHelper
import net.minecraft.ChatFormatting
import org.gtlcore.gtlcore.common.data.GTLMaterials
import org.gtlcore.gtlcore.utils.NumberUtils
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Cosmos simulation page (226 × 260), replacing GTLCore's `.rtui` from code so no resource pack order is involved.
 * - Top: the startup cache frame (hydrogen, helium) and the machine frame (overclock circuits, create data) mirror each
 *   other around the open centre, where the charge and Cosmic Element (now bound, so U and AE2 see it) sit above the
 *   hammer that points at the outputs.
 * - Outputs: 12 × 10 items and 12 × 2 fluids. The type declares 18 fluid outputs, but the pack recipes carry 24.
 */
class CosmosSimulationRecipeUI(recipeType: GTRecipeType) : HarmonyRecipeTypeUI(recipeType, 226, 260) {

    override fun addRecipeSlots(template: WidgetGroup) {
        template.groupFrame(19, 1, 44, 38)
        template.groupFrame(163, 1, 44, 38)
        template.recipeSlot(ItemRecipeCapability.CAP, IO.IN, 0, 95, 4)
        template.recipeSlot(FluidRecipeCapability.CAP, IO.IN, 0, 113, 4)
        template.progress(103, 23)
        for (i in 0 until ITEM_OUTPUTS) template.recipeSlot(ItemRecipeCapability.CAP, IO.OUT, i, 5 + i % 12 * 18, 44 + i / 12 * 18)
        for (i in 0 until FLUID_OUTPUTS) template.recipeSlot(FluidRecipeCapability.CAP, IO.OUT, i, 5 + i % 12 * 18, 224 + i / 12 * 18)
    }

    override fun appendJEIUI(recipe: GTRecipe, widgetGroup: WidgetGroup) {
        super.appendJEIUI(recipe, widgetGroup)
        with(widgetGroup) {
            startupCache(35, 24, 23, 4)
            virtualSlot(
                CIRCUITS.map(IntCircuitBehaviour::stack),
                167,
                4,
                IngredientIO.RENDER_ONLY,
                buildList {
                    add("gtladditions.recipe.cosmos_simulation.circuit".toComponent.withStyle(ChatFormatting.AQUA))
                    for (oc in CIRCUITS) {
                        val eut = startupEu(oc) / duration(oc)
                        val maxAmps = (eut.toDouble() / GTValues.V[GTValues.MAX]).roundToLong()
                        add(
                            "gtladditions.recipe.cosmos_simulation.circuit.tier".toComponent(
                                oc,
                                FormattingUtil.formatNumbers(duration(oc) / 20),
                                FormattingUtil.formatNumbers(eut),
                                FormattingUtil.formatNumbers(maxAmps),
                                MAX_TIER
                            ).withStyle(ChatFormatting.GRAY)
                        )
                    }
                    add("gtladditions.recipe.cosmos_simulation.circuit.0".toComponent.withStyle(ChatFormatting.GRAY))
                }
            )
            legendIcon(CIRCUIT_ICON, 170, 24)
            virtualSlot(
                listOf(GTLAddItems.CREATE_DATA.asStack()),
                185,
                4,
                IngredientIO.CATALYST,
                listOf(
                    "gtladditions.recipe.cosmos_simulation.create_data".toComponent.withStyle(ChatFormatting.AQUA),
                    "gtladditions.recipe.cosmos_simulation.create_data.0".toComponent.withStyle(ChatFormatting.GRAY),
                    "gtladditions.recipe.cosmos_simulation.create_data.1".toComponent(
                        FormattingUtil.formatNumbers(CREATE_DATA_PLASMA),
                        FluidHelper.getDisplayName(GTLMaterials.RawStarMatter.getFluid(FluidStorageKeys.PLASMA, CREATE_DATA_PLASMA))
                    ).withStyle(ChatFormatting.GRAY)
                )
            )
            legendIcon(MACHINE_SLOT_ICON, 188, 24)
            infoLine(
                1,
                "gtladditions.recipe.cosmos_simulation.durations".toComponent(
                    CIRCUITS.joinToString(" / ") { FormattingUtil.formatNumbers(duration(it) / 20) }
                )
            )
            infoLine(
                2,
                startupEuText("${NumberUtils.formatLong(startupEu(CIRCUITS.first))} ~ ${NumberUtils.formatLong(startupEu(CIRCUITS.last))}")
            )
            maxVoltageTag()
        }
    }

    companion object {
        private const val ITEM_OUTPUTS = 120
        private const val FLUID_OUTPUTS = 24

        /** Raw star matter plasma per run that a create data in the controller slot swaps in (HarmonyMachineMixin). */
        private const val CREATE_DATA_PLASMA = 15_728_640L

        private val CIRCUITS = 1..4

        /** Overclock: each circuit step doubles the speed. */
        private val CIRCUIT_ICON = ResourceTexture("gtladditions:textures/gui/harmony/circuit.png")

        /** Swap: a create data replaces every output. */
        private val MACHINE_SLOT_ICON = ResourceTexture("gtladditions:textures/gui/harmony/machine_slot.png")

        /** Mirrors HarmonyMachineMixin.getHarmonyDuration. */
        private fun duration(oc: Int) = 4800 shr oc

        /** Mirrors HarmonyMachine.getStartupEnergy. */
        private fun startupEu(oc: Int) = (5.2776558108672E15 * 8.0.pow(oc - 1)).toLong()
    }
}
