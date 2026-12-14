package com.gtladd.gtladditions.common.blocks

import com.gregtechceu.gtceu.api.block.ActiveBlock
import com.gregtechceu.gtceu.api.item.tool.GTToolType
import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.api.registry.GTLAddRegistration
import com.gtladd.gtladditions.common.modify.GTLAddCreativeModeTabs
import com.tterrag.registrate.providers.DataGenContext
import com.tterrag.registrate.providers.RegistrateBlockstateProvider
import com.tterrag.registrate.util.entry.BlockEntry
import com.tterrag.registrate.util.nullness.NonNullBiFunction
import com.tterrag.registrate.util.nullness.NonNullFunction
import com.tterrag.registrate.util.nullness.NonNullSupplier
import net.minecraft.resources.ResourceLocation
import net.minecraft.tags.BlockTags
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.GlassBlock
import net.minecraft.world.level.block.SoundType
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.material.MapColor
import net.minecraft.world.level.material.PushReaction
import org.gtlcore.gtlcore.GTLCore
import org.gtlcore.gtlcore.common.block.BlockMap
import org.gtlcore.gtlcore.common.data.GTLBlocks

object GTLAddBlocks {
    val NANOCHIP_CASING: BlockEntry<Block>
    val NANOCHIP_COMPLEX_GLASS: BlockEntry<Block>
    val QUANTUM_GLASS: BlockEntry<Block>
    val SPATIALLY_TRANSCENDENT_GRAVITATIONAL_LENS: BlockEntry<Block>
    val GOD_FORGE_ENERGY_CASING: BlockEntry<Block>
    val GOD_FORGE_INNER_CASING: BlockEntry<Block>
    val GOD_FORGE_SUPPORT_CASING: BlockEntry<Block>
    val GOD_FORGE_TRIM_CASING: BlockEntry<Block>
    val SUPRACHRONAL_MAGNETIC_CONFINEMENT_CASING: BlockEntry<Block>
    val REMOTE_GRAVITON_FLOW_REGULATOR: BlockEntry<Block>
    val MEDIARY_GRAVITON_FLOW_REGULATOR: BlockEntry<Block>
    val CENTRAL_GRAVITON_FLOW_REGULATOR: BlockEntry<Block>
    val TEMPORAL_ANCHOR_FIELD_CASING: BlockEntry<Block>
    val PHONON_CONDUIT: BlockEntry<Block>
    val EXTREME_DENSITY_CASING: BlockEntry<Block>
    val GRAVITY_STABILIZATION_CASING: BlockEntry<Block>
    val LIGHT_HUNTER_INTERIOR_LIGHT: BlockEntry<LightHunterInteriorLightBlock>
    val CONDENSED_STARGATE_CRYSTAL_SLURRY: BlockEntry<CondensedStargateCrystalSlurryBlock>
    val POWER_MODULE_6: BlockEntry<ActiveBlock>
    val POWER_MODULE_7: BlockEntry<ActiveBlock>

    fun init() {}

