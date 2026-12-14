package com.gtladd.gtladditions.client.render.machine.nexus

import com.google.gson.JsonParser
import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.client.RenderUtils
import com.gtladd.gtladditions.client.render.StructureBlockLighting
import com.gtladd.gtladditions.client.render.StructureRenderBuffers
import com.gtladd.gtladditions.client.render.machine.matrix.MatrixFrameModels
import com.gtladd.gtladditions.client.render.withPose
import com.gtladd.gtladditions.common.machine.multiblock.controller.SubspaceCorridorNexusIndustrialArray
import com.gtladd.gtladditions.utils.SubspaceNexusAnimationClock
import com.gtladd.gtladditions.utils.SubspaceNexusLayout
import com.gtladd.gtladditions.utils.SubspaceNexusTimeline
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.math.Axis
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.RenderType
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.SimplePreparableReloadListener
import net.minecraft.util.profiling.ProfilerFiller
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.phys.AABB
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import net.minecraftforge.client.event.RenderLevelStageEvent
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.registries.ForgeRegistries
import java.util.zip.GZIPInputStream
import kotlin.math.PI
import kotlin.math.sin

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = GTLAdditions.MOD_ID, value = [Dist.CLIENT])
object NexusCabins {
    private data class Entry(
        val blockEntity: BlockEntity,
        val machine: SubspaceCorridorNexusIndustrialArray,
        val angle: Float,
        val active: Boolean
    )

    // Sweeping the scaled cabin corners around Y reaches radius 80.442 and heights 98.82 to 123.
    private val cabinBounds = AABB(-81.0, 98.0, -81.0, 81.0, 123.0, 81.0)
    private val entries = linkedMapOf<BlockPos, Entry>()
    private val buffers = mutableMapOf<Boolean, StructureRenderBuffers.GroupedTerrainLayer>()
    private val lighting = StructureBlockLighting.CacheState()
    private val shades = FloatArray(StructureBlockLighting.FaceGroup.entries.size)
    private var shaderMode = false

    fun enqueue(blockEntity: BlockEntity, machine: SubspaceCorridorNexusIndustrialArray, animation: SubspaceNexusAnimationClock.Frame) {
        val clock = SubspaceNexusTimeline.chartClock(animation.animationState, animation.tick)
        val angle = (32 * sin(PI * clock / 10)).toFloat()
        entries[blockEntity.blockPos] = Entry(blockEntity, machine, angle, machine.recipeLogic.isWorking)
    }

    fun enqueueStatic(blockEntity: BlockEntity, machine: SubspaceCorridorNexusIndustrialArray) {
        entries[blockEntity.blockPos] = Entry(blockEntity, machine, 0f, active = false)
    }

    fun clearEntries() = entries.clear()

    fun releaseGeometry() {
        buffers.values.forEach(StructureRenderBuffers.GroupedTerrainLayer::close)
        buffers.clear()
    }

    @JvmStatic
    fun useShaderCompatibleTerrainUploadMode() {
        releaseGeometry()
        shaderMode = true
    }

    @JvmStatic
    fun useVanillaCompatibleTerrainUploadMode() {
        releaseGeometry()
        shaderMode = false
    }

    internal class Layout(
        val palette: Map<Int, ResourceLocation>,
        val cells: List<IntArray>,
        val anchors: List<DoubleArray>,
        val scale: Float
    )

    // Static cabins remain available when the controller's scene effects are disabled.
    internal object Reload : SimplePreparableReloadListener<Layout>() {
        override fun prepare(resources: ResourceManager, profiler: ProfilerFiller): Layout {
            val resource = resources.getResourceOrThrow(GTLAdditions.id("subspace_nexus/cabins.json.gz"))
            val data = resource.open().use { input ->
                GZIPInputStream(input).reader().use { JsonParser.parseReader(it).asJsonObject }
            }
            return Layout(
                data.getAsJsonObject("palette").entrySet().associate { (code, material) -> code.toInt() to ResourceLocation(material.asString) },
                data.getAsJsonArray("cells").map { it.asJsonArray.map { value -> value.asInt }.toIntArray() },
                data.getAsJsonArray("anchors").map { it.asJsonArray.map { value -> value.asDouble }.toDoubleArray() },
                data.get("scale").asFloat
            )
        }

        override fun apply(prepared: Layout, resources: ResourceManager, profiler: ProfilerFiller) {
            releaseGeometry()
            layout = prepared
        }
    }

    private lateinit var layout: Layout

