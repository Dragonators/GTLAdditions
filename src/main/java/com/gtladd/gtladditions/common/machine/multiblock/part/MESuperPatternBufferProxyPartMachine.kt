package com.gtladd.gtladditions.common.machine.multiblock.part

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity
import com.gregtechceu.gtceu.common.data.GTItems
import com.gregtechceu.gtceu.utils.ResearchManager
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import net.minecraft.core.BlockPos
import net.minecraft.nbt.Tag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import org.gtlcore.gtlcore.common.machine.multiblock.part.ae.MEPatternBufferProxyPartMachine

class MESuperPatternBufferProxyPartMachine(holder: IMachineBlockEntity) : MEPatternBufferProxyPartMachine(holder) {
    // Deferred loading can run after unload or during shutdown. Preserve the saved link in either case.
    private val bindingLevel: Level?
        get() = level?.takeUnless { isInValid || it is ServerLevel && it.server.isStopped }

    override fun onUse(
        state: BlockState?,
        world: Level,
        pos: BlockPos?,
        player: Player,
        hand: InteractionHand,
        hit: BlockHitResult?
    ): InteractionResult {
        val stack = player.getItemInHand(hand)
        if (stack.isEmpty) return InteractionResult.PASS

        if (stack.`is`(GTItems.TOOL_DATA_STICK.asItem())) {
            if (!world.isClientSide) {
                // Check if it's research data - if so, pass to avoid conflicts
                val researchData = ResearchManager.readResearchId(stack)
                if (researchData != null) {
                    return InteractionResult.PASS
                }

                // Read pattern buffer position from the data stick
                val tag = stack.tag
                if (tag != null && tag.contains("superPos", Tag.TAG_INT_ARRAY.toInt())) {
                    val posArray = tag.getIntArray("superPos")
                    if (posArray.size == 3) {
                        val targetPos = BlockPos(posArray[0], posArray[1], posArray[2])
                        setBuffer(targetPos)
                        if (bindingLevel != null && buffer != null) {
                            player.sendSystemMessage("gtceu.machine.me.import_paste_settings".toComponent)
                        }
                    }
                }
            }
            return InteractionResult.sidedSuccess(world.isClientSide)
        }

        return InteractionResult.PASS
    }

    override fun setBuffer(pos: BlockPos?) {
        if (pos == null) return super.setBuffer(null)

        val level = bindingLevel ?: return
        val machine = getMachine(level, pos)
        super.setBuffer(if (machine is MESuperPatternBufferPartMachine && !machine.isInValid) pos else null)
    }
}
