package com.gtladd.gtladditions.client

import com.gregtechceu.gtceu.api.machine.MetaMachine
import com.gregtechceu.gtceu.client.renderer.GTRenderTypes
import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.api.client.scene.SceneFrame
import com.gtladd.gtladditions.api.client.scene.SceneRendering
import com.gtladd.gtladditions.client.render.withPose
import com.gtladd.gtladditions.common.data.CircularMotionParams
import com.gtladd.gtladditions.common.data.RotationParams
import com.gtladd.gtladditions.mixin.gtlcore.client.GlobalRenderClockAccessor
import com.gtladd.gtladditions.mixin.minecraft.client.BlendModeAccessor
import com.gtladd.gtladditions.utils.animation.ClientAnimationClock
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.BufferUploader
import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexBuffer
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.blaze3d.vertex.VertexFormat
import net.irisshaders.iris.api.v0.IrisApi
import net.irisshaders.iris.gl.IrisRenderSystem
import net.irisshaders.iris.gl.sampler.SamplerLimits
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.LightTexture
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.ShaderInstance
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.client.resources.model.BakedModel
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.FastColor
import net.minecraft.util.Mth
import net.minecraft.util.RandomSource
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import net.minecraftforge.client.event.RegisterShadersEvent
import net.minecraftforge.client.model.data.ModelData
import org.gtlcore.gtlcore.client.ClientUtil
import org.gtlcore.gtlcore.config.ConfigHolder
import org.joml.Quaternionf
import org.joml.Vector3f
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL12C
import org.lwjgl.opengl.GL13C
import org.lwjgl.opengl.GL14C
import org.lwjgl.opengl.GL15C
import org.lwjgl.opengl.GL20C
import org.lwjgl.opengl.GL21C
import org.lwjgl.opengl.GL30C
import org.lwjgl.opengl.GL33C
import org.lwjgl.system.MemoryStack
import java.util.WeakHashMap
import kotlin.math.*

@Suppress("DuplicatedCode", "SameParameterValue")
@OnlyIn(Dist.CLIENT)
object RenderUtils {

    /** GTCEu renders previews during the world frame. A chunk can still dispatch removed entities until rebuilt. */
    internal fun isLiveMainLevel(blockEntity: BlockEntity): Boolean {
        val level = Minecraft.getInstance().level ?: return false
        return !blockEntity.isRemoved && blockEntity.level === level
    }

    internal fun mainWorldFrame(blockEntity: BlockEntity): SceneFrame? =
        if (isLiveMainLevel(blockEntity)) SceneRendering.frame() else null

    /** ClientLevel.getSkyDarken spans 0.2..1.0. */
    internal fun daylight(partialTick: Float): Float {
        val level = checkNotNull(Minecraft.getInstance().level)
        return if (level.dimensionType().hasSkyLight()) ((level.getSkyDarken(partialTick) - 0.2f) / 0.8f).coerceIn(0f, 1f) else 0f
    }

    /** Uses Core's pause-aware nanosecond clock. */
    fun getSmoothTickDouble(): Double = GlobalRenderClockAccessor.invokeGetElapsedNanos() / 50_000_000.0

    private val renderClocks = WeakHashMap<MetaMachine, ClientAnimationClock>()
    private val rotations = WeakHashMap<MetaMachine, Rotation>()
    private class Rotation(var tick: Double, var angle: Double, var speed: Double)

    /** Preserve the machine's current phase when the clock origin changes. */
    fun getContinuousRenderTick(machine: MetaMachine, partialTick: Float): Double {
        val smooth = ConfigHolder.INSTANCE.graphics.enableSmoothAnimations
        val source = if (smooth) getSmoothTickDouble() else machine.offsetTimer.toDouble() + partialTick
        return continuousRenderTick(machine, source, smooth)
    }

