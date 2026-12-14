package com.gtladd.gtladditions.client.render.gl

import com.gtladd.gtladditions.client.RenderUtils
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.platform.GlStateManager
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL30C
import org.lwjgl.opengl.GL45C

@OnlyIn(Dist.CLIENT)
internal class FixedRenderTarget(
    width: Int,
    height: Int,
    colorFormat: Int = GL11C.GL_RGBA8,
    filter: Int = GL11C.GL_NEAREST,
    val depthFormat: Int = 0
) : RenderTarget(depthFormat != 0) {
    init {
        this.width = width
        this.height = height
        viewWidth = width
        viewHeight = height
        filterMode = filter
        setClearColor(0f, 0f, 0f, 0f)
        try {
            val external = if (colorFormat == GL30C.GL_RG32F) GL30C.GL_RG else GL11C.GL_RGBA
            val type = if (colorFormat == GL11C.GL_RGBA8) GL11C.GL_UNSIGNED_BYTE else GL11C.GL_FLOAT
            colorTextureId = TextureOperations.create2D(width, height, colorFormat, external, type, filter = filter)
            if (useDepth) depthBufferId = TextureOperations.createDepth(width, height, depthFormat)
            val attachment = if (isStencilEnabled) GL30C.GL_DEPTH_STENCIL_ATTACHMENT else GL30C.GL_DEPTH_ATTACHMENT
            if (RenderFeatures.directStateAccess) {
                frameBufferId = GL45C.glCreateFramebuffers()
                GL45C.glNamedFramebufferTexture(frameBufferId, GL30C.GL_COLOR_ATTACHMENT0, colorTextureId, 0)
                if (useDepth) GL45C.glNamedFramebufferTexture(frameBufferId, attachment, depthBufferId, 0)
                check(GL45C.glCheckNamedFramebufferStatus(frameBufferId, GL30C.GL_FRAMEBUFFER) == GL30C.GL_FRAMEBUFFER_COMPLETE)
            } else {
                frameBufferId = GL30C.glGenFramebuffers()
                RenderUtils.withTargetBindings {
                    GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, frameBufferId)
                    GL30C.glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL11C.GL_TEXTURE_2D, colorTextureId, 0)
                    if (useDepth) GL30C.glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, attachment, GL11C.GL_TEXTURE_2D, depthBufferId, 0)
                    checkStatus()
                }
            }
        } catch (error: Throwable) {
            RenderUtils.withTargetBindings { destroyBuffers() }
            throw error
        }
    }

    override fun isStencilEnabled() = TextureOperations.hasStencil(depthFormat)
}