    init {
        GTLAddRegistration.REGISTRATE.creativeModeTab(GTLAddCreativeModeTabs.GTLADD_BLOCKS)
        NANOCHIP_CASING = createCasingBlock(
            "nanochip_casing",
            GTLAdditions.id("block/casings/nanochip_casing_ctm")
        )
        NANOCHIP_COMPLEX_GLASS = createGlassCasingBlock(
            "nanochip_complex_glass",
            GTLAdditions.id("block/casings/nanochip_complex_glass")
        )
        QUANTUM_GLASS = createGlassCasingBlock(
            "quantum_glass",
            GTLAdditions.id("block/casings/quantum_glass")
        )
        SPATIALLY_TRANSCENDENT_GRAVITATIONAL_LENS = createGlassCasingBlock(
            "spatially_transcendent_gravitational_lens",
            GTLAdditions.id("block/casings/spatially_transcendent_gravitational_lens")
        )
        GOD_FORGE_ENERGY_CASING = createCasingBlock(
            "god_forge_energy_casing",
            GTLAdditions.id("block/casings/god_forge_energy_casing")
        )
        GOD_FORGE_INNER_CASING = createCasingBlock(
            "god_forge_inner_casing",
            GTLAdditions.id("block/casings/god_forge_inner_casing")
        )
        GOD_FORGE_SUPPORT_CASING = createCasingBlock(
            "god_forge_support_casing",
            GTLAdditions.id("block/casings/god_forge_support_casing")
        )
        GOD_FORGE_TRIM_CASING = createCasingBlock(
            "god_forge_trim_casing",
            GTLAdditions.id("block/casings/god_forge_trim_casing")
        )
        SUPRACHRONAL_MAGNETIC_CONFINEMENT_CASING = createCasingBlock(
            "suprachronal_magnetic_confinement_casing",
            GTLAdditions.id("block/casings/suprachronal_magnetic_confinement_casing")
        )
        REMOTE_GRAVITON_FLOW_REGULATOR = createGravitonCasingBlock(
            "remote_graviton_flow_regulator",
            GTLAdditions.id("block/casings/graviton_casing_2")
        )
        MEDIARY_GRAVITON_FLOW_REGULATOR = createGravitonCasingBlock(
            "mediary_graviton_flow_regulator",
            GTLAdditions.id("block/casings/graviton_casing_1")
        )
        CENTRAL_GRAVITON_FLOW_REGULATOR = createGravitonCasingBlock(
            "central_graviton_flow_regulator",
            GTLAdditions.id("block/casings/graviton_casing_0")
        )
        TEMPORAL_ANCHOR_FIELD_CASING = createCasingBlock(
            "temporal_anchor_field_casing",
            GTLCore.id("block/casings/sps_casing")
        )
        PHONON_CONDUIT = createCasingBlock(
            "phonon_conduit",
            GTLCore.id("block/casings/phonon_conduit")
        )
        EXTREME_DENSITY_CASING = createCasingBlock(
            "extreme_density_casing",
            GTLCore.id("block/casings/extreme_density_casing")
        )
        GRAVITY_STABILIZATION_CASING = createCasingBlock(
            "gravity_stabilization_casing",
            GTLCore.id("block/casings/gravity_stabilization_casing")
        )
        LIGHT_HUNTER_INTERIOR_LIGHT = GTLAddRegistration.REGISTRATE
            .block("light_hunter_interior_light", ::LightHunterInteriorLightBlock)
            .initialProperties { Blocks.LIGHT }
            .properties {
                it.noCollission()
                    .noOcclusion()
                    .replaceable()
                    .strength(0f)
                    .noLootTable()
                    .pushReaction(PushReaction.DESTROY)
                    .lightLevel(LightHunterInteriorLightBlock::lightLevel)
            }
            .register()
        CONDENSED_STARGATE_CRYSTAL_SLURRY = GTLAddRegistration.REGISTRATE
            .block("condensed_stargate_crystal_slurry", ::CondensedStargateCrystalSlurryBlock)
            .initialProperties { Blocks.SLIME_BLOCK }
            .properties { p ->
                p.mapColor(MapColor.ICE)
                    .strength(0.5f, 1200.0f)
                    .sound(SoundType.SLIME_BLOCK)
                    .dynamicShape()
                    .forceSolidOn()
                    .noOcclusion()
                    .lightLevel { 8 }
                    .pushReaction(PushReaction.BLOCK)
                    .isValidSpawn { _, _, _, _ -> false }
                    .isRedstoneConductor { _, _, _ -> false }
                    .isSuffocating { _, _, _ -> false }
                    .isViewBlocking { _, _, _ -> false }
            }
            .blockstate { ctx, prov ->
                prov.simpleBlock(
                    ctx.entry,
                    prov.models().getExistingFile(GTLAdditions.id("block/condensed_stargate_crystal_slurry"))
                )
            }
            .item(
                NonNullBiFunction { block: CondensedStargateCrystalSlurryBlock, properties: Item.Properties ->
                    BlockItem(block, properties)
                }
            )
            .build()
            .register()
        POWER_MODULE_6 = GTLBlocks.createActiveTierCasing(
            "power_module_6",
            "block/variant/power_module_6",
            BlockMap.sepmMap,
            6
        )
        POWER_MODULE_7 = GTLBlocks.createActiveTierCasing(
            "power_module_7",
            "block/variant/power_module_7",
            BlockMap.sepmMap,
            9
        )
        GTLAddRegistration.REGISTRATE.creativeModeTab(GTLAddCreativeModeTabs.GTLADD_MACHINE)
    }

    fun createCasingBlock(name: String, texture: ResourceLocation?): BlockEntry<Block> = createCasingBlock(
        name,
        { properties: BlockBehaviour.Properties -> Block(properties) },
        texture,
        NonNullSupplier { Blocks.IRON_BLOCK },
        "minecraft:cutout_mipped"
    )

    private fun createGlassCasingBlock(
        name: String,
        texture: ResourceLocation?
    ): BlockEntry<Block> = createCasingBlock(
        name,
        { arg: BlockBehaviour.Properties ->
            GlassBlock(arg)
        },
        texture,
        NonNullSupplier { Blocks.GLASS },
        "minecraft:translucent"
    )

    fun createGravitonCasingBlock(name: String, sideTexture: ResourceLocation?): BlockEntry<Block> {
        val topBottomTexture = GTLAdditions.id("block/casings/suprachronal_magnetic_confinement_casing")
        return GTLAddRegistration.REGISTRATE.block(name) { properties: BlockBehaviour.Properties -> Block(properties) }
            .initialProperties(NonNullSupplier { Blocks.IRON_BLOCK })
            .properties { p -> p.isValidSpawn { _, _, _, _ -> false } }
            .blockstate { ctx: DataGenContext<Block, Block>, prov: RegistrateBlockstateProvider ->
                prov.simpleBlock(
                    ctx.entry,
                    prov.models()
                        .cube(
                            name,
                            topBottomTexture,
                            topBottomTexture,
                            sideTexture,
                            sideTexture,
                            sideTexture,
                            sideTexture
                        )
                        .texture("particle", sideTexture)
                        .renderType("minecraft:cutout_mipped")
                )
            }
            .tag(GTToolType.WRENCH.harvestTags[0], BlockTags.MINEABLE_WITH_PICKAXE)
            .item(
                NonNullBiFunction { block: Block, properties: Item.Properties ->
                    BlockItem(
                        block,
                        properties
                    )
                }
            )
            .build()
            .register()
    }

    fun createCasingBlock(
        name: String,
        blockSupplier: NonNullFunction<BlockBehaviour.Properties, Block>,
        texture: ResourceLocation?,
        properties: NonNullSupplier<out Block>,
        renderType: String
    ): BlockEntry<Block> = GTLAddRegistration.REGISTRATE.block(name, blockSupplier)
        .initialProperties(properties)
        .properties { p -> p.isValidSpawn { _, _, _, _ -> false } }
        .blockstate { ctx, prov ->
            prov.simpleBlock(ctx.entry, prov.models().cubeAll(name, texture).renderType(renderType))
        }
        .tag(GTToolType.WRENCH.harvestTags[0], BlockTags.MINEABLE_WITH_PICKAXE)
        .item(
            NonNullBiFunction { block: Block, properties: Item.Properties ->
                BlockItem(
                    block,
                    properties
                )
            }
        )
        .build()
        .register()
}