    private fun build(active: Boolean): StructureRenderBuffers.GroupedTerrainLayer {
        val palette = layout.palette.mapValues { (_, material) ->
            val block = checkNotNull(ForgeRegistries.BLOCKS.getValue(material))
            var state = block.defaultBlockState()
            val property = block.stateDefinition.getProperty("active") as? BooleanProperty
            if (property != null) state = state.setValue(property, active)
            state
        }

        val cells = layout.cells
        val scale = layout.scale
        val anchors = layout.anchors
        val sectors = cells.associate { c -> BlockPos(c[0], c[1], c[2]) to c[5] }
        val states = cells.associate { c -> BlockPos(c[0], c[1], c[2]) to palette.getValue(c[3]) }

        val view = MatrixFrameModels.FrameView(states, checkNotNull(Minecraft.getInstance().level))
        val baker = StructureBlockLighting.Baker()
        val groups = List(StructureBlockLighting.FaceGroup.entries.size) {
            linkedMapOf<RenderType, MutableList<MatrixFrameModels.LitBlock>>()
        }

        val directions = arrayOf(Direction.WEST, Direction.EAST, Direction.SOUTH, Direction.NORTH, Direction.DOWN, Direction.UP)

        for (cell in cells) {
            if (cell[4] == 0) continue

            val pos = BlockPos(cell[0], cell[1], cell[2])
            val state = states.getValue(pos)
            val model = Minecraft.getInstance().blockRenderer.getBlockModel(state)
            val block = MatrixFrameModels.prepareBlock(
                model,
                view,
                pos,
                state,
                directions.filterIndexed { index, _ -> cell[4] and (1 shl index) != 0 }
            )

            for ((type, quads) in block.quads) {
                val lit = baker.bake(model, view, pos, state, type, quads)

                for ((group, grouped) in lit.groupBy { it.group }) {
                    groups[group.ordinal].getOrPut(type, ::mutableListOf).add(MatrixFrameModels.LitBlock(pos, state, grouped))
                }
            }
        }

        val pose = PoseStack()
        return StructureRenderBuffers.groupedTerrainLayers(1, groups.size, shaderMode) { _, group, batch ->
            for ((type, blocks) in groups[group]) {
                val builder = batch.builder(type)

                for (block in blocks) {
                    batch.withBlock(builder, block.state, block.position.x, block.position.y, block.position.z) {
                        pose.withPose {
                            val anchor = anchors[sectors.getValue(block.position)]
                            translate(anchor[0], anchor[1], anchor[2])
                            scale(scale, scale, scale)
                            translate(block.position.x - anchor[0], block.position.y - anchor[1], block.position.z - anchor[2])
                            block.quads.forEach { it.write(builder, last()) }
                        }
                    }
                }
            }
        }.single()
    }

    @SubscribeEvent
    @JvmStatic
    fun render(event: RenderLevelStageEvent) {
        if (event.stage != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || entries.isEmpty()) return

        if (lighting.changed()) releaseGeometry()

        try {
            RenderUtils.withTerrainState {
                for (entry in entries.values) {
                    if (entry.blockEntity.isRemoved ||
                        !entry.machine.isFormed ||
                        entry.blockEntity.level !== Minecraft.getInstance().level
                    ) {
                        continue
                    }

                    val pos = entry.blockEntity.blockPos
                    val center = SubspaceNexusLayout.point(0.0, 0.0, 0.0, entry.machine.frontFacing)
                    if (!event.frustum.isVisible(cabinBounds.move(pos.x + center.x, pos.y + center.y, pos.z + center.z))) continue
                    val buffer = buffers.getOrPut(entry.active) { build(entry.active) }

                    val world = PoseStack()
                    NexusScene.applyController(world, entry.machine)
                    world.mulPose(Axis.YP.rotationDegrees(entry.angle))
                    val level = checkNotNull(entry.blockEntity.level)
                    val normal = world.last().normal()
                    for (group in StructureBlockLighting.FaceGroup.entries) {
                        shades[group.ordinal] = group.shade(level, normal)
                    }

                    val camera = event.camera.position
                    event.poseStack.withPose {
                        translate(pos.x - camera.x, pos.y - camera.y, pos.z - camera.z)
                        NexusScene.applyController(this, entry.machine)
                        mulPose(Axis.YP.rotationDegrees(entry.angle))
                        buffer.draw(last(), shades, batchShader = true)
                    }
                }
            }
        } finally {
            entries.clear()
        }
    }
}
