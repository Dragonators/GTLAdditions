package com.gtladd.gtladditions.client.render.machine

import com.gregtechceu.gtceu.GTCEu
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.client.renderer.machine.IControllerRenderer
import com.gregtechceu.gtceu.common.data.GTBlocks.HIGH_POWER_CASING
import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.api.client.scene.SceneRendering
import com.gtladd.gtladditions.client.RenderUtils
import com.gtladd.gtladditions.client.render.BlockEntityDispatch
import com.gtladd.gtladditions.client.render.machine.armillary.ArmillaryBladeTerrainRenderer
import com.gtladd.gtladditions.client.render.machine.armillary.ArmillaryPolarRenderer
import com.gtladd.gtladditions.common.machine.multiblock.controller.module.ArcanicArmillary
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.ArmillaryBladeBlockLayout
import com.mojang.blaze3d.vertex.PoseStack
import net.irisshaders.iris.shadows.ShadowRenderingState
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import org.gtlcore.gtlcore.GTLCore
import org.gtlcore.gtlcore.api.machine.IGTLRenderDisabled

class ArcanicArmillaryRenderer :
    PartWorkableCasingMachineRenderer(
        GTLCore.id("block/create_casing"),
        GTLAdditions.id("block/multiblock/arcanic_armillary"),
        HIGH_POWER_CASING,
        GTCEu.id("block/casings/hpca/high_power_casing")
    ),
    IControllerRenderer,
    MachineRenderBox {

    @OnlyIn(Dist.CLIENT)
    override fun render(
        blockEntity: BlockEntity,
        partialTicks: Float,
        poseStack: PoseStack,
        buffer: MultiBufferSource,
        combinedLight: Int,
        combinedOverlay: Int
    ) {
        val machine = (blockEntity as? IMachineBlockEntity)?.metaMachine as? ArcanicArmillary ?: return
        if (!machine.isFormed) return
        if (ShadowRenderingState.areShadowsCurrentlyBeingRendered() || !BlockEntityDispatch.isMainView(blockEntity)) {
            return
        }

        // The ring always stands in for the hidden structure blocks; idle, it rests at its starting phase.
        if (IGTLRenderDisabled.isRenderDisabled(machine) || !machine.upkeepActive) {
            ArmillaryBladeTerrainRenderer.enqueue(blockEntity, machine, 0.0)
            return
        }

        val ticks = RenderUtils.getContinuousRenderTick(machine, partialTicks)
        ArmillaryBladeTerrainRenderer.enqueue(blockEntity, machine, ticks)
        SceneRendering.frame()?.let { ArmillaryPolarRenderer.submit(it, blockEntity, machine, ticks) }
    }

    @OnlyIn(Dist.CLIENT)
    override fun hasTESR(blockEntity: BlockEntity): Boolean = true

    @OnlyIn(Dist.CLIENT)
    override fun isGlobalRenderer(blockEntity: BlockEntity): Boolean = true

    @OnlyIn(Dist.CLIENT)
    override fun getViewDistance(): Int = 256

    @OnlyIn(Dist.CLIENT)
    override fun shouldRender(blockEntity: BlockEntity, cameraPos: Vec3): Boolean {
        val facing = (blockEntity as IMachineBlockEntity).metaMachine.frontFacing
        return pivot(blockEntity.blockPos, facing).closerThan(cameraPos, viewDistance.toDouble())
    }

    @OnlyIn(Dist.CLIENT)
    override fun renderBox(blockEntity: BlockEntity): AABB {
        val facing = (blockEntity as IMachineBlockEntity).metaMachine.frontFacing
        val pivot = pivot(blockEntity.blockPos, facing)
        return AABB(pivot, pivot).inflate(ArmillaryBladeTerrainRenderer.BLADE_BOUND_RADIUS)
    }

    private fun pivot(pos: BlockPos, facing: Direction): Vec3 =
        Vec3.atCenterOf(ArmillaryBladeBlockLayout.center(pos, facing))
}
