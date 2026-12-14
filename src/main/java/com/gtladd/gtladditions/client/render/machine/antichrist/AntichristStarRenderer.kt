package com.gtladd.gtladditions.client.render.machine.antichrist

import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.client.RenderUtils
import com.gtladd.gtladditions.client.render.withPose
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.Tesselator
import com.mojang.blaze3d.vertex.VertexBuffer
import com.mojang.blaze3d.vertex.VertexFormat
import net.minecraft.client.renderer.ShaderInstance
import net.minecraft.resources.ResourceLocation
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.joml.Quaternionf
import org.joml.Vector3f
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OnlyIn(Dist.CLIENT)
object AntichristStarRenderer {
    private const val SPHERE_SLICES = 128
    private const val SPHERE_STACKS = 128

    private val STAR_LAYER_0 = GTLAdditions.id("textures/effect/star/star_layer_0.png")
    private val STAR_LAYER_1 = GTLAdditions.id("textures/effect/star/star_layer_1.png")
    private val STAR_LAYER_2 = GTLAdditions.id("textures/effect/star/star_layer_2.png")

    private val LAYER_0_AXIS = Vector3f(0.0f, 1.0f, 1.0f).normalize()
    private val LAYER_1_AXIS = Vector3f(1.0f, 1.0f, 0.0f).normalize()
    private val LAYER_2_AXIS = Vector3f(1.0f, 0.0f, 1.0f).normalize()

    private val sphereBuffer: VertexBuffer by lazy {
        buildSphereBuffer(SPHERE_SLICES, SPHERE_STACKS)
    }

    fun drawOpaque(profile: AntichristRenderProfile, poseStack: PoseStack): Boolean {
        val shader = AntichristShaders.starOpaqueShader ?: return false
        drawLayer(shader, profile, poseStack, STAR_LAYER_0, profile.starRadius, LAYER_0_AXIS, 130f, 1.0f)
        return true
    }

    fun drawOriginalColor(profile: AntichristRenderProfile, poseStack: PoseStack, texture: ResourceLocation): Boolean {
        val shader = AntichristShaders.starOriginalColorShader ?: return false
        val color = RenderSystem.getShaderColor()
        val red = color[0]
        val green = color[1]
        val blue = color[2]
        val alpha = color[3]
        AntichristShaders.withHubState {
            try {
                RenderSystem.setShaderColor(1f, 1f, 1f, 1f)
                drawLayer(shader, profile, poseStack, texture, profile.starRadius, LAYER_0_AXIS, 130f, 1.0f)
            } finally {
                RenderSystem.setShaderColor(red, green, blue, alpha)
            }
        }
        return true
    }

    fun drawTransparent(profile: AntichristRenderProfile, poseStack: PoseStack): Boolean {
        val shader = AntichristShaders.starShader ?: return false
        drawLayer(shader, profile, poseStack, STAR_LAYER_1, profile.starRadius * 1.02f, LAYER_1_AXIS, -49f, 0.4f)
        drawLayer(shader, profile, poseStack, STAR_LAYER_2, profile.starRadius * 1.04f, LAYER_2_AXIS, 67f, 0.2f)
        return true
    }

    private fun drawLayer(
        shader: ShaderInstance,
        profile: AntichristRenderProfile,
        poseStack: PoseStack,
        texture: ResourceLocation,
        radius: Float,
        axis: Vector3f,
        baseRotation: Float,
        alpha: Float
    ) {
        val rotationDegrees = baseRotation + profile.starRotationDegrees

        poseStack.withPose {
            translate(profile.starPos.x, profile.starPos.y, profile.starPos.z)
            mulPose(Quaternionf().fromAxisAngleDeg(axis.x, axis.y, axis.z, rotationDegrees))
            scale(radius, radius, radius)

            RenderSystem.disableCull()
            RenderSystem.setShaderTexture(0, texture)
            shader.getUniform("Color")?.set(profile.colorR, profile.colorG, profile.colorB, alpha)
            shader.getUniform("Gamma")?.set(AntichristRenderProfile.STAR_GAMMA)

            RenderUtils.withBoundBuffer(sphereBuffer) {
                sphereBuffer.drawWithShader(last().pose(), RenderSystem.getProjectionMatrix(), shader)
            }
            RenderSystem.enableCull()
        }
    }

    private fun buildSphereBuffer(slices: Int, stacks: Int): VertexBuffer {
        val builder = Tesselator.getInstance().builder
        builder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX)

        for (stack in 0 until stacks) {
            val v0 = stack.toDouble() / stacks.toDouble()
            val v1 = (stack + 1).toDouble() / stacks.toDouble()
            val phi0 = PI / 2.0 - stack * PI / stacks
            val phi1 = PI / 2.0 - (stack + 1) * PI / stacks

            val y0 = sin(phi0)
            val y1 = sin(phi1)
            val r0 = cos(phi0)
            val r1 = cos(phi1)

            for (slice in 0 until slices) {
                val u0 = slice.toDouble() / slices.toDouble()
                val u1 = (slice + 1).toDouble() / slices.toDouble()
                val uu0 = 1.0 - u0
                val uu1 = 1.0 - u1
                val theta0 = slice * 2.0 * PI / slices
                val theta1 = (slice + 1) * 2.0 * PI / slices

                val x00 = r0 * cos(theta0)
                val z00 = r0 * sin(theta0)
                val x10 = r1 * cos(theta0)
                val z10 = r1 * sin(theta0)
                val x11 = r1 * cos(theta1)
                val z11 = r1 * sin(theta1)
                val x01 = r0 * cos(theta1)
                val z01 = r0 * sin(theta1)

                addVertex(builder, x00, y0, z00, uu0, v0)
                addVertex(builder, x10, y1, z10, uu0, v1)
                addVertex(builder, x11, y1, z11, uu1, v1)
                addVertex(builder, x00, y0, z00, uu0, v0)
                addVertex(builder, x11, y1, z11, uu1, v1)
                addVertex(builder, x01, y0, z01, uu1, v0)
            }
        }

        return RenderUtils.uploadStaticBuffer(builder)
    }

    private fun addVertex(builder: BufferBuilder, x: Double, y: Double, z: Double, u: Double, v: Double) {
        builder.vertex(x, y, z).uv(u.toFloat(), v.toFloat()).endVertex()
    }
}
