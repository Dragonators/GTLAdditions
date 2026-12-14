package com.gtladd.gtladditions.client.render.gl

import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.client.render.gl.RenderConfig.Limit
import com.gtladd.gtladditions.client.render.gl.RenderConfig.Option
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.lwjgl.opengl.EXTTextureFilterAnisotropic
import org.lwjgl.opengl.GL11C

@OnlyIn(Dist.CLIENT)
internal object RenderFeatures {
    private val caps = RenderCapabilities
    private val config = RenderConfig.INSTANCE
    private val advanced = config.advanced
    private val limit = advanced.capabilityLimit
    private val profile = config.profile
    private val auto = profile == RenderConfig.Profile.AUTO
    private val allow43 = limit != Limit.CORE_33
    private val allow45 = limit == Limit.NATIVE || limit == Limit.CORE_45

    val textureStorage = auto && allow43 && advanced.textureStorage == Option.ON && caps.textureStorage
    val directStateAccess = auto && allow45 && advanced.directStateAccess == Option.ON && caps.directStateAccess
    val compute = auto && allow43 && advanced.lightHunterCompute == Option.ON && caps.compute
    val shaderDrawParameters = auto && limit == Limit.NATIVE && advanced.shellMultiDraw == Option.ON && caps.shaderDrawParameters

    // Same-format copies preserve packed floating-point depth on affected NVIDIA drivers (issue #50).
    val copyImage = allow43 && advanced.copyImage == Option.ON && caps.copyImage
    val maxAnisotropy = if (auto && limit == Limit.NATIVE && caps.anisotropicFiltering) {
        GL11C.glGetFloat(EXTTextureFilterAnisotropic.GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT)
    } else {
        1f
    }

    init {
        GTLAdditions.LOGGER.info(
            "{} | {} ShaderDrawParameters={} | limits 2D={} 3D={} cube={} layers={} attachments={} drawBuffers={} UBO={}",
            caps.description(),
            description(),
            shaderDrawParameters,
            caps.maxTextureSize,
            caps.max3DTextureSize,
            caps.maxCubeMapSize,
            caps.maxArrayLayers,
            caps.maxColorAttachments,
            caps.maxDrawBuffers,
            caps.maxUniformBlockSize
        )
    }

    fun description() = "profile=$profile limit=$limit | Compute=$compute DSA=$directStateAccess TexStorage=$textureStorage CopyImage=$copyImage"
}
