package com.gtladd.gtladditions.api.machine

import com.gregtechceu.gtceu.api.machine.MetaMachine
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine
import com.gtladd.gtladditions.api.machine.logic.concurrent.IConcurrentRecipeLogic
import com.gtladd.gtladditions.common.modify.MutableMultiBlockModify

interface IConcurrentMachine {
    fun supportsConcurrentMode(): Boolean = (this as? IRecipeLogicMachine)?.recipeLogic is IConcurrentRecipeLogic &&
        !MutableMultiBlockModify.isConcurrentDisabled((this as? MetaMachine)?.definition)

    fun isConcurrentEnabled(): Boolean =
        (this as? IThreadModifierMachine)?.getThreadPartMachine()?.isConcurrentEnabled() == true

    fun onConcurrentStateChanged() {
        ((this as? IRecipeLogicMachine)?.recipeLogic as? IConcurrentRecipeLogic)?.getConcurrentEngine()?.onConcurrentStateChanged()
    }
}
