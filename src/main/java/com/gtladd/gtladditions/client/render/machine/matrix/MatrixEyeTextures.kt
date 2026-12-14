package com.gtladd.gtladditions.client.render.machine.matrix

import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.client.render.gl.TextureOperations
import com.gtladd.gtladditions.client.render.scene.ResourceSlot
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.client.renderer.ShaderInstance
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.ResourceProvider
import net.minecraft.server.packs.resources.SimplePreparableReloadListener
import net.minecraft.util.profiling.ProfilerFiller
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL30C
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal object MatrixEyeTextures {
    private val slot = ResourceSlot<Loaded>("Matrix eye textures")

    val current: Loaded?
        get() = slot.value

    val pending: Boolean
        get() = slot.state == ResourceSlot.State.EMPTY || slot.state == ResourceSlot.State.PENDING

    fun invalidate() = slot.invalidate()

    private fun read(resources: ResourceProvider) =
        Prepared(
            readImage(resources, "gold_base"),
            readImage(resources, "data"),
            readImage(resources, "normal"),
            readImage(resources, "mist_noise")
        )

    private fun load(prepared: Prepared) {
        val created = ArrayList<Int>(4)
        val next = try {
            Loaded(
                upload(prepared.base, true).also(created::add),
                upload(prepared.data, true).also(created::add),
                upload(prepared.normal, true).also(created::add),
                upload(prepared.mistNoise, false).also(created::add)
            )
        } catch (error: Exception) {
            created.forEach(GlStateManager::_deleteTexture)
            throw error
        }

        slot.publish(next)
    }

    private fun readImage(resources: ResourceProvider, name: String): Image =
        resources.getResourceOrThrow(GTLAdditions.id("textures/effect/matrix/eye/$name.png")).open().use { input ->
            NativeImage.read(NativeImage.Format.RGBA, input).use { image ->
                val pixels = ByteBuffer.allocate(image.width * image.height * 4).order(ByteOrder.LITTLE_ENDIAN)
                image.pixelsRGBA.forEach(pixels::putInt)
                Image(image.width, image.height, pixels.array())
            }
        }

    private fun upload(image: Image, mipmap: Boolean): Int {
        val pixels = MemoryUtil.memAlloc(image.width * image.height * 4)
        try {
            pixels.put(image.pixels).flip()
            return TextureOperations.create2D(
                image.width,
                image.height,
                pixels = pixels,
                filter = if (mipmap) GL11C.GL_LINEAR_MIPMAP_LINEAR else GL11C.GL_LINEAR
            )
        } finally {
            MemoryUtil.memFree(pixels)
        }
    }

    /** Tightly packed RGBA8 rows. */
    private class Image(val width: Int, val height: Int, val pixels: ByteArray)

    private class Prepared(val base: Image, val data: Image, val normal: Image, val mistNoise: Image)

    class Loaded(val base: Int, val data: Int, val normal: Int, val mistNoise: Int) : AutoCloseable {
        override fun close() {
            for (texture in intArrayOf(base, data, normal, mistNoise)) GlStateManager._deleteTexture(texture)
        }
    }

    object Reload : SimplePreparableReloadListener<() -> Unit>() {
        override fun prepare(resources: ResourceManager, profiler: ProfilerFiller): () -> Unit {
            val prepared = try {
                read(resources)
            } catch (error: Exception) {
                return { throw error }
            }
            return { load(prepared) }
        }

        override fun apply(upload: () -> Unit, resources: ResourceManager, profiler: ProfilerFiller) {
            try {
                upload()
            } catch (error: Exception) {
                slot.fail(error)
            }
        }
    }
}

/** Sampling a copy avoids framebuffer feedback on the bound draw target. */
internal class MatrixEyeScene : AutoCloseable {
    private var color = 0
    private var width = 0
    private var height = 0

    /** [depth] is this frame's R32F scene depth, which matches the composition target's depth bit for bit. */
    fun capture(shader: ShaderInstance, depth: Int): Boolean = MemoryStack.stackPush().use { stack ->
        val viewport = stack.mallocInt(4)
        GL11C.glGetIntegerv(GL11C.GL_VIEWPORT, viewport)
        if (viewport[2] <= 0 || viewport[3] <= 0) return@use false
        if (width != viewport[2] || height != viewport[3]) {
            val next = TextureOperations.create2D(viewport[2], viewport[3])
            if (color != 0) GlStateManager._deleteTexture(color)
            color = next
            width = viewport[2]
            height = viewport[3]
        }
        val read = GL11C.glGetInteger(GL30C.GL_READ_FRAMEBUFFER_BINDING)
        val draw = GL11C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING)
        try {
            GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, draw)
            val drawReadBuffer = GL11C.glGetInteger(GL11C.GL_READ_BUFFER)
            try {
                GL11C.glReadBuffer(GL11C.glGetInteger(GL30C.GL_DRAW_BUFFER0))
                TextureOperations.copy2D(color, viewport[0], viewport[1], width, height)
            } finally {
                GL11C.glReadBuffer(drawReadBuffer)
            }
        } finally {
            GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, read)
        }

        shader.setSampler("tColor", color)
        shader.setSampler("tDepth", depth)
        shader.getUniform("uViewport")?.set(viewport[0].toFloat(), viewport[1].toFloat(), width.toFloat(), height.toFloat())
        shader.getUniform("uResolution")?.set(width.toFloat(), height.toFloat())
        true
    }

    override fun close() {
        if (color != 0) GlStateManager._deleteTexture(color)
        color = 0
        width = 0
        height = 0
    }
}
