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
import com.gtladd.gtladditions.api.machine.IHarmonyMachineExtension.Companion.CREATE_DATA_PLASMA
import com.gtladd.gtladditions.common.items.GTLAddItems
import com.gtladd.gtladditions.common.machine.multiblock.MultiBlockMachine
import com.gtladd.gtladditions.common.machine.trait.ArcanicBonusDropTrait
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.lowdragmc.lowdraglib.gui.texture.ResourceTexture
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup
import com.lowdragmc.lowdraglib.jei.IngredientIO
import com.lowdragmc.lowdraglib.side.fluid.FluidHelper
import net.minecraft.ChatFormatting
import org.gtlcore.gtlcore.common.data.GTLMaterials
import org.gtlcore.gtlcore.utils.NumberUtils
import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.pow
import kotlin.math.roundToLong

class CosmosSimulationRecipeUI(recipeType: GTRecipeType) : HarmonyRecipeTypeUI(recipeType, 254, 260) {

    override fun addRecipeSlots(template: WidgetGroup) {
        template.groupFrame(19, 1, 44, 38)
        template.groupFrame(163, 1, 44, 38)
        template.groupFrame(226, 41, 24, 186)
        template.recipeSlot(ItemRecipeCapability.CAP, IO.IN, 0, 95, 4)
        template.recipeSlot(FluidRecipeCapability.CAP, IO.IN, 0, 113, 4)
        template.progress(103, 23)
        for (i in 0 until ITEM_OUTPUTS) template.recipeSlot(ItemRecipeCapability.CAP, IO.OUT, i, 5 + i % 12 * 18, 44 + i / 12 * 18)
        for (i in 0 until FLUID_OUTPUTS) template.recipeSlot(FluidRecipeCapability.CAP, IO.OUT, i, 5 + i % 12 * 18, 224 + i / 12 * 18)
    }

    override fun appendJEIUI(recipe: GTRecipe, widgetGroup: WidgetGroup) {
        super.appendJEIUI(recipe, widgetGroup)
        with(widgetGroup) {
            startupGases(
                35,
                24,
                23,
                4,
                CACHE_GAS_TOOLTIPS + "gtladditions.recipe.cosmos_simulation.overflow".toComponent.withStyle(ChatFormatting.GOLD)
            )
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
            virtualSlot(
                listOf(MultiBlockMachine.ARCANIC_ARMILLARY.asStack()),
                229,
                44,
                IngredientIO.CATALYST,
                listOf(
                    "gtladditions.recipe.cosmos_simulation.armillary".toComponent.withStyle(ChatFormatting.AQUA),
                    "gtladditions.recipe.cosmos_simulation.armillary.0".toComponent.withStyle(ChatFormatting.GRAY)
                )
            )
            legendIcon(BONUS_ICON, 232, 65)
            ArcanicBonusDropTrait.BONUS_DROPS.forEachIndexed { i, drop ->
                val chance = BigDecimal(drop.baseChance * 100).round(MathContext(4)).stripTrailingZeros().toPlainString()
                virtualSlot(
                    drop.ingredient.items.toList(),
                    229,
                    80 + i * 18,
                    IngredientIO.OUTPUT,
                    listOf("gtladditions.recipe.cosmos_simulation.bonus.chance".toComponent(chance).withStyle(ChatFormatting.GRAY))
                )
            }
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

        // COSMOS_SIMULATION_RECIPES declares 18 fluid outputs, whereas its recipes actually carry 24.
        private const val FLUID_OUTPUTS = 24

        private val CIRCUITS = 1..4

        private val CIRCUIT_ICON = ResourceTexture("gtladditions:textures/gui/harmony/circuit.png")
        private val MACHINE_SLOT_ICON = ResourceTexture("gtladditions:textures/gui/harmony/machine_slot.png")
        private val BONUS_ICON = ResourceTexture("gtladditions:textures/gui/harmony/bonus.png")

        private fun duration(oc: Int) = 4800 shr oc

        private fun startupEu(oc: Int) = (5.2776558108672E15 * 8.0.pow(oc - 1)).toLong()
    }
}
