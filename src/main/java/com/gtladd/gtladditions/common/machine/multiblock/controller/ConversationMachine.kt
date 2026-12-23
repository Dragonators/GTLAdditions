package com.gtladd.gtladditions.common.machine.multiblock.controller

import appeng.api.config.Actionable
import appeng.api.stacks.AEItemKey
import appeng.api.storage.cells.CellState
import appeng.me.cells.BasicCellInventory
import com.gregtechceu.gtceu.api.GTValues.UHV
import com.gregtechceu.gtceu.api.GTValues.VA
import com.gregtechceu.gtceu.api.capability.recipe.IO
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper.getBlock
import com.gregtechceu.gtceu.api.data.tag.TagPrefix.block
import com.gregtechceu.gtceu.api.gui.GuiTextures
import com.gregtechceu.gtceu.api.gui.fancy.ConfiguratorPanel
import com.gregtechceu.gtceu.api.gui.fancy.IFancyConfiguratorButton
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.api.machine.feature.IMachineModifyDrops
import com.gregtechceu.gtceu.api.machine.multiblock.CoilWorkableElectricMultiblockMachine
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableElectricMultiblockMachine
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.content.Content
import com.gregtechceu.gtceu.common.data.GTMaterials
import com.gregtechceu.gtceu.integration.ae2.slot.ExportOnlyAESlot
import com.gtladd.gtladditions.api.machine.gui.MultiblockDisplayText
import com.gtladd.gtladditions.common.items.GTLAddItems
import com.gtladd.gtladditions.common.machine.hatch.MEBlockConversationHatch
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.gtladd.gtladditions.utils.recipe.RecipeCalculationHelper
import com.lowdragmc.lowdraglib.gui.widget.SlotWidget
import com.lowdragmc.lowdraglib.gui.widget.Widget
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup
import com.lowdragmc.lowdraglib.misc.ItemStackTransfer
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder
import it.unimi.dsi.fastutil.objects.ObjectArrayList
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap
import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Ingredient
import net.minecraft.world.level.ItemLike
import net.minecraft.world.level.block.Blocks.*
import org.gtlcore.gtlcore.api.machine.ISuspendableMachine
import org.gtlcore.gtlcore.api.machine.multiblock.IParallelInfo
import org.gtlcore.gtlcore.api.machine.trait.IRecipeStatus
import org.gtlcore.gtlcore.api.recipe.IGTRecipe
import org.gtlcore.gtlcore.api.recipe.RecipeResult
import org.gtlcore.gtlcore.api.recipe.RecipeResult.fail
import org.gtlcore.gtlcore.api.recipe.ingredient.LongIngredient
import org.gtlcore.gtlcore.common.data.GTLItems.CONVERSION_SIMULATE_CARD
import org.gtlcore.gtlcore.common.data.GTLItems.FAST_CONVERSION_SIMULATE_CARD
import org.gtlcore.gtlcore.utils.NumberUtils
import org.gtlcore.gtlcore.utils.Registries.getBlock
import org.gtlcore.gtlcore.utils.datastructure.Int128
import kotlin.math.min
import kotlin.math.pow

