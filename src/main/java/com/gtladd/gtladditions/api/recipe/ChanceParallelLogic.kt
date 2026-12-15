package com.gtladd.gtladditions.api.recipe

import com.gregtechceu.gtceu.api.GTValues
import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.chance.boost.ChanceBoostFunction
import com.gregtechceu.gtceu.api.recipe.content.Content
import com.gregtechceu.gtceu.api.recipe.content.ContentModifier
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient
import com.gregtechceu.gtceu.api.recipe.ingredient.SizedIngredient
import com.gregtechceu.gtceu.utils.FluidStackHashStrategy
import com.gregtechceu.gtceu.utils.IngredientEquality
import com.gregtechceu.gtceu.utils.ItemStackHashStrategy
import com.gtladd.gtladditions.mixin.gtlcore.recipe.InputMatchAccessor
import com.gtladd.gtladditions.utils.recipe.RecipeCalculationHelper
import com.hepdd.gtmthings.common.block.machine.trait.CatalystFluidStackHandler
import com.lowdragmc.lowdraglib.side.fluid.FluidStack
import it.unimi.dsi.fastutil.objects.*
import net.minecraft.world.item.crafting.Ingredient
import org.gtlcore.gtlcore.api.machine.multiblock.ParallelMachine
import org.gtlcore.gtlcore.api.machine.trait.IRecipeCapabilityMachine
import org.gtlcore.gtlcore.api.machine.trait.MEPatternRecipeHandlePart
import org.gtlcore.gtlcore.api.machine.trait.RecipeHandlePart
import org.gtlcore.gtlcore.api.recipe.IAdvancedContentModifier
import org.gtlcore.gtlcore.api.recipe.IGTRecipe
import org.gtlcore.gtlcore.api.recipe.chance.LongChanceLogic
import org.gtlcore.gtlcore.api.recipe.ingredient.LongIngredient
import org.gtlcore.gtlcore.utils.NumberUtils
import org.gtlcore.gtlcore.utils.datastructure.Int128
import java.util.function.Predicate

object ChanceParallelLogic {

    private class ContentAmountPair(
        val chance: Int,
        val maxChance: Int
    ) {
        var amount: Long = 0
            private set

        fun addTo(amount: Long) {
            this.amount += amount
        }
    }

