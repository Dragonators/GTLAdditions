package com.gtladd.gtladditions.client.render.machine

import com.gregtechceu.gtceu.GTCEu
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.client.renderer.machine.WorkableCasingMachineRenderer
import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.client.RenderUtils
import com.gtladd.gtladditions.client.render.withPose
import com.gtladd.gtladditions.common.machine.multiblock.controller.TimeSpaceDistorter
import com.gtladd.gtladditions.utils.CommonUtils.getRotatedRenderPosition
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.math.Axis
import net.minecraft.client.renderer.LightTexture
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.core.Direction
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.phys.Vec3
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.gtlcore.gtlcore.GTLCore
import org.gtlcore.gtlcore.api.machine.IGTLRenderDisabled
import org.joml.Matrix3f
import org.joml.Matrix4f
import kotlin.math.roundToInt

@OnlyIn(Dist.CLIENT)
class TimeSpaceDistorterRenderer :
    WorkableCasingMachineRenderer(
        GTLCore.id("block/casings/dimension_injection_casing"),
        GTCEu.id("block/multiblock/fusion_reactor")
    ) {

    @OnlyIn(Dist.CLIENT)
    override fun render(
        blockEntity: BlockEntity,
        partialTicks: Float,
        poseStack: PoseStack,
        buffer: MultiBufferSource,
        combinedLight: Int,
        combinedOverlay: Int
    ) {
        if (!RenderUtils.isLiveMainLevel(blockEntity)) return
        if (blockEntity !is IMachineBlockEntity) return

        val machine = blockEntity.metaMachine as? TimeSpaceDistorter ?: return
        if (IGTLRenderDisabled.isRenderDisabled(machine) || !machine.shouldRenderMagicCircleEffect()) return

        val tick = RenderUtils.getContinuousRenderTick(machine, partialTicks)
        val center = getRotatedRenderPosition(Direction.SOUTH, machine.frontFacing, 0.0, -9.0, -5.0)

        val levelIndex = machine.renderCausalityDistortionLevel.coerceIn(1, 4) - 1
        val speed = 0.62 + 0.08 * levelIndex / 3.0
        renderMagicCircle(RenderUtils.rotationDegrees(machine, tick, speed), center, levelIndex, poseStack, buffer)
    }

    @OnlyIn(Dist.CLIENT)
    override fun hasTESR(blockEntity: BlockEntity): Boolean = true

    @OnlyIn(Dist.CLIENT)
    override fun isGlobalRenderer(blockEntity: BlockEntity): Boolean = true

    @OnlyIn(Dist.CLIENT)
    override fun getViewDistance(): Int = 256

    @OnlyIn(Dist.CLIENT)
    companion object {
        private const val MAGIC_CIRCLE_RADIUS = 22.0f

        private val LEVEL_TEXTURES = Array(4) { index -> magicCircleTexture("magic_circle_level_${index + 1}") }
        private val LEVEL_RENDER_TYPES = Array(4) { index -> RenderType.entityCutoutNoCull(LEVEL_TEXTURES[index]) }
        private val LEVEL_RED = IntArray(4) { index -> levelColorComponent(index, 0.34f, 0.55f) }
        private val LEVEL_GREEN = IntArray(4) { index -> levelColorComponent(index, 0.78f, 0.4f) }
        private val LEVEL_BLUE = IntArray(4) { 255 }

        private fun renderMagicCircle(
            rotationDegrees: Float,
            center: Vec3,
            levelIndex: Int,
            poseStack: PoseStack,
            buffer: MultiBufferSource
        ) {
            poseStack.withPose {
                translate(center.x, center.y, center.z)
                mulPose(Axis.YP.rotationDegrees(rotationDegrees))
                scale(MAGIC_CIRCLE_RADIUS, 1.0f, MAGIC_CIRCLE_RADIUS)

                val pose = last()
                addQuad(
                    buffer.getBuffer(LEVEL_RENDER_TYPES[levelIndex]),
                    pose.pose(),
                    pose.normal(),
                    LEVEL_RED[levelIndex],
                    LEVEL_GREEN[levelIndex],
                    LEVEL_BLUE[levelIndex],
                    255
                )
            }
        }

        @Suppress("SameParameterValue")
        private fun addQuad(
            consumer: VertexConsumer,
            matrix: Matrix4f,
            normal: Matrix3f,
            red: Int,
            green: Int,
            blue: Int,
            alpha: Int
        ) {
            addVertex(consumer, matrix, normal, -1.0f, 0.0f, -1.0f, 0.0f, 0.0f, red, green, blue, alpha)
            addVertex(consumer, matrix, normal, 1.0f, 0.0f, -1.0f, 1.0f, 0.0f, red, green, blue, alpha)
            addVertex(consumer, matrix, normal, 1.0f, 0.0f, 1.0f, 1.0f, 1.0f, red, green, blue, alpha)
            addVertex(consumer, matrix, normal, -1.0f, 0.0f, 1.0f, 0.0f, 1.0f, red, green, blue, alpha)
        }

        @Suppress("SameParameterValue")
        private fun addVertex(
            consumer: VertexConsumer,
            matrix: Matrix4f,
            normal: Matrix3f,
            x: Float,
            y: Float,
            z: Float,
            u: Float,
            v: Float,
            red: Int,
            green: Int,
            blue: Int,
            alpha: Int
        ) {
            consumer.vertex(matrix, x, y, z)
                .color(red, green, blue, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0f, 1.0f, 0.0f)
                .endVertex()
        }

        private fun levelColorComponent(levelIndex: Int, base: Float, boostScale: Float): Int {
            val levelProgress = levelIndex / 3.0f
            val colorBoost = 0.06f + 0.12f * levelProgress
            return colorComponent(base + colorBoost * boostScale)
        }

        private fun colorComponent(value: Float): Int =
            (value.coerceIn(0.0f, 1.0f) * 255.0f).roundToInt().coerceIn(0, 255)

        private fun magicCircleTexture(name: String): ResourceLocation =
            GTLAdditions.id("textures/effect/time_space_distorter/$name.png")
    }
}
