package com.gtladd.gtladditions.utils.wideBuffer

import appeng.api.stacks.AEFluidKey
import appeng.api.stacks.AEItemKey
import appeng.api.stacks.AEKey
import com.gregtechceu.gtceu.integration.jade.GTElementHelper
import com.gtladd.gtladditions.api.machine.IWidePatternBuffer
import com.lowdragmc.lowdraglib.side.fluid.FluidStack
import net.minecraft.ChatFormatting
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.Tag
import net.minecraft.network.chat.Component
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.material.Fluid
import org.gtlcore.gtlcore.common.machine.multiblock.part.ae.MEPatternBufferPartMachineBase
import org.gtlcore.gtlcore.integration.ae2.MEFluidUnits
import org.gtlcore.gtlcore.utils.NumberUtils
import org.gtlcore.gtlcore.utils.Registries
import org.gtlcore.gtlcore.utils.datastructure.Int128
import org.gtlcore.gtlcore.utils.datastructure.Int128.ZERO
import snownee.jade.api.ITooltip
import snownee.jade.api.fluid.JadeFluidObject

object WideBufferDisplay {
    const val MARKER = "gtladdWideBufferDisplay"
    private const val COUNT = "precise_count"

    fun write(tag: CompoundTag, machine: MEPatternBufferPartMachineBase, pendingAmounts: Map<AEKey, Int128>) {
        tag.putBoolean(MARKER, true)
        tag.putInt("proxies", machine.boundProxyPositions.size)

        val items = linkedMapOf<Item, Int128>()
        val fluids = linkedMapOf<Fluid, Int128>()
        val slots = machine as IWidePatternBuffer

        for (index in 0 until slots.wideSlotCount()) {
            val slot = slots.wideSlot(index)
            slot.wideInputs().forEach { (key, amount) ->
                when (key) {
                    is AEItemKey -> items.getOrPut(key.item) { ZERO() }.saturatedAdd(amount)
                    is AEFluidKey -> fluids.getOrPut(key.fluid) { ZERO() }.saturatedAdd(amount)
                }
            }

            slot.catalystItems().forEach { (key, amount) ->
                if (amount > 0L) items.getOrPut(key.item) { ZERO() }.saturatedAdd(amount)
            }
            slot.catalystFluids().forEach { (key, amount) ->
                if (amount > 0L) fluids.getOrPut(key.fluid) { ZERO() }.saturatedAdd(amount)
            }
        }

        machine.sharedCatalystInventory.contents.forEach {
            if (it is ItemStack && !it.isEmpty) items.getOrPut(it.item) { ZERO() }.saturatedAdd(it.count.toLong())
        }
        machine.sharedCatalystTank.contents.forEach {
            if (it is FluidStack && !it.isEmpty) fluids.getOrPut(it.fluid) { ZERO() }.saturatedAdd(it.amount)
        }

        val itemTags = ListTag()
        items.forEach { (item, count) ->
            val key = Registries.getResourceKey(item) ?: return@forEach
            itemTags.add(
                CompoundTag().apply {
                    putString("item", key.toString())
                    putInt128(COUNT, count)
                }
            )
        }
        tag.put("items", itemTags)

        val fluidTags = ListTag()
        fluids.forEach { (fluid, count) ->
            val key = Registries.getResourceKey(fluid) ?: return@forEach
            fluidTags.add(
                CompoundTag().apply {
                    putString("fluid", key.toString())
                    putInt128(COUNT, count)
                }
            )
        }
        tag.put("fluids", fluidTags)

        val pending = ListTag()
        pendingAmounts.forEach { (key, count) ->
            pending.add(
                CompoundTag().apply {
                    put("key", key.toTagGeneric())
                    putInt128(COUNT, count)
                }
            )
        }
        tag.put("pending", pending)
    }

    fun read(tooltip: ITooltip, data: CompoundTag) {
        tooltip.add(Component.translatable("gtceu.top.proxies_bound", data.getInt("proxies")).withStyle(ChatFormatting.LIGHT_PURPLE))

        for (value in data.getList("items", Tag.TAG_COMPOUND.toInt())) {
            val tag = value as CompoundTag
            val item = Registries.getItem(tag.getString("item")) ?: continue
            item(tooltip, ItemStack(item), tag.getInt128(COUNT))
        }

        for (value in data.getList("fluids", Tag.TAG_COMPOUND.toInt())) {
            val tag = value as CompoundTag
            val fluid = Registries.getFluid(tag.getString("fluid")) ?: continue
            fluid(tooltip, fluid, tag.getInt128(COUNT))
        }

        val pending = data.getList("pending", Tag.TAG_COMPOUND.toInt())
        if (pending.isNotEmpty()) {
            tooltip.add(Component.translatable("gtceu.top.pending_refunds").withStyle(ChatFormatting.RED, ChatFormatting.BOLD))
            for (value in pending) {
                val tag = value as CompoundTag
                when (val key = AEKey.fromTagGeneric(tag.getCompound("key"))) {
                    is AEItemKey -> item(tooltip, key.toStack(1), tag.getInt128(COUNT))
                    is AEFluidKey -> fluid(tooltip, key.fluid, tag.getInt128(COUNT))
                }
            }
        }
    }

    private fun item(tooltip: ITooltip, stack: ItemStack, count: Int128) {
        tooltip.add(tooltip.elementHelper.smallItem(stack))
        tooltip.append(
            Component.literal(" ")
                .append(Component.literal(NumberUtils.formatDouble(count.toDouble())).withStyle(ChatFormatting.DARK_PURPLE))
                .append(Component.literal(" × ").withStyle(ChatFormatting.WHITE))
                .append(stack.hoverName.copy().withStyle(ChatFormatting.GOLD))
        )
    }

    private fun fluid(tooltip: ITooltip, fluid: Fluid, count: Int128) {
        tooltip.add(GTElementHelper.smallFluid(JadeFluidObject.of(fluid)))
        tooltip.append(
            Component.literal(" ${formatFluid(count)} ").withStyle(ChatFormatting.DARK_PURPLE)
                .append(fluid.fluidType.description.copy().withStyle(ChatFormatting.DARK_AQUA))
        )
    }

    fun formatFluid(amount: Int128): String = MEFluidUnits.formatDisplayAmount(amount.toDouble())
}
