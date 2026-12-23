package com.gtladd.gtladditions.common.machine.multiblock.controller.module

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic
import com.gtladd.gtladditions.api.machine.IConcurrentMachine
import com.gtladd.gtladditions.api.machine.IThreadModifierMachine
import com.gtladd.gtladditions.api.machine.IWirelessElectricMultiblockMachine
import com.gtladd.gtladditions.api.machine.feature.IThreadModifierPart
import com.gtladd.gtladditions.api.machine.logic.MutableRecipesLogic
import org.gtlcore.gtlcore.api.machine.multiblock.ParallelMachine
import org.gtlcore.gtlcore.common.machine.multiblock.electric.SuprachronalAssemblyLineMachine
import org.gtlcore.gtlcore.common.machine.multiblock.electric.SuprachronalAssemblyLineModuleMachine

class SuprachronalResonaticCircuitAssemblyModule(holder: IMachineBlockEntity, vararg args: Any?) :
    SuprachronalAssemblyLineModuleMachine(holder, *args),
    IWirelessElectricMultiblockMachine,
    IThreadModifierMachine,
    IConcurrentMachine,
    ParallelMachine {

    override fun createRecipeLogic(vararg args: Any): RecipeLogic = MutableRecipesLogic(this, 1.0, 0.4)

    @Suppress("UNCHECKED_CAST")
    override fun getRecipeLogic(): MutableRecipesLogic<SuprachronalResonaticCircuitAssemblyModule> =
        super.getRecipeLogic() as MutableRecipesLogic<SuprachronalResonaticCircuitAssemblyModule>

    override fun getMaxParallel(): Int = parallel

    override fun getThreadPartMachine(): IThreadModifierPart? =
        (host as? IThreadModifierMachine)?.getThreadPartMachine()

    override fun onConnected(host: SuprachronalAssemblyLineMachine) = onConcurrentStateChanged()

    override fun onDisconnected() = onConcurrentStateChanged()

    override fun onConcurrentStateChanged() {
        getRecipeLogic().setUseMultipleRecipes(getThreadPartMachine() != null)
        super.onConcurrentStateChanged()
    }
}
