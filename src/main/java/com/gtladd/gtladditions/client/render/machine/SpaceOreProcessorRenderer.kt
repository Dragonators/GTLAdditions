package com.gtladd.gtladditions.client.render.machine

import com.gregtechceu.gtceu.GTCEu
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gtladd.gtladditions.api.client.scene.SceneRendering
import com.gtladd.gtladditions.client.render.BlockEntityDispatch
import com.gtladd.gtladditions.client.render.machine.oreprocessor.OreProcessorScene
import com.gtladd.gtladditions.client.render.machine.oreprocessor.OreProcessorTerrainRenderer
import com.gtladd.gtladditions.common.machine.multiblock.controller.SpaceInfinityIntegratedOreProcessor
import com.mojang.blaze3d.vertex.PoseStack
import net.irisshaders.iris.shadows.ShadowRenderingState
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.gtlcore.gtlcore.GTLCore
import org.gtlcore.gtlcore.api.machine.IGTLRenderDisabled
import org.gtlcore.gtlcore.common.data.GTLBlocks.SPACE_ELEVATOR_MECHANICAL_CASING
import java.util.WeakHashMap

@OnlyIn(Dist.CLIENT)
class SpaceOreProcessorRenderer :
    PartWorkableCasingMachineRenderer(
        GTLCore.id("block/space_elevator_mechanical_casing"),
        GTCEu.id("block/multiblock/data_bank"),
        SPACE_ELEVATOR_MECHANICAL_CASING,
        GTLCore.id("block/space_elevator_mechanical_casing")
    ),
    MachineRenderBox {

    private val scenes = WeakHashMap<BlockEntity, OreProcessorScene>()

    private fun scene(blockEntity: BlockEntity): OreProcessorScene {
        val machine = (blockEntity as IMachineBlockEntity).metaMachine as SpaceInfinityIntegratedOreProcessor
        val scene = scenes[blockEntity]
        if (scene != null && scene.matches(machine)) return scene
        return OreProcessorScene(machine).also { scenes[blockEntity] = it }
    }

    override fun render(
        blockEntity: BlockEntity,
        partialTicks: Float,
        poseStack: PoseStack,
        buffer: MultiBufferSource,
        combinedLight: Int,
        combinedOverlay: Int
    ) {
        val machine = (blockEntity as? IMachineBlockEntity)?.metaMachine as? SpaceInfinityIntegratedOreProcessor ?: return
        if (!machine.isFormed || ShadowRenderingState.areShadowsCurrentlyBeingRendered() || !BlockEntityDispatch.isMainView(blockEntity)) return

        val scene = scene(blockEntity)
        val disabled = IGTLRenderDisabled.isRenderDisabled(machine)
        val ticks = if (disabled) 0.0 else machine.oreProcessorEffects.animationTicks(partialTicks)
        scene.rotate(ticks)
        OreProcessorTerrainRenderer.enqueue(blockEntity, scene)
        if (!disabled && machine.oreProcessorEffects.isRunning()) {
            SceneRendering.frame()?.let { scene.submit(it, blockEntity.level as ClientLevel) }
        }
    }

    override fun hasTESR(blockEntity: BlockEntity): Boolean = true

    override fun isGlobalRenderer(blockEntity: BlockEntity): Boolean = true

    override fun getViewDistance(): Int = 128

    override fun shouldRender(blockEntity: BlockEntity, cameraPos: Vec3): Boolean =
        scene(blockEntity).planet.closerThan(cameraPos, viewDistance.toDouble())

    override fun renderBox(blockEntity: BlockEntity): AABB = scene(blockEntity).bounds
}
