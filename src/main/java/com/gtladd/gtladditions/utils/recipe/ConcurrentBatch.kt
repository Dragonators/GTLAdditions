package com.gtladd.gtladditions.utils.recipe

import com.gtladd.gtladditions.utils.Constants.LONG_MAX_DECIMAL
import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode

class ConcurrentBatch(val parallel: Long, val duration: Int, val eut: BigInteger) {

    companion object {

        /**
         * Calculates a wired concurrent batch bounded by remaining per-tick [machineMaxEUt]:
         *
         * - Free recipes (`recipeEUt == 0`) cap one full [machineParallel] cycle at [targetBatchDuration] after [durationMultiplier], then batch continuously within that window (down to 1 t when inputs are scarce).
         * - Powered recipes require `recipeEUt <= machineMaxEUt`, then continuously and losslessly convert [machineMaxEUt] into batch speed and parallel within [targetBatchDuration] (down to 1 t when inputs are scarce).
         * - Applies [durationMultiplier] to recipe EU with no total-EU cap.
         */
        fun calculateWired(
            maxInputParallel: Long,
            machineParallel: Long,
            recipeEUt: Long,
            recipeDuration: Double,
            durationMultiplier: BigDecimal,
            targetBatchDuration: Int,
            machineMaxEUt: Long
        ): ConcurrentBatch? {
            if (maxInputParallel <= 0 || machineParallel <= 0 || recipeEUt < 0) return null
            if (recipeEUt == 0L) {
                return calculateZeroEuBatch(maxInputParallel, machineParallel, recipeDuration, durationMultiplier, targetBatchDuration)
            }
            if (machineMaxEUt <= 0L || recipeEUt > machineMaxEUt) return null

            val recipeEu = BigDecimal.valueOf(recipeEUt).multiply(BigDecimal.valueOf(recipeDuration)).multiply(durationMultiplier)
            return calculatePoweredBatch(maxInputParallel, recipeEu, BigDecimal.valueOf(machineMaxEUt), null, targetBatchDuration)
        }

        /**
         * Calculates a wireless concurrent batch bounded by remaining network energy [wirelessTotalEu]:
         *
         * - Free recipes (`recipeEUt == 0`) cap one full [machineParallel] cycle at [targetBatchDuration] after [durationMultiplier], then batch continuously within that window (down to 1 t when inputs are scarce).
         * - Powered recipes compute the 1 t baseline power `parallelEUt` for [machineParallel] and use `max(parallelEUt, Long.MAX_VALUE)` as the lossless per-tick power ceiling (topping up to `Long.MAX_VALUE` via lossless 1toc when below it, or exceeding `Long.MAX_VALUE` without extra 1toc when above it).
         * - Batches continuously and losslessly within [targetBatchDuration] after [durationMultiplier], capped by [wirelessTotalEu].
         */
        fun calculateWireless(
            maxInputParallel: Long,
            machineParallel: Long,
            recipeEUt: Long,
            recipeDuration: Double,
            durationMultiplier: BigDecimal,
            targetBatchDuration: Int,
            wirelessTotalEu: BigInteger
        ): ConcurrentBatch? {
            if (maxInputParallel <= 0 || machineParallel <= 0 || recipeEUt < 0) return null
            if (recipeEUt == 0L) {
                return calculateZeroEuBatch(maxInputParallel, machineParallel, recipeDuration, durationMultiplier, targetBatchDuration)
            }
            if (wirelessTotalEu.signum() <= 0) return null

            val baseRecipeEu = BigDecimal.valueOf(recipeEUt).multiply(BigDecimal.valueOf(recipeDuration))
            val parallelEUt = baseRecipeEu.multiply(BigDecimal.valueOf(machineParallel)).setScale(0, RoundingMode.CEILING)
            val maxEUt = parallelEUt.max(LONG_MAX_DECIMAL)
            val recipeEu = baseRecipeEu.multiply(durationMultiplier)
            return calculatePoweredBatch(maxInputParallel, recipeEu, maxEUt, BigDecimal(wirelessTotalEu), targetBatchDuration)
        }

        private fun calculatePoweredBatch(
            maxInputParallel: Long,
            recipeEu: BigDecimal,
            maxEUt: BigDecimal,
            maxTotalEu: BigDecimal?,
            targetBatchDuration: Int
        ): ConcurrentBatch? {
            if (maxTotalEu != null && maxTotalEu < recipeEu) return null

            val targetBatchEu = maxEUt.multiply(BigDecimal.valueOf(targetBatchDuration.toLong()))
            val budgetEu = if (maxTotalEu != null) targetBatchEu.min(maxTotalEu) else targetBatchEu
            val maxBatchParallel = maxOf(1L, toClampedLong(budgetEu.divide(recipeEu, 0, RoundingMode.FLOOR)))
            val batchParallel = minOf(maxInputParallel, maxBatchParallel)

            val batchEu = recipeEu.multiply(BigDecimal.valueOf(batchParallel)).setScale(0, RoundingMode.CEILING)
            val batchDuration = ticksOf(batchEu.divide(maxEUt, 0, RoundingMode.CEILING), Int.MAX_VALUE)
            val batchEUt = batchEu.divide(BigDecimal.valueOf(batchDuration.toLong()), 0, RoundingMode.FLOOR).toBigInteger().max(BigInteger.ONE)
            return ConcurrentBatch(batchParallel, batchDuration, batchEUt)
        }

        private fun calculateZeroEuBatch(
            maxInputParallel: Long,
            machineParallel: Long,
            recipeDuration: Double,
            durationMultiplier: BigDecimal,
            targetBatchDuration: Int
        ): ConcurrentBatch {
            val scaledDuration = BigDecimal.valueOf(recipeDuration).multiply(durationMultiplier)
            val targetDuration = BigDecimal.valueOf(targetBatchDuration.toLong())
            // A full machineParallel cycle never outlasts the window, so slow free recipes keep the cross-recipe pace.
            val unitDuration = scaledDuration.min(targetDuration)

            val machineParallelDec = BigDecimal.valueOf(machineParallel)
            val maxWindowParallel = toClampedLong(machineParallelDec.multiply(targetDuration).divide(unitDuration, 0, RoundingMode.FLOOR))
            val batchParallel = minOf(maxInputParallel, maxWindowParallel)
            val batchDuration = ticksOf(
                BigDecimal.valueOf(batchParallel).multiply(unitDuration).divide(machineParallelDec, MathContext.DECIMAL128),
                targetBatchDuration
            )
            return ConcurrentBatch(batchParallel, batchDuration, BigInteger.ZERO)
        }

        private fun toClampedLong(value: BigDecimal): Long = when {
            value.signum() <= 0 -> 0L
            value >= LONG_MAX_DECIMAL -> Long.MAX_VALUE
            else -> value.toLong()
        }

        // Rounds up so a batch's duration never shrinks below its exact tick requirement.
        private fun ticksOf(exact: BigDecimal, max: Int): Int {
            val rounded = exact.setScale(0, RoundingMode.CEILING)
            return when {
                rounded.signum() <= 0 -> 1
                rounded >= BigDecimal.valueOf(max.toLong()) -> max
                else -> rounded.toInt()
            }
        }
    }
}
