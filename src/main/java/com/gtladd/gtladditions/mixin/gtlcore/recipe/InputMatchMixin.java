package com.gtladd.gtladditions.mixin.gtlcore.recipe;

import org.gtlcore.gtlcore.api.machine.trait.IRecipeCapabilityMachine;
import org.gtlcore.gtlcore.api.machine.trait.RecipeHandlePart;
import org.gtlcore.gtlcore.api.recipe.RecipeCacheStrategy;
import org.gtlcore.gtlcore.api.recipe.RecipeResult;
import org.gtlcore.gtlcore.api.recipe.RecipeRunner;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;

import com.gtladd.gtladditions.api.recipe.IChanceInputMatch;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Implements;
import org.spongepowered.asm.mixin.Interface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;
import java.util.Map;

@Mixin(value = RecipeRunner.InputMatch.class, remap = false)
@Implements(@Interface(iface = IChanceInputMatch.class, prefix = "gtladditions$"))
public abstract class InputMatchMixin {

    @Shadow
    @Final
    private IRecipeLogicMachine holder;

    @Shadow
    @Final
    private Map<RecipeCapability<?>, List<Content>> inputs;

    @Shadow
    private boolean distinct;

    @Shadow
    private RecipeHandlePart shared;

    @Shadow
    private boolean used;

    @SuppressWarnings("ConstantValue")
    @Unique
    public boolean gtladditions$handleChanceInputs(@NotNull GTRecipe recipe,
                                                   @NotNull Reference2ObjectOpenHashMap<RecipeCapability<?>, List<Object>> contents,
                                                   boolean simulate) {
        if (used) return false;

        if (simulate) {
            var machine = (IRecipeCapabilityMachine) holder;
            distinct = machine.isDistinct();
            if (!distinct) shared = machine.getSharedRecipeHandlePart();
        } else {
            used = true;
            if (recipe.inputs != inputs) return false;
        }

        boolean ok = contents.isEmpty() ||
                RecipeRunnerAccessor.invokeHandleContentsInternal(IO.IN, recipe, holder, contents, simulate,
                        RecipeCacheStrategy.HANDLE_PART_CACHE_ONLY, (RecipeRunner.InputMatch) (Object) this);
        RecipeResult.of(holder, ok ? RecipeResult.SUCCESS : RecipeResult.FAIL_INPUT);
        return ok;
    }
}
