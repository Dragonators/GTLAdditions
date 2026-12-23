package com.gtladd.gtladditions.mixin.gtceu.api.machine;

import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;

import com.gtladd.gtladditions.api.machine.logic.concurrent.IConcurrentRecipeLogic;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = WorkableMultiblockMachine.class, priority = 1500, remap = false)
public abstract class WorkableMultiblockMachineMixin {

    @Shadow
    @Final
    public RecipeLogic recipeLogic;

    @Dynamic("Added by GTLCore WorkableMultiblockMachineMixin")
    @ModifyReturnValue(method = "getActualParallel()J", at = @At("RETURN"), require = 1)
    private long gtladditions$getActualParallel(long original) {
        if (this.recipeLogic instanceof IConcurrentRecipeLogic concurrent) {
            var engine = concurrent.getConcurrentEngine();
            if (engine.isActive()) return engine.actualParallel().longValue();
        }
        return original;
    }
}