    /** Raw sample for animations which own their clock and handle a mode change themselves. */
    fun getSmoothTickDouble(machine: MetaMachine, partialTick: Float): Double =
        if (ConfigHolder.INSTANCE.graphics.enableSmoothAnimations) getSmoothTickDouble() else machine.offsetTimer.toDouble() + partialTick

    internal fun continuousRenderTick(machine: MetaMachine, source: Double, smooth: Boolean): Double = renderClocks.getOrPut(machine, ::ClientAnimationClock).sampleOrStart(source, smooth, source)

    /** Anchor a new rotation rate at the angle reached under the previous one. */
    internal fun rotationDegrees(machine: MetaMachine, tick: Double, speed: Double): Float {
        val state = rotations.getOrPut(machine) { Rotation(tick, (tick * speed) % 360.0, speed) }
        val angle = (state.angle + (tick - state.tick) * state.speed) % 360.0
        if (state.speed != speed) {
            state.tick = tick
            state.angle = angle
            state.speed = speed
        }
        return angle.toFloat()
    }

    // Narrow only a bounded final angle, so float matrices retain sub-frame motion in old worlds.
    fun rotationRadians(angle: Double): Float = angle.IEEErem(2 * PI).toFloat()

    /** Only the RGB tint is applied. */
    fun renderFullBrightModel(
        pose: PoseStack.Pose,
        consumer: VertexConsumer,
        model: BakedModel,
        type: RenderType,
        argb32: Int = -1
    ) {
        ClientUtil.modelRenderer().renderModel(
            pose,
            consumer,
            null,
            model,
            FastColor.ARGB32.red(argb32) / 255f,
            FastColor.ARGB32.green(argb32) / 255f,
            FastColor.ARGB32.blue(argb32) / 255f,
            LightTexture.FULL_BRIGHT,
            OverlayTexture.NO_OVERLAY,
            ModelData.EMPTY,
            type
        )
    }

    fun renderFullBrightModel(
        poseStack: PoseStack,
        buffer: MultiBufferSource,
        modelLocation: ResourceLocation?,
        type: RenderType,
        argb32: Int = -1
    ) = renderFullBrightModel(poseStack.last(), buffer.getBuffer(type), ClientUtil.getBakedModel(modelLocation), type, argb32)

