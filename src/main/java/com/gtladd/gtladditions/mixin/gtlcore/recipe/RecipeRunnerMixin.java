package com.gtladd.gtladditions.mixin.gtlcore.recipe;

import org.gtlcore.gtlcore.api.machine.trait.IRecipeCapabilityMachine;
import org.gtlcore.gtlcore.api.machine.trait.IRecipeHandlePart;
import org.gtlcore.gtlcore.api.machine.trait.MEPatternRecipeHandlePart;
import org.gtlcore.gtlcore.api.recipe.RecipeCacheStrategy;
import org.gtlcore.gtlcore.api.recipe.RecipeRunner;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import com.gtladd.gtladditions.utils.recipe.SuperPatternPriorityIterator;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Iterator;
import java.util.List;

@Mixin(value = RecipeRunner.class, remap = false)
public abstract class RecipeRunnerMixin {

    @ModifyExpressionValue(method = { "handleInputDistinct", "handleInputNotDistinct" },
                           at = @At(value = "INVOKE",
                                    target = "Lorg/gtlcore/gtlcore/api/machine/trait/IRecipeCapabilityMachine;getAllCachedRecipeHandlesIter(Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;)Ljava/util/Iterator;"),
                           require = 2)
    private static Iterator<IRecipeHandlePart> gtladditions$prioritizeSuperPatterns(Iterator<IRecipeHandlePart> cached,
                                                                                    IRecipeCapabilityMachine machine, GTRecipe recipe,
                                                                                    Reference2ObjectOpenHashMap<RecipeCapability<?>, List<Object>> recipeContent,
                                                                                    boolean simulated, RecipeCacheStrategy strategy) {
        if (!simulated || !strategy.cacheToHandlePartMap) return cached;

        var patterns = machine.getMEPatternRecipeHandleParts();
        if (patterns.isEmpty() || !gtladditions$onlyPatternInputs(recipeContent)) return cached;

        for (int i = 0; i < patterns.size(); i++) {
            var part = patterns.get(i);
            if (!SuperPatternPriorityIterator.isSuperPattern(part)) continue;

            if (patterns.size() == 1 && cached.hasNext() && machine.getActiveRecipeHandle(recipe) == part) {
                return cached;
            }
            return new SuperPatternPriorityIterator(patterns, i, cached);
        }
        return cached;
    }

    @ModifyExpressionValue(method = { "handleInputDistinct", "handleInputNotDistinct" },
                           at = @At(value = "INVOKE",
                                    target = "Lit/unimi/dsi/fastutil/objects/ReferenceSet;contains(Ljava/lang/Object;)Z",
                                    ordinal = 0),
                           require = 2)
    private static boolean gtladditions$alreadyTried(boolean cached, IRecipeCapabilityMachine machine, GTRecipe recipe,
                                                     Reference2ObjectOpenHashMap<RecipeCapability<?>, List<Object>> recipeContent,
                                                     boolean simulated, RecipeCacheStrategy strategy,
                                                     @Local(name = "part") MEPatternRecipeHandlePart part) {
        return cached || (simulated && strategy.cacheToHandlePartMap &&
                SuperPatternPriorityIterator.isSuperPattern(part) && gtladditions$onlyPatternInputs(recipeContent));
    }

    @Unique
    private static boolean gtladditions$onlyPatternInputs(Reference2ObjectOpenHashMap<RecipeCapability<?>, List<Object>> contents) {
        return switch (contents.size()) {
            case 0 -> true;
            case 1 -> contents.containsKey(ItemRecipeCapability.CAP) ||
                    contents.containsKey(FluidRecipeCapability.CAP);
            case 2 -> contents.containsKey(ItemRecipeCapability.CAP) &&
                    contents.containsKey(FluidRecipeCapability.CAP);
            default -> false;
        };
    }
}
