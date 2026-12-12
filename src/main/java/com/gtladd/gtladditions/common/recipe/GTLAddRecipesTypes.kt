package com.gtladd.gtladditions.common.recipe

import com.gregtechceu.gtceu.api.GTCEuAPI
import com.gregtechceu.gtceu.api.block.ICoilType
import com.gregtechceu.gtceu.api.capability.recipe.IO
import com.gregtechceu.gtceu.api.gui.GuiTextures
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.GTRecipeType
import com.gregtechceu.gtceu.common.block.CoilBlock
import com.gregtechceu.gtceu.common.data.GTRecipeTypes
import com.gregtechceu.gtceu.common.data.GTSoundEntries
import com.gregtechceu.gtceu.utils.FormattingUtil
import com.gtladd.gtladditions.api.machine.feature.IStructureTierMachine
import com.gtladd.gtladditions.client.gui.ArcanicAstralInjectionRecipeUI
import com.gtladd.gtladditions.client.gui.ChaosWeaveRecipeUI
import com.gtladd.gtladditions.client.gui.CompressedAstralArrayRecipeUI
import com.gtladd.gtladditions.client.gui.GenesisEngineRecipeUI
import com.gtladd.gtladditions.common.modify.GTLAddSoundEntries
import com.gtladd.gtladditions.common.modify.RecipesModify
import com.lowdragmc.lowdraglib.gui.texture.ProgressTexture.FillDirection
import com.lowdragmc.lowdraglib.gui.texture.ResourceTexture
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget
import com.lowdragmc.lowdraglib.gui.widget.SlotWidget
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup
import com.lowdragmc.lowdraglib.utils.CycleItemStackHandler
import com.lowdragmc.lowdraglib.utils.LocalizationUtils
import it.unimi.dsi.fastutil.objects.ObjectArrayList
import net.minecraft.client.resources.language.I18n
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack
import org.gtlcore.gtlcore.common.data.GTLRecipeTypes.COSMOS_SIMULATION_RECIPES
import org.gtlcore.gtlcore.common.data.GTLSoundEntries
import java.util.function.Supplier

@Suppress("JoinDeclarationAndAssignment")
object GTLAddRecipesTypes {
    @JvmField
    val MULTIPLE_TYPE_RECIPES: Set<GTRecipeType>
    val PHOTON_MATRIX_ETCH: GTRecipeType
    val EM_RESONANCE_CONVERSION_FIELD: GTRecipeType
    val CIRCUIT_RESONATIC_ASSEMBLE: GTRecipeType
    val TECTONIC_FAULT_GENERATOR: GTRecipeType
    val BIOLOGICAL_SIMULATION: GTRecipeType
    val VOIDFLUX_REACTION: GTRecipeType
    val STELLAR_LGNITION: GTRecipeType
    val CHAOTIC_ALCHEMY: GTRecipeType
    val ANTIENTROPY_CONDENSATION: GTRecipeType

    @JvmField
    val MOLECULAR_DECONSTRUCTION: GTRecipeType
    val UNIVERSE_SANDBOX: GTRecipeType

    @JvmField
    val CHAOS_WEAVE: GTRecipeType

    @JvmField
    val GENESIS_ENGINE: GTRecipeType
    val STAR_CORE_STRIPPER: GTRecipeType
    val MATTER_EXOTIC: GTRecipeType
    val LEYLINE_CRYSTALLIZE: GTRecipeType

    @JvmField
    val INTER_STELLAR: GTRecipeType
    val NIGHTMARE_CRAFTING: GTRecipeType
    val SPACE_ORE_PROCESSOR: GTRecipeType
    val TRANSMUTATION_BLOCK_CONVERSION: GTRecipeType

    @JvmField
    val SPACETIME_STASIS: GTRecipeType

    @JvmField
    val SUPRATEMPORAL_BOOSTING: GTRecipeType

    @JvmField
    val TIME_SPACE_DISTORTION: GTRecipeType
    val FORGE_OF_THE_ANTICHRIST: GTRecipeType
    val QUANTUM_OSCILLATION: GTRecipeType
    val BIO_CULTIVATION: GTRecipeType

    @JvmField
    val COMPRESSED_ASTRAL_ARRAY: GTRecipeType

    @JvmField
    val ARCANIC_ASTRAL_INJECTION: GTRecipeType

