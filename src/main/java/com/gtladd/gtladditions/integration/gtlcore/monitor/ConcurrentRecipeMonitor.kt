package com.gtladd.gtladditions.integration.gtlcore.monitor

import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gtladd.gtladditions.api.machine.logic.concurrent.ConcurrentProcess
import com.gtladd.gtladditions.api.machine.logic.concurrent.ConcurrentRecipeEngine
import com.gtladd.gtladditions.mixin.gtlcore.integration.MachineMonitorEntriesAccessor
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.network.chat.Component
import org.gtlcore.gtlcore.api.machine.trait.IRecipeStatus
import org.gtlcore.gtlcore.api.recipe.RecipeResult

object ConcurrentRecipeMonitor {

    /** Arguments: active processes, process capacity. */
    const val RUNNING_TEXT = "gtladditions.concurrent.monitor.running_processes"

    /** Arguments: blocked process count, reason component. */
    const val BLOCKED_TEXT = "gtladditions.concurrent.monitor.blocked"

    @JvmStatic
    fun sampledArray(): Array<GTRecipe?> = arrayOfNulls(ConcurrentRecipeEngine.MAX_PROCESSES)

    @JvmStatic
    fun syncProcesses(engine: ConcurrentRecipeEngine, sampled: Array<GTRecipe?>): Boolean =
        MultiUnitMonitor.syncRecipes(sampled) { engine.getProcess(it)?.recipe }

    /** Returns the running-process bitmask used to invalidate row rates. */
    @JvmStatic
    fun writeState(state: CompoundTag, engine: ConcurrentRecipeEngine): Long {
        val paused = engine.logic.isSuspend
        var runningMask = 0L
        var waiting = 0
        var progress = 0
        var duration = 0

        for (i in 0 until ConcurrentRecipeEngine.MAX_PROCESSES) {
            val process = engine.getProcess(i) ?: continue
            progress = process.progress
            duration = process.duration
            when (process.state) {
                ConcurrentProcess.State.WORKING -> runningMask = runningMask or (1L shl i)
                ConcurrentProcess.State.WAITING -> waiting++
            }
        }

        val active = engine.activeCount
        val working = !paused && runningMask != 0L
        MultiUnitMonitor.writeStatus(state, paused, working, active > 0, active, progress, duration)

        if (!paused) {
            if (waiting > 0) {
                val detail = Component.translatable(BLOCKED_TEXT, waiting, RecipeResult.FAIL_NO_ENOUGH_EU_IN.reason())
                state.putString(if (working) MultiUnitMonitor.WORK_REASON else MultiUnitMonitor.REASON, Component.Serializer.toJson(detail))
            } else if (active == 0) {
                val reason = (engine.logic as IRecipeStatus).recipeStatus?.reason()
                if (reason != null) state.putString(MultiUnitMonitor.REASON, Component.Serializer.toJson(reason))
            }
        }

        MultiUnitMonitor.writeUnits(state, active, ConcurrentRecipeEngine.MAX_PROCESSES, RUNNING_TEXT)

        val totalEUt = engine.totalEUt()
        if (totalEUt.signum() != 0) state.putByteArray(WirelessMonitorPower.TAG, totalEUt.toByteArray())

        return if (paused) 0L else runningMask
    }

    @JvmStatic
    fun contents(engine: ConcurrentRecipeEngine, runningMask: Long): CompoundTag {
        val inputs = MultiUnitMonitor.Rows(true)
        val outputs = MultiUnitMonitor.Rows(true)
        val rows = ListTag()

        for (i in 0 until ConcurrentRecipeEngine.MAX_PROCESSES) {
            val process = engine.getProcess(i) ?: continue
            val recipe = process.recipe
            val runningDuration = if (runningMask and (1L shl i) != 0L) process.duration else 0

            MachineMonitorEntriesAccessor.invokeAppend(rows, recipe.inputs, false)
            MachineMonitorEntriesAccessor.invokeAppend(rows, recipe.tickInputs, true)
            inputs.add(rows, runningDuration)
            rows.clear()

            MachineMonitorEntriesAccessor.invokeAppend(rows, recipe.outputs, false)
            MachineMonitorEntriesAccessor.invokeAppend(rows, recipe.tickOutputs, true)
            outputs.add(rows, runningDuration)
            rows.clear()
        }

        return CompoundTag().apply {
            put(MultiUnitMonitor.INPUTS, inputs.entries())
            put(MultiUnitMonitor.OUTPUTS, outputs.entries())
        }
    }
}
