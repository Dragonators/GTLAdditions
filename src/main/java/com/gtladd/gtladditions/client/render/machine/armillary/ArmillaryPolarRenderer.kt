package com.gtladd.gtladditions.client.render.machine.armillary

import com.gtladd.gtladditions.GTLAdditions
import com.gtladd.gtladditions.api.client.scene.PartBlend
import com.gtladd.gtladditions.api.client.scene.PartBounds
import com.gtladd.gtladditions.api.client.scene.PartDrawContext
import com.gtladd.gtladditions.api.client.scene.PartFeature
import com.gtladd.gtladditions.api.client.scene.PartKey
import com.gtladd.gtladditions.api.client.scene.PartOutcome
import com.gtladd.gtladditions.api.client.scene.PartPass
import com.gtladd.gtladditions.api.client.scene.PartRenderer
import com.gtladd.gtladditions.api.client.scene.SceneFrame
import com.gtladd.gtladditions.api.client.scene.ScenePart
import com.gtladd.gtladditions.api.client.scene.SceneRendering
import com.gtladd.gtladditions.client.RenderUtils
import com.gtladd.gtladditions.client.render.machine.armillary.ArmillaryPolarAssets.POLE_HEIGHT
import com.gtladd.gtladditions.client.render.machine.armillary.ArmillaryPolarAssets.Piece
import com.gtladd.gtladditions.client.render.machine.armillary.ArmillaryPolarAssets.VERNIER_FRAME
import com.gtladd.gtladditions.client.render.machine.heart.HeartHandDepthMask
import com.gtladd.gtladditions.common.machine.multiblock.controller.module.ArcanicArmillary
import com.gtladd.gtladditions.common.machine.multiblock.structure.layout.ArmillaryBladeBlockLayout
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.renderer.ShaderInstance
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraftforge.api.distmarker.Dist
import net.minecraftforge.api.distmarker.OnlyIn
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent
import net.minecraftforge.client.event.RegisterShadersEvent
import net.minecraftforge.eventbus.api.SubscribeEvent
import net.minecraftforge.fml.common.Mod
import org.joml.Matrix4f
import org.joml.Quaternionf
import org.joml.Vector3f
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL13C
import kotlin.math.PI

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(modid = GTLAdditions.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = [Dist.CLIENT])
object ArmillaryPolarRenderer {
    private const val OPAQUE_PART = 0
    private const val OBELISK_PART = 1
    private const val TUBE_PART = 3
    private const val SOCKET_BOUND_RADIUS = 2.3

    // All animation rates are integer multiples of 0.1 rad/s, so the clock wraps at 20 pi seconds without a jump.
    private const val TIME_PERIOD = 20 * PI

    private var glassShader: ShaderInstance? = null
    private var solidShader: ShaderInstance? = null
    private var tubeShader: ShaderInstance? = null
    private val provider = SceneRendering.register(GTLAdditions.id("armillary_polar"))

    private val world = Matrix4f()
    private val modelView = Matrix4f()
    private val local = Vector3f()

    @SubscribeEvent
    @JvmStatic
    fun registerShaders(event: RegisterShadersEvent) {
        ArmillaryPolarAssets.invalidate()
        RenderUtils.registerShader(event, GTLAdditions.id("gtladditions_armillary_gem"), ArmillaryPolarAssets.gemFormat) { glassShader = it }
        RenderUtils.registerShader(event, GTLAdditions.id("gtladditions_armillary_gem_opaque"), ArmillaryPolarAssets.gemFormat) { solidShader = it }
        RenderUtils.registerShader(event, GTLAdditions.id("gtladditions_armillary_tube"), ArmillaryPolarAssets.tubeFormat) { tubeShader = it }
    }

    @SubscribeEvent
    @JvmStatic
    fun registerReloadListeners(event: RegisterClientReloadListenersEvent) {
        event.registerReloadListener(ArmillaryPolarAssets.Reload)
    }

