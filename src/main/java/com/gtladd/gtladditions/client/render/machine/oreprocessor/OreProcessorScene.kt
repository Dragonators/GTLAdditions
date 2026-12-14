package com.gtladd.gtladditions.client.render.machine.oreprocessor

import com.gtladd.gtladditions.api.client.scene.PartBlend
import com.gtladd.gtladditions.api.client.scene.PartBounds
import com.gtladd.gtladditions.api.client.scene.PartFeature
import com.gtladd.gtladditions.api.client.scene.PartKey
import com.gtladd.gtladditions.api.client.scene.PartPass
import com.gtladd.gtladditions.api.client.scene.SceneFrame
import com.gtladd.gtladditions.api.client.scene.ScenePart
import com.gtladd.gtladditions.client.render.machine.oreprocessor.OreProcessorEffects.Layer
import com.gtladd.gtladditions.common.machine.multiblock.controller.SpaceInfinityIntegratedOreProcessor
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.OreProcessorDishLayout
import com.gtladd.gtladditions.common.machine.multiblock.structure.rotateStructureOffset
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.BlockPos
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import org.joml.Matrix4f
import kotlin.math.PI

/** One placement per controller. The submitted pose is fixed until the next main view. */
internal class OreProcessorScene(machine: SpaceInfinityIntegratedOreProcessor) {
    private val facing = machine.frontFacing
    val flipped = machine.isFlipped
    val mast = Vec3.atCenterOf(OreProcessorDishLayout.mast(machine.pos, facing))
    val planet = Vec3.atCenterOf(machine.pos.offset(rotateStructureOffset(BlockPos(10, 0, -14), facing, flipped))).add(0.0, 10.5, 0.0)
    val courtyard = planet.subtract(0.0, 17.0, 0.0)
    val axes = Matrix4f().rotationY(Math.toRadians(-facing.toYRot().toDouble()).toFloat())
        .scale(if (flipped) -1f else 1f, 1f, 1f)
    val dish = Matrix4f()
    val dishBounds = cylinder(mast, 5.71, -0.5, 8.5)
    val bounds = dishBounds.minmax(cylinder(courtyard, ORBIT_RADIUS, 4.16, 17.0 + ORBIT_RADIUS))

    var cycle = 0f
        private set
    var day = 0f
        private set
    var angle = 0f
        private set

    private val parts = Array(Layer.entries.size) { index ->
        val layer = Layer.entries[index]
        val bounds = when (layer) {
            Layer.PLANET -> PartBounds.sphere(planet.x, planet.y, planet.z, 3.55)
            Layer.HALO -> PartBounds.sphere(planet.x, planet.y, planet.z, HALO_RADIUS)
            Layer.DIAL -> PartBounds.box(cylinder(mast, 3.516, -0.48, -0.48))
            Layer.FEED -> PartBounds.box(cylinder(mast, 5.51, 1.49, 8.50))
            Layer.BORE -> PartBounds.box(cylinder(courtyard, 2.45, 4.16, 4.16))
            Layer.RIM -> PartBounds.box(cylinder(courtyard, 3.55, 5.03, 5.03))
            Layer.WELL -> PartBounds.box(cylinder(courtyard, 2.81, 5.008, 14.9))
            Layer.LIFT -> PartBounds.box(cylinder(courtyard, 2.81, 5.008, 14.9).inflate(0.38))
            Layer.SILK -> PartBounds.sphere(planet.x, planet.y, planet.z, 5.055)
            Layer.CRYSTAL, Layer.LINES -> PartBounds.sphere(planet.x, planet.y, planet.z, ORBIT_RADIUS)
        }
        val builder = ScenePart.builder(PartKey.block(OreProcessorEffects.provider, machine.pos, index), OreProcessorEffects, this).bounds(bounds)
        if (layer == Layer.PLANET) builder.pass(PartPass.OPAQUE).features(PartFeature.OWN_HAND_MASK)
        builder.blend(layer.blend).build()
    }

    private val nightParts = Array(parts.size) { index ->
        val part = parts[index]
        if (Layer.entries[index].nightScreen) {
            ScenePart.builder(part.key, OreProcessorEffects, this).bounds(part.bounds).blend(PartBlend.SCREEN).build()
        } else {
            part
        }
    }

    fun matches(machine: SpaceInfinityIntegratedOreProcessor): Boolean =
        facing == machine.frontFacing && flipped == machine.isFlipped

    fun rotate(ticks: Double) {
        cycle = ((ticks % 600.0) / 600.0).toFloat()
        angle = cycle * (2 * PI).toFloat()
        dish.set(axes).rotateY(angle)
    }

    fun submit(frame: SceneFrame, level: ClientLevel) {
        day = if (level.dimensionType().hasSkyLight()) ((level.getSkyDarken(frame.partialTick) - 0.2f) / 0.8f).coerceIn(0f, 1f) else 0f
        for (part in if (day > 0.5f) parts else nightParts) frame.submit(part)
    }

    private fun cylinder(origin: Vec3, radius: Double, bottom: Double, top: Double): AABB = AABB(
        origin.x - radius,
        origin.y + bottom,
        origin.z - radius,
        origin.x + radius,
        origin.y + top,
        origin.z + radius
    )

    companion object {
        const val HALO_RADIUS = 3.55 * 1.265

        // Fitted orbital radius plus the vertex shaders' maximum billboard extrusion.
        const val ORBIT_RADIUS = 5.055 + 0.38
    }
}
