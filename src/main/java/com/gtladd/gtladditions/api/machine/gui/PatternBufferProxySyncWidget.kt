package com.gtladd.gtladditions.api.machine.gui

import com.gtladd.gtladditions.mixin.gtlcore.machine.part.PatternBufferCacheAccessor
import com.lowdragmc.lowdraglib.gui.widget.Widget
import net.minecraft.network.FriendlyByteBuf
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.gtlcore.gtlcore.common.machine.multiblock.part.ae.MEPatternBufferPartMachine
import java.util.BitSet

internal class PatternBufferProxySyncWidget(private val machine: MEPatternBufferPartMachine) : Widget(0, 0, 0, 0) {
    private val cacheRecipe = (machine as PatternBufferCacheAccessor).cacheRecipe
    private val sent = BitSet()

    override fun writeInitialData(buffer: FriendlyByteBuf) {
        for (slot in cacheRecipe.indices) sent.set(slot, cacheRecipe[slot])
        buffer.writeBitSet(sent)
    }

    @OnlyIn(Dist.CLIENT)
    override fun readInitialData(buffer: FriendlyByteBuf) {
        val cached = buffer.readBitSet()
        if (isTracked()) return
        for (slot in cacheRecipe.indices) cacheRecipe[slot] = cached[slot]
    }

    override fun detectAndSendChanges() {
        for (slot in cacheRecipe.indices) {
            val cached = cacheRecipe[slot]
            if (sent[slot] == cached) continue
            sent.set(slot, cached)
            writeUpdateInfo(slot) { it.writeBoolean(cached) }
        }
    }

    @OnlyIn(Dist.CLIENT)
    override fun readUpdateInfo(id: Int, buffer: FriendlyByteBuf) {
        val cached = buffer.readBoolean()
        if (!isTracked()) cacheRecipe[id] = cached
    }

    private fun isTracked() = PatternBufferProxyUIFactory.getClientBuffer(machine.level, machine.pos) === machine
}
