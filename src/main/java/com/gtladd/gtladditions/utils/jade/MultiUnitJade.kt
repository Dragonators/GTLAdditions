package com.gtladd.gtladditions.utils.jade

import com.gregtechceu.gtceu.api.GTValues
import com.gregtechceu.gtceu.utils.FormattingUtil
import com.gtladd.gtladditions.api.machine.gui.MultiUnitDisplay
import com.gtladd.gtladditions.api.machine.gui.MultiUnitOutput
import com.gtladd.gtladditions.utils.CommonUtils
import net.minecraft.ChatFormatting
import net.minecraft.client.Minecraft
import net.minecraft.nbt.ListTag
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.MutableComponent
import net.minecraft.world.phys.Vec2
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.gtlcore.gtlcore.integration.ae2.MEFluidUnits
import org.gtlcore.gtlcore.integration.gtmt.NewGTValues
import org.gtlcore.gtlcore.utils.NumberUtils
import org.gtlcore.gtlcore.utils.TextUtil
import snownee.jade.api.ITooltip
import snownee.jade.api.fluid.JadeFluidObject
import snownee.jade.api.ui.BoxStyle
import snownee.jade.api.ui.IElement
import snownee.jade.api.ui.IElementHelper
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import kotlin.math.min

object MultiUnitJade {

    const val PER_PAGE = 4
    private const val NAME_WIDTH = 80
    private const val ELLIPSIS = "…"

    private val box = BoxStyle().apply {
        borderColor = 0xFF555555.toInt()
        borderWidth = 1f
    }

    enum class StatusStyle(val text: Int, val bar: Int) {
        RUN(0x55FF55, 0xFF4CB717.toInt()),
        WAIT(0xFFAA00, 0xFFD48A15.toInt()),
        PAUSE(0xC3B1F2, 0xFF7A5EC2.toInt()),
        IDLE(0xAAAAAA, 0xFF555555.toInt())
    }

    fun colored(text: Component, rgb: Int): MutableComponent = text.copy().withStyle { it.withColor(rgb) }

    // Positive is consumption, negative is production.
    @JvmStatic
    fun addEnergyLine(tooltip: ITooltip, eut: BigInteger) {
        val abs = eut.abs()
        val longEu = NumberUtils.getLongValue(abs)
        val tier = if (longEu == Long.MAX_VALUE) GTValues.MAX_TRUE else NumberUtils.getFakeVoltageTier(longEu)
        val amps = FormattingUtil.DECIMAL_FORMAT_2F.format(
            BigDecimal(abs).divide(BigDecimal.valueOf(GTValues.VEX[tier]), 3, RoundingMode.DOWN).toDouble()
        )

        val text = Component.literal(CommonUtils.formatDouble(abs.toDouble())).withStyle(ChatFormatting.RED)
            .append(
                Component.literal(" EU/t").withStyle(ChatFormatting.RESET)
                    .append(
                        Component.literal(" (").withStyle(ChatFormatting.GREEN)
                            .append(
                                Component.translatable("gtceu.top.electricity", amps, NewGTValues.VNF[tier])
                                    .withStyle(TextUtil.`GTL_CORE$VC`[min(tier, 14)])
                            )
                            .append(Component.literal(")").withStyle(ChatFormatting.GREEN))
                    )
            )
        val key = if (eut.signum() > 0) "gtceu.top.energy_consumption" else "gtceu.top.energy_production"
        tooltip.add(Component.translatable(key).append(" ").append(text))
    }

    fun addUnit(tooltip: ITooltip, heading: Component, statusStyle: StatusStyle, progress: Int, duration: Int, outputCount: Int, outputs: ListTag, expanded: Boolean) {
        tooltip.add(heading)

        val helper = tooltip.elementHelper
        if (!expanded && outputs.isNotEmpty()) {
            val first = MultiUnitOutput.of(outputs.getCompound(0))
            tooltip.append(helper.spacer(8, 0))
            icon(helper, first).forEach { tooltip.append(it.align(IElement.Align.RIGHT)) }
            val amount = if (first.item.isEmpty) MEFluidUnits.formatDisplayAmount(first.amount) + " " else NumberUtils.formatLong(first.amount) + "× "
            tooltip.append(
                helper.text(Component.literal(" $amount").append(shortName(first, outputCount > 1)).withStyle { it.withColor(0xCCCCCC) })
                    .align(IElement.Align.RIGHT)
            )
        }

        val style = helper.progressStyle().color(statusStyle.bar).textColor(-1)
        val ratio = progress.coerceIn(0, duration).toFloat() / duration
        tooltip.add(helper.progress(ratio, MultiUnitDisplay.progressLabel(progress, duration), style, box, true))

        if (!expanded) return

        for (i in outputs.indices) {
            val o = MultiUnitOutput.of(outputs.getCompound(i))
            val icons = icon(helper, o)
            tooltip.add(icons.first())
            icons.drop(1).forEach { tooltip.append(it) }

            val amount = FormattingUtil.formatNumbers(o.amount) + if (o.item.isEmpty) " mB " else "× "
            tooltip.append(helper.text(Component.literal(" $amount").append(name(o)).withStyle(ChatFormatting.WHITE)))
        }
    }

    /**
     * Draws an 8 px fluid icon inside a 10 px cell to align with `smallItem`,
     * since `smallItem` draws an 8 px item in a 10 px cell while `smallFluid` fills all 10 px.
     */
    private fun icon(helper: IElementHelper, o: MultiUnitOutput): List<IElement> = if (o.item.isEmpty) {
        listOf(
            helper.spacer(1, 0),
            helper.fluid(JadeFluidObject.of(o.fluid.fluid, o.amount, o.fluid.tag)).size(Vec2(8f, 8f)),
            helper.spacer(1, 0)
        )
    } else {
        listOf(helper.smallItem(o.item))
    }

    private fun name(o: MultiUnitOutput): Component = if (o.item.isEmpty) o.fluid.displayName else o.item.hoverName

    /**
     * Truncates long output names in the compact tooltip so they do not widen the whole panel.
     * The Shift view keeps names whole; one ellipsis marks both a cut name and further outputs.
     */
    @OnlyIn(Dist.CLIENT)
    private fun shortName(o: MultiUnitOutput, more: Boolean): Component {
        val font = Minecraft.getInstance().font
        val raw = name(o).string
        if (font.width(raw) > NAME_WIDTH) {
            return Component.literal(font.plainSubstrByWidth(raw, NAME_WIDTH - font.width(ELLIPSIS)) + ELLIPSIS)
        }
        return Component.literal(if (more) raw + ELLIPSIS else raw)
    }
}
