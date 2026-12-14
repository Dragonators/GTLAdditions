package com.gtladd.gtladditions.utils.jade

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.api.machine.MetaMachine
import com.gtladd.gtladditions.GTLAdditions
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.phys.BlockHitResult
import net.minecraftforge.client.event.InputEvent
import net.minecraftforge.common.MinecraftForge
import net.minecraftforge.event.TickEvent
import net.minecraftforge.eventbus.api.EventPriority
import snownee.jade.JadeClient
import snownee.jade.api.Accessor
import snownee.jade.api.BlockAccessor
import snownee.jade.api.ITooltip
import snownee.jade.api.IWailaClientRegistration
import snownee.jade.api.config.IWailaConfig
import java.lang.ref.WeakReference

internal object MultiUnitJadePages {

    val PAGE_TAG: ResourceLocation = GTLAdditions.id("multi_unit_page")

    private var target: WeakReference<MetaMachine>? = null
    private var drawnTooltip: ITooltip? = null
    private var page = 0
    private var pages = 1

    fun registerClient(registration: IWailaClientRegistration) {
        registration.addAfterRenderCallback { tooltip, _, _, accessor -> onAfterRender(tooltip, accessor) }
        MinecraftForge.EVENT_BUS.addListener(
            EventPriority.NORMAL,
            false,
            TickEvent.RenderTickEvent::class.java,
            ::onRenderTick
        )
        MinecraftForge.EVENT_BUS.addListener(
            EventPriority.HIGH,
            false,
            InputEvent.MouseScrollingEvent::class.java,
            ::scroll
        )
    }

    fun show(host: MetaMachine?, count: Int): Int {
        if (host == null || target?.get() !== host) {
            target = host?.let { WeakReference(it) }
            page = 0
        }

        pages = count
        page = page.coerceIn(0, pages - 1)
        return page
    }

    fun compact() {
        pages = 1
    }

    inline fun <T> paged(tooltip: ITooltip, host: MetaMachine?, rows: List<T>, draw: (T) -> Unit, hint: (Int, Int) -> Component) {
        val count = (rows.size + MultiUnitJade.PER_PAGE - 1) / MultiUnitJade.PER_PAGE
        val page = show(host, count)
        val end = minOf(rows.size, (page + 1) * MultiUnitJade.PER_PAGE)
        for (i in page * MultiUnitJade.PER_PAGE until end) draw(rows[i])
        if (count > 1) tooltip.add(MultiUnitJade.colored(hint(page + 1, count), 0x9A9A9A), PAGE_TAG)
    }

    private fun onRenderTick(event: TickEvent.RenderTickEvent) {
        if (event.phase == TickEvent.Phase.START) {
            drawnTooltip = null
        }
    }

    private fun onAfterRender(tooltip: ITooltip, accessor: Accessor<*>?) {
        if (pages <= 1) return
        val machine = ((accessor as? BlockAccessor)?.blockEntity as? IMachineBlockEntity)?.metaMachine ?: return
        if (machine === target?.get()) {
            drawnTooltip = tooltip
        }
    }

    private fun scroll(event: InputEvent.MouseScrollingEvent) {
        val tooltip = drawnTooltip ?: return

        val mc = Minecraft.getInstance()
        val holdingShift = Screen.hasShiftDown() || mc.player?.isShiftKeyDown == true
        if (!holdingShift) return

        val world = mc.level ?: return
        val general = IWailaConfig.get().general
        if (mc.options.hideGui || !general.shouldDisplayTooltip()) return
        if (general.displayMode == IWailaConfig.DisplayMode.HOLD_KEY && !JadeClient.showOverlay.isDown) return
        if (mc.options.renderDebug && general.shouldHideFromDebug()) return
        if (tooltip.get(PAGE_TAG).isEmpty()) return

        val host = target?.get() ?: return
        val hit = mc.hitResult as? BlockHitResult ?: return
        if ((world.getBlockEntity(hit.blockPos) as? IMachineBlockEntity)?.metaMachine !== host) return

        page = Math.floorMod(page + if (event.scrollDelta < 0) 1 else -1, pages)
        event.isCanceled = true
    }
}
