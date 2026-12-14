package com.gtladd.gtladditions.api.gui

import appeng.api.stacks.AEKeyType
import appeng.api.stacks.AmountFormat
import appeng.client.gui.me.common.StackSizeRenderer
import appeng.util.ReadableNumberConverter
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.content.Content
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient
import com.gregtechceu.gtceu.client.TooltipsHandler
import com.gregtechceu.gtceu.utils.FormattingUtil
import com.lowdragmc.lowdraglib.gui.util.DrawerHelper
import com.lowdragmc.lowdraglib.side.fluid.FluidHelper
import com.lowdragmc.lowdraglib.side.fluid.FluidStack
import com.lowdragmc.lowdraglib.utils.LocalizationUtils
import guideme.document.LytRect
import guideme.document.block.LytBlock
import guideme.document.block.LytSlotGrid
import guideme.document.interaction.GuideTooltip
import guideme.document.interaction.InteractiveElement
import guideme.document.interaction.ItemTooltip
import guideme.internal.GuideME
import guideme.layout.LayoutContext
import guideme.render.GuiAssets
import guideme.render.GuiSprite
import guideme.render.RenderContext
import guideme.siteexport.ResourceExporter
import it.unimi.dsi.fastutil.objects.ObjectArrayList
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.network.chat.Component
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient
import org.gtlcore.gtlcore.api.recipe.ingredient.LongIngredient
import java.util.Optional
import java.util.concurrent.TimeUnit

class GTLytSlotGrid(private val width: Int, private val itemHeight: Int, fluidHeight: Int) : LytSlotGrid(0, 0) {
    private val height: Int = itemHeight + fluidHeight
    private val slots: Array<GTLytSlot?> = arrayOfNulls(width * height)

    private fun addSlot(x: Int, y: Int, content: Content) {
        val slot = GTLytSlot(content)
        slots[getSlotIndex(x, y)] = slot
        append(slot)
    }

    override fun computeBoxLayout(context: LayoutContext, x: Int, y: Int, availableWidth: Int): LytRect {
        for (row in 0..<height) {
            for (col in 0..<width) {
                val index = getSlotIndex(col, row)
                slots[index]?.layout(context, x + col * 18, y + row * 18, availableWidth)
            }
        }
        return LytRect(x, y, 18 * width, 18 * height)
    }

    override fun render(context: RenderContext) {
        for (y in 0..<height) {
            for (x in 0..<width) {
                val index = getSlotIndex(x, y)
                if (slots[index] == null) {
                    val background = if (y < itemHeight) GuiAssets.SLOT_BACKGROUND else FLUID_SLOT
                    context.drawIcon(bounds.x() + 18 * x, bounds.y() + 18 * y, background)
                }
            }
        }
        super.render(context)
    }

    private fun getSlotIndex(col: Int, row: Int) = row * width + col

    class Builder(private val recipe: GTRecipe) {
        val recipeInput: GTLytSlotGrid
            get() = grid(
                recipe.getInputContents(ItemRecipeCapability.CAP),
                recipe.getInputContents(FluidRecipeCapability.CAP),
                recipe.recipeType.getMaxInputs(ItemRecipeCapability.CAP),
                recipe.recipeType.getMaxInputs(FluidRecipeCapability.CAP)
            )

        val recipeOutput: GTLytSlotGrid
            get() = grid(
                recipe.getOutputContents(ItemRecipeCapability.CAP),
                recipe.getOutputContents(FluidRecipeCapability.CAP),
                recipe.recipeType.getMaxOutputs(ItemRecipeCapability.CAP),
                recipe.recipeType.getMaxOutputs(FluidRecipeCapability.CAP)
            )

        private fun grid(items: List<Content>, fluids: List<Content>, maxItems: Int, maxFluids: Int): GTLytSlotGrid {
            // Some recipes exceed the type's declared slot count. Keep item and fluid rows separate.
            val itemSlots = maxOf(maxItems, items.size)
            val fluidSlots = maxOf(maxFluids, fluids.size)
            val width = minOf(3, maxOf(itemSlots, fluidSlots))
            val itemRows = (itemSlots + 2) / 3
            val grid = GTLytSlotGrid(width, itemRows, (fluidSlots + 2) / 3)
            items.forEachIndexed { i, content -> grid.addSlot(i % width, i / width, content) }
            fluids.forEachIndexed { i, content -> grid.addSlot(i % width, itemRows + i / width, content) }
            return grid
        }
    }

