package com.gtladd.gtladditions.common.machine.trait

import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability
import com.gregtechceu.gtceu.api.machine.trait.MachineTrait
import com.gregtechceu.gtceu.api.recipe.GTRecipe
import com.gregtechceu.gtceu.api.recipe.content.Content
import com.gtladd.gtladditions.common.items.GTLAddItems
import com.gtladd.gtladditions.common.machine.multiblock.controller.ArcanicAstrograph
import com.gtladd.gtladditions.utils.ComponentExtensions.toComponent
import com.gtladd.gtladditions.utils.recipe.RecipeCalculationHelper
import com.lowdragmc.lowdraglib.syncdata.field.ManagedFieldHolder
import it.unimi.dsi.fastutil.objects.ObjectArrayList
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import net.minecraft.world.item.crafting.Ingredient
import net.povstalec.sgjourney.common.init.BlockInit
import org.gtlcore.gtlcore.api.recipe.ingredient.LongIngredient
import org.gtlcore.gtlcore.common.data.GTLItems
import org.gtlcore.gtlcore.utils.Registries
import kotlin.math.pow

class ArcanicBonusDropTrait(
    machine: ArcanicAstrograph
) : MachineTrait(machine) {

    override fun getMachine(): ArcanicAstrograph = super.getMachine() as ArcanicAstrograph

    val bonusDropProgress: Double
        get() = calculateBonusDropProgress(getMachine().astralArrayCount)

    fun appendBonusDrops(recipe: GTRecipe) {
        val astrograph = getMachine()
        if (astrograph.readyArmillary() == null) return
        val random = astrograph.level?.random ?: return
        val progress = bonusDropProgress
        var outputs: MutableList<Content>? = null

        for (drop in BONUS_DROPS) {
            if (random.nextDouble() >= drop.chance(progress)) continue
            if (outputs == null) {
                outputs = ObjectArrayList(recipe.outputs[ItemRecipeCapability.CAP].orEmpty())
            }
            outputs.add(RecipeCalculationHelper.guaranteedContent(LongIngredient.create(drop.ingredient, 1L)))
        }

        if (outputs != null) {
            recipe.outputs[ItemRecipeCapability.CAP] = outputs
        }
    }

    fun addDisplayText(textList: MutableList<Component>) {
        if (getMachine().readyArmillary() == null) return
        val status = if (bonusDropProgress >= 1.0) {
            "tooltip.gtladditions.arcanic_bonus_drop.guaranteed".toComponent.withStyle(ChatFormatting.GOLD)
        } else {
            "tooltip.gtladditions.arcanic_bonus_drop.active".toComponent.withStyle(ChatFormatting.LIGHT_PURPLE)
        }
        textList.add("tooltip.gtladditions.arcanic_bonus_drop".toComponent(status))
    }

    override fun getFieldHolder(): ManagedFieldHolder = MANAGED_FIELD_HOLDER

    companion object {
        val MANAGED_FIELD_HOLDER: ManagedFieldHolder = ManagedFieldHolder(ArcanicBonusDropTrait::class.java)

        class BonusDrop(val ingredient: Ingredient, val baseChance: Double) {
            fun chance(progress: Double): Double = baseChance.pow(1.0 - progress)
        }

        val BONUS_DROPS: List<BonusDrop> by lazy {
            listOf(
                BonusDrop(Ingredient.of(GTLAddItems.ASTRAL_ARRAY.asItem()), 1.0 / 125.0),
                BonusDrop(Ingredient.of(Registries.getItem("expatternprovider:fishbig")), 1.0 / 250.0),
                BonusDrop(Ingredient.of(Registries.getItem("sgjourney:reaction_chamber")), 1.0 / 6_250.0),
                BonusDrop(Ingredient.of(GTLAddItems.COMPRESSED_ASTRAL_ARRAY.asItem()), 1.0 / 12_500.0),
                BonusDrop(Ingredient.of(GTLItems.ULTIMATE_TEA.asItem()), 1.0 / 25_000.0),
                BonusDrop(Ingredient.of(BlockInit.CLASSIC_STARGATE_RING_BLOCK.get().asItem()), 1.0 / 125_000.0),
                BonusDrop(Ingredient.of(BlockInit.CLASSIC_STARGATE_CHEVRON_BLOCK.get().asItem()), 1.0 / 200_000.0),
                BonusDrop(Ingredient.of(BlockInit.CLASSIC_STARGATE_BASE_BLOCK.get().asItem()), 1.0 / 2_500_000.0)
            )
        }

        /**
         * p = p0^(1 - u^3), where u = clamp((log_{1.7}(8 * count) - 24) / (56 - 24), 0, 1).
         * - Tier 24 reaches 2^31 (standalone Int.MAX_VALUE cap); tier 56 is where 2^(tier + 7) reaches 2^63.
         */
        fun calculateBonusDropProgress(count: Long): Double {
            val u = ((ArcanicAstrograph.astralExponent(count) - 24) / (56 - 24)).coerceIn(0.0, 1.0)
            return u * u * u
        }
    }
}
