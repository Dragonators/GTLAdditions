package com.gtladd.gtladditions.mixin.gtlcore.machine.part;

import org.gtlcore.gtlcore.common.machine.multiblock.part.ae.MEPatternBufferPartMachine;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = MEPatternBufferPartMachine.class, remap = false)
public interface PatternBufferCacheAccessor {

    @Accessor("cacheRecipe")
    boolean[] getCacheRecipe();
}
