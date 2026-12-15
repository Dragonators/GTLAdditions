package com.gtladd.gtladditions.mixin.gtlcore.recipe;

import org.gtlcore.gtlcore.api.recipe.RecipeRunner;

import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = RecipeRunner.InputMatch.class, remap = false)
public interface InputMatchAccessor {

    @Invoker("<init>")
    static RecipeRunner.InputMatch create(IRecipeLogicMachine holder, GTRecipe recipe) {
        throw new AssertionError();
    }
}
