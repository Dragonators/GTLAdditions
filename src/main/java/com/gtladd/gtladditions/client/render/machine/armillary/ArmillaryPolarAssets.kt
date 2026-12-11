package com.gtladd.gtladditions.client.render.machine.armillary

import com.google.common.collect.ImmutableMap
import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.api.client.scene.PartOutcome
import com.gtladd.gtladditions.client.render.machine.heart.HeartMesh
import com.gtladd.gtladditions.client.render.scene.ResourceSlot
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import com.mojang.blaze3d.vertex.VertexFormatElement
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.SimplePreparableReloadListener
import net.minecraft.util.profiling.ProfilerFiller
import org.lwjgl.system.MemoryUtil
import java.io.DataInputStream
import java.nio.ByteOrder
import java.util.zip.GZIPInputStream

/** Mesh positions are pole-local for the fittings and ring-local for the light tubes. */
internal object ArmillaryPolarAssets {
    const val POLE_HEIGHT = 23.6f
    const val VERNIER_FRAME = 1

    val gemFormat = format("FacetNormal" to 3, "EdgeDistance" to 4, "FacetData" to 4)
    val tubeFormat = format("Tangent" to 3, "TubeNormal" to 3, "TubeData" to 4)

    private val location = GTLAdditions.id("models/effect/armillary/polar_astrolabe.bin.gz")
    private val slot = ResourceSlot<Loaded>("Armillary polar astrolabe")

    val current get() = slot.value
    val missingOutcome get() = if (slot.state == ResourceSlot.State.FAILED) PartOutcome.RESOURCE_UNAVAILABLE else PartOutcome.PENDING

    fun invalidate() = slot.invalidate()

    class Piece(val first: Int, val count: Int, val frame: Int, val x: Float, val y: Float, val z: Float, val radius: Float)

    class Loaded(
        val gems: HeartMesh,
        val tubes: HeartMesh,
        val solidCount: Int,
        val obeliskSpheres: FloatArray,
        val pieces: Array<Piece>
    ) : AutoCloseable {
        override fun close() {
            gems.close()
            tubes.close()
        }
    }

    private class Mesh(input: DataInputStream, format: VertexFormat) {
        private val vertexCount = input.readInt()
        private val indexCount = input.readInt()
        private val vertices = FloatArray(vertexCount * (format.vertexSize / Float.SIZE_BYTES)) { input.readFloat() }
        private val indices = IntArray(indexCount) { input.readInt() }

        fun upload(format: VertexFormat): HeartMesh {
            val vbo = MemoryUtil.memAlloc(vertices.size * Float.SIZE_BYTES).order(ByteOrder.nativeOrder())
            try {
                val ebo = MemoryUtil.memAlloc(indices.size * Int.SIZE_BYTES).order(ByteOrder.nativeOrder())
                try {
                    vbo.asFloatBuffer().put(vertices)
                    ebo.asIntBuffer().put(indices)
                    return HeartMesh.upload(format, vbo, ebo, indices.size)
                } finally {
                    MemoryUtil.memFree(ebo)
                }
            } finally {
                MemoryUtil.memFree(vbo)
            }
        }
    }

    private fun prepareUpload(resources: ResourceManager): () -> Loaded {
        DataInputStream(GZIPInputStream(resources.getResourceOrThrow(location).open()).buffered(1 shl 16)).use { input ->
            check(input.readInt() == 0x41504F4C && input.readInt() == 1) { "Unsupported polar astrolabe mesh: $location" }
            val gems = Mesh(input, gemFormat)
            val tubes = Mesh(input, tubeFormat)
            val solidCount = input.readInt()
            val spheres = FloatArray(input.readInt() * 4) { input.readFloat() }
            val pieceCount = input.readInt()
            // Each tube index occupies one bit in the SCREEN draw batch.
            require(pieceCount in 1..Long.SIZE_BITS) { "Invalid polar tube count: $pieceCount" }
            val pieces = Array(pieceCount) {
                Piece(input.readInt(), input.readInt(), input.readInt(), input.readFloat(), input.readFloat(), input.readFloat(), input.readFloat())
            }
            return {
                val solid = gems.upload(gemFormat)
                try {
                    Loaded(solid, tubes.upload(tubeFormat), solidCount, spheres, pieces)
                } catch (error: Throwable) {
                    solid.close()
                    throw error
                }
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
