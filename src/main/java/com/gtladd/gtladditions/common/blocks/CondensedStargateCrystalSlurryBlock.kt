package com.gtladd.gtladditions.common.blocks

import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.util.Mth
import net.minecraft.util.RandomSource
import net.minecraft.world.effect.MobEffect
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.HalfTransparentBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.pathfinder.PathComputationType
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape

@Suppress("OVERRIDE_DEPRECATION")
class CondensedStargateCrystalSlurryBlock(properties: Properties) : HalfTransparentBlock(properties) {

    override fun getCollisionShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = Shapes.empty()

    override fun getVisualShape(
        state: BlockState,
        level: BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = Shapes.empty()

    override fun getOcclusionShape(state: BlockState, level: BlockGetter, pos: BlockPos): VoxelShape = Shapes.empty()

    override fun getShadeBrightness(state: BlockState, level: BlockGetter, pos: BlockPos): Float = 1.0f

    override fun propagatesSkylightDown(state: BlockState, level: BlockGetter, pos: BlockPos): Boolean = true

    override fun isPathfindable(state: BlockState, level: BlockGetter, pos: BlockPos, type: PathComputationType): Boolean = false

    override fun entityInside(state: BlockState, level: Level, pos: BlockPos, entity: Entity) {
        entity.makeStuckInBlock(state, STUCK_MULTIPLIER)
        entity.setIsInPowderSnow(true)

        if (level.isClientSide) {
            val random = level.random
            val moved = entity.xOld != entity.x || entity.zOld != entity.z
            if (moved && random.nextInt(3) == 0) {
                level.addParticle(
                    ParticleTypes.SNOWFLAKE,
                    entity.x,
                    pos.y + 1.0,
                    entity.z,
                    (Mth.randomBetween(random, -1.0f, 1.0f) * PARTICLE_DRIFT).toDouble(),
                    0.04,
                    (Mth.randomBetween(random, -1.0f, 1.0f) * PARTICLE_DRIFT).toDouble()
                )
            }
            return
        }

        if (entity.remainingFireTicks > 0) {
            entity.clearFire()
        }
        if (entity.canFreeze()) {
            entity.ticksFrozen = maxOf(entity.ticksFrozen, entity.ticksRequiredToFreeze)
        }
        if (entity is Player && !entity.isSpectator) {
            applyAllAdvancementEffects(entity)
        }
    }

    override fun animateTick(state: BlockState, level: Level, pos: BlockPos, random: RandomSource) {
        if (random.nextInt(8) != 0) return
        val direction = Direction.getRandom(random)
        val adjacentPos = pos.relative(direction)
        val adjacentState = level.getBlockState(adjacentPos)
        if (adjacentState.`is`(this) || adjacentState.isSolidRender(level, adjacentPos)) return

        val stepX = direction.stepX
        val stepY = direction.stepY
        val stepZ = direction.stepZ
        val x = pos.x + 0.5 + if (stepX == 0) Mth.nextDouble(random, -0.45, 0.45) else stepX * 0.55
        val y = pos.y + 0.5 + if (stepY == 0) Mth.nextDouble(random, -0.45, 0.45) else stepY * 0.55
        val z = pos.z + 0.5 + if (stepZ == 0) Mth.nextDouble(random, -0.45, 0.45) else stepZ * 0.55
        level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, stepX * 0.015, -0.01, stepZ * 0.015)
    }

    override fun appendHoverText(
        stack: ItemStack,
        level: BlockGetter?,
        tooltip: MutableList<Component>,
        flag: TooltipFlag
    ) {
        tooltip.add(
            "tooltip.gtladditions.condensed_stargate_crystal_slurry".toComponent
                .withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC)
        )
    }

    companion object {
        private const val PARTICLE_DRIFT = 0.083333336f
        private const val EFFECT_DURATION_TICKS = 300
        private const val REFRESH_THRESHOLD_TICKS = 210
        private val STUCK_MULTIPLIER = Vec3(0.25, 0.05, 0.25)

        /** Complete vanilla status effect set required by `minecraft:nether/all_effects` ("How Did We Get Here?"). */
        private val ALL_EFFECTS: Array<MobEffect> = arrayOf(
            MobEffects.MOVEMENT_SPEED,
            MobEffects.MOVEMENT_SLOWDOWN,
            MobEffects.DAMAGE_BOOST,
            MobEffects.JUMP,
            MobEffects.REGENERATION,
            MobEffects.FIRE_RESISTANCE,
            MobEffects.WATER_BREATHING,
            MobEffects.INVISIBILITY,
            MobEffects.NIGHT_VISION,
            MobEffects.WEAKNESS,
            MobEffects.POISON,
            MobEffects.WITHER,
            MobEffects.DIG_SPEED,
            MobEffects.DIG_SLOWDOWN,
            MobEffects.LEVITATION,
            MobEffects.GLOWING,
            MobEffects.ABSORPTION,
            MobEffects.HUNGER,
            MobEffects.CONFUSION,
            MobEffects.DAMAGE_RESISTANCE,
            MobEffects.SLOW_FALLING,
            MobEffects.CONDUIT_POWER,
            MobEffects.DOLPHINS_GRACE,
            MobEffects.BLINDNESS,
            MobEffects.BAD_OMEN,
            MobEffects.HERO_OF_THE_VILLAGE,
            MobEffects.DARKNESS
        )

        private fun applyAllAdvancementEffects(player: Player) {
            for (effect in ALL_EFFECTS) {
                val existing = player.getEffect(effect)
                if (existing == null || existing.duration <= REFRESH_THRESHOLD_TICKS) {
                    player.addEffect(MobEffectInstance(effect, EFFECT_DURATION_TICKS, 0))
                }
            }
        }
    }
}
