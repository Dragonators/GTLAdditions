package com.gtladd.gtladditions.mixin.gtceu.recipe;

import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = FluidIngredient.class, remap = false)
public abstract class FluidIngredientMixin {

    @Shadow
    private long amount;

    // FluidHelper.getBucket() is 1000 on Forge; `amount * 1000 / 1000` overflows above Long.MAX_VALUE / 1000.
    @ModifyArg(method = "toJson",
               at = @At(value = "INVOKE",
                        target = "Lcom/google/gson/JsonObject;addProperty(Ljava/lang/String;Ljava/lang/Number;)V"),
               index = 1,
               require = 1,
               allow = 1)
    private Number gtladditions$writeExactAmount(Number ignored) {
        return this.amount;
    }
}
