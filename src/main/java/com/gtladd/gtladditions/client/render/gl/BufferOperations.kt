package com.gtladd.gtladditions.client.render.gl

import com.mojang.blaze3d.platform.GlStateManager
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.lwjgl.opengl.GL15C
import org.lwjgl.opengl.GL31C
import org.lwjgl.opengl.GL45C
import java.nio.ByteBuffer

/** Upload through COPY_WRITE_BUFFER on 3.3 to keep VAO element bindings and indexed UBO slots intact. */
@OnlyIn(Dist.CLIENT)
internal object BufferOperations {
    private val named = RenderFeatures.directStateAccess

    fun create(): Int = if (named) GL45C.glCreateBuffers() else GlStateManager._glGenBuffers()

    fun upload(id: Int, data: ByteBuffer, usage: Int) {
        if (named) {
            GL45C.glNamedBufferData(id, data, usage)
        } else {
            withBinding(id) { GL15C.glBufferData(GL31C.GL_COPY_WRITE_BUFFER, data, usage) }
        }
    }

    fun allocate(id: Int, capacity: Long, usage: Int) {
        if (named) {
            GL45C.glNamedBufferData(id, capacity, usage)
        } else {
            withBinding(id) { GL15C.glBufferData(GL31C.GL_COPY_WRITE_BUFFER, capacity, usage) }
        }
    }

    fun uploadRange(id: Int, offset: Long, data: ByteBuffer) {
        if (named) {
            GL45C.glNamedBufferSubData(id, offset, data)
        } else {
            withBinding(id) { GL15C.glBufferSubData(GL31C.GL_COPY_WRITE_BUFFER, offset, data) }
        }
    }

    fun stream(id: Int, capacity: Long, data: ByteBuffer) {
        if (named) {
            GL45C.glNamedBufferData(id, capacity, GL15C.GL_STREAM_DRAW)
            GL45C.glNamedBufferSubData(id, 0L, data)
        } else {
            withBinding(id) {
                GL15C.glBufferData(GL31C.GL_COPY_WRITE_BUFFER, capacity, GL15C.GL_STREAM_DRAW)
                GL15C.glBufferSubData(GL31C.GL_COPY_WRITE_BUFFER, 0L, data)
            }
        }
    }

    private inline fun withBinding(id: Int, upload: () -> Unit) {
        val previous = GL15C.glGetInteger(GL31C.GL_COPY_WRITE_BUFFER)
        GlStateManager._glBindBuffer(GL31C.GL_COPY_WRITE_BUFFER, id)
        try {
            upload()
        } finally {
            GlStateManager._glBindBuffer(GL31C.GL_COPY_WRITE_BUFFER, previous)
        }
    }
}
