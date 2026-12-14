package com.gtladd.gtladditions.client.render.frame

import com.gregtechceu.gtceu.api.block.MaterialBlock
import com.gregtechceu.gtceu.api.data.tag.TagPrefix
import com.gtladd.gtladditions.GTLAdditions
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.block.model.BakedQuad
import net.minecraft.client.renderer.texture.SpriteContents
import net.minecraft.client.resources.model.ModelResourceLocation
import net.minecraft.client.resources.model.SimpleBakedModel
import net.minecraft.core.Direction
import net.minecraft.resources.ResourceLocation
import net.minecraft.util.RandomSource
import net.minecraft.world.level.block.state.BlockState
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.client.ChunkRenderTypeSet
import net.minecraftforge.client.event.ModelEvent
import net.minecraftforge.client.model.BakedModelWrapper
import net.minecraftforge.client.model.data.ModelData
import net.minecraftforge.eventbus.api.EventPriority
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod
import net.minecraftforge.registries.ForgeRegistries
import java.util.IdentityHashMap

/** GT material and raw ore blocks bake every face as translucent, which keeps their opaque base out of the scene depth. */
@Mod.EventBusSubscriber(modid = GTLAdditions.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
object MaterialOcclusionModels {
    private val SOLID_ONLY = ChunkRenderTypeSet.of(RenderType.solid())
    private val SOLID_AND_TRANSLUCENT = ChunkRenderTypeSet.of(RenderType.solid(), RenderType.translucent())

    @SubscribeEvent(priority = EventPriority.HIGH)
    @JvmStatic
    fun onModelsBaked(event: ModelEvent.ModifyBakingResult) {
        val sprites = IdentityHashMap<SpriteContents, Boolean>()
        val random = RandomSource.create(42L)
        val translucent = listOf(RenderType.translucent())
        var count = 0

        for (entry in event.models.entries) {
            val id = entry.key
            if (id !is ModelResourceLocation || id.variant == "inventory") continue
            val block = ForgeRegistries.BLOCKS.getValue(ResourceLocation(id.namespace, id.path)) as? MaterialBlock ?: continue
            if (block.tagPrefix != TagPrefix.block && block.tagPrefix != TagPrefix.rawOreBlock) continue
            val model = entry.value
            if (model.javaClass != SimpleBakedModel::class.java) continue
            val state = block.defaultBlockState()
            if (model.getRenderTypes(state, random, ModelData.EMPTY).asList() != translucent) continue

            val layered = Model(model as SimpleBakedModel, state, random, sprites)
            if (layered.hasSolid) {
                entry.setValue(layered)
                count++
            }
        }

        GTLAdditions.LOGGER.info("Separated solid occlusion from translucent overlays in {} GT material models", count)
    }

    private fun opaque(quad: BakedQuad, sprites: MutableMap<SpriteContents, Boolean>): Boolean {
        val vertices = quad.vertices
        val stride = vertices.size / 4
        for (i in 0..3) {
            if (vertices[i * stride + 3] ushr 24 != 255) return false
        }
        return sprites.getOrPut(quad.sprite.contents()) { opaque(quad.sprite.contents()) }
    }

    private fun opaque(sprite: SpriteContents): Boolean {
        // The original image is the whole frame strip, so every animation frame is covered.
        val image = sprite.originalImage
        for (y in 0 until image.height) {
            for (x in 0 until image.width) {
                if (image.getPixelRGBA(x, y) ushr 24 != 255) return false
            }
        }
        return true
    }

    class Model(model: SimpleBakedModel, state: BlockState, random: RandomSource, sprites: MutableMap<SpriteContents, Boolean>) : BakedModelWrapper<SimpleBakedModel>(model) {
        private val solid = Array<List<BakedQuad>>(Direction.entries.size + 1) { emptyList() }
        private val translucent = Array<List<BakedQuad>>(solid.size) { emptyList() }
        private val layers: ChunkRenderTypeSet
        val hasSolid: Boolean

        init {
            for (index in solid.indices) {
                val (base, overlay) = model.getQuads(state, Direction.entries.getOrNull(index), random).partition { opaque(it, sprites) }
                solid[index] = base.toList()
                translucent[index] = overlay.toList()
            }
            hasSolid = solid.any { it.isNotEmpty() }
            layers = if (translucent.all { it.isEmpty() }) SOLID_ONLY else SOLID_AND_TRANSLUCENT
        }

        override fun getRenderTypes(state: BlockState, rand: RandomSource, data: ModelData): ChunkRenderTypeSet = layers

        override fun getQuads(
            state: BlockState?,
            side: Direction?,
            rand: RandomSource,
            data: ModelData,
            renderType: RenderType?
        ): List<BakedQuad> {
            if (renderType == null) return originalModel.getQuads(state, side, rand, data, null)
            val index = side?.ordinal ?: Direction.entries.size
            return when {
                renderType === RenderType.solid() -> solid[index]
                renderType === RenderType.translucent() -> translucent[index]
                else -> emptyList()
            }
        }
    }
}
