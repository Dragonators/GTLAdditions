package com.gtladd.gtladditions.client.render.gl

import com.gtladd.gtladditions.client.RenderUtils
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.platform.NativeImage
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.lwjgl.opengl.EXTTextureFilterAnisotropic
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL12C
import org.lwjgl.opengl.GL13C
import org.lwjgl.opengl.GL30C
import org.lwjgl.opengl.GL42C
import org.lwjgl.opengl.GL45C
import org.lwjgl.system.MemoryUtil
import java.nio.ByteBuffer

@OnlyIn(Dist.CLIENT)
internal object TextureOperations {
    private val named = RenderFeatures.directStateAccess

    fun create2D(
        width: Int,
        height: Int,
        internalFormat: Int = GL11C.GL_RGBA8,
        format: Int = GL11C.GL_RGBA,
        type: Int = GL11C.GL_UNSIGNED_BYTE,
        pixels: ByteBuffer? = null,
        filter: Int = GL11C.GL_NEAREST,
        wrapS: Int = GL12C.GL_CLAMP_TO_EDGE,
        wrapT: Int = wrapS,
        anisotropy: Float = 1f
    ): Int = create(GL11C.GL_TEXTURE_2D, width, height, 1, internalFormat, pixels != null) { id, immutable ->
        val levels = mipLevels(width, height, filter)
        if (immutable) {
            if (named) {
                GL45C.glTextureStorage2D(id, levels, internalFormat, width, height)
            } else {
                GL42C.glTexStorage2D(GL11C.GL_TEXTURE_2D, levels, internalFormat, width, height)
            }
            if (pixels != null) upload(id, width, height, format, type, pixels)
        } else {
            GL11C.glTexImage2D(GL11C.GL_TEXTURE_2D, 0, internalFormat, width, height, 0, format, type, pixels)
        }
        configure(id, GL11C.GL_TEXTURE_2D, levels, filter, wrapS, wrapT, anisotropy)
    }

    fun uploadImage(image: NativeImage, repeat: Boolean, filter: Int): Int {
        val pixels = MemoryUtil.memAlloc(image.width * image.height * 4)
        try {
            pixels.asIntBuffer().put(image.pixelsRGBA)
            return create2D(
                image.width,
                image.height,
                pixels = pixels,
                filter = filter,
                wrapS = if (repeat) GL11C.GL_REPEAT else GL12C.GL_CLAMP_TO_EDGE
            )
        } finally {
            MemoryUtil.memFree(pixels)
        }
    }

    fun create3D(
        target: Int,
        width: Int,
        height: Int,
        depth: Int,
        internalFormat: Int,
        format: Int,
        type: Int,
        pixels: ByteBuffer? = null,
        filter: Int = GL11C.GL_NEAREST,
        wrapS: Int = GL12C.GL_CLAMP_TO_EDGE,
        wrapT: Int = wrapS,
        anisotropy: Float = 1f
    ): Int = create(target, width, height, depth, internalFormat, pixels != null) { id, immutable ->
        val levels = mipLevels(width, height, filter)
        if (!immutable) {
            GL12C.glTexImage3D(target, 0, internalFormat, width, height, depth, 0, format, type, pixels)
        } else if (named) {
            GL45C.glTextureStorage3D(id, levels, internalFormat, width, height, depth)
            if (pixels != null) GL45C.glTextureSubImage3D(id, 0, 0, 0, 0, width, height, depth, format, type, pixels)
        } else {
            GL42C.glTexStorage3D(target, levels, internalFormat, width, height, depth)
            if (pixels != null) GL12C.glTexSubImage3D(target, 0, 0, 0, 0, width, height, depth, format, type, pixels)
        }
        configure(id, target, levels, filter, wrapS, wrapT, anisotropy)
    }

    fun createCube(size: Int, faces: List<ByteArray>, anisotropy: Float): Int = create(GL13C.GL_TEXTURE_CUBE_MAP, size, size, 1, GL11C.GL_RGBA8, true) { id, immutable ->
        val target = GL13C.GL_TEXTURE_CUBE_MAP
        val levels = mipLevels(size, size, GL11C.GL_LINEAR_MIPMAP_LINEAR)
        if (immutable) {
            if (named) {
                GL45C.glTextureStorage2D(id, levels, GL11C.GL_RGBA8, size, size)
            } else {
                GL42C.glTexStorage2D(target, levels, GL11C.GL_RGBA8, size, size)
            }
        }
        val data = MemoryUtil.memAlloc(size * size * 4)
        try {
            faces.forEachIndexed { index, bytes ->
                val face = GL13C.GL_TEXTURE_CUBE_MAP_POSITIVE_X + index
                data.clear().put(bytes).flip()
                if (!immutable) {
                    GL11C.glTexImage2D(face, 0, GL11C.GL_RGBA8, size, size, 0, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, data)
                } else if (named) {
                    GL45C.glTextureSubImage3D(id, 0, 0, 0, index, size, size, 1, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, data)
                } else {
                    GL11C.glTexSubImage2D(face, 0, 0, 0, size, size, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, data)
                }
            }
        } finally {
            MemoryUtil.memFree(data)
        }
        configure(id, target, levels, GL11C.GL_LINEAR_MIPMAP_LINEAR, GL12C.GL_CLAMP_TO_EDGE, GL12C.GL_CLAMP_TO_EDGE, anisotropy)
    }