class ConversationMachine(holder: IMachineBlockEntity) :
    CoilWorkableElectricMultiblockMachine(holder),
    IParallelInfo,
    IMachineModifyDrops {

    private var bcHatch: MEBlockConversationHatch? = null

    @Persisted
    private val machineStorage: NotifiableItemStackHandler = NotifiableItemStackHandler(this, 1, IO.NONE, IO.BOTH) {
        object : ItemStackTransfer(1) {
            override fun getSlotLimit(slot: Int): Int = 1
        }
    }.setFilter(::filter).also { it.addChangedListener(::refreshParallel) }

    @Persisted
    var cardId = 0

    @Persisted
    var parallel = 0L

    private fun filter(stack: ItemStack) = stack.`is`(CARD_1) || stack.`is`(CARD_2) || stack.`is`(CARD_3) || stack.`is`(CARD_4)

    private fun refreshParallel() {
        val base = (coilType.coilTemperature / 100).toDouble()
        when (machineStorage.getStackInSlot(0).item) {
            CARD_4 -> {
                cardId = 4
                parallel = base.pow(6.35).toLong()
            }
            CARD_3 -> {
                cardId = 3
                parallel = base.pow(4.2).toLong()
            }
            CARD_2 -> {
                cardId = 2
                parallel = base.pow(3.5).toLong()
            }
            CARD_1 -> {
                cardId = 1
                parallel = base.pow(2).toLong()
            }
            else -> {
                cardId = 0
                parallel = 0
            }
        }
    }

    override fun getTheoreticalParallel(): Long = if (isFormed) parallel else 0L

    override fun getActualParallel(): Long =
        recipeLogic.lastRecipe?.takeIf { recipeLogic.isWorking }?.let { IGTRecipe.of(it).realParallels } ?: 0L

    fun exactActualParallel(): Int128 {
        val total = Int128()
        if (!recipeLogic.isWorking) return total

        recipeLogic.lastRecipe?.outputs?.get(ItemRecipeCapability.CAP)?.forEach {
            total.add((it.content as LongIngredient).actualAmount)
        }
        return total
    }

    fun getConversionSlots(): Int = if (cardId >= 3) bcHatch?.aeItemHandler?.slots ?: 1 else 1

    private fun tickConsume(): Boolean {
        if (EUT <= energyContainer.energyStored) {
            energyContainer.changeEnergy(-EUT)
            return true
        }
        return false
    }

    private fun prepareConversionRecipe(): GTRecipe? {
        if (cardId == 0 || parallel <= 0L) {
            RecipeResult.of(this, fail("gtceu.machine.block_conversation.fail.2".toComponent))
            return null
        }

        val hatch = bcHatch
        // This view of the disk is never saved, so the slots of one cycle can share its bytes and types.
        val cell = hatch?.getCellInventory {}
        if (cell == null) {
            RecipeResult.of(this, fail("gtceu.machine.block_conversation.fail.0".toComponent))
            return null
        }

        // Only another energy hatch raises the voltage, and fitting it breaks the structure and loses the inputs already taken.
        if (maxVoltage <= EUT) {
            RecipeResult.of(this, RecipeResult.FAIL_VOLTAGE_TIER)
            return null
        }

        val multiSlot = cardId >= 3
        // Infinity cells accept everything, while MODULATE would first parse their whole disk.
        val planMode = if (cell is BasicCellInventory) Actionable.MODULATE else Actionable.SIMULATE
        val outputs = ObjectArrayList<Content>()
        var actualParallel = 0L
        var hasInput = false

        for (slot in hatch.aeItemHandler.inventory) {
            val stock = slot.stock ?: continue
            val output = (stock.what() as? AEItemKey)?.let { blockMap[it.item] } ?: continue

            hasInput = true
            val accepted = hatch.insertCell(cell, output.key, min(parallel, stock.amount()), planMode)
            if (accepted > 0L) {
                slot.stock = if (stock.amount() > accepted) ExportOnlyAESlot.copy(stock, stock.amount() - accepted) else null
                outputs.add(RecipeCalculationHelper.guaranteedContent(LongIngredient.create(output.ingredient, accepted)))
                actualParallel = NumberUtils.saturatedAdd(actualParallel, accepted)
            }
            // Single-type cards finish after the first matching input slot.
            if (!multiSlot) break
        }

        if (outputs.isEmpty) {
            val status = cell.status
            RecipeResult.of(
                this,
                when {
                    status == CellState.FULL || (hasInput && status == CellState.TYPES_FULL) ->
                        fail("gtceu.machine.block_conversation.fail.1".toComponent)
                    hasInput -> fail("gtceu.machine.block_conversation.fail.3".toComponent)
                    else -> RecipeResult.FAIL_FIND
                }
            )
            return null
        }

        val duration = when (cardId) {
            4 -> 20
            3 -> 30
            2 -> 40
            else -> 60
        }
        RecipeResult.of(this, null)

        return RecipeCalculationHelper.buildNormalRecipe(
            outputs,
            emptyList(),
            EUT.toDouble() * duration,
            EUT,
            duration
        ).also { IGTRecipe.of(it).realParallels = actualParallel }
    }

    private fun flushPendingOutputs() {
        val contents = recipeLogic.lastRecipe?.outputs?.get(ItemRecipeCapability.CAP) ?: return
        val hatch = bcHatch ?: return
        val cell = hatch.getCellInventory() ?: return

        for (content in contents) {
            val ingredient = content.content as LongIngredient
            hatch.insertCell(cell, AEItemKey.of(ingredient.inner.items[0].item), ingredient.actualAmount, Actionable.MODULATE)
        }
        hatch.notifyCellChanged()
    }

    override fun getRecipeLogic() = super.getRecipeLogic() as ConversationRecipeLogic

    override fun createRecipeLogic(vararg args: Any) = ConversationRecipeLogic(this)

    @Suppress("unused")
    fun supportsBatchProcessing(): Boolean = false

    @Suppress("unused")
    fun canConfigureBatchProcessing(): Boolean = false

    override fun onStructureFormed() {
        super.onStructureFormed()
        refreshParallel()
        parts.forEach {
            if (it is MEBlockConversationHatch) {
                bcHatch = it
                return
            }
        }
    }

    override fun onStructureInvalid() {
        super.onStructureInvalid()
        bcHatch = null
    }

    override fun onDrops(drops: MutableList<ItemStack>) = this.clearInventory(this.machineStorage.storage)

    override fun addDisplayText(textList: MutableList<Component>) {
        MultiblockDisplayText.builder(textList, isFormed())
            .setWorkingStatus(recipeLogic.isWorkingEnabled, recipeLogic.isActive)
            .addEnergyUsageLine(energyContainer)
            .addEnergyTierLine(tier)
            .addParallelsLine(parallel)
            .addWorkingStatusLine()
            .addProgressLine(recipeLogic.progressPercent)
    }

    override fun attachConfigurators(configuratorPanel: ConfiguratorPanel) {
        configuratorPanel.attachConfigurators(
            IFancyConfiguratorButton.Toggle(
                GuiTextures.BUTTON_POWER.getSubTexture(0.0, 0.0, 1.0, 0.5),
                GuiTextures.BUTTON_POWER.getSubTexture(0.0, 0.5, 1.0, 0.5),
                { this.isWorkingEnabled },
                { _, pressed -> this.isWorkingEnabled = pressed }
            )
                .setTooltipsSupplier { listOf(if (it) "behaviour.soft_hammer.enabled".toComponent else "behaviour.soft_hammer.disabled".toComponent) }
        )
    }

    override fun createUIWidget(): Widget = (super.createUIWidget() as WidgetGroup).let {
        return it.addWidget(
            SlotWidget(
                machineStorage.storage,
                0,
                it.sizeWidth - 30,
                it.sizeHeight - 30,
                true,
                true
            ).setBackground(GuiTextures.SLOT)
        )
    }

    override fun getFieldHolder() = MANAGED_FIELD_HOLDER

    companion object {
        val CARD_1: Item by lazy { CONVERSION_SIMULATE_CARD.asItem() }
        val CARD_2: Item by lazy { FAST_CONVERSION_SIMULATE_CARD.asItem() }
        val CARD_3: Item by lazy { GTLAddItems.ULTIMATE_CONVERSATION_CARD.asItem() }
        val CARD_4: Item by lazy { GTLAddItems.ASTRAL_ARRAY.asItem() }
        val EUT: Long = VA[UHV].toLong()
        val MANAGED_FIELD_HOLDER = ManagedFieldHolder(ConversationMachine::class.java, WorkableElectricMultiblockMachine.MANAGED_FIELD_HOLDER)

        class ConversionOutput(output: ItemLike) {
            val key: AEItemKey = AEItemKey.of(output)
            val ingredient: Ingredient = Ingredient.of(output)
        }

        val blockMap: Map<Item, ConversionOutput> by lazy {
            Reference2ObjectOpenHashMap<Item, ConversionOutput>().apply {
                put(BONE_BLOCK.asItem(), ConversionOutput(getBlock("kubejs:essence_block")))
                put(OAK_LOG.asItem(), ConversionOutput(CRIMSON_STEM))
                put(BIRCH_LOG.asItem(), ConversionOutput(WARPED_STEM))
                put(getBlock(block, GTMaterials.Calcium).asItem(), ConversionOutput(BONE_BLOCK))
                put(MOSS_BLOCK.asItem(), ConversionOutput(SCULK))
                put(GRASS_BLOCK.asItem(), ConversionOutput(MOSS_BLOCK))
                put(getBlock("kubejs:infused_obsidian").asItem(), ConversionOutput(getBlock("kubejs:draconium_block_charged")))
            }
        }

        class ConversationRecipeLogic(val cMachine: ConversationMachine) :
            RecipeLogic(cMachine),
            IRecipeStatus {

            override fun findAndHandleRecipe() {
                lastRecipe = null
                recipeDirty = false
                val recipe = cMachine.prepareConversionRecipe()
                if (recipe == null) {
                    status = Status.IDLE
                    progress = 0
                    duration = 0
                    return
                }
                setupRecipe(recipe)
            }

            override fun setupRecipe(recipe: GTRecipe) {
                this.lastRecipe = recipe
                this.status = Status.WORKING
                this.progress = 0
                this.duration = recipe.duration
            }

            override fun handleRecipeWorking() {
                if (cMachine.tickConsume()) {
                    this.status = Status.WORKING
                    cMachine.onWorking()
                    ++this.progress
                } else {
                    this.setWaiting(null)
                }
                if (this.status == Status.WAITING) this.doDamping()
            }

            override fun onRecipeFinish() {
                cMachine.afterWorking()
                cMachine.flushPendingOutputs()

                val suspendable = machine as? ISuspendableMachine
                if (suspendable?.`gtlcore$isSuspendAfterFinish`() == true) {
                    lastRecipe = null
                    status = Status.SUSPEND
                    progress = 0
                    duration = 0
                    suspendable.`gtlcore$setSuspendAfterFinish`(false)
                    return
                }

                findAndHandleRecipe()
            }
        }
    }
}
