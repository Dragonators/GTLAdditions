package com.gtladd.gtladditions.common.machine.multiblock.controller

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.api.machine.TickableSubscription
import com.gregtechceu.gtceu.api.machine.feature.IMachineLife
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic
import com.gregtechceu.gtceu.utils.FormattingUtil
import com.gtladd.gtladditions.api.machine.logic.GTLAddMultipleRecipesLogic
import com.gtladd.gtladditions.api.machine.multiblock.GTLAddWorkableElectricMultipleRecipesMachine
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.gtladd.gtladditions.utils.module.SpaceElevatorConnections
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import org.gtlcore.gtlcore.api.machine.multiblock.IModularMachineModule
import org.gtlcore.gtlcore.common.machine.multiblock.electric.SpaceElevatorMachine
import org.gtlcore.gtlcore.utils.MachineUtil
import kotlin.math.pow

class AdvancedSpaceElevatorModuleMachine(holder: IMachineBlockEntity) :
    GTLAddWorkableElectricMultipleRecipesMachine(holder),
    IModularMachineModule<SpaceElevatorMachine, AdvancedSpaceElevatorModuleMachine>,
    IMachineLife {
    companion object {
        val MANAGED_FIELD_HOLDER: ManagedFieldHolder =
            ManagedFieldHolder(
                AdvancedSpaceElevatorModuleMachine::class.java,
                GTLAddWorkableElectricMultipleRecipesMachine.MANAGED_FIELD_HOLDER
            )

        private class AdvancedSpaceElevatorModuleLogic(machine: AdvancedSpaceElevatorModuleMachine) : GTLAddMultipleRecipesLogic(machine, { (it as AdvancedSpaceElevatorModuleMachine).host != null }) {

            override fun getMachine(): AdvancedSpaceElevatorModuleMachine = super.getMachine() as AdvancedSpaceElevatorModuleMachine

            override fun getReductionDuration(): Double = super.getReductionDuration() * getMachine().durationMultiplier

            override fun getEuMultiplier(): Double = super.getEuMultiplier() * getMachine().durationMultiplier
        }
    }

    @field:DescSynced
    private var spaceElevatorTier = 0
    private var moduleTier = 0

    @field:Persisted
    private var hostPosition: BlockPos? = null
    private var host: SpaceElevatorMachine? = null

    override fun getHost(): SpaceElevatorMachine? = host

    override fun setHost(host: SpaceElevatorMachine?) {
        this.host = host
    }

    override fun getHostType(): Class<SpaceElevatorMachine> = SpaceElevatorMachine::class.java

    override fun getHostPosition(): BlockPos? = hostPosition

    override fun setHostPosition(pos: BlockPos?) {
        this.hostPosition = pos
    }

    override fun getFieldHolder(): ManagedFieldHolder = MANAGED_FIELD_HOLDER

    // ========================================
    // Update subscription for 80tick limit
    // ========================================

    private var updateSubs: TickableSubscription? = null
    private var remainingTicks: Int = 0

    private fun updateSubscription() {
        if (--this.remainingTicks > 0) {
            updateSubs = subscribeServerTick(updateSubs) { updateSubscription() }
        } else {
            update()
            updateSubs?.unsubscribe()
            updateSubs = null
        }
    }

    private fun update() {
        getSpaceElevatorTier()
        recipeLogic.updateTickSubscription()
    }

    private fun scheduleUpdate() {
        updateSubs?.unsubscribe()
        remainingTicks = 90
        updateSubscription()
    }

    // ========================================
    // Elevator connection
    // ========================================

    override fun onConnected(host: SpaceElevatorMachine) {
        if (host.recipeLogic.progress > 80) update() else scheduleUpdate()
    }

    override fun getHostScanPositions(): Array<BlockPos> = MachineUtil.EMPTY_POS_ARRAY

    override fun findAndConnectToHost(): Boolean {
        val world = level as? ServerLevel ?: return false
        return SpaceElevatorConnections.connectRegistered(world, pos, this)
    }

    private fun getSpaceElevatorTier() {
        host?.let { controller ->
            val logic = controller.getRecipeLogic()
            if (logic.isWorking && logic.progress > 80) {
                spaceElevatorTier = controller.tier - 7
                moduleTier = controller.casingTier
            } else {
                spaceElevatorTier = 0
                moduleTier = 0
            }
            return
        }
        spaceElevatorTier = 0
        moduleTier = 0
    }

    /** Same reduction as the GTLCore modules: 0.8 per host voltage tier above UV, none while the host is not running. */
    private val durationMultiplier: Double
        get() = 0.8.pow((spaceElevatorTier - 1).coerceAtLeast(0))

    override fun createRecipeLogic(vararg args: Any): RecipeLogic = AdvancedSpaceElevatorModuleLogic(this)

    override fun onStructureFormed() {
        super.onStructureFormed()
        SpaceElevatorConnections.register(this)
    }

    override fun onStructureInvalid() {
        super.onStructureInvalid()
        SpaceElevatorConnections.unregister(this)
        removeFromHost(this.host)
    }

    override fun onPartUnload() {
        super.onPartUnload()
        SpaceElevatorConnections.unregister(this)
        removeFromHost(this.host)
    }

    override fun onMachineRemoved() {
        SpaceElevatorConnections.unregister(this)
        removeFromHost(this.host)
    }

    override fun onLoad() {
        super.onLoad()
        if (isRecipeLogicAvailable) SpaceElevatorConnections.register(this)
    }

    override fun onUnload() {
        SpaceElevatorConnections.unload(this)
        super.onUnload()
    }

    override fun onWorking(): Boolean {
        val value = super.onWorking()
        if (this.offsetTimer % 10L == 0L) {
            this.getSpaceElevatorTier()
            if (this.spaceElevatorTier < 1) {
                getRecipeLogic().apply {
                    val concurrent = getConcurrentEngine()
                    if (concurrent.isActive) concurrent.setProgress(0) else progress = 0
                }
            }
        }
        return value
    }

    override fun addDisplayText(textList: MutableList<Component?>) {
        super.addDisplayText(textList)
        if (this.isFormed) {
            if (this.offsetTimer % 10L == 0L) this.getSpaceElevatorTier()
            if (this.spaceElevatorTier < 1) {
                textList.add("tooltip.gtlcore.space_elevator_not_connected".toComponent)
            } else {
                textList.add("tooltip.gtlcore.space_elevator_connected".toComponent)
                textList.add("gtceu.machine.duration_multiplier.tooltip".toComponent(FormattingUtil.formatPercent(durationMultiplier)))
            }
        }
    }

    override fun getMaxParallel(): Int = if (host is SpaceElevatorMKII) {
        12.0.pow((moduleTier - 1).toDouble()).toInt()
    } else {
        8.0.pow((moduleTier - 1).toDouble()).toInt()
    }
}
