package com.gtladd.gtladditions.integration.jade.provider

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.api.machine.gui.ExoticChemicalDisplay
import com.gtladd.gtladditions.api.machine.logic.chemical.ExoticChemicalRecipeMode
import com.gtladd.gtladditions.common.machine.multiblock.controller.ExoticChemicalComplex
import com.gtladd.gtladditions.utils.jade.MultiUnitJade
import com.gtladd.gtladditions.utils.jade.MultiUnitJade.colored
import com.gtladd.gtladditions.utils.jade.MultiUnitJadePages
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.Tag
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
import net.minecraft.resources.ResourceLocation
import snownee.jade.api.BlockAccessor
import snownee.jade.api.IBlockComponentProvider
import snownee.jade.api.IServerDataProvider
import snownee.jade.api.ITooltip
import snownee.jade.api.config.IPluginConfig
import java.math.BigInteger

object ExoticChemicalProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {

    // Same order as the unlocked states in ExoticChemicalUnitState.
    private enum class State(val key: String, val style: MultiUnitJade.StatusStyle) {
        RUN("run", MultiUnitJade.StatusStyle.RUN),
        WAIT("wait", MultiUnitJade.StatusStyle.WAIT),
        PAUSE("pause", MultiUnitJade.StatusStyle.PAUSE),
        IDLE("idle", MultiUnitJade.StatusStyle.IDLE)
    }

    private class Row(
        val id: Int,
        val state: State,
        val mode: ExoticChemicalRecipeMode,
        val progress: Int,
        val duration: Int,
        val outputCount: Int,
        val outputs: ListTag
    )

    // ========================================
    // JADE PROVIDER
    // ========================================

    override fun getUid(): ResourceLocation = GTLAdditions.id("exotic_chemical_complex")

    override fun appendServerData(tag: CompoundTag, accessor: BlockAccessor) {
        val host = (accessor.blockEntity as? IMachineBlockEntity)?.metaMachine as? ExoticChemicalComplex ?: return
        ExoticChemicalDisplay.writeJade(tag, host.getRecipeLogic())
    }

    override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
        val t = accessor.serverData
        if (!t.contains("tier", Tag.TAG_INT.toInt())) {
            MultiUnitJadePages.compact()
            return
        }

        val tier = t.getInt("tier")
        val header = colored(ExoticChemicalDisplay.label("tier.$tier"), 0xFFFFFF)
        if (tier >= 3 && t.contains("modeCounts", Tag.TAG_BYTE_ARRAY.toInt())) {
            appendModeSummary(header, t.getByteArray("modeCounts"))
        }
        tooltip.add(header)
        if (t.contains("eut")) MultiUnitJade.addEnergyLine(tooltip, BigInteger(t.getByteArray("eut")))

        // The server sends only units with a current run (duration > 0), so like an ordinary GT machine an idle unit shows nothing.
        val tags = t.getList("units", Tag.TAG_COMPOUND.toInt())
        val units = List(tags.size) {
            val r = tags.getCompound(it)
            Row(
                r.getInt("id"),
                State.entries[r.getByte("state").toInt()],
                ExoticChemicalRecipeMode.of(r.getByte("mode").toInt()),
                r.getInt("progress"),
                r.getInt("duration"),
                r.getInt("outputCount"),
                r.getList("outputs", Tag.TAG_COMPOUND.toInt())
            )
        }

        if (accessor.showDetails()) {
            if (units.isEmpty()) {
                MultiUnitJadePages.compact()
                return
            }

            val host = (accessor.blockEntity as? IMachineBlockEntity)?.metaMachine as? ExoticChemicalComplex
            MultiUnitJadePages.paged(tooltip, host, units, { unit(tooltip, it, true) }) { page, pages ->
                ExoticChemicalDisplay.label("jade_page", page, pages)
            }
        } else {
            MultiUnitJadePages.compact()

            val nexus = units.firstOrNull { it.id == 0 }
            nexus?.let { unit(tooltip, it, false) }

            val locals = units.filter { it.id > 0 }
            val shown = locals.sortedBy {
                when (it.state) {
                    State.WAIT, State.PAUSE -> 0
                    State.RUN -> 1
                    else -> 2
                }
            }.take(if (nexus != null) MultiUnitJade.PER_PAGE - 1 else MultiUnitJade.PER_PAGE)
            shown.forEach { unit(tooltip, it, false) }

            val remaining = locals.size - shown.size
            if (remaining > 0) {
                tooltip.add(colored(ExoticChemicalDisplay.label("jade_more", remaining), 0x9A9A9A))
            }
        }
    }

    // ========================================
    // TOOLTIP RENDERING
    // ========================================

    private fun appendModeSummary(header: MutableComponent, counts: ByteArray) {
        var added = false
        for (mode in ExoticChemicalRecipeMode.entries) {
            val count = counts.getOrNull(mode.ordinal)?.toInt() ?: 0
            if (count <= 0) continue

            header.append(colored(Component.literal(if (added) " / " else " · "), 0x888888))
            header.append(colored(ExoticChemicalDisplay.recipeMode(mode).append(" $count"), mode.jadeColor))
            added = true
        }
    }

    private fun unit(tooltip: ITooltip, r: Row, expanded: Boolean) {
        val name = ExoticChemicalDisplay.label("unit.${r.id}")
        val heading = colored(Component.literal(r.id.toString().padStart(2, '0') + " ").append(name).append("  "), 0xE8E8E8)
            .append(colored(ExoticChemicalDisplay.label("state." + r.state.key), r.state.style.text))

        if (r.mode != ExoticChemicalRecipeMode.LARGE_CHEMICAL) {
            heading.append("  ").append(colored(ExoticChemicalDisplay.recipeMode(r.mode), r.mode.jadeColor))
        }

        MultiUnitJade.addUnit(tooltip, heading, r.state.style, r.progress, r.duration, r.outputCount, r.outputs, expanded)
    }
}
