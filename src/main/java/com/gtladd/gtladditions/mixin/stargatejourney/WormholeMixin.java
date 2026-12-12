package com.gtladd.gtladditions.mixin.stargatejourney;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.povstalec.sgjourney.api.stargate.Stargate;
import net.povstalec.sgjourney.common.sgjourney.StargateConnection;
import net.povstalec.sgjourney.common.sgjourney.Wormhole;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static com.gtladd.gtladditions.integration.stargate.StargateDimensions.VALID_TAG;
import static com.gtladd.gtladditions.integration.stargate.StargateDimensions.isTargetDimension;

@Mixin(Wormhole.class)
public abstract class WormholeMixin {

    @Inject(method = "transportPlayer", at = @At("HEAD"), remap = false)
    private void beforeTransport(StargateConnection connection, ServerLevel destinationLevel, Stargate destinationStargate, ServerPlayer player, Vec3 destinationPosition, Vec3 destinationMomentum, Vec3 destinationLookAngle, CallbackInfoReturnable<Entity> cir) {
        // Only a dimension change into a restricted world consumes the transfer tag.
        if (player.level() != destinationLevel && isTargetDimension(destinationLevel.dimension().location())) {
            player.addTag(VALID_TAG);
        }
    }
}
