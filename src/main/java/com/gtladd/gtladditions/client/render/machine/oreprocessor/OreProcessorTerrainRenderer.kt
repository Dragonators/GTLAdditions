package com.gtladd.gtladditions.client.render.machine.oreprocessor

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper
import com.gregtechceu.gtceu.api.data.tag.TagPrefix.frameGt
import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.client.RenderUtils
import com.gtladd.gtladditions.client.render.StructureBlockLighting
import com.gtladd.gtladditions.client.render.StructureBlockLighting.FaceGroup
import com.gtladd.gtladditions.client.render.StructureRenderBuffers
import com.gtladd.gtladditions.client.render.StructureRenderBuffers.GroupedTerrainLayer
import com.gtladd.gtladditions.client.render.withPose
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.OreProcessorDishLayout
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.PoseStack
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.RenderType
import net.minecraft.core.BlockPos
import net.minecraft.util.RandomSource
import net.minecraft.world.level.BlockAndTintGetter
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import net.minecraftforge.client.event.RenderLevelStageEvent
import net.minecraftforge.client.model.data.ModelData
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod
import org.gtlcore.gtlcore.common.data.GTLBlocks.IRIDIUM_CASING
import org.gtlcore.gtlcore.common.data.GTLBlocks.SPACE_ELEVATOR_SUPPORT
import org.gtlcore.gtlcore.common.data.GTLMaterials.Infinity
import org.gtlcore.gtlcore.utils.Registries.getBlock
import org.joml.Matrix3f
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL13C
import org.lwjgl.opengl.GL15C
import org.lwjgl.opengl.GL20C
import org.lwjgl.opengl.GL30C

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = GTLAdditions.MOD_ID, value = [Dist.CLIENT])
object OreProcessorTerrainRenderer {
    private val entries = Long2ObjectLinkedOpenHashMap<OreProcessorScene>()
    private var geometry: GroupedTerrainLayer? = null
    private var shaderTerrainActive = false
    private val lighting = StructureBlockLighting.CacheState()
    private val shades = FloatArray(FaceGroup.entries.size)
    private val normals = Matrix3f()
    private val pose = PoseStack().last()
    private val terrainTextures = IntArray(3) // Block atlas, overlay and lightmap.

    @JvmStatic
    fun useShaderCompatibleTerrainUploadMode() {
        releaseBuffers()
        shaderTerrainActive = true
    }

    @JvmStatic
    fun useVanillaCompatibleTerrainUploadMode() {
        releaseBuffers()
        shaderTerrainActive = false
    }

    fun releaseBuffers() {
        releaseGeometry()
        entries.clear()
    }

    private fun releaseGeometry() {
        geometry?.close()
        geometry = null
    }

    internal fun enqueue(entity: BlockEntity, scene: OreProcessorScene) {
        entries.put(entity.blockPos.asLong(), scene)
    }