    private fun mipLevels(width: Int, height: Int, filter: Int) =
        if (filter == GL11C.GL_LINEAR_MIPMAP_LINEAR) Int.SIZE_BITS - maxOf(width, height).countLeadingZeroBits() else 1

    /** TextureUtil.prepareImage limits dynamic textures to LOD zero, independently of the stored levels. */
    fun enableMipmaps(id: Int, width: Int, height: Int) = withBinding(GL11C.GL_TEXTURE_2D, id) {
        val levels = mipLevels(width, height, GL11C.GL_LINEAR_MIPMAP_LINEAR)
        parameter(id, GL11C.GL_TEXTURE_2D, GL12C.GL_TEXTURE_MAX_LOD, levels - 1)
        setFilter(id, GL11C.GL_TEXTURE_2D, levels, GL11C.GL_LINEAR_MIPMAP_LINEAR)
    }

    private fun parameter(id: Int, target: Int, name: Int, value: Int) {
        if (named) GL45C.glTextureParameteri(id, name, value) else GL11C.glTexParameteri(target, name, value)
    }

    private fun setFilter(id: Int, target: Int, levels: Int, filter: Int) {
        parameter(id, target, GL12C.GL_TEXTURE_MAX_LEVEL, levels - 1)
        parameter(id, target, GL11C.GL_TEXTURE_MIN_FILTER, filter)
        if (levels > 1) {
            if (named) GL45C.glGenerateTextureMipmap(id) else GL30C.glGenerateMipmap(target)
        }
    }

    private fun configure(id: Int, target: Int, levels: Int, filter: Int, wrapS: Int, wrapT: Int, anisotropy: Float) {
        setFilter(id, target, levels, filter)
        parameter(id, target, GL11C.GL_TEXTURE_MAG_FILTER, if (filter == GL11C.GL_NEAREST) GL11C.GL_NEAREST else GL11C.GL_LINEAR)
        parameter(id, target, GL11C.GL_TEXTURE_WRAP_S, wrapS)
        parameter(id, target, GL11C.GL_TEXTURE_WRAP_T, wrapT)
        if (target == GL12C.GL_TEXTURE_3D || target == GL13C.GL_TEXTURE_CUBE_MAP) parameter(id, target, GL12C.GL_TEXTURE_WRAP_R, wrapS)

        val amount = minOf(anisotropy, RenderFeatures.maxAnisotropy)
        if (amount > 1f) {
            val name = EXTTextureFilterAnisotropic.GL_TEXTURE_MAX_ANISOTROPY_EXT
            if (named) GL45C.glTextureParameterf(id, name, amount) else GL11C.glTexParameterf(target, name, amount)
        }
    }

    private inline fun create(
        target: Int,
        width: Int,
        height: Int,
        depth: Int,
        internalFormat: Int,
        hasPixels: Boolean,
        allocate: (Int, Boolean) -> Unit
    ): Int {
        val limit = when (target) {
            GL12C.GL_TEXTURE_3D -> RenderCapabilities.max3DTextureSize
            GL13C.GL_TEXTURE_CUBE_MAP -> RenderCapabilities.maxCubeMapSize
            else -> RenderCapabilities.maxTextureSize
        }
        val layers = if (target == GL30C.GL_TEXTURE_2D_ARRAY) RenderCapabilities.maxArrayLayers else limit
        require(width in 1..limit && height in 1..limit && depth in 1..layers) {
            "Invalid texture size $width x $height x $depth for target $target (limit $limit x $limit x $layers)"
        }

        // CopyImage requires matching internal formats. Mesa distinguishes vanilla's unsized DEPTH_COMPONENT
        // from DEPTH_COMPONENT24 even when both have 24 bits. TexStorage only accepts sized formats.
        val immutable = RenderFeatures.textureStorage && internalFormat != GL11C.GL_DEPTH_COMPONENT && internalFormat != GL30C.GL_DEPTH_STENCIL
        val id = if (named) GL45C.glCreateTextures(target) else GlStateManager._genTexture()
        try {
            // Core DSA has no mutable TextureImage entry point when TexStorage is disabled.
            withBinding(target, id, named && immutable) {
                if (immutable && !hasPixels) allocate(id, true) else RenderUtils.withTightlyPackedPixels { allocate(id, immutable) }
                val face = if (target == GL13C.GL_TEXTURE_CUBE_MAP) GL13C.GL_TEXTURE_CUBE_MAP_POSITIVE_X else target
                val actual = if (named) {
                    GL45C.glGetTextureLevelParameteri(id, 0, GL11C.GL_TEXTURE_WIDTH)
                } else {
                    GL11C.glGetTexLevelParameteri(face, 0, GL11C.GL_TEXTURE_WIDTH)
                }
                check(actual == width) { "Failed to allocate OpenGL texture $id (target $target, width $width)" }
            }
            return id
        } catch (error: Throwable) {
            GlStateManager._deleteTexture(id)
            throw error
        }
    }

