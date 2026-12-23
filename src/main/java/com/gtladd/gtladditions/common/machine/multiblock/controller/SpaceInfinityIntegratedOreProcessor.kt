package com.gtladd.gtladditions.common.machine.multiblock.controller

import com.gregtechceu.gtceu.api.gui.fancy.ConfiguratorPanel
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.api.machine.feature.IMachineLife
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic
import com.gtladd.gtladditions.api.machine.logic.GTLAddMultipleRecipesLogic
import com.gtladd.gtladditions.api.machine.multiblock.GTLAddWorkableElectricMultipleRecipesMachine
import com.gtladd.gtladditions.common.data.ParallelData
import com.gtladd.gtladditions.common.data.StructureRenderType
import com.gtladd.gtladditions.common.machine.hatch.OreProcessorHatch
import com.gtladd.gtladditions.common.machine.trait.StructureModifyTrait
import com.gtladd.gtladditions.common.machine.trait.WorkingClockEffectsTrait
import com.gtladd.gtladditions.utils.CommonUtils.createLanguageRainbowComponentOnServer
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.gtladd.gtladditions.utils.recipe.OreProcessorRecipeHelper
import com.gtladd.gtladditions.utils.recipe.RecipeCalculationHelper
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import org.gtlcore.gtlcore.api.machine.IGTLRenderDisabled
import org.gtlcore.gtlcore.common.data.GTLMaterials
import org.gtlcore.gtlcore.utils.MachineIO
import java.util.function.Predicate

class SpaceInfinityIntegratedOreProcessor(holder: IMachineBlockEntity, vararg args: Any?) :
    GTLAddWorkableElectricMultipleRecipesMachine(holder, *args),
    IMachineLife {

    private val structureModify = StructureModifyTrait(this, StructureRenderType.SPACE_ORE_PROCESSOR)

    @field:DescSynced
    val oreProcessorEffects = WorkingClockEffectsTrait(this)

    private var opHatch: OreProcessorHatch? = null

    override fun checkPattern(): Boolean = structureModify.checkPattern()

    override fun onStructureFormed() {
        super.onStructureFormed()
        structureModify.form()
        oreProcessorEffects.updateAnimation()
        parts.forEach {
            if (it is OreProcessorHatch) {
                opHatch = it
                return
            }
        }
    }

    override fun onStructureInvalid() {
        oreProcessorEffects.updateAnimation(false)
        super.onStructureInvalid()
        structureModify.invalidate()
        opHatch = null
    }

    override fun onMachineRemoved() {
        structureModify.restore()
    }

    override fun notifyStatusChanged(oldStatus: RecipeLogic.Status, newStatus: RecipeLogic.Status) {
        super.notifyStatusChanged(oldStatus, newStatus)
        oreProcessorEffects.updateAnimation(newStatus == RecipeLogic.Status.WORKING)
    }

    override fun attachConfigurators(configuratorPanel: ConfiguratorPanel) {
        super.attachConfigurators(configuratorPanel)
        IGTLRenderDisabled.attachConfigurator(configuratorPanel, this as IGTLRenderDisabled)
    }

    override fun createRecipeLogic(vararg args: Any): RecipeLogic = InfinityIntegratedOreProcessorLogic(this)

    override fun getRecipeLogic(): InfinityIntegratedOreProcessorLogic = super.getRecipeLogic() as InfinityIntegratedOreProcessorLogic

    override fun needConfirmMEStock(): Boolean = true

    override fun getTheoreticalParallel(): Long = if (isFormed) Long.MAX_VALUE else 0L

    override fun addParallelDisplay(textList: MutableList<Component?>) {
        textList.add(
            "gtceu.multiblock.parallel".toComponent(
                createLanguageRainbowComponentOnServer(
                    "gtladditions.multiblock.forge_of_the_antichrist.parallel".toComponent
                )
            ).withStyle(ChatFormatting.GRAY)
        )
        textList.add(
            "gtladditions.multiblock.threads".toComponent(
                createLanguageRainbowComponentOnServer(
                    "gtladditions.multiblock.forge_of_the_antichrist.parallel".toComponent
                )
            ).withStyle(ChatFormatting.GRAY)
        )
    }

    override fun getFieldHolder(): ManagedFieldHolder = MANAGED_FIELD_HOLDER

    companion object {
        private val MANAGED_FIELD_HOLDER = ManagedFieldHolder(
            SpaceInfinityIntegratedOreProcessor::class.java,
            GTLAddWorkableElectricMultipleRecipesMachine.MANAGED_FIELD_HOLDER
        )

        private val startupFuel by lazy { GTLMaterials.StellarEnergyRocketFuel.getFluid(100_000) }

        private val BEFORE_RECIPE = Predicate<IRecipeLogicMachine> { machine ->
            MachineIO.inputFluid(machine as SpaceInfinityIntegratedOreProcessor, startupFuel)
        }

        class InfinityIntegratedOreProcessorLogic(
            parallel: SpaceInfinityIntegratedOreProcessor
        ) : GTLAddMultipleRecipesLogic(parallel, BEFORE_RECIPE) {
            override fun getMachine(): SpaceInfinityIntegratedOreProcessor = super.getMachine() as SpaceInfinityIntegratedOreProcessor

            override fun calculateParallels(): ParallelData? {
                val recipes = lookupRecipeIterator()
                return RecipeCalculationHelper.calculateParallelsWithProcessing(
                    recipes,
                    machine,
                    getParallelLimitForRecipe = { Long.MAX_VALUE },
                    getMaxParallelForRecipe = ::getMaxParallel,
                    modifyRecipe = { recipe ->
                        OreProcessorRecipeHelper.copyForOreProcessor(
                            recipe,
                            outputMultiplier = if (getMachine().opHatch?.matchAll == true) 2.0 else 1.0,
                            itemChanceBoost = getMachine().opHatch?.itemChanceBoost ?: 1
                        )
                    },
                    useModifiedRecipe = true
                )?.also { it.addInput(startupFuel) }
            }
        }
    }
}