    @SubscribeEvent
    @JvmStatic
    fun onRenderLevelStage(event: RenderLevelStageEvent) {
        if (event.stage != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || entries.isEmpty()) return

        val activeUnit = GL11C.glGetInteger(GL13C.GL_ACTIVE_TEXTURE)
        val program = GL11C.glGetInteger(GL20C.GL_CURRENT_PROGRAM)
        val shader = RenderSystem.getShader()
        val vao = GL11C.glGetInteger(GL30C.GL_VERTEX_ARRAY_BINDING)
        for (unit in terrainTextures.indices) {
            RenderSystem.activeTexture(GL13C.GL_TEXTURE0 + unit)
            terrainTextures[unit] = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D)
        }
        RenderSystem.activeTexture(GL13C.GL_TEXTURE0)
        try {
            RenderUtils.withSavedRenderState {
                if (lighting.changed()) releaseGeometry()
                val level = Minecraft.getInstance().level ?: return
                val camera = event.camera.position
                while (entries.isNotEmpty()) {
                    val scene = entries.removeFirst()
                    if (!event.frustum.isVisible(scene.dishBounds)) continue
                    val buffer = geometry ?: bake(level).also { geometry = it }
                    normals.set(scene.dish)
                    for (group in FaceGroup.entries) shades[group.ordinal] = group.shade(level, normals)

                    val view = event.poseStack.last()
                    pose.pose().set(view.pose()).translate(
                        (scene.mast.x - camera.x).toFloat(),
                        (scene.mast.y - camera.y).toFloat(),
                        (scene.mast.z - camera.z).toFloat()
                    ).mul(scene.dish)
                    pose.normal().set(view.normal()).mul(normals)

                    if (scene.flipped) {
                        // Reflecting X reverses winding while the lighting normals follow the dish matrix.
                        val winding = GL11C.glGetInteger(GL11C.GL_FRONT_FACE)
                        try {
                            GL11C.glFrontFace(if (winding == GL11C.GL_CCW) GL11C.GL_CW else GL11C.GL_CCW)
                            buffer.draw(pose, shades, batchShader = true)
                        } finally {
                            GL11C.glFrontFace(winding)
                        }
                    } else {
                        buffer.draw(pose, shades, batchShader = true)
                    }
                }
            }
        } finally {
            entries.clear()
            // Vanilla clears the terrain samplers. Oculus can leave its terrain program bound.
            RenderSystem.setShader { shader }
            GlStateManager._glUseProgram(program)
            GlStateManager._glBindVertexArray(vao)
            for (unit in terrainTextures.indices) {
                RenderSystem.activeTexture(GL13C.GL_TEXTURE0 + unit)
                GlStateManager._bindTexture(terrainTextures[unit])
            }
            RenderSystem.activeTexture(activeUnit)
        }
    }

    private fun bake(level: BlockAndTintGetter): GroupedTerrainLayer {
        val states = mapOf(
            'A' to IRIDIUM_CASING.get().defaultBlockState(),
            'C' to SPACE_ELEVATOR_SUPPORT.get().defaultBlockState(),
            'F' to getBlock("kubejs:dimensional_bridge_casing").defaultBlockState(),
            'I' to ChemicalHelper.getBlock(frameGt, Infinity).defaultBlockState()
        )
        val cells = OreProcessorDishLayout.cells.mapValues { states.getValue(it.value) }
        val view = StructureBlockLighting.LocalView(cells, level)
        val baker = StructureBlockLighting.Baker()
        val random = RandomSource.create(42L)
        val groups = List(FaceGroup.entries.size) { linkedMapOf<RenderType, MutableList<LitBlock>>() }
        val renderer = Minecraft.getInstance().blockRenderer
        for ((pos, state) in cells) {
            val model = renderer.getBlockModel(state)
            val data = model.getModelData(view, pos, state, ModelData.EMPTY)
            random.setSeed(42L)
            for (type in model.getRenderTypes(state, random, data)) {
                val quads = baker.bakeModel(model, view, pos, state, type, data, true)
                for ((group, lit) in quads.groupBy { it.group }) {
                    groups[group.ordinal].getOrPut(type, ::mutableListOf).add(LitBlock(pos, state, lit))
                }
            }
        }

        val pose = PoseStack()
        val arrayBuffer = GL11C.glGetInteger(GL15C.GL_ARRAY_BUFFER_BINDING)
        return try {
            StructureRenderBuffers.groupedTerrainLayers(1, groups.size, shaderTerrainActive) { _, group, batch ->
                for ((type, blocks) in groups[group]) {
                    val builder = batch.builder(type)
                    for ((pos, state, quads) in blocks) {
                        val offset = state.getOffset(view, pos)
                        batch.withBlock(builder, state, pos.x, pos.y, pos.z) {
                            pose.withPose {
                                translate(pos.x - 0.5 + offset.x, pos.y - 0.5 + offset.y, pos.z - 0.5 + offset.z)
                                for (quad in quads) quad.write(builder, last())
                            }
                        }
                    }
                }
            }.single()
        } finally {
            GlStateManager._glBindBuffer(GL15C.GL_ARRAY_BUFFER, arrayBuffer)
        }
    }

    private data class LitBlock(val position: BlockPos, val state: BlockState, val quads: List<StructureBlockLighting.LitQuad>)
}
