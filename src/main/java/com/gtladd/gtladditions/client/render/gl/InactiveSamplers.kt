package com.gtladd.gtladditions.client.render.gl

import com.mojang.blaze3d.platform.GlStateManager
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.lwjgl.system.MemoryStack

@OnlyIn(Dist.CLIENT)
internal object InactiveSamplers {
    private var image = 0

    val color: Int
        get() {
            if (image == 0) image = MemoryStack.stackPush().use { TextureOperations.create2D(1, 1, pixels = it.calloc(4)) }
            return image
        }

    fun close() {
        if (image != 0) GlStateManager._deleteTexture(image)
        image = 0
    }
}
