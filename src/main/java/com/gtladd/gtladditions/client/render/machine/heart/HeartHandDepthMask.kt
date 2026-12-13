package com.gtladd.gtladditions.client.render.machine.heart

import com.gtladd.gtladditions.client.RenderUtils
import com.gtladd.gtladditions.client.render.gl.FixedRenderTarget
import com.gtladd.gtladditions.client.render.gl.InactiveSamplers
import com.gtladd.gtladditions.client.render.gl.TextureOperations
import com.gtladd.gtladditions.client.render.scene.SceneScheduler
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import net.irisshaders.iris.targets.RenderTargets
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.ShaderInstance
import org.joml.Matrix4f
import org.lwjgl.opengl.GL13C

object HeartHandDepthMask {
    private val identity = Matrix4f()
    private var beforeTranslucent: FixedRenderTarget? = null
    private var mask: RenderTarget? = null
    private var solidHand = false
    private var translucentHand = false
    private var translucentCaptured = false
    private var ready = false

    fun beginFrame() {
        solidHand = false
        translucentHand = false
        translucentCaptured = false
        ready = false
    }

    fun isReady(): Boolean = ready

    fun textureId(): Int = if (ready && (solidHand || translucentHand)) mask?.colorTextureId ?: 0 else 0

    fun bind(shader: ShaderInstance, texture: Int) {
        shader.getUniform("SceneHandMaskEnabled")?.set(if (texture != 0) 1 else 0)
        shader.getUniform("SceneHandMask")?.set(4) ?: return
        val active = GlStateManager._getActiveTexture()
        RenderSystem.activeTexture(GL13C.GL_TEXTURE4)
        GlStateManager._bindTexture(if (texture != 0) texture else InactiveSamplers.color)
        RenderSystem.activeTexture(active)
    }

    @JvmStatic
    fun beginSolidHand() {
        if (SceneScheduler.needsHandMask()) solidHand = true
    }

    @JvmStatic
    fun beginTranslucentHand() {
        if (!SceneScheduler.needsHandMask()) return
        translucentHand = true
        translucentCaptured = false
        if (HeartBlackHoleShaders.handMaskShader == null) return
        val main = Minecraft.getInstance().mainRenderTarget
        HeartBlackHoleRenderState.withSavedState {
            ensureTargets(main)
            beforeTranslucent!!.copyDepthFrom(main)
            translucentCaptured = true
        }
    }

    @JvmStatic
    fun finishFrame(renderTargets: RenderTargets) {
        if (!SceneScheduler.needsHandMask()) return
        if (!solidHand && !translucentHand) {
            ready = true
            return
        }

        val shader = HeartBlackHoleShaders.handMaskShader ?: return
        val main = Minecraft.getInstance().mainRenderTarget
        HeartBlackHoleRenderState.withSavedState {
            ensureTargets(main)
            if (translucentHand && !translucentCaptured) return@withSavedState
            if (!HeartBlackHoleFramebuffer.bindForDraw(mask!!)) return@withSavedState
            HeartBlackHoleRenderState.prepareColorWrite()
            RenderSystem.disableDepthTest()
            RenderSystem.disableCull()
            RenderSystem.disableBlend()
            // These snapshots bracket only the solid hand, before any translucent world draws.
            shader.setSampler("SolidBeforeDepthSampler", renderTargets.depthTextureNoHand.textureId)
            shader.setSampler("SolidAfterDepthSampler", renderTargets.depthTextureNoTranslucents.textureId)
            shader.setSampler(
                "TranslucentBeforeDepthSampler",
                if (translucentHand) beforeTranslucent!!.depthTextureId else renderTargets.depthTexture
            )
            shader.setSampler("TranslucentAfterDepthSampler", renderTargets.depthTexture)
            shader.getUniform("SolidHandEnabled")?.set(if (solidHand) 1f else 0f)
            shader.getUniform("TranslucentHandEnabled")?.set(if (translucentHand) 1f else 0f)
            try {
                RenderUtils.withBoundBuffer(HeartBlackHoleQuadBuffers.screenQuadBuffer) {
                    HeartBlackHoleQuadBuffers.screenQuadBuffer.drawWithShader(identity, identity, shader)
                }
                ready = true
            } finally {
                shader.clear()
            }
        }
    }

    @JvmStatic
    fun destroy() {
        beforeTranslucent?.destroyBuffers()
        mask?.destroyBuffers()
        beforeTranslucent = null
        mask = null
        beginFrame()
    }

    private fun ensureTargets(main: RenderTarget) {
        val current = beforeTranslucent
        val format = TextureOperations.depthFormat(main.depthTextureId)
        if (current != null &&
            current.viewWidth == main.viewWidth &&
            current.viewHeight == main.viewHeight &&
            current.depthFormat == format
        ) {
            return
        }

        val nextBefore = FixedRenderTarget(main.viewWidth, main.viewHeight, depthFormat = format)
        val nextMask = try {
            FixedRenderTarget(main.viewWidth, main.viewHeight)
        } catch (exception: Exception) {
            nextBefore.destroyBuffers()
            throw exception
        }

        beforeTranslucent?.destroyBuffers()
        mask?.destroyBuffers()
        beforeTranslucent = nextBefore
        mask = nextMask
        translucentCaptured = false
        ready = false
    }
}
