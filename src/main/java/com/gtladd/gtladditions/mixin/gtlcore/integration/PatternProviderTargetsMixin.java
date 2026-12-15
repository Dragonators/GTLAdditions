package com.gtladd.gtladditions.mixin.gtlcore.integration;

import org.gtlcore.gtlcore.integration.ae2.pattern.PatternProviderTargets;

import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;

import com.gtladd.gtladditions.common.machine.multiblock.controller.ExoticChemicalComplex;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.Set;

@Mixin(value = PatternProviderTargets.class, remap = false)
public abstract class PatternProviderTargetsMixin {

    @ModifyExpressionValue(method = "detect",
                           at = @At(value = "INVOKE",
                                    target = "Lorg/gtlcore/gtlcore/integration/ae2/pattern/PatternQuickUploadService;getSupportedRecipeTypes(Ljava/lang/Iterable;)Ljava/util/Set;"),
                           require = 1)
    private static Set<GTRecipeType> gtladditions$portTypes(Set<GTRecipeType> types, @Local(name = "part") IMultiPart part,
                                                            @Local(name = "controllers") List<IMultiController> controllers) {
        for (var controller : controllers) {
            if (controller instanceof ExoticChemicalComplex complex) {
                var type = complex.getUnitRecipeType(part);
                if (type != null) types.add(type);
            }
        }
        return types;
    }
}
