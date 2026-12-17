package com.gtladd.gtladditions.events

import com.gtladd.gtladditions.GTLAdditions.Companion.MOD_ID
import com.gtladd.gtladditions.client.gui.StructureTierPreview
import com.gtladd.gtladditions.client.gui.StructureTierRenderer
import com.gtladd.gtladditions.client.render.machine.ArcanicAstrographOrbits
import com.gtladd.gtladditions.client.render.machine.ArcanicAstrographStarRenderer
import com.gtladd.gtladditions.client.render.machine.SubspaceCorridorHubIndustrialArrayRenderer
import com.gtladd.gtladditions.client.render.machine.antichrist.AntichristDeferredRenderer
import com.gtladd.gtladditions.client.render.machine.armillary.ArmillaryBladeTerrainRenderer
import com.gtladd.gtladditions.client.render.machine.dimensionfocus.DimensionFocusOrbitRenderer
import com.gtladd.gtladditions.client.render.machine.elevator.SpaceElevatorCableRenderer
import com.gtladd.gtladditions.client.render.machine.heart.HeartShellRenderer
import com.gtladd.gtladditions.client.render.machine.matrix.MatrixEyeRenderer
import com.gtladd.gtladditions.client.render.machine.matrix.MatrixFrameTerrainRenderer
import com.gtladd.gtladditions.client.render.machine.matrix.MatrixIrisStarRenderer
import com.gtladd.gtladditions.client.render.machine.nexus.NexusScene
import com.gtladd.gtladditions.client.render.machine.oreprocessor.OreProcessorTerrainRenderer
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.client.event.ClientPlayerNetworkEvent
import net.minecraftforge.event.level.LevelEvent
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod

@Suppress("unused")
@Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = [Dist.CLIENT])
object ClientLifecycleHandler {

    @SubscribeEvent
    @JvmStatic
    fun onLevelUnload(event: LevelEvent.Unload) {
        if (!event.level.isClientSide) return

        StructureTierPreview.clear()
        StructureTierRenderer.clear()
        MatrixEyeRenderer.clearAnimations()

        val release = {
            AntichristDeferredRenderer.clearEntries()
            DimensionFocusOrbitRenderer.clearEntries()
            MatrixFrameTerrainRenderer.clearEntries()
            SpaceElevatorCableRenderer.clearEntries()

            ArcanicAstrographOrbits.clearCache()
            ArcanicAstrographStarRenderer.releaseBuffers()
            ArmillaryBladeTerrainRenderer.releaseBuffers()
            OreProcessorTerrainRenderer.releaseBuffers()
            HeartShellRenderer.onLevelUnload()
            MatrixEyeRenderer.releaseBuffers()
            MatrixIrisStarRenderer.releaseBuffers()
            SubspaceCorridorHubIndustrialArrayRenderer.clearCache()
            NexusScene.clearLevel()
        }

        if (RenderSystem.isOnRenderThread()) release() else RenderSystem.recordRenderCall { release() }
    }

    // Highlights outlive a dimension change: the monitor can mark a machine in another dimension.
    @SubscribeEvent
    @JvmStatic
    fun onLoggingOut(event: ClientPlayerNetworkEvent.LoggingOut) {
        ClientCloudHighlighter.clear()
        StructureTierPreview.clear()
        StructureTierRenderer.clear()
    }
}
