package com.gtladd.gtladditions.integration.gtlcore.monitor

import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gtladd.gtladditions.api.machine.gui.ExoticChemicalDisplay
import com.gtladd.gtladditions.api.machine.gui.ExoticChemicalUnitState
import com.gtladd.gtladditions.api.machine.logic.chemical.ExoticChemicalRecipeLogic
import com.gtladd.gtladditions.common.machine.multiblock.controller.ExoticChemicalComplex
import com.gtladd.gtladditions.mixin.gtlcore.integration.MachineMonitorEntriesAccessor
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.network.chat.Component
import org.gtlcore.gtlcore.common.data.GTLRecipeTypes.DISTORT_RECIPES

object ExoticChemicalMonitor {

    const val EXOTIC_RECIPE_MODE = "ExoticRecipeMode"
    const val WIRELESS_TICK_INPUTS = WirelessMonitorPower.TAG

    const val MODE_LARGE: Byte = 0
    const val MODE_DISTORT: Byte = 1
    const val MODE_MIXED: Byte = 2
    const val MODE_DUAL_IDLE: Byte = 3

    const val LARGE_TEXT = "gtladditions.exotic_chemical.recipe.large_chemical"
    const val DISTORT_TEXT = "gtladditions.exotic_chemical.recipe.distort"
    const val MIXED_TEXT = "gtladditions.exotic_chemical.monitor.mode.mixed"
    const val DUAL_IDLE_TEXT = "gtladditions.exotic_chemical.monitor.mode.dual_idle"

    /** Arguments: blocked unit count, first reason component. */
    const val BLOCKED_TEXT = "gtladditions.exotic_chemical.monitor.blocked"
    const val UNBOUND_TEXT = "gtladditions.exotic_chemical.monitor.wireless_unbound"
    const val UNAVAILABLE_TEXT = "gtladditions.exotic_chemical.monitor.unit_unavailable"

    /** Arguments: running units, unlocked units. */
    const val RUNNING_TEXT = "gtladditions.exotic_chemical.monitor.running_units"

    @JvmStatic
    fun modeName(mode: Byte): Component = Component.translatable(
        when (mode) {
            MODE_DISTORT -> DISTORT_TEXT
            MODE_MIXED -> MIXED_TEXT
            MODE_DUAL_IDLE -> DUAL_IDLE_TEXT
            else -> LARGE_TEXT
        }
    )

    internal fun recipeMode(host: ExoticChemicalComplex): Byte {
        if (host.structureTier < 3) return MODE_LARGE

        var mode = MODE_DUAL_IDLE
        if (host.isFormed) {
            for (unit in host.getRecipeLogic().units) {
                val recipe = unit.currentRecipe ?: continue
                val batchMode = if (recipe.recipeType === DISTORT_RECIPES) MODE_DISTORT else MODE_LARGE
                if (mode != MODE_DUAL_IDLE && mode != batchMode) return MODE_MIXED
                mode = batchMode
            }
        }

        return mode
    }

    @JvmStatic
    fun sampledArray(logic: ExoticChemicalRecipeLogic): Array<GTRecipe?> = arrayOfNulls(logic.units.size)

    @JvmStatic
    fun syncBatches(logic: ExoticChemicalRecipeLogic, sampled: Array<GTRecipe?>): Boolean =
        MultiUnitMonitor.syncRecipes(sampled) { logic.units[it].currentRecipe }

    /** Writes the live fields and returns the running batch mask used to invalidate row rates. */
    @JvmStatic
    fun writeState(state: CompoundTag, logic: ExoticChemicalRecipeLogic): Int {
        val host = logic.host
        var batches = 0
        var progress = 0
        var duration = 0
        var runningMask = 0
        var running = 0
        var unlockedUnits = 0
        var blocked = 0
        var allPaused = true
        var reason: Component? = null

        for (unit in logic.units) {
            val unlocked = logic.isUnitUnlocked(unit.id)
            val batch = unit.currentRecipe
            if (!unlocked && batch == null) continue

            if (batch != null) {
                batches++
                progress = unit.progress
                duration = unit.duration
            }
            if (!unit.isSuspend) allPaused = false

            // A downgraded unit can still finish a batch. Only unlocked units count towards the GUI header.
            if (unlocked) unlockedUnits++

            when (ExoticChemicalDisplay.operatingState(logic, unit)) {
                ExoticChemicalUnitState.RUN -> {
                    runningMask = runningMask or (1 shl unit.id)
                    if (unlocked) running++
                }

                ExoticChemicalUnitState.WAIT -> {
                    blocked++
                    if (reason == null && unit.isRecipeLogicAvailable) reason = ExoticChemicalDisplay.message(unit)
                }

                else -> Unit
            }
        }

        val suspended = logic.globalPaused || allPaused
        val working = !suspended && runningMask != 0
        MultiUnitMonitor.writeStatus(state, suspended, working, blocked > 0, batches, progress, duration)

        if (blocked > 0) {
            val cause = if (host.uuid == null) {
                Component.translatable(UNBOUND_TEXT)
            } else {
                reason ?: Component.translatable(UNAVAILABLE_TEXT)
            }
            val detail = Component.translatable(BLOCKED_TEXT, blocked, cause)
            state.putString(if (working) MultiUnitMonitor.WORK_REASON else MultiUnitMonitor.REASON, Component.Serializer.toJson(detail))
        }

        state.putByte(EXOTIC_RECIPE_MODE, recipeMode(host))

        if (batches >= 2) MultiUnitMonitor.writeUnits(state, running, unlockedUnits, RUNNING_TEXT)

        val netEut = ExoticChemicalDisplay.netEut(logic)
        if (netEut.signum() != 0) state.putByteArray(WIRELESS_TICK_INPUTS, netEut.negate().toByteArray())

        return runningMask
    }

    @JvmStatic
    fun contents(logic: ExoticChemicalRecipeLogic, multiUnit: Boolean, runningMask: Int): CompoundTag {
        val inputs = MultiUnitMonitor.Rows(multiUnit)
        val outputs = MultiUnitMonitor.Rows(multiUnit)
        val outputRows = ListTag()

        for (unit in logic.units) {
            val recipe = unit.currentRecipe ?: continue
            val runningDuration = if (runningMask and (1 shl unit.id) != 0) unit.duration else 0
            inputs.add(unit.monitorInputs(), runningDuration)

            MachineMonitorEntriesAccessor.invokeAppend(outputRows, recipe.outputs, false)
            MachineMonitorEntriesAccessor.invokeAppend(outputRows, recipe.tickOutputs, true)
            outputs.add(outputRows, runningDuration)
            outputRows.clear()
        }

        return CompoundTag().apply {
            put(MultiUnitMonitor.INPUTS, inputs.entries())
            put(MultiUnitMonitor.OUTPUTS, outputs.entries())
        }
    }
}
