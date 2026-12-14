package com.gtladd.gtladditions.client.render.machine.antichrist

import com.google.common.collect.ImmutableMap
import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.client.RenderUtils
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.VertexFormat
import net.minecraft.client.renderer.ShaderInstance
import net.minecraft.server.packs.resources.ResourceManagerReloadListener
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent
import net.minecraftforge.client.event.RegisterShadersEvent
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL13C
import org.lwjgl.opengl.GL20C
import org.lwjgl.opengl.GL33C

@OnlyIn(Dist.CLIENT)
object AntichristShaders {
    private val STAR_SHADER_ID = GTLAdditions.id("gtladditions_antichrist_star")
    private val STAR_OPAQUE_SHADER_ID = GTLAdditions.id("gtladditions_antichrist_star_opaque")
    private val STAR_ORIGINAL_COLOR_SHADER_ID = GTLAdditions.id("gtladditions_antichrist_star_original_color")
    private val BEAM_SHADER_ID = GTLAdditions.id("gtladditions_antichrist_beam")
    internal val BEAM_VERTEX_FORMAT = VertexFormat(
        ImmutableMap.of(
            "Position",
            DefaultVertexFormat.ELEMENT_POSITION,
            "UV0",
            DefaultVertexFormat.ELEMENT_UV0,
            "UV1",
            DefaultVertexFormat.ELEMENT_UV1
        )
    )

    var starShader: ShaderInstance? = null
        private set

    var starOpaqueShader: ShaderInstance? = null
        private set

    var starOriginalColorShader: ShaderInstance? = null
        private set

    var beamShader: ShaderInstance? = null
        private set

    /** Hub star and beam programs both use Sampler0. ShaderInstance.clear unbinds it after each draw. */
    internal inline fun withHubState(draw: () -> Unit) {
        val active = GL11C.glGetInteger(GL13C.GL_ACTIVE_TEXTURE)
        val program = GL11C.glGetInteger(GL20C.GL_CURRENT_PROGRAM)
        RenderSystem.activeTexture(GL13C.GL_TEXTURE0)
        val texture = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D)
        val sampler = GL11C.glGetInteger(GL33C.GL_SAMPLER_BINDING)
        if (sampler != 0) GL33C.glBindSampler(0, 0)
        try {
            RenderUtils.withVertexBindings { RenderUtils.withSavedRenderState(draw) }
        } finally {
            GlStateManager._glUseProgram(program)
            RenderSystem.activeTexture(GL13C.GL_TEXTURE0)
            GlStateManager._bindTexture(texture)
            if (sampler != 0) GL33C.glBindSampler(0, sampler)
            RenderSystem.activeTexture(active)
        }
    }

    fun register(event: RegisterShadersEvent) {
        RingBatchShaders.vanilla = null
        try {
            val candidate = RingBatchShaders.createVanilla(event.resourceProvider)
            if (candidate == null) {
                GTLAdditions.LOGGER.warn("Skipping FOA vanilla batch shader for unfamiliar rendertype_translucent")
            } else {
                event.registerShader(candidate) { shader ->
                    if (RingBatchShaders.isUsable(shader)) {
                        RingBatchShaders.vanilla = shader
                    } else {
                        GTLAdditions.LOGGER.warn("FOA vanilla batch shader failed link validation; using cached material groups")
                    }
                }
            }
        } catch (error: Exception) {
            GTLAdditions.LOGGER.warn("FOA vanilla batch shader could not be created; using cached material groups", error)
        }

        RenderUtils.registerShader(event, STAR_SHADER_ID, DefaultVertexFormat.POSITION_TEX) { shader -> starShader = shader }
        RenderUtils.registerShader(event, STAR_OPAQUE_SHADER_ID, DefaultVertexFormat.POSITION_TEX) { shader -> starOpaqueShader = shader }
        RenderUtils.registerShader(
            event,
            STAR_ORIGINAL_COLOR_SHADER_ID,
            DefaultVertexFormat.POSITION_TEX
        ) { shader -> starOriginalColorShader = shader }

        RenderUtils.registerShader(event, BEAM_SHADER_ID, BEAM_VERTEX_FORMAT) { shader -> beamShader = shader }
    }
}

@Suppress("unused")
@Mod.EventBusSubscriber(
    modid = GTLAdditions.MOD_ID,
    bus = Mod.EventBusSubscriber.Bus.MOD,
    value = [Dist.CLIENT]
)
object AntichristShaderEvents {
    @SubscribeEvent
    @JvmStatic
    fun onRegisterReloadListeners(event: RegisterClientReloadListenersEvent) {
        event.registerReloadListener(
            ResourceManagerReloadListener {
                if (RenderSystem.isOnRenderThread()) {
                    RingStructureVertexBuffer.releaseBuffers()
                } else {
                    RenderSystem.recordRenderCall { RingStructureVertexBuffer.releaseBuffers() }
                }
            }
        )
    }

    @SubscribeEvent
    @JvmStatic
    fun onRegisterShaders(event: RegisterShadersEvent) {
        AntichristShaders.register(event)
    }
}
