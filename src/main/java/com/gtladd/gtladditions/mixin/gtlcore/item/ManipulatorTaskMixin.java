package com.gtladd.gtladditions.mixin.gtlcore.item;

import org.gtlcore.gtlcore.common.item.manipulator.ManipulatorSettings;
import org.gtlcore.gtlcore.common.item.manipulator.ManipulatorSnapshot;
import org.gtlcore.gtlcore.common.item.manipulator.ManipulatorTask;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.gtladd.gtladditions.common.machine.trait.StructureModifyTrait;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = ManipulatorTask.class, remap = false)
public abstract class ManipulatorTaskMixin {

    @Shadow
    @Final
    public ManipulatorSettings settings;

    @Shadow
    @Final
    public List<ManipulatorSnapshot> template;

    @Shadow
    private long snapshotBytes;

    @Inject(method = "scan",
            at = @At(value = "INVOKE",
                     target = "Lorg/gtlcore/gtlcore/common/item/manipulator/ManipulatorSnapshot;capture(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/server/level/ServerPlayer;Lorg/gtlcore/gtlcore/common/item/manipulator/ManipulatorSettings;)Lorg/gtlcore/gtlcore/common/item/manipulator/ManipulatorSnapshot;",
                     ordinal = 0),
            require = 1)
    private void gtladditions$restoreMoveSource(ServerLevel level, ServerPlayer player, CallbackInfoReturnable<Boolean> cir,
                                                @Local(name = "pos") BlockPos pos) {
        if (settings.mode != ManipulatorSettings.Mode.MOVE) return;

        var structure = gtladditions$findStructure(level.getBlockEntity(pos));
        if (structure == null) return;

        // Only cells preceding the controller in Core's X/Y/Z order have already been read as air.
        BlockPos min = settings.min();
        BlockPos size = settings.size();
        structure.restore(cell -> {
            if (!settings.containsSource(cell)) return;

            BlockPos local = cell.subtract(min);
            int index = local.getX() + size.getX() * (local.getY() + size.getY() * local.getZ());
            if (index >= template.size()) return;

            var actual = ManipulatorSnapshot.capture(level, cell, player, settings);
            var previous = template.set(index, actual);
            snapshotBytes += actual.save().sizeInBytes() - previous.save().sizeInBytes();
        });
    }

    @Inject(method = "commit",
            at = @At(value = "INVOKE",
                     target = "Lorg/gtlcore/gtlcore/common/item/manipulator/ManipulatorSnapshot;capture(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/server/level/ServerPlayer;Lorg/gtlcore/gtlcore/common/item/manipulator/ManipulatorSettings;)Lorg/gtlcore/gtlcore/common/item/manipulator/ManipulatorSnapshot;",
                     ordinal = 1),
            require = 1)
    private void gtladditions$refreshMoveSource(CallbackInfoReturnable<Boolean> cir, @Local(name = "source") BlockEntity source) {
        // MOVE refreshes source NBT at commit. The controller may have re-formed while the task was paused.
        var structure = gtladditions$findStructure(source);
        if (structure != null) structure.restore();
    }

    @Unique
    private static StructureModifyTrait gtladditions$findStructure(BlockEntity source) {
        if (source instanceof IMachineBlockEntity holder &&
                holder.getMetaMachine() instanceof MultiblockControllerMachine controller) {
            for (var trait : controller.getTraits()) {
                if (trait instanceof StructureModifyTrait structure && structure.getHasRemovedStructure()) {
                    return structure;
                }
            }
        }
        return null;
    }
}
