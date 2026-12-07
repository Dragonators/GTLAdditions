package com.gtladd.gtladditions.mixin.gtlcore.integration;

import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import net.minecraft.nbt.CompoundTag;

import com.gtladd.gtladditions.api.machine.logic.concurrent.IConcurrentRecipeLogic;
import com.gtladd.gtladditions.common.machine.multiblock.controller.ExoticChemicalComplex;
import com.gtladd.gtladditions.integration.gtlcore.monitor.ConcurrentRecipeMonitor;
import com.gtladd.gtladditions.integration.gtlcore.monitor.ExoticChemicalMonitor;
import com.gtladd.gtladditions.integration.gtlcore.monitor.MultiUnitMonitor;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "org.gtlcore.gtlcore.integration.monitor.MachineMonitorData", remap = false)
public abstract class MachineMonitorDataMixin {

    @Shadow
    private MetaMachine targetMachine;
    @Shadow
    private GTRecipe recipe;
    @Shadow
    private CompoundTag contents;
    @Shadow
    private int contentVersion;

    @Shadow
    abstract void invalidate();

    /** Non-null only while tracking a multi-unit target; used to invalidate stale merged contents. */
    @Unique
    private GTRecipe[] gtladditions$sampledUnits;
    @Unique
    private long gtladditions$sampledRunningMask;

    @Inject(method = "sample",
            at = @At(value = "INVOKE",
                     target = "Lcom/gregtechceu/gtceu/api/machine/feature/IRecipeLogicMachine;getRecipeLogic()Lcom/gregtechceu/gtceu/api/machine/trait/RecipeLogic;",
                     ordinal = 0),
            cancellable = true,
            require = 1)
    private void gtladditions$sampleUnits(CallbackInfoReturnable<CompoundTag> cir,
                                          @Local(name = "machine") MetaMachine machine,
                                          @Local(name = "state") CompoundTag state) {
        if (machine instanceof ExoticChemicalComplex host) {
            var logic = host.getRecipeLogic();
            int mask = ExoticChemicalMonitor.writeState(state, logic);
            if (gtladditions$sampledUnits == null || targetMachine != host) gtladditions$sampledUnits = ExoticChemicalMonitor.sampledArray(logic);
            boolean batchesChanged = ExoticChemicalMonitor.syncBatches(logic, gtladditions$sampledUnits);

            if (targetMachine != host || batchesChanged || gtladditions$sampledRunningMask != mask) {
                contents = ExoticChemicalMonitor.contents(logic, state.getBoolean(MultiUnitMonitor.MULTI_UNIT), mask);
                gtladditions$rebuilt(host, mask);
            }
        } else {
            var concurrent = IConcurrentRecipeLogic.of(machine);
            if (concurrent == null) {
                if (gtladditions$sampledUnits != null) invalidate();
                return;
            }

            var engine = concurrent.getConcurrentEngine();
            long mask = ConcurrentRecipeMonitor.writeState(state, engine);
            boolean enteredConcurrent = gtladditions$sampledUnits == null;
            if (enteredConcurrent || targetMachine != machine) gtladditions$sampledUnits = ConcurrentRecipeMonitor.sampledArray();
            boolean processesChanged = ConcurrentRecipeMonitor.syncProcesses(engine, gtladditions$sampledUnits);

            if (enteredConcurrent || targetMachine != machine || processesChanged || gtladditions$sampledRunningMask != mask) {
                contents = ConcurrentRecipeMonitor.contents(engine, mask);
                gtladditions$rebuilt(machine, mask);
            }
        }

        state.putInt(MultiUnitMonitor.CONTENT_VERSION, contentVersion);
        cir.setReturnValue(state);
    }

    @Unique
    private void gtladditions$rebuilt(MetaMachine machine, long mask) {
        targetMachine = machine;
        recipe = null;
        gtladditions$sampledRunningMask = mask;
        contentVersion++;
    }

    @Inject(method = "status", at = @At("HEAD"), require = 1)
    private void gtladditions$releaseLostTarget(CallbackInfoReturnable<CompoundTag> cir) {
        // A live multi-unit target returns from sample above; any status call means its merged contents are stale.
        if (gtladditions$sampledUnits != null) invalidate();
    }

    @Inject(method = "invalidate", at = @At("TAIL"), require = 1)
    private void gtladditions$clearSampledUnits(CallbackInfo ci) {
        gtladditions$sampledUnits = null;
        gtladditions$sampledRunningMask = 0;
    }
}
