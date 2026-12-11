package com.gtladd.gtladditions.client.gui

import com.gregtechceu.gtceu.api.GTValues
import com.gregtechceu.gtceu.api.capability.recipe.IO
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability
import com.gregtechceu.gtceu.api.data.chemical.material.Material
import com.gregtechceu.gtceu.api.gui.GuiTextures
import com.gregtechceu.gtceu.api.gui.editor.IEditableUI
import com.gregtechceu.gtceu.api.item.MetaMachineItem
import com.gregtechceu.gtceu.api.recipe.GTRecipeType
import com.gregtechceu.gtceu.api.recipe.ui.GTRecipeTypeUI
import com.gregtechceu.gtceu.api.recipe.ui.GTRecipeTypeUI.RecipeHolder
import com.gregtechceu.gtceu.common.data.GTMaterials
import com.gregtechceu.gtceu.integration.GTRecipeWidget
import com.gtladd.gtladditions.utils.CommonUtils
import com.gtladd.gtladditions.utils.ComponentExtensions.literal
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.lowdragmc.lowdraglib.gui.texture.ResourceBorderTexture
import com.lowdragmc.lowdraglib.gui.texture.ResourceTexture
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget
import com.lowdragmc.lowdraglib.gui.widget.ProgressWidget
import com.lowdragmc.lowdraglib.gui.widget.SlotWidget
import com.lowdragmc.lowdraglib.gui.widget.TankWidget
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup
import com.lowdragmc.lowdraglib.jei.IngredientIO
import com.lowdragmc.lowdraglib.misc.FluidStorage
import com.lowdragmc.lowdraglib.utils.CycleItemStackHandler
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
import net.minecraft.world.item.ItemStack
import org.gtlcore.gtlcore.utils.TextUtil

abstract class HarmonyRecipeTypeUI(recipeType: GTRecipeType, private val width: Int, private val height: Int) : GTRecipeTypeUI(recipeType) {

    override fun createEditableUITemplate(isSteam: Boolean, isHighPressure: Boolean): IEditableUI<WidgetGroup, RecipeHolder> =
        IEditableUI.Normal<WidgetGroup, RecipeHolder>(
            { WidgetGroup(0, 0, width, height).also(::addRecipeSlots) },
            super.createEditableUITemplate(isSteam, isHighPressure)::setupUI
        )

    protected abstract fun addRecipeSlots(template: WidgetGroup)

    protected fun WidgetGroup.groupFrame(x: Int, y: Int, width: Int, height: Int) {
        addWidget(ImageWidget(x, y, width, height, GROUP_FRAME))
    }

    protected fun WidgetGroup.recipeSlot(cap: RecipeCapability<*>, io: IO, index: Int, x: Int, y: Int) {
        val slot = cap.createWidget()!!
        slot.setSelfPosition(x, y)
        slot.setBackground(getOverlaysForSlot(io == IO.OUT, cap, false, false, false))
        slot.setId(cap.slotName(io, index))
        addWidget(slot)
    }

    protected fun WidgetGroup.progress(x: Int, y: Int) {
        addWidget(ProgressWidget(ProgressWidget.JEIProgress, x, y, 20, 20, progressBarTexture).setId("progress"))
    }

    protected fun WidgetGroup.legendIcon(texture: ResourceTexture, x: Int, y: Int) {
        addWidget(ImageWidget(x, y, 12, 12, texture))
    }

    protected fun WidgetGroup.startupGases(iconX: Int, iconY: Int, tankX: Int, tankY: Int, tooltips: List<Component>) {
        legendIcon(STARTUP_ICON, iconX, iconY)
        startupGasTank(GTMaterials.Hydrogen, tankX, tankY, tooltips)
        startupGasTank(GTMaterials.Helium, tankX + 18, tankY, tooltips)
    }

    private fun WidgetGroup.startupGasTank(gas: Material, x: Int, y: Int, tooltips: List<Component>) {
        addWidget(
            TankWidget(FluidStorage(gas.getFluid(STARTUP_GAS)), x, y, 18, 18, false, false)
                .setIngredientIO(IngredientIO.RENDER_ONLY)
                .setOnAddedTooltips { _, lines -> lines += tooltips }
                .setBackground(GuiTextures.FLUID_SLOT)
        )
    }

    protected fun WidgetGroup.virtualSlot(stacks: List<ItemStack>, x: Int, y: Int, io: IngredientIO, tooltips: List<Component>) {
        val displayStacks = stacks.map { stack ->
            if (stack.item is MetaMachineItem) {
                stack.copy().apply { hideTooltipPart(ItemStack.TooltipPart.ADDITIONAL) }
            } else {
                stack
            }
        }
        addWidget(
            SlotWidget(CycleItemStackHandler(listOf(displayStacks)), 0, x, y, false, false)
                .setIngredientIO(io)
                .setOnAddedTooltips { _, lines -> lines += tooltips }
                .setBackground(GuiTextures.SLOT)
        )
    }

    /** Harmony recipes carry no EU/t, leaving two of [GTRecipeTypeUI]'s three reserved lines free under duration. */
    protected fun WidgetGroup.infoLine(line: Int, text: Component): LabelWidget =
        LabelWidget(3, (this as GTRecipeWidget).yOffset + line * GTRecipeWidget.LINE_HEIGHT, text).also(::addWidget)

    protected fun startupEuText(eu: String): MutableComponent = "gtladditions.recipe.harmony.startup_eu".toComponent(eu)

    protected fun maxAmperageSuffix(eut: Double): Component = " (".literal.withStyle(ChatFormatting.GREEN)
        .append((CommonUtils.formatDouble(eut / GTValues.V[GTValues.MAX]) + "A").literal.withStyle(TextUtil.`GTL_CORE$VC`[GTValues.MAX]))
        .append(")".literal.withStyle(ChatFormatting.GREEN))

    protected fun WidgetGroup.maxVoltageTag() {
        val label = LabelWidget(0, size.height - GTRecipeWidget.LINE_HEIGHT, MAX_TIER).setDropShadow(false)
        label.setSelfPositionX(size.width - 3 - label.sizeWidth)
        addWidget(label)
    }

    companion object {
        private const val STARTUP_GAS = 1_024_000_000L

        val MAX_TIER: Component = GTValues.VN[GTValues.MAX].literal.withStyle(ChatFormatting.RED, ChatFormatting.BOLD)

        val CACHE_GAS_TOOLTIPS: List<Component> = listOf(
            "gtladditions.recipe.harmony.startup_gas".toComponent.withStyle(ChatFormatting.GRAY),
            "gtladditions.recipe.harmony.startup_gas.astrograph".toComponent.withStyle(ChatFormatting.GRAY)
        )

        private val GROUP_FRAME = ResourceBorderTexture("gtladditions:textures/gui/harmony/group_frame.png", 3, 3, 1, 1)

        private val STARTUP_ICON = ResourceTexture("gtladditions:textures/gui/harmony/startup.png")
    }
}
