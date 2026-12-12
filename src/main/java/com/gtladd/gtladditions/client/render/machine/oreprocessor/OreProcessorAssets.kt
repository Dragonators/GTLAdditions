package com.gtladd.gtladditions.client.render.machine.oreprocessor

import com.google.common.collect.ImmutableMap
import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.api.client.scene.PartOutcome
import com.gtladd.gtladditions.client.RenderUtils
import com.gtladd.gtladditions.client.render.machine.heart.HeartMesh
import com.gtladd.gtladditions.client.render.scene.ResourceSlot
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import com.mojang.blaze3d.vertex.VertexFormatElement
import it.unimi.dsi.fastutil.ints.IntArrayList
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.SimplePreparableReloadListener
import net.minecraft.util.profiling.ProfilerFiller
import org.lwjgl.opengl.EXTTextureFilterAnisotropic
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL12C
import org.lwjgl.opengl.GL13C
import org.lwjgl.opengl.GL30C
import org.lwjgl.system.MemoryUtil
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.EnumMap
import java.util.zip.GZIPInputStream

internal object OreProcessorAssets {
    const val CRYSTALS = 39_000
    const val MOTES = 1_800
    private val slot = ResourceSlot<Loaded>("Space ore processor")
    val current get() = slot.value
    val missingOutcome get() = if (slot.state == ResourceSlot.State.FAILED) PartOutcome.RESOURCE_UNAVAILABLE else PartOutcome.PENDING

    fun invalidate() = slot.invalidate()

    enum class Mesh(val format: VertexFormat = DefaultVertexFormat.POSITION) {
        GLOBE,
        DIAL,
        FEED(format("Flow" to 3, "Facet" to 4)),
        BORE,
        RIM,
        WELL,
        SILK(format("Flow" to 3)),
        LINES(format("Flow" to 3, "Facet" to 4, "Side" to 1)),
        PARTICLES
    }

    enum class Texture(val path: String, val repeat: Boolean = false) {
        OCEAN("ore_processor/pelagic"),
        CLOUDS("ore_processor/cirrus"),
        SILK("ore_processor/silk", true),
        NOISE("heart_noise_deep", true),
        PATH("")
    }

    class Loaded : AutoCloseable {
        val meshes = EnumMap<Mesh, HeartMesh>(Mesh::class.java)
        val textures = IntArray(Texture.entries.size)

        override fun close() {
            for (mesh in meshes.values) mesh.close()
            for (texture in textures) if (texture != 0) GlStateManager._deleteTexture(texture)
        }
    }

    private class Grid(val vertices: ByteArray, val indices: IntArray) {
        fun upload(mesh: Mesh): HeartMesh {
            val vbo = MemoryUtil.memAlloc(vertices.size)
            try {
                val ebo = MemoryUtil.memAlloc(indices.size * Int.SIZE_BYTES)
                try {
                    vbo.put(vertices).flip()
                    ebo.asIntBuffer().put(indices)
                    return HeartMesh.upload(mesh.format, vbo, ebo, indices.size)
                } finally {
                    MemoryUtil.memFree(ebo)
                }
            } finally {
                MemoryUtil.memFree(vbo)
            }
        }
    }

    private class Image(val width: Int, val height: Int, val pixels: IntArray) {
        fun upload(texture: Texture) {
            val bytes = MemoryUtil.memAlloc(pixels.size * Int.SIZE_BYTES)
            try {
                bytes.asIntBuffer().put(pixels)
                val target = GL11C.GL_TEXTURE_2D
                GL11C.glTexParameteri(target, GL12C.GL_TEXTURE_BASE_LEVEL, 0)
                if (texture == Texture.PATH) {
                    GL11C.glTexImage2D(target, 0, GL30C.GL_RGBA32F, width, height, 0, GL11C.GL_RGBA, GL11C.GL_FLOAT, bytes)
                    GL11C.glTexParameteri(target, GL12C.GL_TEXTURE_MAX_LEVEL, 0)
                    GL11C.glTexParameteri(target, GL11C.GL_TEXTURE_MIN_FILTER, GL11C.GL_NEAREST)
                    GL11C.glTexParameteri(target, GL11C.GL_TEXTURE_MAG_FILTER, GL11C.GL_NEAREST)
                    GL11C.glTexParameteri(target, GL11C.GL_TEXTURE_WRAP_S, GL12C.GL_CLAMP_TO_EDGE)
                    GL11C.glTexParameteri(target, GL11C.GL_TEXTURE_WRAP_T, GL12C.GL_CLAMP_TO_EDGE)
                } else {
                    val format = if (texture == Texture.NOISE) GL30C.GL_RG8 else GL11C.GL_RGBA8
                    GL11C.glTexImage2D(target, 0, format, width, height, 0, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, bytes)
                    GL11C.glTexParameteri(target, GL11C.GL_TEXTURE_MIN_FILTER, GL11C.GL_LINEAR_MIPMAP_LINEAR)
                    GL11C.glTexParameteri(target, GL11C.GL_TEXTURE_MAG_FILTER, GL11C.GL_LINEAR)
                    GL11C.glTexParameteri(target, GL11C.GL_TEXTURE_WRAP_S, GL11C.GL_REPEAT)
                    GL11C.glTexParameteri(target, GL11C.GL_TEXTURE_WRAP_T, if (texture.repeat) GL11C.GL_REPEAT else GL12C.GL_CLAMP_TO_EDGE)
                    if (GL.getCapabilities().GL_EXT_texture_filter_anisotropic) {
                        val max = GL11C.glGetFloat(EXTTextureFilterAnisotropic.GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT)
                        GL11C.glTexParameterf(target, EXTTextureFilterAnisotropic.GL_TEXTURE_MAX_ANISOTROPY_EXT, minOf(4f, max))
                    }
                    GL30C.glGenerateMipmap(target)
                }
            } finally {
                MemoryUtil.memFree(bytes)
            }
        }
    }

