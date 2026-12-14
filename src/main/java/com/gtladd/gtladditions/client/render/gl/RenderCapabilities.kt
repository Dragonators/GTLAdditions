package com.gtladd.gtladditions.client.render.gl

import com.mojang.blaze3d.systems.RenderSystem
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL12C
import org.lwjgl.opengl.GL13C
import org.lwjgl.opengl.GL20C
import org.lwjgl.opengl.GL30C
import org.lwjgl.opengl.GL31C
import org.lwjgl.opengl.GL32C
import org.lwjgl.opengl.KHRDebug
import org.lwjgl.opengl.KHRNoError

@OnlyIn(Dist.CLIENT)
internal object RenderCapabilities {
    init {
        RenderSystem.assertOnRenderThread()
    }

    private val caps = GL.getCapabilities()
    val renderer = GL11C.glGetString(GL11C.GL_RENDERER)
    val version = GL11C.glGetString(GL11C.GL_VERSION)
    val glVersion = GL11C.glGetInteger(GL30C.GL_MAJOR_VERSION) * 10 + GL11C.glGetInteger(GL30C.GL_MINOR_VERSION)

    init {
        check(caps.OpenGL33) { "GTLAdditions requires OpenGL 3.3 Core. Detected $version on $renderer." }
    }

    val coreProfile = GL11C.glGetInteger(GL32C.GL_CONTEXT_PROFILE_MASK) and GL32C.GL_CONTEXT_CORE_PROFILE_BIT != 0
    val flags = GL11C.glGetInteger(GL30C.GL_CONTEXT_FLAGS)
    val noError = flags and KHRNoError.GL_CONTEXT_FLAG_NO_ERROR_BIT_KHR != 0
    val debug = flags and KHRDebug.GL_CONTEXT_FLAG_DEBUG_BIT != 0
    val debugOutput = caps.OpenGL43 || caps.GL_KHR_debug

    val textureStorage = caps.OpenGL42 || caps.GL_ARB_texture_storage
    val compute = caps.OpenGL43
    val copyImage = (caps.OpenGL43 || caps.GL_ARB_copy_image) && caps.glCopyImageSubData != 0L
    val directStateAccess = caps.OpenGL45 || caps.GL_ARB_direct_state_access
    val shaderDrawParameters = caps.GL_ARB_shader_draw_parameters
    val anisotropicFiltering = caps.GL_EXT_texture_filter_anisotropic || caps.GL_ARB_texture_filter_anisotropic || caps.OpenGL46

    val maxTextureSize = GL11C.glGetInteger(GL11C.GL_MAX_TEXTURE_SIZE)
    val max3DTextureSize = GL11C.glGetInteger(GL12C.GL_MAX_3D_TEXTURE_SIZE)
    val maxCubeMapSize = GL11C.glGetInteger(GL13C.GL_MAX_CUBE_MAP_TEXTURE_SIZE)
    val maxArrayLayers = GL11C.glGetInteger(GL30C.GL_MAX_ARRAY_TEXTURE_LAYERS)
    val maxColorAttachments = GL11C.glGetInteger(GL30C.GL_MAX_COLOR_ATTACHMENTS)
    val maxDrawBuffers = GL11C.glGetInteger(GL20C.GL_MAX_DRAW_BUFFERS)
    val maxUniformBlockSize = GL11C.glGetInteger(GL31C.GL_MAX_UNIFORM_BLOCK_SIZE)

    fun description() = "$renderer | GL $version | Core=$coreProfile flags=0x${flags.toString(16)} NO_ERROR=$noError DEBUG=$debug debugOutput=$debugOutput"
}