    /** Keeps the unscaled ingredient as Core's chance-cache key and scales by rolled hits to avoid `base * parallel` overflow. */
    private class ParallelInput(
        base: Content,
        private val parallel: Long
    ) : Content(base.content, base.chance, base.maxChance, 0, base.slotName, base.uiName) {
        init {
            tierChanceBoost = base.tierChanceBoost
        }

        override fun copy(capability: RecipeCapability<*>, modifier: ContentModifier?): Content {
            val hits = (modifier as IAdvancedContentModifier).applyExact(parallel)
            return super.copy(capability, IAdvancedContentModifier.preciseMultiplier(hits))
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun <M> prepareAndConsume(
        machine: M,
        recipe: GTRecipe,
        limit: Long,
        beforeConsume: (GTRecipe) -> Boolean = { true }
    ): GTRecipe? where M : ParallelMachine, M : IRecipeLogicMachine {
        val live = machine.recipeLogic.chanceCaches
        val pending = Reference2ObjectArrayMap<RecipeCapability<*>, Object2IntMap<Any>>()
        for ((cap, inputs) in recipe.inputs) {
            if (!cap.doMatchInRecipe()) continue
            for (input in inputs) {
                if (input.chance == 0 || input.chance >= input.maxChance) continue

                val cache = pending.computeIfAbsent(cap) { cap.makeChanceCache() as Object2IntMap<Any> }
                val existing = live[cap]
                if (existing != null && existing.containsKey(input.content)) {
                    cache.put(input.content, existing.getInt(input.content))
                }
            }
        }

        val function = recipe.type.chanceFunction
        val baseTier = IGTRecipe.of(recipe).euTier
        val machineTier = machine.chanceTier
        val parallel = getMaxParallel(machine, recipe, limit, pending, function, baseTier, machineTier)
        if (parallel <= 0) return null
        val multiplied = RecipeCalculationHelper.multiplyPreservingBoost(recipe, parallel)

        val simulatedContents = Reference2ObjectOpenHashMap<RecipeCapability<*>, MutableList<Any>>()
        val consumeContents = Reference2ObjectOpenHashMap<RecipeCapability<*>, MutableList<Any>>()
        for ((cap, inputs) in recipe.inputs) {
            if (!cap.doMatchInRecipe() || inputs.isEmpty()) continue

            val simulated = ObjectArrayList<Any>(inputs.size)
            val consumed = ObjectArrayList<Any>(inputs.size)
            val scaled = multiplied.getInputContents(cap)
            for (i in inputs.indices) {
                val input = inputs[i]
                when {
                    input.chance == 0 -> simulated.add(input.content)
                    input.chance >= input.maxChance -> {
                        simulated.add(scaled[i].content)
                        consumed.add(scaled[i].content)
                    }
                    else -> {
                        val rolled = LongChanceLogic.OR.roll(
                            listOf(ParallelInput(input, parallel)),
                            function,
                            baseTier,
                            machineTier,
                            pending[cap],
                            parallel,
                            cap
                        )
                        if (rolled == null) {
                            // A free roll still requires one real recipe portion, never a catalyst substitute.
                            simulated.add(input.content)
                        } else {
                            for (hit in rolled) {
                                simulated.add(hit.content)
                                consumed.add(hit.content)
                            }
                        }
                    }
                }
            }

            simulatedContents[cap] = simulated
            if (consumed.isNotEmpty()) consumeContents[cap] = consumed
        }

        @Suppress("CAST_NEVER_SUCCEEDS")
        val match = InputMatchAccessor.create(machine, multiplied) as IChanceInputMatch
        if (!match.handleChanceInputs(multiplied, simulatedContents, true) ||
            !beforeConsume(multiplied) ||
            !match.handleChanceInputs(multiplied, consumeContents, false)
        ) {
            return null
        }

        for ((cap, updates) in pending) {
            val cache = live.computeIfAbsent(cap) { cap.makeChanceCache() } as Object2IntMap<Any>
            cache.putAll(updates)
        }
        return multiplied
    }

    private fun getMaxParallel(
        holder: ParallelMachine,
        recipe: GTRecipe,
        parallelAmount: Long,
        chanceCaches: Map<RecipeCapability<*>, Object2IntMap<*>>,
        boostFunction: ChanceBoostFunction,
        baseTier: Int,
        machineTier: Int
    ): Long {
        var parallel = parallelAmount
        for (cap in recipe.inputs.keys) {
            if (cap == ItemRecipeCapability.CAP) {
                parallel = minOf(
                    parallel,
                    getInputItemParallel(
                        holder,
                        recipe,
                        parallel,
                        chanceCaches[ItemRecipeCapability.CAP],
                        boostFunction,
                        baseTier,
                        machineTier
                    )
                )
                if (parallel == 0L) break
            } else if (cap == FluidRecipeCapability.CAP) {
                parallel = minOf(
                    parallel,
                    getInputFluidParallel(
                        holder,
                        recipe,
                        parallel,
                        chanceCaches[FluidRecipeCapability.CAP],
                        boostFunction,
                        baseTier,
                        machineTier
                    )
                )
                if (parallel == 0L) break
            }
        }
        return parallel
    }

    @Suppress("UNCHECKED_CAST")
    private fun getInputItemParallel(
        holder: ParallelMachine,
        recipe: GTRecipe,
        parallelAmount: Long,
        cache: Object2IntMap<*>?,
        boostFunction: ChanceBoostFunction,
        baseTier: Int,
        machineTier: Int
    ): Long {
        if (parallelAmount <= 1) return parallelAmount
        if (holder !is IRecipeCapabilityMachine) return 1
        if (holder.emptyRecipeHandlePart()) return 0

        val guaranteedMap = Object2LongOpenCustomHashMap(
            IngredientEquality.IngredientHashStrategy.INSTANCE
        )
        val chanceMap = Object2ReferenceOpenCustomHashMap<Ingredient, ContentAmountPair>(
            IngredientEquality.IngredientHashStrategy.INSTANCE
        )
        val confirmMEStock = holder.needConfirmMEStock()

        for (content in recipe.getInputContents(ItemRecipeCapability.CAP)) {
            if (content.chance <= 0) continue
            val ingredient = ItemRecipeCapability.CAP.of(content.content)
            val ingredientCount = when (ingredient) {
                is LongIngredient -> ingredient.actualAmount
                is SizedIngredient -> ingredient.amount.toLong()
                else -> 1L
            }

            if (content.chance >= content.maxChance) {
                guaranteedMap.addTo(ingredient, ingredientCount)
            } else {
                val boostedChance = boostFunction.getBoostedChance(content, baseTier, machineTier)
                if (boostedChance >= content.maxChance) {
                    guaranteedMap.addTo(ingredient, ingredientCount)
                } else {
                    chanceMap.computeIfAbsent(ingredient) {
                        ContentAmountPair(boostedChance, content.maxChance)
                    }.addTo(ingredientCount)
                }
            }
        }

        if (guaranteedMap.isEmpty() && chanceMap.isEmpty()) return parallelAmount

        val ingredientStacks = Object2LongOpenCustomHashMap(
            ItemStackHashStrategy.comparingAllButCount()
        )

        when (val handle = holder.getActiveRecipeHandle(recipe)) {
            is MEPatternRecipeHandlePart -> {
                for (entry in Object2LongMaps.fastIterable(handle.getMEContent(ItemRecipeCapability.CAP, recipe))) {
                    ingredientStacks.mergeLong(entry.key, entry.longValue, NumberUtils::saturatedAdd)
                }
            }

            is RecipeHandlePart -> {
                for (entry in Object2LongMaps.fastIterable(handle.getSelfContent(ItemRecipeCapability.CAP, confirmMEStock))) {
                    ingredientStacks.mergeLong(entry.key, entry.longValue, NumberUtils::saturatedAdd)
                }
            }

            else -> {
                val sharedRecipeHandlePart = holder.sharedRecipeHandlePart
                if (sharedRecipeHandlePart != null) {
                    for (entry in Object2LongMaps.fastIterable(
                        sharedRecipeHandlePart.getSelfContent(ItemRecipeCapability.CAP, confirmMEStock)
                    )) {
                        ingredientStacks.mergeLong(entry.key, entry.longValue, NumberUtils::saturatedAdd)
                    }
                }
            }
        }

        return calculateWithChance(
            parallelAmount,
            guaranteedMap,
            chanceMap,
            ingredientStacks,
            cache as? Object2IntMap<Ingredient>
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun getInputFluidParallel(
        holder: ParallelMachine,
        recipe: GTRecipe,
        parallelAmount: Long,
        cache: Object2IntMap<*>?,
        boostFunction: ChanceBoostFunction,
        baseTier: Int,
        machineTier: Int
    ): Long {
        if (parallelAmount <= 1) return parallelAmount
        if (holder !is IRecipeCapabilityMachine) return 1
        if (holder.emptyRecipeHandlePart()) return 0

        val guaranteedFluidMap = Object2LongOpenHashMap<FluidIngredient>()
        val chanceFluidMap = Object2ReferenceOpenHashMap<FluidIngredient, ContentAmountPair>()
        val confirmMEStock = holder.needConfirmMEStock()

        for (content in recipe.getInputContents(FluidRecipeCapability.CAP)) {
            if (content.chance <= 0) continue
            val fluidInput = FluidRecipeCapability.CAP.of(content.content)

            if (content.chance >= content.maxChance) {
                guaranteedFluidMap.addTo(fluidInput, fluidInput.amount)
            } else {
                val boostedChance = boostFunction.getBoostedChance(content, baseTier, machineTier)
                if (boostedChance >= content.maxChance) {
                    guaranteedFluidMap.addTo(fluidInput, fluidInput.amount)
                } else {
                    chanceFluidMap.computeIfAbsent(fluidInput) {
                        ContentAmountPair(boostedChance, content.maxChance)
                    }.addTo(fluidInput.amount)
                }
            }
        }

        if (guaranteedFluidMap.isEmpty() && chanceFluidMap.isEmpty()) return parallelAmount

        val ingredientStacks = Object2LongOpenCustomHashMap(FluidStackHashStrategy.comparingAllButAmount())

        when (val handle = holder.getActiveRecipeHandle(recipe)) {
            is MEPatternRecipeHandlePart -> {
                for (entry in Object2LongMaps.fastIterable(handle.getMEContent(FluidRecipeCapability.CAP, recipe))) {
                    ingredientStacks.mergeLong(entry.key, entry.longValue, NumberUtils::saturatedAdd)
                }
            }

            is RecipeHandlePart -> {
                val content = if (holder.isDistinct) {
                    handle.getSelfContent(FluidRecipeCapability.CAP, confirmMEStock)
                } else {
                    handle.getContentWithShared(FluidRecipeCapability.CAP, confirmMEStock)
                }
                for (entry in Object2LongMaps.fastIterable(content)) {
                    ingredientStacks.mergeLong(entry.key, entry.longValue, NumberUtils::saturatedAdd)
                }
            }

            else -> {
                val sharedRecipeHandlePart = holder.sharedRecipeHandlePart
                if (sharedRecipeHandlePart != null) {
                    for (handler in sharedRecipeHandlePart.getCapability(FluidRecipeCapability.CAP)) {
                        if (handler is CatalystFluidStackHandler) continue
                        for (obj in handler.contents) {
                            if (obj is FluidStack) {
                                ingredientStacks.mergeLong(obj, obj.amount, NumberUtils::saturatedAdd)
                            }
                        }
                    }
                }
            }
        }

        return calculateWithChance(
            parallelAmount,
            guaranteedFluidMap,
            chanceFluidMap,
            ingredientStacks,
            cache as? Object2IntMap<FluidIngredient>
        )
    }

    private fun <I, S> calculateWithChance(
        parallelLimit: Long,
        guaranteedMap: Object2LongMap<I>,
        chanceMap: Object2ReferenceMap<I, ContentAmountPair>,
        ingredientStacks: Object2LongMap<S>,
        cache: Object2IntMap<I>?
    ): Long where I : Predicate<S> {
        if (ingredientStacks.isEmpty()) return 0

        var parallel = parallelLimit

        // First, calculate parallel limit for guaranteed inputs (traditional method)
        for (entry in Object2LongMaps.fastIterable(guaranteedMap)) {
            val needed = entry.longValue
            val available = findAvailable(entry.key, ingredientStacks)
            if (available < needed) return 0

            parallel = minOf(parallel, available / needed)
        }

        // For chanced inputs, calculate maximum parallel based on roll simulation
        for ((ingredient, chanceNeeded) in Object2ReferenceMaps.fastIterable(chanceMap)) {
            val available = findAvailable(ingredient, ingredientStacks)
            if (available < chanceNeeded.amount) return 0

            // Get or generate cached chance value
            val cached = getGuaranteedCachedChanceValue(ingredient, chanceNeeded.maxChance, cache)

            // parallel <= ((maxOutputs + 1) * maxChance - 1 - cached) / chance
            // This ensures: floor((parallel * chance + cached) / maxChance) <= maxOutputs
            val maxOutputs = available / chanceNeeded.amount
            var maxParallelForThis = (
                Int128(maxOutputs).add(1L)
                    .multiply(Int128(chanceNeeded.maxChance.toLong()))
                    .subtract(Int128((1 + cached).toLong()))
                    .divide(chanceNeeded.chance.toLong()) as Number
                ).toLong()

            // Ensure non-negative
            if (maxParallelForThis < 0) maxParallelForThis = 0

            parallel = minOf(parallel, maxParallelForThis)
        }

        return parallel
    }

    private fun <I, S> findAvailable(
        ingredient: I,
        stacks: Object2LongMap<S>
    ): Long where I : Predicate<S> {
        val it = Object2LongMaps.fastIterator(stacks)
        while (it.hasNext()) {
            val input = it.next()
            if (ingredient.test(input.key)) {
                val value = input.longValue
                it.remove()
                return value
            }
        }
        return 0
    }

    private fun <I> getGuaranteedCachedChanceValue(
        content: I,
        maxChance: Int,
        cache: Object2IntMap<I>?
    ): Int {
        if (cache == null) {
            return GTValues.RNG.nextInt(maxChance)
        }

        return if (cache.containsKey(content)) {
            cache.getInt(content)
        } else {
            // Generate random and save to cache for consistency
            val randomValue = GTValues.RNG.nextInt(maxChance)
            cache.put(content, randomValue)
            randomValue
        }
    }
}
