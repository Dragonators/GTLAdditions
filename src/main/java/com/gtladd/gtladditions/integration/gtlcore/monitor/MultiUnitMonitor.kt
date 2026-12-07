package com.gtladd.gtladditions.integration.gtlcore.monitor

import com.gregtechceu.gtceu.api.recipe.GTRecipe
import net.minecraft.SharedConstants
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.Tag
import org.gtlcore.gtlcore.utils.NumberUtils

object MultiUnitMonitor {

    const val MULTI_UNIT = "MultiUnit"
    const val RUNNING_UNITS = "RunningUnits"
    const val UNIT_CAPACITY = "UnitCapacity"

    /** Translation key formatted with [RUNNING_UNITS] and [UNIT_CAPACITY]. */
    const val UNIT_TEXT = "UnitText"
    const val RATE_PER_SEC = "RatePerSec"
    const val MAX_RATE_PER_SEC = "MaxRatePerSec"

    const val STATUS = "Status"
    const val ACTIVE = "Active"
    const val WORKING = "Working"
    const val WORKING_ENABLED = "WorkingEnabled"
    const val WORK_REASON = "work_reason"
    const val REASON = "reason"
    const val HAS_RECIPE = "HasRecipe"
    const val CONTENT_VERSION = "ContentVersion"
    const val PROGRESS = "Progress"
    const val MAX_PROGRESS = "MaxProgress"
    const val INPUTS = "Inputs"
    const val OUTPUTS = "Outputs"
    const val AMOUNT = "Amount"
    const val MAX_AMOUNT = "MaxAmount"
    const val NON_CONSUMED = "NonConsumed"
    const val TICK = "Tick"
    const val CHANCE = "Chance"
    const val MAX_CHANCE = "MaxChance"
    const val TIER_CHANCE_BOOST = "TierChanceBoost"
    const val ITEMS = "Items"
    const val FLUIDS = "Fluids"

    inline fun syncRecipes(sampled: Array<GTRecipe?>, live: (Int) -> GTRecipe?): Boolean {
        var changed = false
        for (i in sampled.indices) {
            val current = live(i)
            if (sampled[i] !== current) {
                sampled[i] = current
                changed = true
            }
        }
        return changed
    }

    fun writeStatus(state: CompoundTag, paused: Boolean, working: Boolean, blocked: Boolean, batches: Int, progress: Int, duration: Int) {
        state.putString(
            STATUS,
            when {
                paused -> "paused"
                working -> "working"
                blocked -> "waiting"
                else -> "idle"
            }
        )
        state.putBoolean(ACTIVE, working || batches > 0)
        state.putBoolean(WORKING, working)
        state.putBoolean(WORKING_ENABLED, !paused)
        state.putBoolean(HAS_RECIPE, batches > 0)
        state.putInt(PROGRESS, if (batches == 1) progress else 0)
        state.putInt(MAX_PROGRESS, if (batches == 1) duration else 0)
    }

    fun writeUnits(state: CompoundTag, running: Int, capacity: Int, text: String) {
        state.putBoolean(MULTI_UNIT, true)
        state.putInt(RUNNING_UNITS, running)
        state.putInt(UNIT_CAPACITY, capacity)
        state.putString(UNIT_TEXT, text)
    }

    private data class RowKey(
        val items: Tag?,
        val fluids: Tag?,
        val tick: Boolean,
        val nonConsumed: Boolean,
        val chance: Int,
        val maxChance: Int,
        val tierChanceBoost: Int
    )

    class Rows(private val withRates: Boolean) {
        private val grouped = LinkedHashMap<RowKey, CompoundTag>()

        fun add(rows: ListTag, runningDuration: Int = 0) {
            for (i in rows.indices) {
                val row = rows.getCompound(i)
                val key = RowKey(
                    row.get(ITEMS),
                    row.get(FLUIDS),
                    row.getBoolean(TICK),
                    row.getBoolean(NON_CONSUMED),
                    row.getInt(CHANCE),
                    row.getInt(MAX_CHANCE),
                    row.getInt(TIER_CHANCE_BOOST)
                )

                val amount = row.getLong(AMOUNT)
                val maximum = if (row.contains(MAX_AMOUNT)) row.getLong(MAX_AMOUNT) else amount
                val previous = grouped[key]
                val total = previous ?: row.copy().also { grouped[key] = it }

                if (previous != null) {
                    val prior = total.getLong(AMOUNT)
                    if (total.contains(MAX_AMOUNT) || row.contains(MAX_AMOUNT)) {
                        val priorMax = if (total.contains(MAX_AMOUNT)) total.getLong(MAX_AMOUNT) else prior
                        total.putLong(MAX_AMOUNT, combine(priorMax, maximum, key.nonConsumed))
                    }
                    total.putLong(AMOUNT, combine(prior, amount, key.nonConsumed))
                }

                if (withRates && !key.nonConsumed && !(key.chance > 0 && key.chance < key.maxChance)) {
                    val priorRate = total.getDouble(RATE_PER_SEC)
                    val priorMax = if (total.contains(MAX_RATE_PER_SEC)) {
                        total.getDouble(MAX_RATE_PER_SEC)
                    } else {
                        priorRate
                    }

                    total.putDouble(RATE_PER_SEC, priorRate + rate(amount, key.tick, runningDuration))
                    if (total.getLong(MAX_AMOUNT) > total.getLong(AMOUNT)) {
                        total.putDouble(MAX_RATE_PER_SEC, priorMax + rate(maximum, key.tick, runningDuration))
                    } else {
                        total.remove(MAX_RATE_PER_SEC)
                    }
                }
            }
        }

        private fun combine(a: Long, b: Long, nonConsumed: Boolean): Long =
            if (nonConsumed) maxOf(a, b) else NumberUtils.saturatedAdd(a, b)

        private fun rate(amount: Long, tick: Boolean, runningDuration: Int): Double {
            if (runningDuration == 0) return 0.0

            val perSecond = amount.toDouble() * SharedConstants.TICKS_PER_SECOND
            return if (tick) perSecond else perSecond / runningDuration
        }

        fun entries(): ListTag = ListTag().apply { addAll(grouped.values) }
    }
}
