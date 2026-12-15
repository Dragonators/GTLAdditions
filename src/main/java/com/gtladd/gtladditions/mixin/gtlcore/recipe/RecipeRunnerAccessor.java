package com.gtladd.gtladditions.mixin.gtlcore.recipe;

import org.gtlcore.gtlcore.api.recipe.RecipeCacheStrategy;
import org.gtlcore.gtlcore.api.recipe.RecipeRunner;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.IRecipeCapabilityHolder;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.List;

@Mixin(value = RecipeRunner.class, remap = false)
public interface RecipeRunnerAccessor {

    @Invoker("handleContentsInternal")
    static boolean invokeHandleContentsInternal(IO io, GTRecipe recipe, IRecipeCapabilityHolder holder,
                                                Reference2ObjectOpenHashMap<RecipeCapability<?>, List<Object>> contents,
                                                boolean simulate, RecipeCacheStrategy strategy, RecipeRunner.InputMatch match) {
        throw new AssertionError();
    }
}
