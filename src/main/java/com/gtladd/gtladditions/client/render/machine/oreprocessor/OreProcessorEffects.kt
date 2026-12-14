package com.gtladd.gtladditions.client.render.machine.oreprocessor

import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.api.client.scene.PartBlend
import com.gtladd.gtladditions.api.client.scene.PartDrawContext
import com.gtladd.gtladditions.api.client.scene.PartOutcome
import com.gtladd.gtladditions.api.client.scene.PartRenderer
import com.gtladd.gtladditions.api.client.scene.ScenePart
import com.gtladd.gtladditions.api.client.scene.SceneRendering
import com.gtladd.gtladditions.client.RenderUtils
import com.gtladd.gtladditions.client.render.machine.heart.HeartHandDepthMask
import com.gtladd.gtladditions.client.render.machine.oreprocessor.OreProcessorAssets.Mesh
import com.gtladd.gtladditions.client.render.machine.oreprocessor.OreProcessorAssets.Texture
import com.mojang.blaze3d.platform.GlStateManager
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.renderer.ShaderInstance
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent
import net.minecraftforge.client.event.RegisterShadersEvent
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod
import org.joml.Matrix4f
import org.joml.Vector3f
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL13C
import kotlin.math.PI
import kotlin.math.ceil

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = GTLAdditions.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
internal object OreProcessorEffects : PartRenderer<OreProcessorScene> {
    val provider = SceneRendering.register(GTLAdditions.id("space_ore_processor"))

    enum class Layer(
        val mesh: Mesh,
        val blend: PartBlend,
        val textures: Array<Texture> = emptyArray(),
        val nightScreen: Boolean = false
    ) {
        PLANET(Mesh.GLOBE, PartBlend.OPAQUE, arrayOf(Texture.OCEAN, Texture.CLOUDS)),
        DIAL(Mesh.DIAL, PartBlend.PREMULTIPLIED),
        FEED(Mesh.FEED, PartBlend.PREMULTIPLIED, arrayOf(Texture.NOISE)),
        BORE(Mesh.BORE, PartBlend.PREMULTIPLIED),
        RIM(Mesh.RIM, PartBlend.PREMULTIPLIED),
        WELL(Mesh.WELL, PartBlend.SCREEN, arrayOf(Texture.NOISE)),
        LIFT(Mesh.PARTICLES, PartBlend.SCREEN),
        HALO(Mesh.GLOBE, PartBlend.SCREEN),
        SILK(Mesh.SILK, PartBlend.PREMULTIPLIED, arrayOf(Texture.SILK, Texture.NOISE)),
        CRYSTAL(Mesh.PARTICLES, PartBlend.PREMULTIPLIED, arrayOf(Texture.SILK, Texture.PATH), nightScreen = true),
        LINES(Mesh.LINES, PartBlend.PREMULTIPLIED, arrayOf(Texture.SILK), nightScreen = true);

        var shader: ShaderInstance? = null
        var nightShader: ShaderInstance? = null
    }

    private val model = Matrix4f()
    private val clip = Matrix4f()
    private val eye = Vector3f()
    private val previousTextures = IntArray(2)

    @SubscribeEvent
    @JvmStatic
    fun registerShaders(event: RegisterShadersEvent) {
        OreProcessorAssets.invalidate()
        for (layer in Layer.entries) {
            if (layer == Layer.RIM) continue
            val name = if (layer == Layer.BORE) "aperture" else layer.name.lowercase()
            val id = "gtladditions_ore_$name"
            RenderUtils.registerShader(event, GTLAdditions.id(id), layer.mesh.format) {
                layer.shader = it
                if (layer == Layer.BORE) Layer.RIM.shader = it
            }
            if (layer.nightScreen) {
                RenderUtils.registerShader(event, GTLAdditions.id("${id}_night"), layer.mesh.format) { layer.nightShader = it }
            }
        }
    }

    @SubscribeEvent
    @JvmStatic
    fun registerReloadListeners(event: RegisterClientReloadListenersEvent) {
        event.registerReloadListener(OreProcessorAssets.Reload)
    }

