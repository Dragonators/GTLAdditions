package com.gtladd.gtladditions.client.gui

import com.gregtechceu.gtceu.api.GTValues
import com.gregtechceu.gtceu.api.capability.recipe.IO
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability
import com.gregtechceu.gtceu.api.data.chemical.material.Material
import com.gregtechceu.gtceu.api.gui.GuiTextures
import com.gregtechceu.gtceu.api.gui.editor.IEditableUI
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

/**
 * XEI page of a Harmony-family recipe type, laid out in code instead of an `.rtui` resource.
 * - The template holds the group frames first, then the recipe's own slots and `progress`; GTCEu's binder fills the
 *   slots by id as usual.
 * - Requirements that never pass through a bus are added by [appendJEIUI] as virtual slots that explain themselves
 *   in their tooltips; where a slot alone does not say what it is for, a static 12 × 12 legend icon sits outside it.
 */
abstract class HarmonyRecipeTypeUI(recipeType: GTRecipeType, private val width: Int, private val height: Int) : GTRecipeTypeUI(recipeType) {

    override fun createEditableUITemplate(isSteam: Boolean, isHighPressure: Boolean): IEditableUI<WidgetGroup, RecipeHolder> =
        IEditableUI.Normal<WidgetGroup, RecipeHolder>(
            { WidgetGroup(0, 0, width, height).also(::addRecipeSlots) },
            super.createEditableUITemplate(isSteam, isHighPressure)::setupUI
        )

    /** Called on an empty template; add [groupFrame]s before the slots so they stay underneath. */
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

    /** A static 12 × 12 legend [texture] placed outside the slots it marks. */
    protected fun WidgetGroup.legendIcon(texture: ResourceTexture, x: Int, y: Int) {
        addWidget(ImageWidget(x, y, 12, 12, texture))
    }

    /** Hydrogen and helium side by side at [tankX], [tankY], marked by the startup icon at [iconX], [iconY]. */
    protected fun WidgetGroup.startupCache(iconX: Int, iconY: Int, tankX: Int, tankY: Int) {
        legendIcon(STARTUP_ICON, iconX, iconY)
        startupGasTank(GTMaterials.Hydrogen, tankX, tankY)
        startupGasTank(GTMaterials.Helium, tankX + 18, tankY)
    }

    private fun WidgetGroup.startupGasTank(gas: Material, x: Int, y: Int) {
        addWidget(
            TankWidget(FluidStorage(gas.getFluid(STARTUP_GAS)), x, y, 18, 18, false, false)
                .setIngredientIO(IngredientIO.RENDER_ONLY)
                .setOnAddedTooltips { _, lines ->
                    lines += "gtladditions.recipe.harmony.startup_gas".toComponent.withStyle(ChatFormatting.GRAY)
                }
                .setBackground(GuiTextures.FLUID_SLOT)
        )
    }

    protected fun WidgetGroup.virtualSlot(stacks: List<ItemStack>, x: Int, y: Int, io: IngredientIO, tooltips: List<Component>) {
        addWidget(
            SlotWidget(CycleItemStackHandler(listOf(stacks)), 0, x, y, false, false)
                .setIngredientIO(io)
                .setOnAddedTooltips { _, lines -> lines += tooltips }
                .setBackground(GuiTextures.SLOT)
        )
    }

    /**
     * Line [line] under the native duration line.
     * - These recipes carry no EU/t, so the duration is the only native line.
     * - The default three tooltip lines of [GTRecipeTypeUI] already reserve room for two more.
     */
    protected fun WidgetGroup.infoLine(line: Int, text: Component): LabelWidget =
        LabelWidget(3, (this as GTRecipeWidget).yOffset + line * GTRecipeWidget.LINE_HEIGHT, text).also(::addWidget)

    protected fun startupEuText(eu: String): MutableComponent = "gtladditions.recipe.harmony.startup_eu".toComponent(eu)

    /** Same green-parenthesised amperage suffix as GTLCore / GTCEu recipe cards. */
    protected fun maxAmperageSuffix(eut: Double): Component = " (".literal.withStyle(ChatFormatting.GREEN)
        .append((CommonUtils.formatDouble(eut / GTValues.V[GTValues.MAX]) + "A").literal.withStyle(TextUtil.`GTL_CORE$VC`[GTValues.MAX]))
        .append(")".literal.withStyle(ChatFormatting.GREEN))

    /** Bottom-right voltage tier label matching [GTRecipeWidget]'s native voltage badge. */
    protected fun WidgetGroup.maxVoltageTag() {
        val label = LabelWidget(0, size.height - GTRecipeWidget.LINE_HEIGHT, MAX_TIER).setDropShadow(false)
        label.setSelfPositionX(size.width - 3 - label.sizeWidth)
        addWidget(label)
    }

    companion object {
        /** Hydrogen and helium each taken from the controller cache per startup (HarmonyMachineMixin). */
        private const val STARTUP_GAS = 1_024_000_000L

        val MAX_TIER: Component = GTValues.VN[GTValues.MAX].literal.withStyle(ChatFormatting.RED, ChatFormatting.BOLD)

        /** Shallow inset grouping a function's slots and legend icon; 1 px edges, stretched centre. */
        private val GROUP_FRAME = ResourceBorderTexture("gtladditions:textures/gui/harmony/group_frame.png", 3, 3, 1, 1)

        private val STARTUP_ICON = ResourceTexture("gtladditions:textures/gui/harmony/startup.png")
    }
}
