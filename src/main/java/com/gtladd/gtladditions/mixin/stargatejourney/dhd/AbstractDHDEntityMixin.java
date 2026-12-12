package com.gtladd.gtladditions.mixin.stargatejourney.dhd;

import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.povstalec.sgjourney.common.block_entities.dhd.AbstractDHDEntity;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractDHDEntity.class)
public abstract class AbstractDHDEntityMixin {

    @Shadow(remap = false)
    @Final
    @Mutable
    protected static boolean REQUIRE_ENERGY;

    @Inject(method = "<clinit>", at = @At("TAIL"), remap = false)
    private static void gtladditions$disableDialingEnergy(CallbackInfo ci) {
        REQUIRE_ENERGY = false;
    }

    @Inject(method = "getCapability", at = @At("HEAD"), cancellable = true, remap = false)
    private <T> void gtladditions$hideEnergyCapability(Capability<T> capability, Direction side, CallbackInfoReturnable<LazyOptional<T>> cir) {
        if (capability == ForgeCapabilities.ENERGY) cir.setReturnValue(LazyOptional.empty());
    }

    @Inject(method = "outputEnergy", at = @At("HEAD"), cancellable = true, remap = false)
    private void gtladditions$disableEnergyTransfer(Direction outputDirection, CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "canReceiveZeroPointEnergy", at = @At("HEAD"), cancellable = true, remap = false)
    private void gtladditions$disableZeroPointEnergy(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(false);
    }
}
