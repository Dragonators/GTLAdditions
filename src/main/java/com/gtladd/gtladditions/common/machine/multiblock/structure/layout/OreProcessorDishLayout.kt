package com.gtladd.gtladditions.common.machine.multiblock.structure.layout

import com.gtladd.gtladditions.common.machine.multiblock.structure.StructureResourceLoader
import com.gtladd.gtladditions.common.machine.multiblock.structure.rotateStructureOffset
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction

object OreProcessorDishLayout {
    // Column, row and aisle advance LEFT, BACK and DOWN. The controller is at (20, 8, 59).
    private const val MAST_COLUMN = 20
    private const val MAST_ROW = 9
    private const val MAST_AISLE = 56

    /** Block centres relative to the lowest moving mast block (one above the fixed collar). */
    val cells: Map<BlockPos, Char> by lazy {
        val aisles = StructureResourceLoader.loadAisles("multiblock/space_infinity_integrated_ore_processor.bin", "space_infinity_integrated_ore_processor")
        buildMap {
            for (y in 0..8) {
                val slice = aisles[MAST_AISLE - y]
                for (z in -2..5) {
                    val row = slice[MAST_ROW - z]
                    for (x in -5..2) {
                        val symbol = row[MAST_COLUMN + x]
                        if (symbol != ' ') put(BlockPos(x, y, z), symbol)
                    }
                }
            }
        }
    }

    fun mast(controller: BlockPos, facing: Direction): BlockPos = controller.above(3).relative(facing.opposite)

    fun positions(controller: BlockPos, facing: Direction, flipped: Boolean): Set<BlockPos> {
        val mast = mast(controller, facing)
        return cells.keys.mapTo(LinkedHashSet(cells.size * 2)) {
            mast.offset(rotateStructureOffset(it, facing, flipped))
        }
    }
}
