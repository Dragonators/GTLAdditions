package com.gtladd.gtladditions.api.machine.feature

fun interface IThreadModifierPart {
    fun getThreadCount(): Int

    fun isConcurrentEnabled(): Boolean = false
}
