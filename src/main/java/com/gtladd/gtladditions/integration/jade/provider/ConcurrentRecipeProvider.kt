package com.gtladd.gtladditions.integration.jade.provider

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.utils.FormattingUtil
import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.api.machine.gui.MultiUnitDisplay
import com.gtladd.gtladditions.api.machine.logic.concurrent.ConcurrentRecipeEngine
import com.gtladd.gtladditions.api.machine.logic.concurrent.IConcurrentRecipeLogic
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.gtladd.gtladditions.utils.jade.MultiUnitJade
import com.gtladd.gtladditions.utils.jade.MultiUnitJade.colored
import com.gtladd.gtladditions.utils.jade.MultiUnitJadePages
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.Tag
import net.minecraft.resources.ResourceLocation
import org.gtlcore.gtlcore.utils.NumberUtils
import snownee.jade.api.BlockAccessor
import snownee.jade.api.IBlockComponentProvider
import snownee.jade.api.IServerDataProvider
import snownee.jade.api.ITooltip
import snownee.jade.api.config.IPluginConfig
import java.math.BigInteger

object ConcurrentRecipeProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {

    private const val TAG = "concurrent"

    // Same order as ConcurrentProcess.State, plus PAUSE for a paused machine.
    private enum class State(val key: String, val style: MultiUnitJade.StatusStyle) {
        RUN("run", MultiUnitJade.StatusStyle.RUN),
        WAIT("wait", MultiUnitJade.StatusStyle.WAIT),
        PAUSE("pause", MultiUnitJade.StatusStyle.PAUSE)
    }

    private class Row(
        val id: Int,
        val state: State,
        val parallel: Long,
        val progress: Int,
        val duration: Int,
        val outputCount: Int,
        val outputs: ListTag
    )

    override fun getUid(): ResourceLocation = GTLAdditions.id("concurrent_recipe")

    override fun appendServerData(tag: CompoundTag, accessor: BlockAccessor) {
        val logic = IConcurrentRecipeLogic.of((accessor.blockEntity as? IMachineBlockEntity)?.metaMachine) ?: return
        val engine = logic.getConcurrentEngine()
        val paused = engine.logic.isSuspend

        val processes = ListTag()
        for (i in 0 until ConcurrentRecipeEngine.MAX_PROCESSES) {
            val process = engine.getProcess(i) ?: continue
            val preview = ListTag()
            processes.add(
                CompoundTag().apply {
                    putInt("id", i + 1)
                    putByte("state", (if (paused) State.PAUSE.ordinal else process.state.ordinal).toByte())
                    putLong("parallel", process.parallel)
                    putInt("progress", process.progress)
                    putInt("duration", process.duration)
                    putInt("outputCount", MultiUnitDisplay.writeOutputs(process.recipe, preview))
                    put("outputs", preview)
                }
            )
        }

        tag.put(
            TAG,
            CompoundTag().apply {
                putInt("active", engine.activeCount)
                val eut = engine.totalEUt()
                if (eut.signum() != 0) putByteArray("eut", eut.negate().toByteArray())
                put("processes", processes)
            }
        )
    }

    override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
        if (!accessor.serverData.contains(TAG, Tag.TAG_COMPOUND.toInt())) return
        val t = accessor.serverData.getCompound(TAG)

        tooltip.add(
            colored(
                "gtladditions.concurrent.jade.header".toComponent(t.getInt("active"), ConcurrentRecipeEngine.MAX_PROCESSES),
                0xFFD27F
            )
        )

        val tags = t.getList("processes", Tag.TAG_COMPOUND.toInt())
        val rows = List(tags.size) {
            val r = tags.getCompound(it)
            Row(
                r.getInt("id"),
                State.entries[r.getByte("state").toInt()],
                r.getLong("parallel"),
                r.getInt("progress"),
                r.getInt("duration"),
                r.getInt("outputCount"),
                r.getList("outputs", Tag.TAG_COMPOUND.toInt())
            )
        }

        if (rows.isEmpty() || !accessor.showDetails()) {
            MultiUnitJadePages.compact()

            val shown = rows.sortedBy { if (it.state == State.RUN) 1 else 0 }.take(MultiUnitJade.PER_PAGE)
            shown.forEach { process(tooltip, it, false) }
            if (rows.size > shown.size) {
                tooltip.add(colored("gtladditions.concurrent.jade.more".toComponent(rows.size - shown.size), 0x9A9A9A))
            }
            return
        }

        val host = (accessor.blockEntity as? IMachineBlockEntity)?.metaMachine
        MultiUnitJadePages.paged(tooltip, host, rows, { process(tooltip, it, true) }) { page, pages ->
            "gtladditions.concurrent.jade.page".toComponent(page, pages)
        }
    }

    /**
     * Draws the total draw of all processes; called from the recipe logic provider so it keeps the native energy line position.
     *
     * - Returns false when no concurrent data or no draw is present.
     */
    @JvmStatic
    fun addEnergyLine(tooltip: ITooltip, accessor: BlockAccessor): Boolean {
        val t = accessor.serverData.getCompound(TAG)
        if (!t.contains("eut", Tag.TAG_BYTE_ARRAY.toInt())) return false
        MultiUnitJade.addEnergyLine(tooltip, BigInteger(t.getByteArray("eut")))
        return true
    }

    private fun process(tooltip: ITooltip, r: Row, expanded: Boolean) {
        val parallel = if (expanded) FormattingUtil.formatNumbers(r.parallel) else NumberUtils.formatLong(r.parallel)
        val heading = colored("gtladditions.concurrent.jade.process".toComponent(r.id.toString().padStart(2, '0')), 0xE8E8E8)
            .append("  ")
            .append(colored("gtladditions.concurrent.state.${r.state.key}".toComponent, r.state.style.text))
            .append("  ")
            .append(colored("gtladditions.concurrent.jade.parallel".toComponent(parallel), 0xAAAAAA))

        MultiUnitJade.addUnit(tooltip, heading, r.state.style, r.progress, r.duration, r.outputCount, r.outputs, expanded)
    }
}
