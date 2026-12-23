package com.gtladd.gtladditions.mixin.gtlcore.client;

import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "org.gtlcore.gtlcore.api.gui.PatternPreviewWidget$MBPattern", remap = false)
public interface PatternPreviewPatternAccessor {

    @Accessor("controllerBase")
    IMultiController getControllerBase();
}
