package com.gtladd.gtladditions.integration.jade.provider

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IWorkableMultiController
import com.gtladd.gtladditions.api.machine.IThreadModifierMachine
import com.gtladd.gtladditions.api.machine.logic.GTLAddMultipleRecipesLogic
import com.gtladd.gtladditions.api.machine.logic.MutableRecipesLogic
import com.gtladd.gtladditions.api.machine.logic.concurrent.ConcurrentRecipeEngine
import com.gtladd.gtladditions.api.machine.logic.concurrent.IConcurrentRecipeLogic
import com.gtladd.gtladditions.common.machine.multiblock.controller.ConversationMachine
import com.gtladd.gtladditions.common.machine.multiblock.controller.ExoticChemicalComplex
import com.gtladd.gtladditions.common.machine.multiblock.controller.MacroAtomicResonantFragmentStripper
import com.gtladd.gtladditions.common.machine.multiblock.controller.module.ArcanicArmillary
import com.gtladd.gtladditions.common.machine.multiblock.controller.module.HelioFusionExoticizer
import com.gtladd.gtladditions.utils.CommonUtils.createLanguageRainbowComponent
import com.gtladd.gtladditions.utils.ComponentExtensions.literal
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.gtladd.gtladditions.utils.wideBuffer.getInt128
import com.gtladd.gtladditions.utils.wideBuffer.putInt128
import net.minecraft.ChatFormatting
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.Tag
import net.minecraft.network.chat.Component
import org.gtlcore.gtlcore.api.machine.multiblock.IParallelInfo
import org.gtlcore.gtlcore.common.machine.multiblock.generator.GeneratorArrayMachine
import org.gtlcore.gtlcore.common.machine.trait.MultipleRecipesLogic
import org.gtlcore.gtlcore.utils.NumberUtils
import org.gtlcore.gtlcore.utils.datastructure.Int128
import snownee.jade.api.BlockAccessor
import snownee.jade.api.ITooltip

object JadeParallelHelper {
    private const val TAG = "gtladditions:parallel"
    private const val UNLIMITED_THREADS = -1L

    @JvmStatic
    fun appendServerData(tag: CompoundTag, accessor: BlockAccessor): Boolean {
        val machine = (accessor.blockEntity as? IMachineBlockEntity)?.metaMachine
        if (machine is ExoticChemicalComplex) return true
        // A generator array below one full generator reports 0; only GTLCore's provider then shows the recipe's parallels.
        if (machine !is IWorkableMultiController || machine !is IParallelInfo || machine is GeneratorArrayMachine) return false

        val base = machine.theoreticalParallel
        if (base <= 0L) return false

        val concurrent = IConcurrentRecipeLogic.of(machine)
        val actual = when {
            concurrent != null -> concurrent.getConcurrentEngine().actualParallel()
            machine is ConversationMachine -> machine.exactActualParallel()
            else -> Int128(machine.actualParallel)
        }

        tag.put(
            TAG,
            CompoundTag().apply {
                putInt128("actual", actual)
                putLong("base", base)
                putLong("threads", threads(machine, base == Long.MAX_VALUE))
                putInt("processes", if (concurrent != null) ConcurrentRecipeEngine.MAX_PROCESSES else 1)
            }
        )
        return true
    }

    private fun threads(machine: IWorkableMultiController, unlimitedParallel: Boolean): Long {
        if (machine is ConversationMachine) return machine.getConversionSlots().toLong()
        val logic = machine.recipeLogic
        return when {
            logic is MutableRecipesLogic<*> -> logic.getMultipleThreads().toLong()
            logic !is MultipleRecipesLogic || machine is ArcanicArmillary || machine is HelioFusionExoticizer -> 1L
            unlimitedParallel || machine is MacroAtomicResonantFragmentStripper -> UNLIMITED_THREADS
            logic is GTLAddMultipleRecipesLogic -> logic.getMultipleThreads().toLong()
            else -> MultipleRecipesLogic.MAX_THREADS.toLong() + (machine as IThreadModifierMachine).getAdditionalThread()
        }
    }

    @JvmStatic
    fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor): Boolean {
        if (!accessor.serverData.contains(TAG, Tag.TAG_COMPOUND.toInt())) return false

        val data = accessor.serverData.getCompound(TAG)
        val actual = data.getInt128("actual")
        val base = data.getLong("base")
        val threads = data.getLong("threads")
        val processes = data.getInt("processes")
        val single = threads == 1L && processes == 1
        val exact = accessor.showDetails()
        val conversion = (accessor.blockEntity as? IMachineBlockEntity)?.metaMachine is ConversationMachine

        val limit = if (base == Long.MAX_VALUE || threads == UNLIMITED_THREADS) {
            unlimited()
        } else {
            // Threads share the long budget of their process, while each conversion slot and process has its own.
            val perProcess = if (conversion) Int128(base).multiply(threads) else Int128(NumberUtils.saturatedMultiply(base, threads))
            number(perProcess.multiply(processes.toLong()), ChatFormatting.DARK_PURPLE, exact || single)
        }
        tooltip.add(
            if (actual.isPositive) {
                (if (single) "tooltip.gtlcore.parallel.actual_limit" else "gtladditions.parallel.jade.total")
                    .toComponent(number(actual, ChatFormatting.DARK_PURPLE, exact), limit)
            } else {
                (if (single) "gtceu.multiblock.parallel" else "gtladditions.parallel.jade.total_limit").toComponent(limit)
            }
        )
        if (single) return true

        val baseText = if (base == Long.MAX_VALUE) unlimited() else number(Int128(base), ChatFormatting.DARK_PURPLE, exact)
        val threadsText = if (threads == UNLIMITED_THREADS) unlimited() else number(Int128(threads), ChatFormatting.GOLD, exact)
        val processesText = number(Int128(processes.toLong()), ChatFormatting.GOLD, exact)
        tooltip.add(
            when {
                conversion -> "gtladditions.parallel.jade.breakdown.slots".toComponent(baseText, threadsText)
                processes > 1 && threads == 1L -> "gtladditions.parallel.jade.breakdown.processes".toComponent(baseText, processesText)
                processes > 1 -> "gtladditions.parallel.jade.breakdown.threads_processes".toComponent(baseText, threadsText, processesText)
                else -> "gtladditions.parallel.jade.breakdown.threads".toComponent(baseText, threadsText)
            }
        )
        return true
    }

    private fun number(value: Int128, color: ChatFormatting, exact: Boolean): Component =
        (if (exact) value.toFormattedString().literal else NumberUtils.numberText(value.toDouble())).withStyle(color)

    private fun unlimited(): Component = createLanguageRainbowComponent("∞".literal)
}
