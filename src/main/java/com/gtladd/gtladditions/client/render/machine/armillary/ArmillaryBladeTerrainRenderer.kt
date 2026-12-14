package com.gtladd.gtladditions.client.render.machine.armillary

import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.client.RenderUtils
import com.gtladd.gtladditions.client.render.StructureBlockLighting
import com.gtladd.gtladditions.client.render.StructureBlockLighting.FaceGroup
import com.gtladd.gtladditions.client.render.StructureRenderBuffers
import com.gtladd.gtladditions.client.render.StructureRenderBuffers.GroupedTerrainLayer
import com.gtladd.gtladditions.client.render.withPose
import com.gtladd.gtladditions.common.machine.multiblock.controller.module.ArcanicArmillary
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.ArmillaryBladeBlockLayout
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.PoseStack
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.RenderType
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.packs.resources.ResourceManagerReloadListener
import net.minecraft.util.RandomSource
import net.minecraft.world.level.BlockAndTintGetter
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.AABB
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent
import net.minecraftforge.client.event.RenderLevelStageEvent
import net.minecraftforge.client.model.data.ModelData
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod
import org.gtlcore.gtlcore.common.data.GTLBlocks.DIMENSION_INJECTION_CASING
import org.gtlcore.gtlcore.common.data.GTLBlocks.ENHANCE_HYPER_MECHANICAL_CASING
import org.gtlcore.gtlcore.common.data.GTLBlocks.GRAVITON_FIELD_CONSTRAINT_CASING
import org.gtlcore.gtlcore.utils.Registries.getBlock
import org.joml.Matrix3f
import org.joml.Quaternionf
import kotlin.math.PI
import kotlin.math.sqrt

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = GTLAdditions.MOD_ID, value = [Dist.CLIENT])
object ArmillaryBladeTerrainRenderer {
    const val BLADE_BOUND_RADIUS = 32.0
    private const val SPIN_PERIOD_TICKS = 600.0
    private val SQRT_HALF = sqrt(0.5f)

    private val entries = Long2ObjectLinkedOpenHashMap<Entry>()
    private var bladeBuffer: GroupedTerrainLayer? = null
    private var shaderTerrainActive = false
    private val lightingState = StructureBlockLighting.CacheState()
    private val shades = FloatArray(FaceGroup.entries.size)
    private val normalMatrix = Matrix3f()
    private val ringRotation = Quaternionf()

    @JvmStatic
    fun useShaderCompatibleTerrainUploadMode() {
        releaseBuffers()
        shaderTerrainActive = true
    }

    @JvmStatic
    fun useVanillaCompatibleTerrainUploadMode() {
        shaderTerrainActive = false
        releaseBuffers()
    }

    fun releaseBuffers() {
        releaseGeometry()
        entries.clear()
    }

    private fun releaseGeometry() {
        bladeBuffer?.close()
        bladeBuffer = null
    }

    fun enqueue(blockEntity: BlockEntity, machine: ArcanicArmillary, animationTicks: Double) {
        entries.put(blockEntity.blockPos.asLong(), Entry(blockEntity, machine, animationTicks))
    }

    @SubscribeEvent
    @JvmStatic
    fun onRenderLevelStage(event: RenderLevelStageEvent) {
        if (event.stage != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || entries.isEmpty()) return

        RenderUtils.withTerrainState {
            try {
                if (lightingState.changed()) releaseGeometry()
                val camera = event.camera.position

                for (entry in entries.values) {
                    val machine = entry.machine
                    if (entry.blockEntity.isRemoved ||
                        !machine.isFormed ||
                        entry.blockEntity.level !== Minecraft.getInstance().level
                    ) {
                        continue
                    }

                    val center = ArmillaryBladeBlockLayout.center(machine.pos, machine.frontFacing)
                    if (!event.frustum.isVisible(AABB(center).inflate(BLADE_BOUND_RADIUS))) continue

                    val level = checkNotNull(entry.blockEntity.level)
                    val buffer = bladeBuffer ?: buildBladeBuffer(level).also { bladeBuffer = it }

                    ringRotation(machine.frontFacing, RenderUtils.rotationRadians(spinAngle(entry.animationTicks)), ringRotation)
                    normalMatrix.rotation(ringRotation)
                    for (group in FaceGroup.entries) {
                        shades[group.ordinal] = group.shade(level, normalMatrix)
                    }

                    event.poseStack.withPose {
                        translate(center.x + 0.5 - camera.x, center.y + 0.5 - camera.y, center.z + 0.5 - camera.z)
                        mulPose(ringRotation)
                        buffer.draw(last(), shades, batchShader = true)
                    }
                }
            } finally {
                entries.clear()
            }
        }
    }

