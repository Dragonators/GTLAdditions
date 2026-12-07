package com.gtladd.gtladditions.common.machine.multiblock.part

import com.google.common.primitives.Ints
import com.gregtechceu.gtceu.api.gui.GuiTextures
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.api.machine.feature.IMachineLife
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine
import com.gtladd.gtladditions.api.machine.IConcurrentMachine
import com.gtladd.gtladditions.api.machine.IThreadModifierMachine
import com.gtladd.gtladditions.api.machine.feature.IThreadModifierPart
import com.gtladd.gtladditions.api.machine.logic.MutableRecipesLogic
import com.gtladd.gtladditions.common.items.GTLAddItems
import com.gtladd.gtladditions.utils.ComponentExtensions.literal
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.gtladd.gtladditions.utils.ThreadMultiplierStrategy.getAdditionalMultiplier
import com.lowdragmc.lowdraglib.gui.widget.*
import com.lowdragmc.lowdraglib.misc.ItemStackTransfer
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.HoverEvent
import net.minecraft.network.chat.Style
import net.minecraft.world.item.ItemStack

open class ThreadPartMachine(holder: IMachineBlockEntity) :
    MultiblockPartMachine(holder),
    IThreadModifierPart,
    IMachineLife {
    @field:Persisted
    private val astralArrayInventory: ItemStackTransfer = ItemStackTransfer(1)

    @field:Persisted
    private val compressedAstralInventory: ItemStackTransfer = object : ItemStackTransfer(1) {
        override fun getSlotLimit(slot: Int): Int = 1
    }

    private var threadMultiplier = 0
    private var threadCount = 0
    private var concurrentEnabled = false
    private var concurrentSupported = false

    init {
        astralArrayInventory.setFilter { stack: ItemStack? -> stack!!.`is`(GTLAddItems.ASTRAL_ARRAY.asItem()) }
        compressedAstralInventory.setFilter { stack: ItemStack? -> stack!!.`is`(GTLAddItems.COMPRESSED_ASTRAL_ARRAY.asItem()) }
    }

    // ========================================
    // THREAD COUNT
    // ========================================

    private fun reCalculateThreadCount() {
        threadCount = Ints.saturatedCast(astralArrayInventory.getStackInSlot(0).count * 64L * threadMultiplier)
        concurrentEnabled = concurrentSupported && !compressedAstralInventory.getStackInSlot(0).isEmpty
    }

    private fun onConcurrentStateChanged() {
        reCalculateThreadCount()
        if (isRemote) return
        for (controller in controllers) (controller as? IConcurrentMachine)?.onConcurrentStateChanged()
    }

    // ========================================
    // GUI
    // ========================================

    override fun createUIWidget(): Widget {
        val group = WidgetGroup(0, 0, 164, 70)
        group.addWidget(
            DraggableScrollableWidgetGroup(4, 4, 134, 62).setBackground(GuiTextures.DISPLAY)
                .addWidget(
                    ComponentPanelWidget(4, 5) { list: MutableList<Component?>? ->
                        list!!.add(
                            "gtladditions.thread_modifier_hatch.thread_multiplier".toComponent(threadMultiplier.toString().literal.withStyle(ChatFormatting.GOLD))
                                .setStyle(
                                    Style.EMPTY.withHoverEvent(
                                        HoverEvent(
                                            HoverEvent.Action.SHOW_TEXT,
                                            "gtladditions.thread_modifier_hatch.hover".toComponent
                                        )
                                    )
                                )
                        )
                        list.add(
                            "gtladditions.thread_modifier_hatch.thread_count".toComponent(
                                threadCount.toString().literal
                                    .withStyle(ChatFormatting.GOLD)
                            )
                        )
                        val hasCompressed = !compressedAstralInventory.getStackInSlot(0).isEmpty
                        if (concurrentEnabled) {
                            val controller = controllers.firstOrNull() as? IConcurrentMachine
                            if (controller == null || controller.isConcurrentEnabled()) {
                                list.add("gtladditions.thread_modifier_hatch.concurrent_active".toComponent.withStyle(ChatFormatting.GREEN))
                                list.add(
                                    "gtladditions.thread_modifier_hatch.concurrent_processes".toComponent(
                                        "64".literal.withStyle(ChatFormatting.GOLD)
                                    )
                                )
                            } else {
                                list.add("gtladditions.thread_modifier_hatch.concurrent_unmet".toComponent.withStyle(ChatFormatting.GOLD))
                            }
                        } else if (isFormed && !concurrentSupported && hasCompressed) {
                            list.add("gtladditions.thread_modifier_hatch.concurrent_unsupported".toComponent.withStyle(ChatFormatting.RED))
                        }
                    }.setMaxWidthLimit(126)
                )
        ).setBackground(GuiTextures.BACKGROUND_INVERSE)
        group.addWidget(
            SlotWidget(astralArrayInventory, 0, 142, 16, true, true)
                .setChangeListener { this.onConcurrentStateChanged() }
                .setBackground(GuiTextures.SLOT)
                .setHoverTooltips("gtladditions.thread_modifier_hatch.base_thread".toComponent)
        )
        group.addWidget(
            SlotWidget(compressedAstralInventory, 0, 142, 40, true, true)
                .setChangeListener { this.onConcurrentStateChanged() }
                .setBackground(GuiTextures.SLOT)
                .setHoverTooltips("gtladditions.thread_modifier_hatch.compressed_hint".toComponent)
        )
        return group
    }

    // ========================================
    // MULTIBLOCK LIFECYCLE
    // ========================================

    override fun onMachineRemoved() {
        clearInventory(astralArrayInventory)
        clearInventory(compressedAstralInventory)
    }

    override fun addedToController(controller: IMultiController) {
        super.addedToController(controller)
        if (controller is IThreadModifierMachine) {
            controller.setThreadPartMachine(this)
            if (controller is IRecipeLogicMachine) {
                (controller.recipeLogic as? MutableRecipesLogic<*>)?.setUseMultipleRecipes(true)
                this.threadMultiplier = getAdditionalMultiplier(controller.self().definition)
                this.concurrentSupported = (controller as? IConcurrentMachine)?.supportsConcurrentMode() == true
            }
        } else {
            this.threadMultiplier = 0
            this.concurrentSupported = false
        }
        reCalculateThreadCount()
    }

    override fun removedFromController(controller: IMultiController) {
        super.removedFromController(controller)
        threadMultiplier = 0
        threadCount = 0
        concurrentEnabled = false
        concurrentSupported = false
    }

    // ========================================
    // PART QUERIES
    // ========================================

    override fun canShared(): Boolean = false

    override fun getThreadCount(): Int = threadCount

    override fun isConcurrentEnabled(): Boolean = concurrentEnabled

    // ========================================
    // PERSISTENCE
    // ========================================

    override fun getFieldHolder(): ManagedFieldHolder = MANAGED_FIELD_HOLDER

    companion object {
        protected val MANAGED_FIELD_HOLDER: ManagedFieldHolder = ManagedFieldHolder(
            ThreadPartMachine::class.java,
            MultiblockPartMachine.MANAGED_FIELD_HOLDER
        )
    }
}
