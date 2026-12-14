package com.gtladd.gtladditions.client.render.machine.nexus

import com.google.gson.JsonObject
import com.gtladd.gtladditions.client.render.gl.TextureOperations
import com.mojang.blaze3d.platform.NativeImage
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.lwjgl.opengl.GL11.*
import org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE
import org.lwjgl.opengl.GL14.GL_MIRRORED_REPEAT
import org.lwjgl.opengl.GL30.*
import org.lwjgl.system.MemoryUtil
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Decoded on the reload worker. Each array layer retains its own mip chain and longitude seam. */
@OnlyIn(Dist.CLIENT)
internal class NexusTexture private constructor(
    private val width: Int,
    private val height: Int,
    private val pixels: ByteArray
) {
    fun upload(spec: JsonObject): Int {
        fun wrap(name: String) = when (spec.get(name)?.asInt) {
            1000 -> GL_REPEAT
            1002 -> GL_MIRRORED_REPEAT
            else -> GL_CLAMP_TO_EDGE
        }

        val data = MemoryUtil.memAlloc(pixels.size)
        try {
            data.put(pixels).flip()
            val wrapS = wrap("wrapS")
            val wrapT = wrap("wrapT")
            val layers = spec.getAsJsonArray("layers")
            if (layers == null) {
                // Screen atlases use clamped cells. Reserve anisotropic filtering for curved and oblique surfaces.
                return TextureOperations.create2D(
                    width,
                    height,
                    pixels = data,
                    filter = GL_LINEAR_MIPMAP_LINEAR,
                    wrapS = wrapS,
                    wrapT = wrapT,
                    anisotropy = if (wrapS == GL_CLAMP_TO_EDGE) 1f else 4f
                )
            }

            val (format, internal) = when (spec.get("channels")?.asInt ?: 4) {
                1 -> GL_RED to GL_R8
                3 -> GL_RGB to GL_RGB8
                4 -> GL_RGBA to GL_RGBA8
                else -> error("Unsupported Nexus array channels")
            }
            return TextureOperations.create3D(
                GL_TEXTURE_2D_ARRAY, width, height, layers.size(), internal, format, GL_UNSIGNED_BYTE,
                data, GL_LINEAR_MIPMAP_LINEAR, wrapS, wrapT, anisotropy = 4f
            )
        } finally {
            MemoryUtil.memFree(data)
        }
    }

    companion object {
        fun read(spec: JsonObject, file: (String) -> ByteArray): NexusTexture {
            val layers = spec.getAsJsonArray("layers")
            if (layers == null) {
                NativeImage.read(file(spec.get("texture").asString).inputStream()).use { image ->
                    val data = ByteBuffer.allocate(image.width * image.height * 4).order(ByteOrder.LITTLE_ENDIAN)
                    data.asIntBuffer().put(image.pixelsRGBA)
                    return NexusTexture(image.width, image.height, data.array())
                }
            }

            val channels = spec.get("channels")?.asInt ?: 4
            var width = 0
            var height = 0
            lateinit var pixels: ByteArray
            var index = 0
            layers.forEachIndexed { layer, name ->
                NativeImage.read(file(name.asString).inputStream()).use { image ->
                    if (layer == 0) {
                        width = image.width
                        height = image.height
                        pixels = ByteArray(width * height * channels * layers.size())
                    }
                    check(image.width == width && image.height == height) { "Inconsistent Nexus array layer: $name" }
                    for (rgba in image.pixelsRGBA) {
                        pixels[index++] = rgba.toByte()
                        if (channels >= 3) {
                            pixels[index++] = (rgba ushr 8).toByte()
                            pixels[index++] = (rgba ushr 16).toByte()
                        }
                        if (channels == 4) pixels[index++] = (rgba ushr 24).toByte()
                    }
                }
            }
            return NexusTexture(width, height, pixels)
        }
    }
}