    fun spinAngle(animationTicks: Double): Double = animationTicks * (2.0 * PI / SPIN_PERIOD_TICKS)

    /** Post-multiplies local Y spin, -25° tilt about (1, 0, 1), and controller yaw so the flat 'V' anchors land on the unformed ones. */
    fun ringRotation(facing: Direction, spinRadians: Float, dest: Quaternionf): Quaternionf =
        dest.rotationY(Math.toRadians(yaw(facing).toDouble()).toFloat())
            .rotateAxis(Math.toRadians(-25.0).toFloat(), SQRT_HALF, 0f, SQRT_HALF)
            .rotateY(spinRadians)

    /** Bakes [ArmillaryBladeBlockLayout.flatCells] in an isolated view so internal faces cull and LDLib CTM connects continuously before tilting. */
    private fun buildBladeBuffer(level: BlockAndTintGetter): GroupedTerrainLayer {
        val states = mapOf(
            'R' to ENHANCE_HYPER_MECHANICAL_CASING.get().defaultBlockState(),
            'S' to GRAVITON_FIELD_CONSTRAINT_CASING.get().defaultBlockState(),
            'U' to DIMENSION_INJECTION_CASING.get().defaultBlockState(),
            'V' to getBlock("kubejs:spacetime_compression_field_generator").defaultBlockState()
        )
        val cells = LinkedHashMap<BlockPos, BlockState>(ArmillaryBladeBlockLayout.flatCells.size * 2)
        for (cell in ArmillaryBladeBlockLayout.flatCells) {
            cells[cell.position] = states.getValue(cell.symbol)
        }

        val view = StructureBlockLighting.LocalView(cells, level)
        val baker = StructureBlockLighting.Baker()
        val random = RandomSource.create(42L)
        val groups = List(FaceGroup.entries.size) { linkedMapOf<RenderType, MutableList<LitBlock>>() }

        val blockRenderer = Minecraft.getInstance().blockRenderer
        val models = states.values.associateWith(blockRenderer::getBlockModel)
        for ((pos, state) in cells) {
            val model = models.getValue(state)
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
        return StructureRenderBuffers.groupedTerrainLayers(1, groups.size, shaderTerrainActive) { _, group, batch ->
            for ((type, blocks) in groups[group]) {
                val builder = batch.builder(type)
                for ((pos, state, quads) in blocks) {
                    val offset = state.getOffset(view, pos)
                    batch.withBlock(builder, state, pos.x, pos.y, pos.z) {
                        pose.withPose {
                            translate(pos.x - 0.5 + offset.x, pos.y - 0.5 + offset.y, pos.z - 0.5 + offset.z)
                            for (quad in quads) {
                                quad.write(builder, last())
                            }
                        }
                    }
                }
            }
        }.single()
    }

    private fun yaw(facing: Direction): Float = when (facing) {
        Direction.WEST -> -90f
        Direction.NORTH -> 180f
        Direction.EAST -> 90f
        else -> 0f
    }

    private data class LitBlock(
        val position: BlockPos,
        val state: BlockState,
        val quads: List<StructureBlockLighting.LitQuad>
    )

    private data class Entry(
        val blockEntity: BlockEntity,
        val machine: ArcanicArmillary,
        val animationTicks: Double
    )
}

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = GTLAdditions.MOD_ID, value = [Dist.CLIENT], bus = Mod.EventBusSubscriber.Bus.MOD)
object ArmillaryBladeReloadListener {
    @SubscribeEvent
    @JvmStatic
    fun onRegisterReloadListeners(event: RegisterClientReloadListenersEvent) {
        event.registerReloadListener(
            ResourceManagerReloadListener {
                if (RenderSystem.isOnRenderThread()) {
                    ArmillaryBladeTerrainRenderer.releaseBuffers()
                } else {
                    RenderSystem.recordRenderCall(ArmillaryBladeTerrainRenderer::releaseBuffers)
                }
            }
        )
    }
}
