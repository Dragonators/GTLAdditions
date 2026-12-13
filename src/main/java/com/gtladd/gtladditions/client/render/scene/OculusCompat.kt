package com.gtladd.gtladditions.client.render.scene

import com.mojang.blaze3d.systems.RenderSystem
import net.irisshaders.iris.gl.blending.BlendModeStorage
import net.irisshaders.iris.gl.blending.DepthColorStorage
import net.minecraft.client.Minecraft
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL14C

@OnlyIn(Dist.CLIENT)
object OculusCompat {
    private fun bindOutput() = Minecraft.getInstance().mainRenderTarget.bindWrite(false)

    fun withDirectMainTargetPass(draw: () -> Unit) {
        bindOutput()
        resetIndependentBufferBlendState()
        unlockDepthColorIfLocked()
        try {
            draw()
        } finally {
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f)
            RenderSystem.colorMask(true, true, true, true)
            RenderSystem.depthMask(true)
            RenderSystem.disableBlend()
            RenderSystem.defaultBlendFunc()
            RenderSystem.enableCull()
            bindOutput()
        }
    }

    private fun unlockDepthColorIfLocked() {
        if (DepthColorStorage.isDepthColorLocked()) {
            DepthColorStorage.unlockDepthColor()
        }
    }

    private fun resetIndependentBufferBlendState() {
        if (BlendModeStorage.isBlendLocked()) {
            BlendModeStorage.restoreBlend()
        }

        // Non-indexed state applies to every draw buffer, including those overridden independently by a shader pack.
        // The Minecraft cache can already contain the defaults for buffer 0.
        RenderSystem.disableBlend()
        RenderSystem.defaultBlendFunc()
        GL11C.glDisable(GL11C.GL_BLEND)
        GL14C.glBlendFuncSeparate(GL11C.GL_SRC_ALPHA, GL11C.GL_ONE_MINUS_SRC_ALPHA, GL11C.GL_ONE, GL11C.GL_ZERO)
    }
}
