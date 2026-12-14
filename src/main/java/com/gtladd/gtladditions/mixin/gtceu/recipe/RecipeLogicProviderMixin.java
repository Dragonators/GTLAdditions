package com.gtladd.gtladditions.mixin.gtceu.recipe;

import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.integration.jade.provider.RecipeLogicProvider;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.gtladd.gtladditions.api.recipe.IWirelessGTRecipe;
import com.gtladd.gtladditions.common.machine.multiblock.controller.bs.BiosphereIIIController;
import com.gtladd.gtladditions.integration.gtlcore.monitor.WirelessMonitorPower;
import com.gtladd.gtladditions.integration.jade.provider.ConcurrentRecipeProvider;
import com.gtladd.gtladditions.utils.jade.MultiUnitJade;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

import java.math.BigInteger;

@Mixin(value = RecipeLogicProvider.class, priority = 1500, remap = false)
public abstract class RecipeLogicProviderMixin {

    @Inject(method = "write(Lnet/minecraft/nbt/CompoundTag;Lcom/gregtechceu/gtceu/api/machine/trait/RecipeLogic;)V",
            at = @At("HEAD"),
            require = 1)
    protected void write(CompoundTag data, RecipeLogic capability, CallbackInfo ci) {
        if (capability.machine instanceof BiosphereIIIController controller) {
            var average = controller.getAverageEnergyConsumption();
            if (average.signum() > 0) data.putByteArray(WirelessMonitorPower.TAG, average.negate().toByteArray());
        } else if (capability.getDuration() > 0 && !capability.isIdle() && capability.getLastRecipe() instanceof IWirelessGTRecipe recipe) {
            var bigIntInput = recipe.getWirelessEuTickInputs();
            if (bigIntInput != null && bigIntInput.signum() != 0) {
                data.putByteArray(WirelessMonitorPower.TAG, bigIntInput.toByteArray());
            }
        }
    }

    @Inject(method = "addTooltip(Lnet/minecraft/nbt/CompoundTag;Lsnownee/jade/api/ITooltip;Lnet/minecraft/world/entity/player/Player;Lsnownee/jade/api/BlockAccessor;Lnet/minecraft/world/level/block/entity/BlockEntity;Lsnownee/jade/api/config/IPluginConfig;)V",
            at = @At(value = "INVOKE",
                     target = "Lnet/minecraft/nbt/CompoundTag;getString(Ljava/lang/String;)Ljava/lang/String;",
                     remap = true),
            slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=work_reason"),
                           to = @At(value = "CONSTANT", args = "stringValue=reason")),
            require = 1,
            allow = 1)
    private void gtladditions$addEnergyTooltip(CompoundTag capData, ITooltip tooltip, Player player,
                                               BlockAccessor block, BlockEntity blockEntity, IPluginConfig config,
                                               CallbackInfo ci) {
        if (ConcurrentRecipeProvider.addEnergyLine(tooltip, block)) return;
        // BiosphereIIIController writes WirelessMonitorPower for MachineMonitorData; BiosphereIIIEnergyProvider draws
        // its Jade line.
        if (blockEntity instanceof MetaMachineBlockEntity mbe && mbe.getMetaMachine() instanceof BiosphereIIIController) return;
        if (capData.getCompound("Recipe").getLong("EUt") == 0L && capData.contains(WirelessMonitorPower.TAG, Tag.TAG_BYTE_ARRAY)) {
            MultiUnitJade.addEnergyLine(tooltip, new BigInteger(capData.getByteArray(WirelessMonitorPower.TAG)).negate());
        }
    }
}
