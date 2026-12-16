package com.gtladd.gtladditions.common.machine.multiblock.controller.mutable

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic
import com.gtladd.gtladditions.api.machine.IConcurrentMachine
import com.gtladd.gtladditions.api.machine.IThreadModifierMachine
import com.gtladd.gtladditions.api.machine.IWirelessElectricMultiblockMachine
import com.gtladd.gtladditions.api.machine.feature.IThreadModifierPart
import com.gtladd.gtladditions.api.machine.logic.MutableRecipesLogic
import org.gtlcore.gtlcore.api.machine.multiblock.ParallelMachine
import org.gtlcore.gtlcore.api.machine.trait.IRecipeCapabilityMachine
import org.gtlcore.gtlcore.common.machine.multiblock.electric.PCBFactoryMachine

class MutablePCBFactoryMachine(holder: IMachineBlockEntity) :
    PCBFactoryMachine(holder),
    IWirelessElectricMultiblockMachine,
    IThreadModifierMachine,
    IConcurrentMachine,
    ParallelMachine {
    private var threadPartMachine: IThreadModifierPart? = null

    private val nanoSwarmMultiplier: Double
        get() {
            val itemStack = machineStorageItem
            return when (itemStack.`kjs$getId`()) {
                "gtceu:vibranium_nanoswarm" -> (100 - itemStack.count) / 400.0
                "gtceu:gold_nanoswarm" -> (100 - itemStack.count * 0.5) / 100.0
                else -> 1.0
            }
        }

    override fun createRecipeLogic(vararg args: Any): RecipeLogic {
        val machine = this
        return object : MutableRecipesLogic<MutablePCBFactoryMachine>(machine) {
            override val energyReductionMultiplier: Double
                get() = super.energyReductionMultiplier * getMachine().nanoSwarmMultiplier
        }
    }

    @Suppress("UNCHECKED_CAST")
    override fun getRecipeLogic(): MutableRecipesLogic<MutablePCBFactoryMachine> = super.getRecipeLogic() as MutableRecipesLogic<MutablePCBFactoryMachine>

    override fun onStructureInvalid() {
        super.onStructureInvalid()
        threadPartMachine = null
        getRecipeLogic().setUseMultipleRecipes(false)
    }

    override fun onPartUnload() {
        super.onPartUnload()
        threadPartMachine = null
        getRecipeLogic().setUseMultipleRecipes(false)
    }

    @Suppress("CAST_NEVER_SUCCEEDS")
    override fun getMaxParallel(): Int = (this as IRecipeCapabilityMachine).parallelHatch?.currentParallel ?: 1

    override fun setThreadPartMachine(threadModifierPart: IThreadModifierPart) {
        this.threadPartMachine = threadModifierPart
    }

    override fun getThreadPartMachine(): IThreadModifierPart? = this.threadPartMachine
}
