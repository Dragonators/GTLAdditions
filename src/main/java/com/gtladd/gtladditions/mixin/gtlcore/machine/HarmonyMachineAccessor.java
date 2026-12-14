package com.gtladd.gtladditions.mixin.gtlcore.machine;

import org.gtlcore.gtlcore.common.machine.multiblock.electric.HarmonyMachine;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.UUID;

@Mixin(HarmonyMachine.class)
public interface HarmonyMachineAccessor {

    @Accessor(value = "oc", remap = false)
    int getOc();

    @Accessor(value = "oc", remap = false)
    void setOc(int oc);

    @Accessor(value = "hydrogen", remap = false)
    long getHydrogen();

    @Accessor(value = "hydrogen", remap = false)
    void setHydrogen(long hydrogen);

    @Accessor(value = "helium", remap = false)
    long getHelium();

    @Accessor(value = "helium", remap = false)
    void setHelium(long helium);

    @Accessor(value = "userid", remap = false)
    @Nullable
    UUID getUserid();

    @Invoker(value = "getStartupEnergy", remap = false)
    long invokeGetStartupEnergy();
}
