package com.gtladd.gtladditions.client.render.scene

import com.gtladd.gtladditions.api.client.scene.SceneDepth
import com.gtladd.gtladditions.client.render.gl.RenderFeatures
import com.gtladd.gtladditions.client.render.gl.TextureOperations
import com.gtladd.gtladditions.client.render.machine.heart.HeartBlackHoleRenderState
import com.gtladd.gtladditions.client.render.machine.heart.HeartLayerImages
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.renderer.ShaderInstance
import org.joml.Matrix4f
import org.joml.Matrix4fc
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL30C
import org.lwjgl.opengl.GL43C

/** The main colour and depth attachments are borrowed; this object never deletes them. */
internal object SceneTargets {
    private var width = 0
    private var height = 0
    private var depthCopyFramebuffer = 0
    private var composeFramebuffer = 0
    private var targetFramebuffer = 0
    private var targetColor = 0
    private var sourceFormat = 0
    private var stencil = false

    /** `D_o`, `D_t`: the main depth's own format, so a copy samples exactly like the live buffer it is compared with. */
    var opaqueDepth = 0
        private set
    var translucentDepth = 0
        private set

    var composedDepth = 0
        private set

    var sampledDepth = 0
        private set
    var generation = 0
        private set

    /** [source] is the main depth texture. Its format is queried each time: a reallocation may keep the texture name. */
    fun ensure(width: Int, height: Int, source: Int, stencil: Boolean) {
        val format = TextureOperations.depthFormat(source)
        if (composedDepth != 0 &&
            width == this.width &&
            height == this.height &&
            format == sourceFormat &&
            stencil == this.stencil
        ) {
            return
        }

        close()
        try {
            this.width = width
            this.height = height
            sourceFormat = format
            this.stencil = stencil
            opaqueDepth = TextureOperations.createDepth(width, height, format)
            translucentDepth = TextureOperations.createDepth(width, height, format)
            composedDepth = TextureOperations.createDepth(width, height, if (stencil) GL30C.GL_DEPTH32F_STENCIL8 else GL30C.GL_DEPTH_COMPONENT32F)
            sampledDepth = TextureOperations.create2D(width, height, GL30C.GL_R32F, GL11C.GL_RED, GL11C.GL_FLOAT)
            if (!RenderFeatures.copyImage) {
                depthCopyFramebuffer = GL30C.glGenFramebuffers()
                withFramebuffer(depthCopyFramebuffer) {
                    GL11C.glReadBuffer(GL11C.GL_NONE)
                    GL11C.glDrawBuffer(GL11C.GL_NONE)
                    attachCopyTarget(opaqueDepth)
                    check(GL30C.glCheckFramebufferStatus(GL30C.GL_FRAMEBUFFER) == GL30C.GL_FRAMEBUFFER_COMPLETE) {
                        "Incomplete depth copy framebuffer"
                    }
                }
            }
            composeFramebuffer = GL30C.glGenFramebuffers()
            targetFramebuffer = GL30C.glGenFramebuffers()
            withFramebuffer(composeFramebuffer) {
                GL30C.glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL11C.GL_TEXTURE_2D, sampledDepth, 0)
                GL30C.glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, depthAttachment(), GL11C.GL_TEXTURE_2D, composedDepth, 0)
                check(GL30C.glCheckFramebufferStatus(GL30C.GL_FRAMEBUFFER) == GL30C.GL_FRAMEBUFFER_COMPLETE) {
                    "Incomplete scene depth framebuffer"
                }
            }
        } catch (error: Exception) {
            close()
            throw error
        }

        generation++
    }

    private val packedDepth: Boolean
        get() = TextureOperations.hasStencil(sourceFormat)

    private fun attachCopyTarget(texture: Int) {
        val attachment = if (packedDepth) GL30C.GL_DEPTH_STENCIL_ATTACHMENT else GL30C.GL_DEPTH_ATTACHMENT
        GL30C.glFramebufferTexture2D(GL30C.GL_DRAW_FRAMEBUFFER, attachment, GL11C.GL_TEXTURE_2D, texture, 0)
    }

    /** Copy at native precision. CopyTexSubImage can round D24 and corrupt packed floating-point depth (issue #50). */
    fun copyDepth(framebuffer: Int, source: Int, target: Int) {
        if (RenderFeatures.copyImage) {
            GL43C.glCopyImageSubData(source, GL11C.GL_TEXTURE_2D, 0, 0, 0, 0, target, GL11C.GL_TEXTURE_2D, 0, 0, 0, 0, width, height, 1)
            return
        }

        withFramebuffer(depthCopyFramebuffer) {
            GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, framebuffer)
            attachCopyTarget(target)
            val bits = if (packedDepth) GL11C.GL_DEPTH_BUFFER_BIT or GL11C.GL_STENCIL_BUFFER_BIT else GL11C.GL_DEPTH_BUFFER_BIT
            val scissor = GL11C.glIsEnabled(GL11C.GL_SCISSOR_TEST)
            if (scissor) GL11C.glDisable(GL11C.GL_SCISSOR_TEST)
            try {
                GL30C.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, bits, GL11C.GL_NEAREST)
            } finally {
                if (scissor) GL11C.glEnable(GL11C.GL_SCISSOR_TEST)
            }
        }
    }

    /**
     * Without [excludeTranslucent] (Fabulous) `D_comp = D_m`. Nothing writes depth between this pass and the ordered
     * draws, so `D_comp` and its R32F copy agree.
     */
    fun compose(
        shader: ShaderInstance,
        scene: Int,
        opaque: Int,
        translucent: Int,
        excludeTranslucent: Boolean,
        projection: Matrix4fc,
        jittered: Boolean
    ): SceneDepth {
        HeartBlackHoleRenderState.withSavedState {
            GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, composeFramebuffer)
            RenderSystem.viewport(0, 0, width, height)
            RenderSystem.disableBlend()
            RenderSystem.disableCull()
            RenderSystem.enableDepthTest()
            RenderSystem.depthFunc(GL11C.GL_ALWAYS)
            RenderSystem.depthMask(true)
            RenderSystem.colorMask(true, true, true, true)
            shader.setSampler("SceneDepthIn", scene)
            // Fabulous omits both copies. Keep its inactive samplers on the initialized main depth.
            shader.setSampler("OpaqueDepth", if (excludeTranslucent) opaque else scene)
            shader.setSampler("TranslucentDepth", if (excludeTranslucent) translucent else scene)
            shader.getUniform("ExcludeTranslucent")?.set(if (excludeTranslucent) 1 else 0)
            HeartLayerImages.drawQuad(shader)
        }

        return SceneDepthState(sampledDepth, width, height, projection, jittered, generation)
    }

    /**
     * [mask] is the completed hand mask; with 0 the stencil is only cleared. The stencil state is left to the caller's
     * scope, set through RenderSystem like its restore.
     */
    fun writeHandStencil(mask: Int, program: ShaderInstance?) {
        HeartBlackHoleRenderState.withSavedState {
            GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, composeFramebuffer)
            RenderSystem.viewport(0, 0, width, height)
            RenderSystem.stencilMask(0xFF)
            RenderSystem.clearStencil(0)
            GlStateManager._clear(GL11C.GL_STENCIL_BUFFER_BIT, false)
            if (mask != 0 && program != null) {
                GL11C.glEnable(GL11C.GL_STENCIL_TEST)
                RenderSystem.stencilFunc(GL11C.GL_ALWAYS, 1, 0xFF)
                RenderSystem.stencilOp(GL11C.GL_KEEP, GL11C.GL_KEEP, GL11C.GL_REPLACE)
                RenderSystem.disableDepthTest()
                RenderSystem.depthMask(false)
                RenderSystem.colorMask(false, false, false, false)
                RenderSystem.disableBlend()
                RenderSystem.disableCull()
                program.setSampler("SceneHandMask", mask)
                HeartLayerImages.drawQuad(program)
            }
        }
    }

    fun testHandStencil(written: Boolean) {
        if (!written) return GL11C.glDisable(GL11C.GL_STENCIL_TEST)
        GL11C.glEnable(GL11C.GL_STENCIL_TEST)
        RenderSystem.stencilFunc(GL11C.GL_EQUAL, 0, 0xFF)
        RenderSystem.stencilOp(GL11C.GL_KEEP, GL11C.GL_KEEP, GL11C.GL_KEEP)
        RenderSystem.stencilMask(0)
    }

    /**
     * The colour is attached on every call: a GUI-scale change recreates the main target at the same size and may hand the
     * new texture the old name.
     */
    fun bindTarget(color: Int) {
        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, targetFramebuffer)
        GL30C.glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL11C.GL_TEXTURE_2D, color, 0)
        if (targetColor != color) {
            GL30C.glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, depthAttachment(), GL11C.GL_TEXTURE_2D, composedDepth, 0)
            check(GL30C.glCheckFramebufferStatus(GL30C.GL_FRAMEBUFFER) == GL30C.GL_FRAMEBUFFER_COMPLETE) {
                "Incomplete scene composition framebuffer"
            }

            targetColor = color
        }

        RenderSystem.viewport(0, 0, width, height)
    }

    /** A borrowed view that owns nothing and is never destroyed. */
    fun composition(color: Int): RenderTarget = compositionView.also { view ->
        view.color = color
        view.width = width
        view.height = height
        view.viewWidth = width
        view.viewHeight = height
        view.frameBufferId = targetFramebuffer
    }

    private val compositionView = CompositionView()

    private class CompositionView : RenderTarget(false) {
        var color = 0

        override fun bindWrite(setViewport: Boolean) = bindTarget(color)
    }

    fun close() {
        for (texture in intArrayOf(opaqueDepth, translucentDepth, composedDepth, sampledDepth)) {
            if (texture != 0) GlStateManager._deleteTexture(texture)
        }

        if (depthCopyFramebuffer != 0) GL30C.glDeleteFramebuffers(depthCopyFramebuffer)
        if (composeFramebuffer != 0) GL30C.glDeleteFramebuffers(composeFramebuffer)
        if (targetFramebuffer != 0) GL30C.glDeleteFramebuffers(targetFramebuffer)
        opaqueDepth = 0
        translucentDepth = 0
        composedDepth = 0
        sampledDepth = 0
        depthCopyFramebuffer = 0
        composeFramebuffer = 0
        targetFramebuffer = 0
        targetColor = 0
        sourceFormat = 0
        stencil = false
        width = 0
        height = 0
    }

    private fun depthAttachment() = if (stencil) GL30C.GL_DEPTH_STENCIL_ATTACHMENT else GL30C.GL_DEPTH_ATTACHMENT

    private inline fun withFramebuffer(framebuffer: Int, action: () -> Unit) {
        val read = GL11C.glGetInteger(GL30C.GL_READ_FRAMEBUFFER_BINDING)
        val draw = GL11C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING)
        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, framebuffer)
        try {
            action()
        } finally {
            GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, read)
            GlStateManager._glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, draw)
        }
    }
}

internal class SceneDepthState(
    override val texture: Int,
    override val width: Int,
    override val height: Int,
    projection: Matrix4fc,
    override val jittered: Boolean,
    override val generation: Int
) : SceneDepth {
    override val originX = 0
    override val originY = 0
    override val inverseProjection: Matrix4f = Matrix4f(projection).invert()
    override val translucentTerrain = false

    override fun bind(shader: ShaderInstance) {
        shader.setSampler("SceneDepth", texture)
        shader.getUniform("SceneSize")?.set(width.toFloat(), height.toFloat())
        shader.getUniform("SceneViewport")?.set(originX.toFloat(), originY.toFloat())
        shader.getUniform("SceneInverseProjection")?.set(inverseProjection)
    }
}
