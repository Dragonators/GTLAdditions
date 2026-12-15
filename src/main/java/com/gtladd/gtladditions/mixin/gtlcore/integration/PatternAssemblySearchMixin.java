package com.gtladd.gtladditions.mixin.gtlcore.integration;

import org.gtlcore.gtlcore.common.machine.multiblock.part.ae.MEPatternBufferPartMachine;
import org.gtlcore.gtlcore.common.machine.multiblock.part.ae.MEPatternBufferProxyPartMachine;

import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;

import com.gtladd.gtladditions.common.machine.multiblock.controller.ExoticChemicalComplex;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;

@Mixin(targets = "org.gtlcore.gtlcore.integration.ae2.pattern.PatternQuickUploadService$AssemblySearch", remap = false)
public abstract class PatternAssemblySearchMixin {

    @ModifyExpressionValue(method = "match",
                           at = @At(value = "INVOKE",
                                    target = "Lorg/gtlcore/gtlcore/integration/ae2/pattern/PatternQuickUploadService;getSupportedRecipeTypes(Ljava/lang/Iterable;)Ljava/util/Set;"),
                           require = 1)
    private Set<GTRecipeType> gtladditions$unitTypes(Set<GTRecipeType> types, @Local(name = "controller") IMultiController controller,
                                                     @Local(name = "buffer") MEPatternBufferPartMachine buffer) {
        if (controller instanceof ExoticChemicalComplex complex) {
            // Core groups mirrors by their buffer. A unit owns the physical port, including a mirror.
            for (var part : complex.getParts()) {
                if (part == buffer || (part instanceof MEPatternBufferProxyPartMachine proxy &&
                        proxy.getLevel() == buffer.getLevel() && buffer.getPos().equals(proxy.getBufferPos()))) {
                    var type = complex.getUnitRecipeType(part);
                    if (type != null) types.add(type);
                }
            }
        }
        return types;
    }
}
