package com.gtladd.gtladditions.client.render.machine.heart

import com.gtladd.gtladditions.client.render.gl.FixedRenderTarget
import com.mojang.blaze3d.pipeline.RenderTarget
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL30C

internal object HeartBlackHolePostTargets {
    private const val BLUR_SCALE = 4
    private const val MATERIAL_SCALE = 2
    private var targets: HeartBlackHoleTargets? = null

    fun ensure(width: Int, height: Int): HeartBlackHoleTargets {
        val existing = targets
        val blurWidth = (width / BLUR_SCALE).coerceAtLeast(1)
        val blurHeight = (height / BLUR_SCALE).coerceAtLeast(1)
        if (
            existing != null &&
            existing.effect.viewWidth == width &&
            existing.effect.viewHeight == height &&
            existing.effectBlurred.viewWidth == blurWidth &&
            existing.effectBlurred.viewHeight == blurHeight
        ) {
            return existing
        }

        val allocated = ArrayList<RenderTarget>(14)
        val next = try {
            HeartBlackHoleTargets(
                createTarget(
                    ((width + MATERIAL_SCALE - 1) / MATERIAL_SCALE).coerceAtLeast(1),
                    ((height + MATERIAL_SCALE - 1) / MATERIAL_SCALE).coerceAtLeast(1),
                    allocated
                ),
                createTarget(width, height, allocated),
                createTarget(blurWidth, blurHeight, allocated),
                createTarget(blurWidth, blurHeight, allocated),
                List(5) { level ->
                    val divisor = 1 shl (level + 1)
                    HeartBlackHoleBloomLevel(
                        createTarget((width / divisor).coerceAtLeast(1), (height / divisor).coerceAtLeast(1), allocated),
                        createTarget((width / divisor).coerceAtLeast(1), (height / divisor).coerceAtLeast(1), allocated)
                    )
                }
            )
        } catch (exception: Exception) {
            allocated.forEach { it.destroyBuffers() }
            throw exception
        }

        targets?.destroy()
        targets = next
        return next
    }

    fun close() {
        targets?.destroy()
        targets = null
    }

    private fun createTarget(width: Int, height: Int, allocated: MutableList<RenderTarget>): RenderTarget =
        FixedRenderTarget(width, height, GL30C.GL_RGBA16F, GL11C.GL_LINEAR).also(allocated::add)
}

internal data class HeartBlackHoleTargets(
    val material: RenderTarget,
    val effect: RenderTarget,
    val effectBlurred: RenderTarget,
    val effectBlurScratch: RenderTarget,
    val bloomLevels: List<HeartBlackHoleBloomLevel>
) {
    val bloom: RenderTarget get() = bloomLevels[0].blurred
    val bloomScratch: RenderTarget get() = bloomLevels[0].scratch

    fun clearVolumeTargets(): Boolean =
        HeartBlackHoleFramebuffer.clearColor(effect)

    fun destroy() {
        material.destroyBuffers()
        effect.destroyBuffers()
        effectBlurred.destroyBuffers()
        effectBlurScratch.destroyBuffers()
        bloomLevels.forEach { level ->
            level.blurred.destroyBuffers()
            level.scratch.destroyBuffers()
        }
    }
}

internal data class HeartBlackHoleBloomLevel(val blurred: RenderTarget, val scratch: RenderTarget)
