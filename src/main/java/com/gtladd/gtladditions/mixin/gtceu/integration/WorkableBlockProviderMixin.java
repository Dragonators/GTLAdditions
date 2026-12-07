package com.gtladd.gtladditions.mixin.gtceu.integration;

import com.gregtechceu.gtceu.api.capability.IWorkable;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.integration.jade.provider.WorkableBlockProvider;

import com.gtladd.gtladditions.api.machine.logic.concurrent.IConcurrentRecipeLogic;
import com.gtladd.gtladditions.common.machine.multiblock.controller.ExoticChemicalComplex;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WorkableBlockProvider.class)
public abstract class WorkableBlockProviderMixin {

    @ModifyReturnValue(method = "getCapability(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Lcom/gregtechceu/gtceu/api/capability/IWorkable;",
                       at = @At("RETURN"),
                       remap = false,
                       require = 1)
    private IWorkable gtladditions$hideMultiUnitProgress(IWorkable workable) {
        if (workable instanceof ExoticChemicalComplex) return null;
        if (workable instanceof MetaMachine machine && IConcurrentRecipeLogic.of(machine) != null) return null;
        return workable;
    }
}
