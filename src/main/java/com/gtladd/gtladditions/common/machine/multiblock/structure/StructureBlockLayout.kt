package com.gtladd.gtladditions.common.machine.multiblock.structure

import com.gtladd.gtladditions.common.data.StructureRenderType
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.AntichristBlockLayout
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.ArmillaryBladeBlockLayout
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.CondensationCoreBlockLayout
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.DimensionFocusBlockLayout
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.HeartBlockLayout
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.MatrixEyeBlockLayout
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.MatrixFrameBlockLayout
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.OreProcessorDishLayout
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction

object StructureBlockLayout {
    fun positions(
        type: StructureRenderType,
        controller: BlockPos,
        facing: Direction,
        upwardsFacing: Direction,
        flipped: Boolean
    ): Set<BlockPos> = when (type) {
        StructureRenderType.ANTICHRIST -> AntichristBlockLayout.positions(controller, facing, flipped)
        StructureRenderType.APOCALYPTIC_MATRIX -> MatrixFrameBlockLayout.positions(controller, facing, flipped) +
            MatrixEyeBlockLayout.positions(controller, facing, flipped)
        StructureRenderType.ANTIENTROPY_CONDENSATION -> CondensationCoreBlockLayout.positions(controller, facing, upwardsFacing, flipped)
        StructureRenderType.DIMENSION_FOCUS -> DimensionFocusBlockLayout.positions(controller, facing, flipped)
        StructureRenderType.HEART -> HeartBlockLayout.positions(controller, facing, flipped)
        StructureRenderType.ARCANIC_ARMILLARY -> ArmillaryBladeBlockLayout.positions(controller, facing, flipped)
        StructureRenderType.SPACE_ORE_PROCESSOR -> OreProcessorDishLayout.positions(controller, facing, flipped)
    }
}

internal fun loadStructureOffsets(
    resource: String,
    id: String,
    controller: BlockPos,
    include: (Int, Char) -> Boolean
): List<BlockPos> = buildList {
    StructureResourceLoader.loadAisles(resource, id).forEachIndexed { z, rows ->
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, symbol ->
                if (include(y, symbol)) add(BlockPos(x, y, z).subtract(controller))
            }
        }
    }
}

internal fun rotateStructureOffset(pos: BlockPos, facing: Direction, flipped: Boolean): BlockPos {
    val x = if (flipped) -pos.x else pos.x
    return when (facing) {
        Direction.WEST -> BlockPos(-pos.z, pos.y, x)
        Direction.NORTH -> BlockPos(-x, pos.y, -pos.z)
        Direction.EAST -> BlockPos(pos.z, pos.y, -x)
        else -> BlockPos(x, pos.y, pos.z)
    }
}