    val EVOLUTION_OF_PRIMORDIAL: GTRecipeType

    fun init() {
        RecipesModify.init()
    }

    init {
        CIRCUIT_RESONATIC_ASSEMBLE = GTRecipeTypes.register("circuit_resonatic_assemble", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN).setMaxIOSize(6, 1, 1, 0)
            .setSlotOverlay(false, false, GuiTextures.CIRCUIT_OVERLAY)
            .setProgressBar(GuiTextures.PROGRESS_BAR_CIRCUIT_ASSEMBLER, FillDirection.LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.ARC)
        PHOTON_MATRIX_ETCH = GTRecipeTypes.register("photon_matrix_etch", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN).setMaxIOSize(3, 1, 1, 0).setMaxTooltips(4)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT).setSound(GTSoundEntries.ARC)
        EM_RESONANCE_CONVERSION_FIELD =
            GTRecipeTypes.register("em_resonance_conversion_field", GTRecipeTypes.MULTIBLOCK)
                .setEUIO(IO.IN).setMaxIOSize(2, 1, 0, 0)
                .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT)
                .setSound(GTSoundEntries.ARC)
        TECTONIC_FAULT_GENERATOR = GTRecipeTypes.register("tectonic_fault_generator", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN).setMaxIOSize(2, 1, 0, 0)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT).setSound(GTSoundEntries.ARC)
        BIOLOGICAL_SIMULATION = GTRecipeTypes.register("biological_simulation", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN).setMaxIOSize(3, 7, 2, 0)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT).setSound(GTSoundEntries.ARC)
        VOIDFLUX_REACTION = GTRecipeTypes.register("voidflux_reaction", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN).setMaxIOSize(3, 0, 0, 1)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT).setSound(GTSoundEntries.ARC)
        STELLAR_LGNITION = GTRecipeTypes.register("stellar_lgnition", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN)
            .setMaxIOSize(1, 0, 1, 1)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARC_FURNACE, FillDirection.LEFT_TO_RIGHT)
            .addDataInfo { data: CompoundTag? ->
                val temp = data!!.getInt("ebf_temp")
                LocalizationUtils.format("gtceu.recipe.temperature", FormattingUtil.formatNumbers(temp))
            }.addDataInfo { data: CompoundTag? ->
                val temp = data!!.getInt("ebf_temp")
                val material = ICoilType.getMinRequiredType(temp)?.material ?: return@addDataInfo ""
                LocalizationUtils.format("gtceu.recipe.coil.tier", I18n.get(material.unlocalizedName))
            }.setUiBuilder { recipe: GTRecipe?, widgetGroup: WidgetGroup? ->
                val temp = recipe!!.data.getInt("ebf_temp")
                val items: MutableList<MutableList<ItemStack>> = ObjectArrayList()
                items.add(
                    GTCEuAPI.HEATING_COILS.entries
                        .filter { coil -> coil.key.coilTemperature >= temp }
                        .map { coil ->
                            ItemStack(coil.value.get())
                        }.toMutableList()
                )
                widgetGroup!!.addWidget(
                    SlotWidget(
                        CycleItemStackHandler(items),
                        0,
                        widgetGroup.size.width - 50,
                        widgetGroup.size.height - 40,
                        false,
                        false
                    )
                )
            }.setSound(GTSoundEntries.ARC)
        CHAOTIC_ALCHEMY = GTRecipeTypes.register("chaotic_alchemy", GTRecipeTypes.MULTIBLOCK)
            .setMaxIOSize(9, 0, 3, 1)
            .setEUIO(IO.IN).setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT)
            .setSlotOverlay(false, false, false, GuiTextures.FURNACE_OVERLAY_1)
            .setSlotOverlay(false, false, true, GuiTextures.FURNACE_OVERLAY_1)
            .setSlotOverlay(false, true, false, GuiTextures.FURNACE_OVERLAY_2)
            .setSlotOverlay(false, true, true, GuiTextures.FURNACE_OVERLAY_2)
            .setSlotOverlay(true, true, false, GuiTextures.FURNACE_OVERLAY_2)
            .setSlotOverlay(true, true, true, GuiTextures.FURNACE_OVERLAY_2)
            .addDataInfo { data: CompoundTag? ->
                val temp = data!!.getInt("ebf_temp")
                LocalizationUtils.format("gtceu.recipe.temperature", FormattingUtil.formatNumbers(temp))
            }.addDataInfo { data: CompoundTag? ->
                val temp = data!!.getInt("ebf_temp")
                val material = ICoilType.getMinRequiredType(temp)?.material ?: return@addDataInfo ""
                LocalizationUtils.format("gtceu.recipe.coil.tier", I18n.get(material.unlocalizedName))
            }.setMaxTooltips(4).setUiBuilder { recipe: GTRecipe?, widgetGroup: WidgetGroup? ->
                val temp = recipe!!.data.getInt("ebf_temp")
                val items: MutableList<MutableList<ItemStack>> = ObjectArrayList()
                items.add(
                    GTCEuAPI.HEATING_COILS.entries
                        .filter { coil: MutableMap.MutableEntry<ICoilType, Supplier<CoilBlock>> -> coil.key.coilTemperature >= temp }
                        .map { coil: MutableMap.MutableEntry<ICoilType, Supplier<CoilBlock>> ->
                            ItemStack(coil.value.get())
                        }
                        .toMutableList()
                )
                widgetGroup!!.addWidget(
                    SlotWidget(
                        CycleItemStackHandler(items),
                        0,
                        widgetGroup.size.width - 25,
                        widgetGroup.size.height - 40,
                        false,
                        false
                    )
                )
            }.setSound(GTSoundEntries.ARC)
        ANTIENTROPY_CONDENSATION = GTRecipeTypes.register("antientropy_condensation", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN).setMaxIOSize(2, 2, 2, 1)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT).setSound(GTSoundEntries.ARC)
        MOLECULAR_DECONSTRUCTION = GTRecipeTypes.register("molecular_deconstruction", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN).setMaxIOSize(1, 0, 0, 1)
            .setProgressBar(GuiTextures.PROGRESS_BAR_EXTRACT, FillDirection.LEFT_TO_RIGHT).setSound(GTSoundEntries.ARC)
        UNIVERSE_SANDBOX = GTRecipeTypes.register("universe_sandbox", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN).setMaxIOSize(1, 120, 1, 18)
            .setProgressBar(GuiTextures.PROGRESS_BAR_EXTRACT, FillDirection.LEFT_TO_RIGHT).setSound(GTSoundEntries.ARC)
        CHAOS_WEAVE = GTRecipeTypes.register("chaos_weave", GTRecipeTypes.MULTIBLOCK)
            .let { it.setRecipeUI(ChaosWeaveRecipeUI(it)) }
            .setEUIO(IO.IN).setMaxIOSize(1, 1, 0, 0)
            .setProgressBar(GuiTextures.PROGRESS_BAR_EXTRACT, FillDirection.LEFT_TO_RIGHT).setSound(GTSoundEntries.ARC)
        GENESIS_ENGINE = GTRecipeTypes.register("genesis_engine", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.OUT).setMaxIOSize(2, 1, 0, 0)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT)
            .addDataInfo { data: CompoundTag ->
                val tier = data.getInt(IStructureTierMachine.RECIPE_TIER)
                if (tier > 0) LocalizationUtils.format("gtladditions.structure_tier.recipe", tier) else ""
            }
            .setUiBuilder { recipe: GTRecipe, page: WidgetGroup -> GenesisEngineRecipeUI.build(recipe, page) }
            .setSound(GTLAddSoundEntries.GENESIS_ENGINE)
        STAR_CORE_STRIPPER = GTRecipeTypes.register("star_core_stripper", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN).setMaxIOSize(3, 12, 1, 1)
            .setMaxTooltips(3)
            .setProgressBar(GuiTextures.PROGRESS_BAR_MACERATE, FillDirection.LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.MINER)
        MATTER_EXOTIC = GTRecipeTypes.register("matter_exotic", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN).setMaxIOSize(2, 1, 4, 1)
            .setMaxTooltips(3)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT)
            .setUiBuilder { _: GTRecipe?, widgetGroup: WidgetGroup ->
                widgetGroup.addWidget(
                    ImageWidget(
                        widgetGroup.size.width - 125,
                        widgetGroup.size.height - 86,
                        16,
                        16,
                        ResourceTexture("gtladditions:textures/gui/matter_exotic_catalyst.png")
                    )
                )
            }
            .setSound(GTLSoundEntries.FUSIONLOOP)
        LEYLINE_CRYSTALLIZE = GTRecipeTypes.register("leyline_crystallize", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN).setMaxIOSize(9, 1, 0, 0)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.ARC)
        INTER_STELLAR = GTRecipeTypes.register("inter_stellar", GTRecipeTypes.DUMMY)
            .setXEIVisible(false)
            .setSound(GTLAddSoundEntries.INTER_STELLAR)
        NIGHTMARE_CRAFTING = GTRecipeTypes.register("nightmare_crafting", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN).setMaxIOSize(16, 1, 1, 0)
            .setMaxTooltips(3)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.SCIENCE)
        SPACE_ORE_PROCESSOR = GTRecipeTypes.register("space_ore_processor", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN)
            .setMaxIOSize(2, 9, 0, 0)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.MACERATOR)
        TRANSMUTATION_BLOCK_CONVERSION = GTRecipeTypes.register("transmutation_block_conversion", GTRecipeTypes.DUMMY)
            .setXEIVisible(false)
            .setSound(GTLAddSoundEntries.INTER_STELLAR)
        SPACETIME_STASIS = GTRecipeTypes.register("spacetime_stasis", GTRecipeTypes.DUMMY)
            .setXEIVisible(false)
            .setSound(GTSoundEntries.SCIENCE)
        SUPRATEMPORAL_BOOSTING = GTRecipeTypes.register("supratemporal_boosting", GTRecipeTypes.DUMMY)
            .setXEIVisible(false)
            .setSound(GTLAddSoundEntries.GENESIS_ENGINE)
        TIME_SPACE_DISTORTION = GTRecipeTypes.register("time_space_distortion", GTRecipeTypes.DUMMY)
            .setXEIVisible(false)
            .setSound(GTLAddSoundEntries.QUANTUM_OSCILLATION)
        COMPRESSED_ASTRAL_ARRAY = GTRecipeTypes.register("compressed_astral_array", GTRecipeTypes.MULTIBLOCK)
            .let { it.setRecipeUI(CompressedAstralArrayRecipeUI(it)) }
            .setEUIO(IO.IN)
            .setMaxIOSize(4, 0, 1, 0)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT)
            .setSound(GTLAddSoundEntries.ARCANIC_ASTROGRAPH)
        ARCANIC_ASTRAL_INJECTION = GTRecipeTypes.register("arcanic_astral_injection", GTRecipeTypes.MULTIBLOCK)
            .let { it.setRecipeUI(ArcanicAstralInjectionRecipeUI(it)) }
            .setEUIO(IO.IN)
            .setMaxIOSize(3, 1, 2, 0)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT)
            .setSound(GTLAddSoundEntries.ARCANIC_ASTRAL_INJECTION)
        EVOLUTION_OF_PRIMORDIAL = GTRecipeTypes.register("evolution_of_primordial", GTRecipeTypes.MULTIBLOCK)
            .setEUIO(IO.IN)
            .setMaxIOSize(1, 1, 2, 16)
            .setProgressBar(GuiTextures.PROGRESS_BAR_ARROW, FillDirection.LEFT_TO_RIGHT)
            .setSound(GTSoundEntries.CHEMICAL)
        FORGE_OF_THE_ANTICHRIST = GTRecipeTypes.register("forge_of_the_antichrist", GTRecipeTypes.DUMMY)
            .setXEIVisible(false)
            .setSound(GTLAddSoundEntries.FORGE_OF_THE_ANTICHRIST)
        QUANTUM_OSCILLATION = GTRecipeTypes.register("quantum_oscillation", GTRecipeTypes.DUMMY)
            .setXEIVisible(false)
            .setSound(GTLAddSoundEntries.QUANTUM_OSCILLATION)
        BIO_CULTIVATION = GTRecipeTypes.register("bio_cultivation", GTRecipeTypes.DUMMY)
            .setXEIVisible(false)
            .setSound(GTSoundEntries.COOLING)

        MULTIPLE_TYPE_RECIPES = setOf(
            FORGE_OF_THE_ANTICHRIST,
            QUANTUM_OSCILLATION,
            BIO_CULTIVATION,
            COSMOS_SIMULATION_RECIPES
        )
    }
}