    fun submit(frame: SceneFrame, blockEntity: BlockEntity, machine: ArcanicArmillary, ticks: Double) {
        val pos = blockEntity.blockPos
        val center = ArmillaryBladeBlockLayout.center(pos, machine.frontFacing)
        val rawSpin = ArmillaryBladeTerrainRenderer.spinAngle(ticks)
        val ring = Matrix4f().rotation(
            ArmillaryBladeTerrainRenderer.ringRotation(
                machine.frontFacing,
                RenderUtils.rotationRadians(rawSpin),
                Quaternionf()
            )
        )
        val pose = Pose(
            center.x + 0.5,
            center.y + 0.5,
            center.z + 0.5,
            ring,
            // Crown verniers turn against the ring at 1.5x its rate, i.e. 2.5x relative to it.
            Matrix4f(ring).rotateY(RenderUtils.rotationRadians(-2.5 * rawSpin)),
            Array(2) { pole -> Matrix4f(ring).mul(poleFrame(pole)) },
            // World -1.25x is -2.25x relative to the ring; the south pole's X-flip reverses its local sense.
            Array(2) { pole -> Matrix4f(ring).mul(poleFrame(pole)).rotateY(RenderUtils.rotationRadians(-2.25 * rawSpin)) },
            ((ticks / 20.0) % TIME_PERIOD).toFloat(),
            daylight(blockEntity.level as ClientLevel, frame.partialTick)
        )

        frame.submit(
            ScenePart.builder(PartKey.block(provider, pos, OPAQUE_PART), Solid, pose)
                .pass(PartPass.OPAQUE)
                .bounds(PartBounds.union(pose.sphere(pose.poles[0], 0f, 0f, 0f, SOCKET_BOUND_RADIUS), pose.sphere(pose.poles[1], 0f, 0f, 0f, SOCKET_BOUND_RADIUS)))
                .features(PartFeature.OWN_HAND_MASK)
                .build()
        )

        val assets = ArmillaryPolarAssets.current ?: return
        val obeliskSpheres = assets.obeliskSpheres
        for (pole in 0..1) {
            val model = pose.obelisks[pole]
            val bounds = PartBounds.union(*Array(obeliskSpheres.size / 4) { pose.sphere(model, obeliskSpheres[it * 4], obeliskSpheres[it * 4 + 1], obeliskSpheres[it * 4 + 2], obeliskSpheres[it * 4 + 3].toDouble()) })
            frame.submit(
                ScenePart.builder(PartKey.block(provider, pos, OBELISK_PART + pole), Glass, Obelisk(pose, pole))
                    .blend(PartBlend.PREMULTIPLIED)
                    .bounds(bounds)
                    .batchKey(Glass)
                    .build()
            )
        }

        // Per-piece bounds let the scheduler split tubes across the premultiplied crystals and the astrograph star.
        assets.pieces.forEachIndexed { index, piece ->
            val model = pose.frame(piece)
            val bounds = pose.sphere(model, piece.x, piece.y, piece.z, piece.radius.toDouble())
            frame.submit(
                ScenePart.builder(PartKey.block(provider, pos, TUBE_PART + index), Tubes, Tube(pose, index))
                    .blend(PartBlend.SCREEN)
                    .bounds(bounds)
                    .batchKey(Tubes)
                    .build()
            )
        }
    }

    /** Flips the south pole about X so local +Y points outward at both poles. */
    private fun poleFrame(pole: Int): Matrix4f = if (pole == 0) {
        Matrix4f().translation(0f, POLE_HEIGHT, 0f)
    } else {
        Matrix4f().translation(0f, -POLE_HEIGHT, 0f).rotateX(PI.toFloat())
    }

    // ClientLevel.getSkyDarken spans 0.2..1.0.
    private fun daylight(level: ClientLevel, partialTick: Float): Float =
        if (level.dimensionType().hasSkyLight()) ((level.getSkyDarken(partialTick) - 0.2f) / 0.8f).coerceIn(0f, 1f) else 0f

    private class Pose(
        val x: Double,
        val y: Double,
        val z: Double,
        val ring: Matrix4f,
        val vernier: Matrix4f,
        val poles: Array<Matrix4f>,
        val obelisks: Array<Matrix4f>,
        val time: Float,
        val day: Float
    ) {
        fun frame(piece: Piece): Matrix4f = if (piece.frame == VERNIER_FRAME) vernier else ring

        var tubeMask = 0L

        fun sphere(model: Matrix4f, cx: Float, cy: Float, cz: Float, radius: Double): PartBounds {
            model.transformPosition(cx, cy, cz, local)
            return PartBounds.sphere(x + local.x, y + local.y, z + local.z, radius)
        }
    }

    private class Obelisk(val pose: Pose, val pole: Int)

    private class Tube(val pose: Pose, val index: Int)

