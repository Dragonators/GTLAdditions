package com.gtladd.gtladditions.mixin.gtlcore.client;

import org.gtlcore.gtlcore.api.utils.PowerUtils;
import org.gtlcore.gtlcore.client.monitor.MachineMonitorView;

import com.gregtechceu.gtceu.api.GTValues;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import com.gtladd.gtladditions.integration.gtlcore.monitor.ExoticChemicalMonitor;
import com.gtladd.gtladditions.integration.gtlcore.monitor.MultiUnitMonitor;
import com.gtladd.gtladditions.integration.gtlcore.monitor.WirelessMonitorPower;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MachineMonitorView.class, remap = false)
public abstract class MachineMonitorViewMixin {

    @ModifyArg(method = "draw(Lorg/gtlcore/gtlcore/client/monitor/MachineMonitorView$Canvas;Lorg/gtlcore/gtlcore/client/monitor/MachineMonitorClient$Display;II)V",
               at = @At(value = "INVOKE",
                        target = "Lorg/gtlcore/gtlcore/client/monitor/MachineMonitorView$Canvas;right(Lnet/minecraft/network/chat/Component;FFII)V"),
               slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=type"),
                              to = @At(value = "CONSTANT", args = "stringValue=progress")),
               index = 0,
               require = 1,
               allow = 1)
    private static Component gtladditions$recipeMode(Component type, @Local(name = "state") CompoundTag state) {
        if (!state.contains(ExoticChemicalMonitor.EXOTIC_RECIPE_MODE)) return type;

        return ExoticChemicalMonitor.modeName(state.getByte(ExoticChemicalMonitor.EXOTIC_RECIPE_MODE));
    }

    @ModifyArg(method = "draw(Lorg/gtlcore/gtlcore/client/monitor/MachineMonitorView$Canvas;Lorg/gtlcore/gtlcore/client/monitor/MachineMonitorClient$Display;II)V",
               at = @At(value = "INVOKE",
                        target = "Lorg/gtlcore/gtlcore/client/monitor/MachineMonitorView$Canvas;right(Lnet/minecraft/network/chat/Component;FFII)V"),
               slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=progress")),
               index = 0,
               require = 1,
               allow = 1)
    private static Component gtladditions$unitFraction(Component percent, @Local(name = "state") CompoundTag state) {
        if (!state.getBoolean(MultiUnitMonitor.MULTI_UNIT)) return percent;

        return Component.literal(
                state.getInt(MultiUnitMonitor.RUNNING_UNITS) +
                        "/" +
                        state.getInt(MultiUnitMonitor.UNIT_CAPACITY));
    }

    @ModifyVariable(method = "draw(Lorg/gtlcore/gtlcore/client/monitor/MachineMonitorView$Canvas;Lorg/gtlcore/gtlcore/client/monitor/MachineMonitorClient$Display;II)V",
                    at = @At("STORE"),
                    name = "time",
                    require = 1,
                    allow = 1)
    private static Component gtladditions$runningUnits(Component time, @Local(name = "state") CompoundTag state) {
        if (!state.getBoolean(MultiUnitMonitor.MULTI_UNIT)) return time;

        return Component.translatable(
                state.getString(MultiUnitMonitor.UNIT_TEXT),
                state.getInt(MultiUnitMonitor.RUNNING_UNITS),
                state.getInt(MultiUnitMonitor.UNIT_CAPACITY));
    }

    @ModifyVariable(method = "draw(Lorg/gtlcore/gtlcore/client/monitor/MachineMonitorView$Canvas;Lorg/gtlcore/gtlcore/client/monitor/MachineMonitorClient$Display;II)V",
                    at = @At("STORE"),
                    name = "ratio",
                    require = 1,
                    allow = 1)
    private static double gtladditions$runningShare(double ratio, @Local(name = "state") CompoundTag state) {
        if (!state.getBoolean(MultiUnitMonitor.MULTI_UNIT)) return ratio;

        // Capacity is never 0: the complex always counts its Synthesis Nexus, concurrent mode its process cap.
        return (double) state.getInt(MultiUnitMonitor.RUNNING_UNITS) /
                state.getInt(MultiUnitMonitor.UNIT_CAPACITY);
    }

    @Inject(method = "energy", at = @At("HEAD"), cancellable = true, require = 1)
    private static void gtladditions$wirelessPower(CompoundTag state, boolean compact, CallbackInfoReturnable<Component> cir) {
        Component power = WirelessMonitorPower.energy(state, compact);
        if (power != null) cir.setReturnValue(power);
    }

    @ModifyVariable(method = "energy", at = @At("STORE"), name = "amps", require = 1, allow = 1)
    private static MutableComponent gtladditions$wiredAmps(MutableComponent amps, @Local(name = "eut") long eut) {
        return eut > GTValues.V[GTValues.MAX] ? PowerUtils.ampsText(eut) : amps;
    }

    @ModifyVariable(method = "draw(Lorg/gtlcore/gtlcore/client/monitor/MachineMonitorView$Canvas;Lorg/gtlcore/gtlcore/client/monitor/MachineMonitorClient$Display;II)V",
                    at = @At("LOAD"),
                    name = "hasRecipe",
                    slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=energy"),
                                   to = @At(value = "CONSTANT", args = "stringValue=inputs")),
                    require = 1,
                    allow = 1)
    private static boolean gtladditions$showPower(boolean hasRecipe, @Local(name = "state") CompoundTag state) {
        return hasRecipe || WirelessMonitorPower.hasNonZeroWirelessTickInputs(state);
    }
}
