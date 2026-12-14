package com.gtladd.gtladditions.mixin.gtlcore.recipe;

import org.gtlcore.gtlcore.api.recipe.RecipeRunnerHelper;

import com.gregtechceu.gtceu.api.capability.recipe.IRecipeCapabilityHolder;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = RecipeRunnerHelper.class, remap = false)
public abstract class RecipeRunnerHelperMixin {

    // Preserve chance == 0 inputs (molds/circuits/catalysts) during pre-check so handler selection stays valid,
    // while avoiding ME internal slot cache writes for parallel-scaled temporary recipes.
    @Inject(method = "matchConsumedRecipeInput",
            at = @At("HEAD"),
            cancellable = true,
            require = 1)
    private static void gtladditions$matchCompleteRecipeInput(IRecipeCapabilityHolder holder, GTRecipe recipe,
                                                              CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(RecipeRunnerHelper.matchRecipeInputNoMEInnerCache(holder, recipe));
    }
}