    /** ORE1 stores rectangular patches in mesh order. Reconstruct their shared topology off the render thread. */
    private fun prepareUpload(resources: ResourceManager): () -> Loaded {
        val meshes = EnumMap<Mesh, Grid>(Mesh::class.java)
        val images = EnumMap<Texture, Image>(Texture::class.java)
        val location = GTLAdditions.id("models/effect/ore_processor/projection.bin.gz")
        DataInputStream(GZIPInputStream(resources.getResourceOrThrow(location).open()).buffered()).use { input ->
            check(input.readInt() == 0x4F524531) { "Unsupported projection mesh: $location" }
            for (mesh in Mesh.entries) {
                if (mesh == Mesh.PARTICLES) continue
                val vertices = ByteArrayOutputStream()
                val indices = IntArrayList()
                val stride = mesh.format.vertexSize
                val patches = input.readInt()
                repeat(patches) {
                    val rows = input.readInt()
                    val columns = input.readInt()
                    val first = vertices.size() / stride
                    val patch = ByteArray(rows * columns * stride)
                    input.readFully(patch)
                    vertices.write(patch)
                    for (row in 0 until rows - 1) {
                        for (col in 0 until columns - 1) {
                            val start = first + row * columns + col
                            indices.add(start)
                            indices.add(start + 1)
                            indices.add(start + columns)
                            indices.add(start + 1)
                            indices.add(start + columns + 1)
                            indices.add(start + columns)
                        }
                    }

                    if (mesh == Mesh.SILK) {
                        // The three material lanes share their very same knots with the crystal vertex shader.
                        val path = images.getOrPut(Texture.PATH) { Image(columns, rows * patches, IntArray(columns * rows * patches * 4)) }
                        val data = ByteBuffer.wrap(patch).order(ByteOrder.LITTLE_ENDIAN)
                        for (i in 0 until rows * columns) {
                            for (axis in 0..2) path.pixels[(first + i) * 4 + axis] = data.getInt(i * stride + axis * 4)
                        }
                    }
                }
                meshes[mesh] = Grid(vertices.toByteArray(), indices.toIntArray())
            }
        }

        val corners = ByteBuffer.allocate(4 * Mesh.PARTICLES.format.vertexSize).order(ByteOrder.nativeOrder())
        corners.asFloatBuffer().put(floatArrayOf(-1f, -1f, 0f, 1f, -1f, 0f, -1f, 1f, 0f, 1f, 1f, 0f))
        meshes[Mesh.PARTICLES] = Grid(corners.array(), intArrayOf(0, 1, 2, 2, 1, 3))
        for (texture in Texture.entries) {
            if (texture == Texture.PATH) continue
            val id = GTLAdditions.id("textures/effect/${texture.path}.png")
            resources.getResourceOrThrow(id).open().use { stream ->
                NativeImage.read(NativeImage.Format.RGBA, stream).use { image ->
                    images[texture] = Image(image.width, image.height, image.pixelsRGBA)
                }
            }
        }
        return {
            val loaded = Loaded()
            val activeUnit = GL11C.glGetInteger(GL13C.GL_ACTIVE_TEXTURE)
            RenderSystem.activeTexture(GL13C.GL_TEXTURE0)
            val previous = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D)
            try {
                for ((mesh, grid) in meshes) loaded.meshes[mesh] = grid.upload(mesh)
                RenderUtils.withTightlyPackedPixels {
                    for ((texture, image) in images) {
                        val id = GlStateManager._genTexture()
                        loaded.textures[texture.ordinal] = id
                        GlStateManager._bindTexture(id)
                        image.upload(texture)
                    }
                }
                loaded
            } catch (error: Throwable) {
                loaded.close()
                throw error
            } finally {
                GlStateManager._bindTexture(previous)
                RenderSystem.activeTexture(activeUnit)
            }
        }
    }

    object Reload : SimplePreparableReloadListener<() -> Loaded>() {
        override fun prepare(resources: ResourceManager, profiler: ProfilerFiller): () -> Loaded = try {
            prepareUpload(resources)
        } catch (error: Exception) {
            { throw error }
        }

        override fun apply(upload: () -> Loaded, resources: ResourceManager, profiler: ProfilerFiller) {
            OreProcessorTerrainRenderer.releaseBuffers()
            try {
                slot.publish(upload())
            } catch (error: Exception) {
                slot.fail(error)
            }
        }
    }

    private fun format(vararg attributes: Pair<String, Int>): VertexFormat {
        val elements = ImmutableMap.builder<String, VertexFormatElement>().put("Position", DefaultVertexFormat.ELEMENT_POSITION)
        attributes.forEachIndexed { index, (name, count) ->
            elements.put(name, VertexFormatElement(index + 1, VertexFormatElement.Type.FLOAT, VertexFormatElement.Usage.UV, count))
        }
        return VertexFormat(elements.build())
    }
}