    private fun bindModel(shader: ShaderInstance, context: PartDrawContext, pose: Pose, model: Matrix4f) {
        val frame = context.frame
        world.translation((pose.x - frame.cameraX).toFloat(), (pose.y - frame.cameraY).toFloat(), (pose.z - frame.cameraZ).toFloat()).mul(model)
        shader.MODEL_VIEW_MATRIX?.set(modelView.set(context.poseStack.last().pose()).mul(world))
        shader.PROJECTION_MATRIX?.set(RenderSystem.getProjectionMatrix())
        shader.getUniform("Model")?.set(world)
        world.invertAffine().transformPosition(local.zero())
        shader.getUniform("CameraLocal")?.set(local.x, local.y, local.z)
        shader.getUniform("Day")?.set(pose.day)
        shader.getUniform("Time")?.set(pose.time)
    }

    private object Solid : PartRenderer<Pose> {
        override fun draw(context: PartDrawContext, parts: List<ScenePart<Pose>>) {
            val assets = ArmillaryPolarAssets.current ?: return parts.forEach { context.report(it, ArmillaryPolarAssets.missingOutcome) }
            val shader = solidShader ?: return parts.forEach { context.report(it, PartOutcome.RESOURCE_UNAVAILABLE) }
            try {
                // After the scheduler's baseline; unit 0 is active again for the program's own bindings.
                HeartHandDepthMask.bind(shader, context.handMaskTexture)
                RenderSystem.activeTexture(GL13C.GL_TEXTURE0)
                for (part in parts) {
                    for (model in part.payload.poles) {
                        bindModel(shader, context, part.payload, model)
                        shader.apply()
                        assets.gems.drawRange(0, assets.solidCount)
                    }
                }
            } finally {
                shader.getUniform("SceneHandMaskEnabled")?.set(0)
                shader.clear()
            }
        }
    }

    private object Glass : PartRenderer<Obelisk> {
        override fun draw(context: PartDrawContext, parts: List<ScenePart<Obelisk>>) {
            val assets = ArmillaryPolarAssets.current ?: return parts.forEach { context.report(it, ArmillaryPolarAssets.missingOutcome) }
            val shader = glassShader ?: return parts.forEach { context.report(it, PartOutcome.RESOURCE_UNAVAILABLE) }
            HeartHandDepthMask.bind(shader, 0)
            try {
                for (part in parts) {
                    val obelisk = part.payload
                    bindModel(shader, context, obelisk.pose, obelisk.pose.obelisks[obelisk.pole])
                    // The far inner wall first, then the front skin over it; a convex gem needs no further sorting.
                    for (pass in 0..1) {
                        GL11C.glCullFace(if (pass == 0) GL11C.GL_FRONT else GL11C.GL_BACK)
                        shader.getUniform("Pass")?.set(pass.toFloat())
                        shader.apply()
                        assets.gems.drawRange(assets.solidCount, assets.gems.indexCount - assets.solidCount)
                    }
                }
            } finally {
                GL11C.glCullFace(GL11C.GL_BACK)
                shader.clear()
            }
        }
    }

    private object Tubes : PartRenderer<Tube> {
        override fun draw(context: PartDrawContext, parts: List<ScenePart<Tube>>) {
            val assets = ArmillaryPolarAssets.current ?: return parts.forEach { context.report(it, ArmillaryPolarAssets.missingOutcome) }
            val shader = tubeShader ?: return parts.forEach { context.report(it, PartOutcome.RESOURCE_UNAVAILABLE) }
            // Coalesce only this scheduler batch. A pose can reappear in another batch on the far side of a crystal.
            for (i in parts.indices) {
                val tube = parts[i].payload
                tube.pose.tubeMask = tube.pose.tubeMask or (1L shl tube.index)
            }
            try {
                for (i in parts.indices) {
                    val pose = parts[i].payload.pose
                    var mask = pose.tubeMask
                    pose.tubeMask = 0L
                    var boundFrame = -1
                    while (mask != 0L) {
                        val index = mask.countTrailingZeroBits()
                        val piece = assets.pieces[index]
                        if (piece.frame != boundFrame) {
                            bindModel(shader, context, pose, pose.frame(piece))
                            shader.apply()
                            boundFrame = piece.frame
                        }
                        var end = piece.first + piece.count
                        var next = index + 1
                        mask = mask and (mask - 1)
                        while (mask != 0L && mask.countTrailingZeroBits() == next && assets.pieces[next].frame == boundFrame) {
                            end += assets.pieces[next].count
                            mask = mask and (mask - 1)
                            next++
                        }
                        assets.tubes.drawRange(piece.first, end - piece.first)
                    }
                }
            } finally {
                shader.clear()
            }
        }
    }
}
