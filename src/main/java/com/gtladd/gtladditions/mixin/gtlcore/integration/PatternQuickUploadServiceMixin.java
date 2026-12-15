package com.gtladd.gtladditions.mixin.gtlcore.integration;

import org.gtlcore.gtlcore.integration.ae2.pattern.PatternQuickUploadService;

import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;

import com.gtladd.gtladditions.api.machine.logic.GTLAddMultipleTypeRecipesLogic;
import com.gtladd.gtladditions.api.machine.logic.GTLAddMultipleTypeWirelessRecipesLogic;
import com.gtladd.gtladditions.common.machine.multiblock.controller.ExoticChemicalComplex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Mixin(value = PatternQuickUploadService.class, remap = false)
public abstract class PatternQuickUploadServiceMixin {

    @Shadow
    private static void addRecipeTypes(Set<GTRecipeType> target, GTRecipeType[] recipeTypes) {
        throw new AssertionError();
    }

    @Inject(method = "addRuntimeRecipeTypes", at = @At("HEAD"), cancellable = true, require = 1)
    private static void gtladditions$activeTypes(Set<GTRecipeType> recipeTypes, IMultiController controller,
                                                 CallbackInfoReturnable<Boolean> cir) {
        if (controller instanceof ExoticChemicalComplex) {
            // Only the assembly and provider call sites know which physical port is connected.
            cir.setReturnValue(true);
        } else if (controller.self() instanceof IRecipeLogicMachine machine) {
            var logic = machine.getRecipeLogic();
            if (logic instanceof GTLAddMultipleTypeRecipesLogic || logic instanceof GTLAddMultipleTypeWirelessRecipesLogic) {
                addRecipeTypes(recipeTypes, machine.getRecipeTypes());
                cir.setReturnValue(true);
            }
        }
    }
}
