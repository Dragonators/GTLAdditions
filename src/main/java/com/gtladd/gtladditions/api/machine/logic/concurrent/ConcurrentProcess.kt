package com.gtladd.gtladditions.api.machine.logic.concurrent

import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.syncdata.GTRecipePayload
import net.minecraft.nbt.CompoundTag
import org.gtlcore.gtlcore.api.recipe.IGTRecipe
import java.math.BigInteger

/** [wirelessEut] is signed (negative draws, positive feeds) and null for wired or free processes. */
class ConcurrentProcess(
    val recipe: GTRecipe,
    val wiredEut: Long,
    val wirelessEut: BigInteger?
) {
    enum class State {
        WORKING,
        WAITING
    }

    var progress = 0
        internal set
    var state = State.WORKING
        internal set

    val duration: Int
        get() = recipe.duration

    val parallel: Long
        get() = IGTRecipe.of(recipe).realParallels

    internal fun save(): CompoundTag? {
        val encoded = GTRecipePayload().setPayload(recipe).serializeNBT() ?: return null
        return CompoundTag().apply {
            put("recipe", encoded)
            putInt("progress", progress)
            putLong("eut", wiredEut)
            wirelessEut?.let { putByteArray("wirelessEut", it.toByteArray()) }
        }
    }

    companion object {
        internal fun load(tag: CompoundTag): ConcurrentProcess? {
            val recipeTag = tag.get("recipe") ?: return null
            val recipe = GTRecipePayload().apply { deserializeNBT(recipeTag) }.getPayload() ?: return null
            val wirelessEut = if (tag.contains("wirelessEut")) BigInteger(tag.getByteArray("wirelessEut")) else null
            return ConcurrentProcess(recipe, tag.getLong("eut"), wirelessEut).also {
                it.progress = tag.getInt("progress")
            }
        }
    }
}
