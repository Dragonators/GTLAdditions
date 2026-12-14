package com.gtladd.gtladditions.api.machine.logic.chemical

import com.gregtechceu.gtceu.api.recipe.GTRecipeType
import com.gregtechceu.gtceu.common.data.GTRecipeTypes.LARGE_CHEMICAL_RECIPES
import org.gtlcore.gtlcore.common.data.GTLRecipeTypes.DISTORT_RECIPES
import org.gtlcore.gtlcore.common.data.GTLRecipeTypes.PCB_FACTORY_RECIPES

internal enum class ExoticChemicalRecipeMode(
    val recipeType: GTRecipeType,
    val labelKey: String,
    val jadeColor: Int
) {
    LARGE_CHEMICAL(LARGE_CHEMICAL_RECIPES, "recipe.large_chemical", 0x55D6BE),
    DISTORT(DISTORT_RECIPES, "recipe.distort", 0xFFAA00),
    PCB_FACTORY(PCB_FACTORY_RECIPES, "recipe.pcb_factory", 0x66B2FF);

    companion object {
        fun of(ordinal: Int): ExoticChemicalRecipeMode = entries.getOrNull(ordinal) ?: LARGE_CHEMICAL

        fun of(type: GTRecipeType): ExoticChemicalRecipeMode = when (type) {
            DISTORT_RECIPES -> DISTORT
            PCB_FACTORY_RECIPES -> PCB_FACTORY
            else -> LARGE_CHEMICAL
        }
    }
}