    override fun draw(context: PartDrawContext, parts: List<ScenePart<OreProcessorScene>>) {
        val assets = OreProcessorAssets.current ?: return parts.forEach { context.report(it, OreProcessorAssets.missingOutcome) }
        for (i in parts.indices) {
            val part = parts[i]
            val layer = Layer.entries[part.key.part]
            val shader = if (layer.nightScreen && part.blend == PartBlend.SCREEN) layer.nightShader else layer.shader
            if (shader == null) {
                context.report(part, PartOutcome.RESOURCE_UNAVAILABLE)
                continue
            }

            val scene = part.payload
            val frame = context.frame
            val origin = if (layer == Layer.DIAL || layer == Layer.FEED) scene.mast else scene.courtyard
            model.translation((origin.x - frame.cameraX).toFloat(), (origin.y - frame.cameraY).toFloat(), (origin.z - frame.cameraZ).toFloat())
                .mul(if (layer == Layer.FEED) scene.dish else scene.axes)
            frame.projection.mul(frame.modelView, clip).mul(model)
            shader.getUniform("vp")?.set(clip)
            model.invertAffine().transformPosition(eye.zero())
            shader.getUniform("eye")?.set(eye.x, eye.y, eye.z)
            shader.getUniform("day")?.set(scene.day)
            shader.getUniform("cycle")?.set(scene.cycle)
            shader.getUniform("bearing")?.set((3 * PI / 4).toFloat() - scene.angle)
            shader.getUniform("pixels")?.set(frame.viewportWidth.toFloat(), frame.viewportHeight.toFloat())

            val mesh = assets.meshes.getValue(layer.mesh)
            var instanceCount = 0
            if (layer.mesh == Mesh.PARTICLES) {
                // Below a pixel per typical grain, retain a fixed prefix proportional to projected area.
                // The last eighth of the population tapers to degenerate quads before leaving the draw.
                val crystals = layer == Layer.CRYSTAL
                val capacity = if (crystals) OreProcessorAssets.CRYSTALS else OreProcessorAssets.MOTES
                val diameter = if (crystals) 2f * 3.55f * 1.24f * (.0011f + .0084f * .25f) else .014f + .063f * .25f
                val focal = frame.viewportHeight * .5f * frame.projection.m11()
                val distanceSquared = eye.distanceSquared(0f, if (crystals) 17f else 10f, 0f)
                val projected = diameter * focal
                val area = projected * projected
                val population = capacity * 1.125f * if (distanceSquared <= area) 1f else area / distanceSquared
                shader.getUniform("population")?.set(population)
                instanceCount = minOf(capacity, ceil(population).toInt())
            }

            val globe = layer.mesh == Mesh.GLOBE
            // Inside the atmosphere only its exit surface is visible.
            val insideHalo = layer == Layer.HALO && eye.distanceSquared(0f, 17f, 0f) < OreProcessorScene.HALO_RADIUS * OreProcessorScene.HALO_RADIUS
            val clockwise = scene.flipped xor insideHalo
            val hand = layer == Layer.PLANET && context.handMaskTexture != 0
            var previousHand = 0
            try {
                if (globe) {
                    if (clockwise) GL11C.glFrontFace(GL11C.GL_CW)
                } else {
                    RenderSystem.disableCull()
                }
                if (hand) {
                    RenderSystem.activeTexture(GL13C.GL_TEXTURE4)
                    previousHand = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D)
                    HeartHandDepthMask.bind(shader, context.handMaskTexture)
                } else if (layer == Layer.PLANET) {
                    // The inactive mask shares the complete ocean texture on unit zero.
                    shader.getUniform("SceneHandMaskEnabled")?.set(0)
                    shader.getUniform("SceneHandMask")?.set(0)
                }
                for (unit in layer.textures.indices) {
                    RenderSystem.activeTexture(GL13C.GL_TEXTURE0 + unit)
                    previousTextures[unit] = GL11C.glGetInteger(GL11C.GL_TEXTURE_BINDING_2D)
                    GlStateManager._bindTexture(assets.textures[layer.textures[unit].ordinal])
                }
                RenderSystem.activeTexture(GL13C.GL_TEXTURE0)
                shader.apply()
                try {
                    if (layer.mesh == Mesh.PARTICLES) mesh.drawInstanced(instanceCount) else mesh.drawRange()
                } finally {
                    // Reset both the managed values and the bound program before releasing the borrowed mask.
                    if (hand) {
                        shader.getUniform("SceneHandMaskEnabled")?.apply {
                            set(0)
                            upload()
                        }
                        shader.getUniform("SceneHandMask")?.apply {
                            set(0)
                            upload()
                        }
                    }
                }
            } finally {
                shader.clear()
                if (hand) {
                    RenderSystem.activeTexture(GL13C.GL_TEXTURE4)
                    GlStateManager._bindTexture(previousHand)
                }
                for (unit in layer.textures.indices) {
                    RenderSystem.activeTexture(GL13C.GL_TEXTURE0 + unit)
                    GlStateManager._bindTexture(previousTextures[unit])
                }
                RenderSystem.activeTexture(GL13C.GL_TEXTURE0)
                if (globe) {
                    if (clockwise) GL11C.glFrontFace(GL11C.GL_CCW)
                } else {
                    RenderSystem.enableCull()
                }
            }
        }
    }
}
