package com.gtladd.gtladditions.common.machine.multiblock.structure.layout

import com.gtladd.gtladditions.common.machine.multiblock.structure.StructureResourceLoader
import com.gtladd.gtladditions.common.machine.multiblock.structure.rotateStructureOffset
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import kotlin.math.abs
import kotlin.math.hypot

object ArmillaryBladeBlockLayout {
    private const val RING_RADIUS = 23.2
    private const val ANCHOR = 17
    private const val RING_SYMBOLS = "RSUV"

    data class Cell(val position: BlockPos, val symbol: Char)

    /** Unformed 25° ring offsets relative to the sphere centre. */
    val cells: List<Cell> by lazy {
        val aisles = StructureResourceLoader.loadAisles("multiblock/arcanic_armillary.bin", "arcanic_armillary")
        val centerRow = aisles.firstNotNullOf { rows -> rows.indexOfFirst { '~' in it }.takeIf { it >= 0 } }
        buildList {
            aisles.forEachIndexed { aisle, rows ->
                rows.forEachIndexed { row, line ->
                    line.forEachIndexed { column, symbol ->
                        if (symbol in RING_SYMBOLS) add(Cell(BlockPos(column - 30, row - centerRow, aisle - 30), symbol))
                    }
                }
            }
        }
    }

    /** Flat ring (y in -1..1); the 'V' anchors at (±17, 0, ±17) map onto [cells]'s anchors under the 25° tilt about (1, 0, 1). */
    val flatCells: List<Cell> by lazy {
        buildList {
            for (x in -26..26) {
                for (z in -26..26) {
                    val dr = hypot(x.toDouble(), z.toDouble()) - RING_RADIUS
                    val middle = when {
                        abs(x) == ANCHOR && abs(z) == ANCHOR -> 'V'
                        dr >= -1.35 && dr < -0.35 -> 'U'
                        dr >= -0.35 && dr <= 0.65 -> 'R'
                        dr > 0.65 && dr <= 1.45 -> 'S'
                        else -> null
                    }
                    middle?.let { add(Cell(BlockPos(x, 0, z), it)) }
                    if (dr >= -0.30 && dr <= 0.60) {
                        add(Cell(BlockPos(x, -1, z), 'R'))
                        add(Cell(BlockPos(x, 1, z), 'R'))
                    }
                }
            }
        }
    }

    fun center(controller: BlockPos, facing: Direction, flipped: Boolean = false): BlockPos =
        controller.offset(rotateStructureOffset(BlockPos(0, 0, -38), facing, flipped))

    fun positions(controller: BlockPos, facing: Direction, flipped: Boolean): Set<BlockPos> {
        val center = center(controller, facing, flipped)
        return cells.mapTo(LinkedHashSet(cells.size * 2)) {
            center.offset(rotateStructureOffset(it.position, facing, flipped))
        }
    }
}