    fun depthFormat(id: Int): Int = withBinding(GL11C.GL_TEXTURE_2D, id) {
        if (named) {
            GL45C.glGetTextureLevelParameteri(id, 0, GL11C.GL_TEXTURE_INTERNAL_FORMAT)
        } else {
            GL11C.glGetTexLevelParameteri(GL11C.GL_TEXTURE_2D, 0, GL11C.GL_TEXTURE_INTERNAL_FORMAT)
        }
    }

    fun hasStencil(format: Int) = format == GL30C.GL_DEPTH24_STENCIL8 || format == GL30C.GL_DEPTH32F_STENCIL8 || format == GL30C.GL_DEPTH_STENCIL

    fun createDepth(width: Int, height: Int, format: Int): Int = when (format) {
        GL30C.GL_DEPTH24_STENCIL8, GL30C.GL_DEPTH_STENCIL -> create2D(width, height, format, GL30C.GL_DEPTH_STENCIL, GL30C.GL_UNSIGNED_INT_24_8)
        GL30C.GL_DEPTH32F_STENCIL8 -> create2D(width, height, format, GL30C.GL_DEPTH_STENCIL, GL30C.GL_FLOAT_32_UNSIGNED_INT_24_8_REV)
        else -> create2D(width, height, format, GL11C.GL_DEPTH_COMPONENT, GL11C.GL_FLOAT)
    }

    fun upload2D(id: Int, width: Int, height: Int, format: Int, type: Int, pixels: ByteBuffer) = withBinding(GL11C.GL_TEXTURE_2D, id) {
        upload(id, width, height, format, type, pixels)
    }

    private fun upload(id: Int, width: Int, height: Int, format: Int, type: Int, pixels: ByteBuffer) {
        if (named) {
            GL45C.glTextureSubImage2D(id, 0, 0, 0, width, height, format, type, pixels)
        } else {
            GL11C.glTexSubImage2D(GL11C.GL_TEXTURE_2D, 0, 0, 0, width, height, format, type, pixels)
        }
    }

    fun copy2D(id: Int, x: Int, y: Int, width: Int, height: Int) = withBinding(GL11C.GL_TEXTURE_2D, id) {
        if (named) {
            GL45C.glCopyTextureSubImage2D(id, 0, 0, 0, x, y, width, height)
        } else {
            GL11C.glCopyTexSubImage2D(GL11C.GL_TEXTURE_2D, 0, 0, 0, x, y, width, height)
        }
    }

    fun copyLayer(id: Int, layer: Int, x: Int, y: Int, width: Int, height: Int) = withBinding(GL30C.GL_TEXTURE_2D_ARRAY, id) {
        if (named) {
            GL45C.glCopyTextureSubImage3D(id, 0, 0, 0, layer, x, y, width, height)
        } else {
            GL12C.glCopyTexSubImage3D(GL30C.GL_TEXTURE_2D_ARRAY, 0, 0, 0, layer, x, y, width, height)
        }
    }

    private inline fun <T> withBinding(target: Int, id: Int, direct: Boolean = named, action: () -> T): T {
        if (direct) return action()
        val binding = when (target) {
            GL11C.GL_TEXTURE_2D -> GL11C.GL_TEXTURE_BINDING_2D
            GL12C.GL_TEXTURE_3D -> GL12C.GL_TEXTURE_BINDING_3D
            GL30C.GL_TEXTURE_2D_ARRAY -> GL30C.GL_TEXTURE_BINDING_2D_ARRAY
            else -> GL13C.GL_TEXTURE_BINDING_CUBE_MAP
        }
        val previous = GL11C.glGetInteger(binding)
        bind(target, id)
        return try {
            action()
        } finally {
            bind(target, previous)
        }
    }

    private fun bind(target: Int, id: Int) {
        if (target == GL11C.GL_TEXTURE_2D) GlStateManager._bindTexture(id) else GL11C.glBindTexture(target, id)
    }
}
