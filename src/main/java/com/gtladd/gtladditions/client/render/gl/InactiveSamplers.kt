package com.gtladd.gtladditions.client.render.gl

import com.mojang.blaze3d.platform.GlStateManager
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL12C
import org.lwjgl.opengl.GL30C
import org.lwjgl.system.MemoryStack

@OnlyIn(Dist.CLIENT)
internal object InactiveSamplers {
    private var image = 0
    private var volume = 0
    private var layers = 0

    val color: Int
        get() {
            if (image == 0) image = MemoryStack.stackPush().use { TextureOperations.create2D(1, 1, pixels = it.calloc(4)) }
            return image
        }

    val field: Int
        get() {
            if (volume == 0) volume = create(GL12C.GL_TEXTURE_3D)
            return volume
        }

    val array: Int
        get() {
            if (layers == 0) layers = create(GL30C.GL_TEXTURE_2D_ARRAY)
            return layers
        }

    private fun create(target: Int): Int = MemoryStack.stackPush().use {
        TextureOperations.create3D(target, 1, 1, 1, GL11C.GL_RGBA8, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, it.calloc(4))
    }

    fun close() {
        if (image != 0) GlStateManager._deleteTexture(image)
        if (volume != 0) GlStateManager._deleteTexture(volume)
        if (layers != 0) GlStateManager._deleteTexture(layers)
        image = 0
        volume = 0
        layers = 0
    }
}
