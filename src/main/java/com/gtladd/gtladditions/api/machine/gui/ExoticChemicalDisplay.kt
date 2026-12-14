package com.gtladd.gtladditions.api.machine.gui

import com.gtladd.gtladditions.api.machine.logic.chemical.ExoticChemicalRecipeLogic
import com.gtladd.gtladditions.api.machine.logic.chemical.ExoticChemicalRecipeMode
import com.gtladd.gtladditions.api.machine.logic.chemical.ExoticChemicalUnitLogic
import com.gtladd.gtladditions.api.recipe.IWirelessGTRecipe
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
import org.gtlcore.gtlcore.api.recipe.RecipeResult
import java.math.BigInteger

internal enum class ExoticChemicalUnitState {
    RUN,
    WAIT,
    PAUSE,
    IDLE,
    LOCKED
}

internal object ExoticChemicalDisplay {

    const val PER_PAGE = 4

    // ========================================
    // UNIT STATUS & ENERGY
    // ========================================

    fun label(key: String, vararg args: Any?): MutableComponent = ("gtladditions.exotic_chemical.$key").toComponent(*args)

    fun recipeMode(mode: ExoticChemicalRecipeMode): MutableComponent = label(mode.labelKey)

    fun state(coordinator: ExoticChemicalRecipeLogic, unitLogic: ExoticChemicalUnitLogic): ExoticChemicalUnitState =
        if (coordinator.isUnitUnlocked(unitLogic.id)) {
            operatingState(coordinator, unitLogic)
        } else {
            ExoticChemicalUnitState.LOCKED
        }

    fun operatingState(coordinator: ExoticChemicalRecipeLogic, unitLogic: ExoticChemicalUnitLogic): ExoticChemicalUnitState {
        val result = unitLogic.recipeStatus
        return when {
            !unitLogic.isRecipeLogicAvailable -> ExoticChemicalUnitState.WAIT
            coordinator.globalPaused || unitLogic.isSuspend -> ExoticChemicalUnitState.PAUSE
            coordinator.host.uuid == null -> ExoticChemicalUnitState.WAIT
            unitLogic.isWorking -> ExoticChemicalUnitState.RUN
            unitLogic.isWaiting ||
                result != null &&
                !result.isSuccess &&
                result != RecipeResult.FAIL_FIND &&
                result != RecipeResult.FAIL_INPUT -> ExoticChemicalUnitState.WAIT

            else -> ExoticChemicalUnitState.IDLE
        }
    }

    fun message(unitLogic: ExoticChemicalUnitLogic): Component? = when {
        unitLogic.isWaiting -> unitLogic.workingStatus?.reason
        unitLogic.isIdle -> unitLogic.recipeStatus?.reason
        else -> null
    }

    fun netEut(coordinator: ExoticChemicalRecipeLogic): BigInteger {
        var draw = BigInteger.ZERO

        for (unitLogic in coordinator.units) {
            val work = unitLogic.currentRecipe as? IWirelessGTRecipe ?: continue
            if (!coordinator.globalPaused &&
                unitLogic.isRecipeLogicAvailable &&
                unitLogic.isWorking &&
                coordinator.host.uuid != null
            ) {
                draw -= work.getWirelessEuTickInputs() ?: BigInteger.ZERO
            }
        }

        return draw
    }

    // ========================================
    // JADE SERIALIZATION
    // ========================================

    fun writeJade(tag: CompoundTag, coordinator: ExoticChemicalRecipeLogic) {
        if (!coordinator.host.isFormed) return

        val tier = coordinator.host.structureTier
        tag.putInt("tier", tier)

        if (tier >= 3) {
            val modeCounts = ByteArray(ExoticChemicalRecipeMode.entries.size)
            for (unitLogic in coordinator.units) {
                modeCounts[unitLogic.recipeMode.ordinal]++
            }
            tag.putByteArray("modeCounts", modeCounts)
        } else {
            tag.remove("modeCounts")
        }

        val eut = netEut(coordinator)
        if (eut.signum() != 0) tag.putByteArray("eut", eut.toByteArray()) else tag.remove("eut")

        val units = ListTag()
        for (unitLogic in coordinator.units) {
            if (!coordinator.isUnitUnlocked(unitLogic.id) || unitLogic.duration <= 0) continue

            val preview = ListTag()
            val count = unitLogic.currentRecipe?.let { MultiUnitDisplay.writeOutputs(it, preview) } ?: 0
            val mode = unitLogic.recipeMode

            units.add(
                CompoundTag().apply {
                    putInt("id", unitLogic.id)
                    putByte("state", state(coordinator, unitLogic).ordinal.toByte())
                    if (mode != ExoticChemicalRecipeMode.LARGE_CHEMICAL) putByte("mode", mode.ordinal.toByte())
                    putInt("progress", unitLogic.progress)
                    putInt("duration", unitLogic.duration)
                    putInt("outputCount", count)
                    put("outputs", preview)
                }
            )
        }

        if (units.isNotEmpty()) tag.put("units", units) else tag.remove("units")
    }
}
