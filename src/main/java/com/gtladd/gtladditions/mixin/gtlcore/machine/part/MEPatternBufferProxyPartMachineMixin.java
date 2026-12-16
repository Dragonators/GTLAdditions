package com.gtladd.gtladditions.mixin.gtlcore.machine.part;

import org.gtlcore.gtlcore.common.machine.multiblock.part.ae.MEPatternBufferPartMachineBase;
import org.gtlcore.gtlcore.common.machine.multiblock.part.ae.MEPatternBufferProxyPartMachine;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

import com.gtladd.gtladditions.api.machine.gui.PatternBufferProxyUIFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MEPatternBufferProxyPartMachine.class, remap = false)
public abstract class MEPatternBufferProxyPartMachineMixin extends MultiblockPartMachine {

    @Shadow
    private BlockPos bufferPos;

    @Shadow
    public abstract MEPatternBufferPartMachineBase getBuffer();

    protected MEPatternBufferProxyPartMachineMixin(IMachineBlockEntity holder) {
        super(holder);
    }

    @Override
    public InteractionResult tryToOpenUI(Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.level().isClientSide) return bufferPos != null ? InteractionResult.SUCCESS : InteractionResult.PASS;

        MEPatternBufferPartMachineBase buffer = getBuffer();
        if (buffer == null || buffer.isInValid() || !(player instanceof ServerPlayer serverPlayer)) return InteractionResult.PASS;
        return PatternBufferProxyUIFactory.INSTANCE.openUI(buffer, serverPlayer) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    // Wireless AE also queries the proxy. Resolving through setBuffer would erase an untracked target.
    @Inject(method = "getBuffer", at = @At("HEAD"), cancellable = true, require = 1)
    private void gtladditions$getClientBuffer(CallbackInfoReturnable<MEPatternBufferPartMachineBase> cir) {
        if (isRemote()) cir.setReturnValue(PatternBufferProxyUIFactory.getClientBuffer(getLevel(), bufferPos));
    }
}