    private class GTLytSlot(private val content: Content) :
        LytBlock(),
        InteractiveElement {
        override fun computeLayout(layoutContext: LayoutContext, x: Int, y: Int, availableWidth: Int) = LytRect(x, y, 18, 18)

        override fun onLayoutMoved(x: Int, y: Int) = Unit

        override fun renderBatch(renderContext: RenderContext, multiBufferSource: MultiBufferSource) = Unit

        override fun render(context: RenderContext) {
            val graphics = context.guiGraphics()
            val x = bounds.x()
            val y = bounds.y()
            val width = bounds.width()
            val height = bounds.height()
            val font = Minecraft.getInstance().font

            when (val ingredient = content.content) {
                is Ingredient -> {
                    val item = getDisplayedItemStack(ingredient.items)
                    context.fillIcon(bounds, GuiAssets.SLOT)
                    if (!item.isEmpty) {
                        val pose = context.poseStack()
                        pose.pushPose()
                        pose.translate(x + 1f, y + 1f, 2f)
                        graphics.renderItem(item, 0, 0)
                        pose.popPose()
                        val amount = ingredient.guideAmount
                        if (amount > 1) {
                            val label = AEKeyType.items().formatAmount(amount, AmountFormat.SLOT)
                            StackSizeRenderer.renderSizeLabel(graphics, font, x + 1f, y + 1f, label, false)
                        }
                    }
                }
                is FluidIngredient -> {
                    val fluid = getDisplayedFluidStack(ingredient.getStacks())
                    context.fillIcon(bounds, FLUID_SLOT)
                    if (!fluid.isEmpty) {
                        DrawerHelper.drawFluidForGui(graphics, fluid, ingredient.amount, x + 1, y + 1, width - 2, height - 2)
                        val amount = fluid.amount
                        val label = if (amount >= 1000) ReadableNumberConverter.format(amount / 1000, 4) + "B" else "${amount}mB"
                        StackSizeRenderer.renderSizeLabel(graphics, font, x + 1f, y + 1f, label, false)
                    }
                }
            }

            if (content.chance != 10000) {
                graphics.pose().pushPose()
                graphics.pose().translate(.0f, .0f, 400f)
                graphics.pose().scale(.5f, .5f, 1f)
                val chance = 100f * content.chance.toFloat() / content.maxChance.toFloat()
                val percent = FormattingUtil.formatPercent(chance.toDouble())
                val chanceText = if (chance == 0f) LocalizationUtils.format("gtceu.gui.content.chance_0_short") else "$percent%"
                val xDraw = ((x + width / 3f) * 2f - font.width(chanceText) + 23f).toInt() - if (chance == 0f) 10 else 0
                val yDraw = ((y + height / 3f + 6f) * 2.0f - height).toInt() - if (chance == 0f) 3 else 0
                graphics.drawString(font, chanceText, xDraw, yDraw, if (chance == 0f) 0xFF0000 else 0xFFFF00, true)
                graphics.pose().popPose()
            }
        }

        override fun getTooltip(x: Float, y: Float): Optional<GuideTooltip> = when (val ingredient = content.content) {
            is Ingredient -> {
                val stack = getDisplayedItemStack(ingredient.items)
                val amount = ingredient.guideAmount
                when {
                    stack.isEmpty -> Optional.empty()
                    amount > 1 -> Optional.of(CountedItemTooltip(stack, amount))
                    else -> Optional.of(ItemTooltip(stack))
                }
            }
            is FluidIngredient -> {
                val stack = getDisplayedFluidStack(ingredient.getStacks())
                if (stack.isEmpty) Optional.empty() else Optional.of(FluidTooltip(stack))
            }
            else -> Optional.empty()
        }

        private fun getDisplayedItemStack(stacks: Array<ItemStack>) = if (stacks.isEmpty()) {
            ItemStack.EMPTY
        } else {
            stacks[Math.floorMod(System.nanoTime() / TimeUnit.MILLISECONDS.toNanos(2000L), stacks.size.toLong()).toInt()]
        }

        private fun getDisplayedFluidStack(stacks: Array<FluidStack>) = if (stacks.isEmpty()) {
            FluidStack.empty()
        } else {
            stacks[Math.floorMod(System.nanoTime() / TimeUnit.MILLISECONDS.toNanos(2000L), stacks.size.toLong()).toInt()]
        }
    }

    private class CountedItemTooltip(stack: ItemStack, private val amount: Long) : ItemTooltip(stack) {
        override fun getLines(): MutableList<ClientTooltipComponent> {
            val lines = super.getLines().toMutableList()
            val count = Component.literal("× ${FormattingUtil.formatNumbers(amount)}").withStyle(ChatFormatting.GRAY)
            lines.add(1, ClientTooltipComponent.create(count.visualOrderText))
            return lines
        }
    }

    data class FluidTooltip(val fluidStack: FluidStack) : GuideTooltip {
        override fun getLines(): MutableList<ClientTooltipComponent> {
            val list = ObjectArrayList<Component>()
            list.add(FluidHelper.getDisplayName(fluidStack))
            TooltipsHandler.appendFluidTooltips(fluidStack.fluid, fluidStack.amount, list::add, null)
            return list.map { ClientTooltipComponent.create(it.visualOrderText) }.toMutableList()
        }

        override fun getIcon(): ItemStack = fluidStack.fluid.bucket.defaultInstance

        override fun exportResources(resourceExporter: ResourceExporter) = resourceExporter.referenceFluid(fluidStack.fluid)
    }

    companion object {
        private val FLUID_SLOT: GuiSprite = GuiAssets.sprite(GuideME.makeId("fluid_slot"))

        @JvmStatic
        fun builder(recipe: GTRecipe): Builder = Builder(recipe)
    }
}

private val Ingredient.guideAmount: Long
    get() = when (this) {
        is LongIngredient -> actualAmount
        is SizedIngredient -> amount.toLong()
        else -> 1L
    }
