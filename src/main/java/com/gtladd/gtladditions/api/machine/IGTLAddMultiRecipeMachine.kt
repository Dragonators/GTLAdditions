package com.gtladd.gtladditions.api.machine

import org.gtlcore.gtlcore.api.machine.multiblock.ParallelMachine

interface IGTLAddMultiRecipeMachine :
    IWirelessElectricMultiblockMachine,
    IThreadModifierMachine,
    IConcurrentMachine,
    ParallelMachine {
    fun getLimitedDuration(): Int = 20

    fun setLimitedDuration(duration: Int) {}
}
