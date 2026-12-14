package com.gtladd.gtladditions.client.render.machine.heart

import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.client.render.gl.TextureOperations
import net.minecraft.server.packs.resources.ResourceProvider
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL30C
import org.lwjgl.system.MemoryUtil
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal object HeartBlackHoleLookupTextures {
    private val DEFLECTION_RESOURCE = GTLAdditions.id("shaders/lookup/heart_ray_deflection.dat")

    fun readDeflection(resources: ResourceProvider): LookupTable = resources.getResourceOrThrow(DEFLECTION_RESOURCE).open().use {
        readTable(it, 512, 512)
    }

    private fun readTable(input: InputStream, width: Int, height: Int): LookupTable {
        val bytes = HeartTextureCodec.read(input, width, height, 2)
        val data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (data.float != width.toFloat() || data.float != height.toFloat()) {
            throw IOException("Incorrect black-hole lookup table dimensions; expected ${width}x$height")
        }

        val values = FloatArray(width * height * 2) {
            data.float.also { value ->
                if (!value.isFinite()) throw IOException("Non-finite black-hole lookup table value")
            }
        }

        return LookupTable(width, height, values)
    }

    fun uploadTable(table: LookupTable): Int {
        val pixels = MemoryUtil.memAllocFloat(table.values.size)
        try {
            pixels.put(table.values).flip()
            return TextureOperations.create2D(
                table.width,
                table.height,
                GL30C.GL_RG32F,
                GL30C.GL_RG,
                GL11C.GL_FLOAT,
                MemoryUtil.memByteBuffer(pixels),
                filter = GL11C.GL_LINEAR
            )
        } finally {
            MemoryUtil.memFree(pixels)
        }
    }

    class LookupTable(val width: Int, val height: Int, val values: FloatArray)
}