    /** Framebuffer and shader bindings are not preserved. */
    inline fun <T> withSavedRenderState(draw: () -> T): T {
        val shaderBlendMode = BlendModeAccessor.getLastApplied()
        val blend = GL11C.glIsEnabled(GL11C.GL_BLEND)
        val cull = GL11C.glIsEnabled(GL11C.GL_CULL_FACE)
        val depth = GL11C.glIsEnabled(GL11C.GL_DEPTH_TEST)
        val depthMask = GL11C.glGetBoolean(GL11C.GL_DEPTH_WRITEMASK)
        val depthFunc = GL11C.glGetInteger(GL11C.GL_DEPTH_FUNC)
        val srcRgb = GL11C.glGetInteger(GL14C.GL_BLEND_SRC_RGB)
        val dstRgb = GL11C.glGetInteger(GL14C.GL_BLEND_DST_RGB)
        val srcAlpha = GL11C.glGetInteger(GL14C.GL_BLEND_SRC_ALPHA)
        val dstAlpha = GL11C.glGetInteger(GL14C.GL_BLEND_DST_ALPHA)
        val blendEquationRgb = GL11C.glGetInteger(GL20C.GL_BLEND_EQUATION_RGB)
        val blendEquationAlpha = GL11C.glGetInteger(GL20C.GL_BLEND_EQUATION_ALPHA)
        val texture = RenderSystem.getShaderTexture(0)

        return try {
            draw()
        } finally {
            if (RenderSystem.getShaderTexture(0) != texture) RenderSystem.setShaderTexture(0, texture)
            RenderSystem.depthMask(depthMask)
            RenderSystem.depthFunc(depthFunc)
            RenderSystem.blendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha)
            GL20C.glBlendEquationSeparate(blendEquationRgb, blendEquationAlpha)
            // A stale shader cache can overwrite the next draw's explicit blend factors (e.g. the HUD vignette).
            BlendModeAccessor.setLastApplied(shaderBlendMode)
            if (blend) RenderSystem.enableBlend() else RenderSystem.disableBlend()
            if (cull) RenderSystem.enableCull() else RenderSystem.disableCull()
            if (depth) RenderSystem.enableDepthTest() else RenderSystem.disableDepthTest()
        }
    }

    /** `RenderTarget.destroyBuffers` binds framebuffer 0 and the active unit's texture 0; this keeps the caller's three bindings. */
    inline fun withTargetBindings(release: () -> Unit) {
        val read = GL11C.glGetInteger(GL30C.GL_READ_FRAMEBUFFER_BINDING)
        val draw = GL11C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING)
        val texture = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D)
        try {
            release()
        } finally {
            GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, read)
            GlStateManager._glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, draw)
            GlStateManager._bindTexture(texture)
        }
    }

    /** VertexBuffer.upload and BufferSource.endBatch both leave their own array buffer bound. */
    internal inline fun <T> withVertexBindings(action: () -> T): T {
        val vao = GL11C.glGetInteger(GL30C.GL_VERTEX_ARRAY_BINDING)
        val array = GL11C.glGetInteger(GL15C.GL_ARRAY_BUFFER_BINDING)
        return try {
            action()
        } finally {
            BufferUploader.invalidate()
            GlStateManager._glBindVertexArray(vao)
            GlStateManager._glBindBuffer(GL15C.GL_ARRAY_BUFFER, array)
        }
    }

    internal inline fun withTerrainState(draw: () -> Unit) {
        val active = GL11C.glGetInteger(GL13C.GL_ACTIVE_TEXTURE)
        val shader = RenderSystem.getShader()
        val program = GL11C.glGetInteger(GL20C.GL_CURRENT_PROGRAM)
        val overlay = RenderSystem.getShaderTexture(1)
        val lightmap = RenderSystem.getShaderTexture(2)
        // ExtendedShader also binds pack textures beyond the three vanilla units and clears all its samplers.
        val extended = IrisApi.getInstance().isShaderPackInUse
        val units = if (extended) SamplerLimits.get().maxTextureUnits else 3
        MemoryStack.stackPush().use { stack ->
            val textures = stack.mallocInt(units)
            val samplers = if (extended) stack.mallocInt(units) else null
            for (unit in 0 until units) {
                RenderSystem.activeTexture(GL13C.GL_TEXTURE0 + unit)
                textures.put(unit, GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D))
                samplers?.put(unit, GL11C.glGetInteger(GL33C.GL_SAMPLER_BINDING))
            }
            RenderSystem.activeTexture(GL13C.GL_TEXTURE0)
            try {
                withVertexBindings { withSavedRenderState(draw) }
            } finally {
                RenderSystem.setShaderTexture(1, overlay)
                RenderSystem.setShaderTexture(2, lightmap)
                RenderSystem.setShader { shader }
                GlStateManager._glUseProgram(program)
                for (unit in 0 until units) {
                    RenderSystem.activeTexture(GL13C.GL_TEXTURE0 + unit)
                    if (samplers != null) {
                        // Iris can bind directly on its non-DSA path. Synchronize the cache before restoring the caller.
                        GlStateManager._bindTexture(GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D))
                        IrisRenderSystem.bindSamplerToUnit(unit, samplers[unit])
                    }
                    GlStateManager._bindTexture(textures[unit])
                }
                RenderSystem.activeTexture(active)
            }
        }
    }

    /** Also keeps null allocations independent of a bound PBO. */
    inline fun <T> withTightlyPackedPixels(upload: () -> T): T {
        val alignment = GL11C.glGetInteger(GL11C.GL_UNPACK_ALIGNMENT)
        val rowLength = GL11C.glGetInteger(GL11C.GL_UNPACK_ROW_LENGTH)
        val skipPixels = GL11C.glGetInteger(GL11C.GL_UNPACK_SKIP_PIXELS)
        val skipRows = GL11C.glGetInteger(GL11C.GL_UNPACK_SKIP_ROWS)
        val imageHeight = GL11C.glGetInteger(GL12C.GL_UNPACK_IMAGE_HEIGHT)
        val skipImages = GL11C.glGetInteger(GL12C.GL_UNPACK_SKIP_IMAGES)
        val swapBytes = GL11C.glGetInteger(GL11C.GL_UNPACK_SWAP_BYTES)
        val unpackBuffer = GL11C.glGetInteger(GL21C.GL_PIXEL_UNPACK_BUFFER_BINDING)
        try {
            GL15C.glBindBuffer(GL21C.GL_PIXEL_UNPACK_BUFFER, 0)
            GL11C.glPixelStorei(GL11C.GL_UNPACK_ALIGNMENT, 1)
            GL11C.glPixelStorei(GL11C.GL_UNPACK_ROW_LENGTH, 0)
            GL11C.glPixelStorei(GL11C.GL_UNPACK_SKIP_PIXELS, 0)
            GL11C.glPixelStorei(GL11C.GL_UNPACK_SKIP_ROWS, 0)
            GL11C.glPixelStorei(GL12C.GL_UNPACK_IMAGE_HEIGHT, 0)
            GL11C.glPixelStorei(GL12C.GL_UNPACK_SKIP_IMAGES, 0)
            GL11C.glPixelStorei(GL11C.GL_UNPACK_SWAP_BYTES, GL11C.GL_FALSE)
            return upload()
        } finally {
            GL11C.glPixelStorei(GL11C.GL_UNPACK_ALIGNMENT, alignment)
            GL11C.glPixelStorei(GL11C.GL_UNPACK_ROW_LENGTH, rowLength)
            GL11C.glPixelStorei(GL11C.GL_UNPACK_SKIP_PIXELS, skipPixels)
            GL11C.glPixelStorei(GL11C.GL_UNPACK_SKIP_ROWS, skipRows)
            GL11C.glPixelStorei(GL12C.GL_UNPACK_IMAGE_HEIGHT, imageHeight)
            GL11C.glPixelStorei(GL12C.GL_UNPACK_SKIP_IMAGES, skipImages)
            GL11C.glPixelStorei(GL11C.GL_UNPACK_SWAP_BYTES, swapBytes)
            GL15C.glBindBuffer(GL21C.GL_PIXEL_UNPACK_BUFFER, unpackBuffer)
        }
    }

    fun uploadStaticBuffer(builder: BufferBuilder): VertexBuffer {
        val buffer = VertexBuffer(VertexBuffer.Usage.STATIC)
        try {
            withVertexBindings {
                buffer.bind()
                // upload releases the RenderedBuffer before the builder is reused.
                buffer.upload(builder.end())
            }
            return buffer
        } catch (error: Throwable) {
            buffer.close()
            throw error
        }
    }

    /** GameRenderer.reloadShaders only catches IOException; a failing program reaches [onLoad] as null instead of aborting the reload. */
    fun registerShader(event: RegisterShadersEvent, id: ResourceLocation, format: VertexFormat, onLoad: (ShaderInstance?) -> Unit) =
        registerShader(event, id, { ShaderInstance(event.resourceProvider, id, format) }, onLoad)

    fun registerShader(event: RegisterShadersEvent, id: ResourceLocation, create: () -> ShaderInstance, onLoad: (ShaderInstance?) -> Unit) {
        val shader = try {
            create()
        } catch (error: Exception) {
            GTLAdditions.LOGGER.error("Unable to load shader {}", id, error)
            onLoad(null)
            return
        }

        event.registerShader(shader) { loaded ->
            try {
                onLoad(loaded)
            } catch (error: Exception) {
                GTLAdditions.LOGGER.error("Unable to apply shader {}", id, error)
                onLoad(null)
            }
        }
    }

    private val stagingBuilders = ArrayDeque<BufferBuilder>()

    /** 1.20.1 never frees a BufferBuilder's native memory; one-off meshes borrow builders that live for the process. */
    fun <T> withStagingBuilder(build: (BufferBuilder) -> T): T {
        val builder = stagingBuilders.removeLastOrNull() ?: BufferBuilder(256)
        try {
            return build(builder).also { stagingBuilders.addLast(builder) }
        } catch (error: Throwable) {
            if (!builder.building() || runCatching { builder.end().release() }.isSuccess) stagingBuilders.addLast(builder)
            throw error
        }
    }

    fun releaseBuffers(buffers: Iterable<VertexBuffer>?) {
        buffers?.forEach(VertexBuffer::close)
    }

    /** Unbinds rather than restoring an earlier VBO. */
    inline fun <T> withBoundBuffer(buffer: VertexBuffer, draw: () -> T): T {
        buffer.bind()
        return try {
            draw()
        } finally {
            VertexBuffer.unbind()
        }
    }

    private var batchedShader: ShaderInstance? = null

    internal inline fun <T> withShaderBatch(shader: ShaderInstance, enabled: Boolean, draw: () -> T): T {
        if (!enabled || batchedShader === shader) return draw()
        RenderSystem.assertOnRenderThread()
        val previous = batchedShader
        batchedShader = shader
        return try {
            draw()
        } finally {
            batchedShader = previous
            shader.clear()
        }
    }

    @JvmStatic
    fun shouldDeferShaderClear(shader: ShaderInstance): Boolean = batchedShader === shader

    inline fun <T> withRenderType(type: RenderType, draw: () -> T): T {
        type.setupRenderState()
        return try {
            draw()
        } finally {
            type.clearRenderState()
        }
    }

    /**
     * Generates random rotation parameters with uniformly distributed axis and speed
     *
     * @param random   Random source for generating rotation parameters
     * @param minSpeed Minimum rotation speed in degrees per tick
     * @param maxSpeed Maximum rotation speed in degrees per tick
     * @return Rotation parameters containing axis, speed, and offset
     */
    fun createRandomRotation(random: RandomSource, minSpeed: Float, maxSpeed: Float): RotationParams {
        val theta = random.nextFloat() * 2.0f * Math.PI.toFloat()
        val phi = acos((2.0f * random.nextFloat() - 1.0f).toDouble()).toFloat()

        val rotationAxis = Vector3f(
            (sin(phi.toDouble()) * cos(theta.toDouble())).toFloat(),
            (sin(phi.toDouble()) * sin(theta.toDouble())).toFloat(),
            cos(phi.toDouble()).toFloat()
        )

        // Use square root distribution to concentrate speeds in the middle range, avoiding extreme fast rotation
        val speedFactor = sqrt(random.nextFloat().toDouble()).toFloat()
        val rotationSpeed = minSpeed + speedFactor * (maxSpeed - minSpeed)
        val rotationOffset = random.nextFloat() * 360f
        return RotationParams(rotationAxis, rotationSpeed, rotationOffset)
    }

    /**
     * Renders a model performing circular motion using a pre-obtained VertexConsumer and BakedModel
     * Use this for batch rendering multiple models with the same RenderType
     *
     * @param poseStack     Pose stack for transformations
     * @param vertexConsumer Pre-obtained vertex consumer (for batch rendering)
     * @param bakedModel    Pre-obtained baked model (for batch rendering)
     * @param motionParams  Parameters defining the circular motion
     * @param tick          Current tick with partial ticks for animation
     * @param size          Scale size of the model
     * @param argb32        ARGB32 color value for tinting
     * @param type          Render type to use
     * @param faceMotion    If true, rotate the model to face the direction of motion
     * @param additionalRotation Optional additional rotation to apply after positioning
     * @param centered      If true, center the model at the orbit position (offsets by -0.5 in all axes after scaling)
     */
    fun renderCircularMotionModelDirect(
        poseStack: PoseStack,
        vertexConsumer: VertexConsumer,
        bakedModel: BakedModel,
        motionParams: CircularMotionParams,
        tick: Double,
        size: Float = 1.0f,
        argb32: Int = 0xFFFFFFFF.toInt(),
        type: RenderType,
        faceMotion: Boolean = true,
        additionalRotation: Quaternionf? = null,
        centered: Boolean = false
    ) {
        val position = motionParams.getPosition(tick)

        poseStack.withPose {
            translate(position.x, position.y, position.z)

            if (faceMotion) {
                val facingAngle = motionParams.getFacingAngle(tick)
                mulPose(Quaternionf().fromAxisAngleDeg(0f, 1f, 0f, facingAngle + 90f))
            }

            if (additionalRotation != null) {
                mulPose(additionalRotation)
            }

            scale(size, size, size)

            if (centered) {
                translate(-0.5, -0.5, -0.5)
            }

            renderFullBrightModel(last(), vertexConsumer, bakedModel, type, argb32)
        }
    }

    fun renderOrbitRing(
        poseStack: PoseStack,
        buffer: MultiBufferSource,
        motionParams: CircularMotionParams,
        segments: Int = 128
    ) {
        poseStack.withPose {
            val center = motionParams.centerPos
            translate(center.x, center.y, center.z)

            val tiltAngleRad = Math.toRadians(motionParams.tiltAngle.toDouble()).toFloat()
            val tiltDir = motionParams.tiltDirection
            mulPose(Quaternionf().fromAxisAngleRad(tiltDir.x, tiltDir.y, tiltDir.z, tiltAngleRad))

            val vertexConsumer = buffer.getBuffer(GTRenderTypes.getLightRing())
            val matrix = last().pose()

            val radius = motionParams.radius
            val lineWidth = 1.5f

            for (i in 0..<segments) {
                val angle1 = (2 * Math.PI * i / segments).toFloat()
                val angle2 = (2 * Math.PI * (i + 1) / segments).toFloat()

                val cos1 = Mth.cos(angle1)
                val sin1 = Mth.sin(angle1)
                val cos2 = Mth.cos(angle2)
                val sin2 = Mth.sin(angle2)

                val x1 = radius * cos1
                val z1 = radius * sin1
                val x2 = radius * cos2
                val z2 = radius * sin2

                val perpX1 = -sin1 * lineWidth
                val perpZ1 = cos1 * lineWidth
                val perpX2 = -sin2 * lineWidth
                val perpZ2 = cos2 * lineWidth

                vertexConsumer.vertex(matrix, x1 - perpX1, 0f, z1 - perpZ1)
                    .color(255, 255, 255, 200)
                    .uv(0f, 0f)
                    .endVertex()

                vertexConsumer.vertex(matrix, x1 + perpX1, 0f, z1 + perpZ1)
                    .color(255, 255, 255, 200)
                    .uv(1f, 0f)
                    .endVertex()

                vertexConsumer.vertex(matrix, x2 + perpX2, 0f, z2 + perpZ2)
                    .color(255, 255, 255, 200)
                    .uv(1f, 1f)
                    .endVertex()

                vertexConsumer.vertex(matrix, x2 - perpX2, 0f, z2 - perpZ2)
                    .color(255, 255, 255, 200)
                    .uv(0f, 1f)
                    .endVertex()
            }
        }
    }

    class SmoothAnimationTimer {
        private var startTick: Double = getSmoothTickDouble()

        fun reset() {
            startTick = getSmoothTickDouble()
        }

        /**
         * @param durationMillis Animation duration (milliseconds)
         * @return Current progress, range 0.0 to 1.0
         */
        fun getProgress(durationMillis: Long): Float {
            val durationTicks = durationMillis / 50.0 // 1 tick = 50ms
            val elapsedTicks = getSmoothTickDouble() - startTick
            return (elapsedTicks / durationTicks).coerceIn(0.0, 1.0).toFloat()
        }
    }
}
