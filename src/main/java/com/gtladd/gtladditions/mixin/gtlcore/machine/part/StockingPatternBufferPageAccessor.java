package com.gtladd.gtladditions.mixin.gtlcore.machine.part;

import org.gtlcore.gtlcore.common.machine.multiblock.part.ae.MEStockingPatternBufferPartMachine;
import org.gtlcore.gtlcore.integration.wildcard.MEStockingWildcardPatternBufferPartMachine;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = { MEStockingPatternBufferPartMachine.class, MEStockingWildcardPatternBufferPartMachine.class }, remap = false)
public interface StockingPatternBufferPageAccessor {

    @Accessor("page")
    int getStockingPage();

    @Accessor("page")
    void setStockingPage(int page);
}
