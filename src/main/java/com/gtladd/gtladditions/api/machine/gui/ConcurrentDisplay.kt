package com.gtladd.gtladditions.api.machine.gui

import com.gtladd.gtladditions.api.machine.logic.concurrent.ConcurrentRecipeEngine
import com.gtladd.gtladditions.api.machine.logic.concurrent.IConcurrentRecipeLogic
import com.gtladd.gtladditions.utils.ComponentExtensions.literal
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component

object ConcurrentDisplay {

    @JvmStatic
    fun summary(logic: IConcurrentRecipeLogic): Component = "gtladditions.multiblock.concurrent".toComponent(
        logic.getConcurrentEngine().activeCount.toString().literal.withStyle(ChatFormatting.GREEN),
        ConcurrentRecipeEngine.MAX_PROCESSES.toString().literal.withStyle(ChatFormatting.GOLD)
    ).withStyle(ChatFormatting.GRAY)
}
