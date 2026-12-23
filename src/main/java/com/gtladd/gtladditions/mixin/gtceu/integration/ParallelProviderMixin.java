package com.gtladd.gtladditions.mixin.gtceu.integration;

import com.gregtechceu.gtceu.integration.jade.provider.ParallelProvider;

import net.minecraft.nbt.CompoundTag;

import com.gtladd.gtladditions.integration.jade.provider.JadeParallelHelper;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** GTLCore assumes 64 threads and cancels the tooltip after its own line, so both methods are wrapped as a whole. */
@Mixin(value = ParallelProvider.class, remap = false)
public abstract class ParallelProviderMixin {

    @WrapMethod(method = "appendServerData(Lnet/minecraft/nbt/CompoundTag;Lsnownee/jade/api/BlockAccessor;)V")
    private void gtladditions$appendParallel(CompoundTag compoundTag, BlockAccessor blockAccessor, Operation<Void> original) {
        if (!JadeParallelHelper.appendServerData(compoundTag, blockAccessor)) original.call(compoundTag, blockAccessor);
    }

    @WrapMethod(method = "appendTooltip(Lsnownee/jade/api/ITooltip;Lsnownee/jade/api/BlockAccessor;Lsnownee/jade/api/config/IPluginConfig;)V")
    private void gtladditions$appendParallelTooltip(ITooltip iTooltip, BlockAccessor blockAccessor, IPluginConfig iPluginConfig, Operation<Void> original) {
        if (!JadeParallelHelper.appendTooltip(iTooltip, blockAccessor)) original.call(iTooltip, blockAccessor, iPluginConfig);
    }
}
