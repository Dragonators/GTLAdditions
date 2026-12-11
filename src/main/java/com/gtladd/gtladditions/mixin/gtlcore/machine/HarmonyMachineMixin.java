package com.gtladd.gtladditions.mixin.gtlcore.machine;

import org.gtlcore.gtlcore.api.machine.multiblock.NoEnergyMultiblockMachine;
import org.gtlcore.gtlcore.api.recipe.RecipeExtensionCopier;
import org.gtlcore.gtlcore.common.data.GTLMaterials;
import org.gtlcore.gtlcore.common.machine.multiblock.electric.HarmonyMachine;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.fluids.store.FluidStorageKeys;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.api.recipe.ingredient.FluidIngredient;
import com.gregtechceu.gtceu.utils.FormattingUtil;

import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.misc.ItemStackTransfer;
import com.lowdragmc.lowdraglib.side.fluid.FluidHelper;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import com.gtladd.gtladditions.api.machine.IHarmonyMachineExtension;
import com.gtladd.gtladditions.common.items.GTLAddItems;
import com.gtladd.gtladditions.utils.CommonUtils;
import com.hepdd.gtmthings.api.misc.WirelessEnergyManager;
import com.hepdd.gtmthings.utils.TeamUtil;
import com.llamalad7.mixinextras.sugar.Local;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Implements;
import org.spongepowered.asm.mixin.Interface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.math.BigInteger;
import java.util.List;
import java.util.UUID;

@Mixin(HarmonyMachine.class)
@Implements(@Interface(
                       iface = IHarmonyMachineExtension.class,
                       prefix = "gtladditions$"))
public abstract class HarmonyMachineMixin extends NoEnergyMultiblockMachine {

    @Shadow(remap = false)
    private int oc = 0;
    @Shadow(remap = false)
    private long hydrogen = 0L;
    @Shadow(remap = false)
    private long helium = 0L;
    @Shadow(remap = false)
    private UUID userid;

    @Unique
    @Persisted
    private final NotifiableItemStackHandler gtladditions$machineStorage = new NotifiableItemStackHandler(
            this,
            1,
            IO.NONE,
            IO.BOTH,
            slots -> new ItemStackTransfer(1) {

                @Override
                public int getSlotLimit(int slot) {
                    return 1;
                }
            }).setFilter(stack -> stack.is(GTLAddItems.INSTANCE.getCREATE_DATA().get()));

    @Shadow(remap = false)
    private long getStartupEnergy() {
        throw new AssertionError();
    }

    public HarmonyMachineMixin(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    @Unique
    public @NotNull GTRecipe gtladditions$applyCreateDataOutput(GTRecipe instance) {
        GTRecipe modified = instance.copy();
        RecipeExtensionCopier.copy(instance, modified);

        ItemStack stack = gtladditions$machineStorage.storage.getStackInSlot(0);
        if (stack.isEmpty() || !stack.is(GTLAddItems.INSTANCE.getCREATE_DATA().get())) {
            return modified;
        }

        modified.outputs.clear();
        RecipeCapability<FluidIngredient> fluidCapability = FluidRecipeCapability.CAP;
        Content fluidContent = new Content(
                FluidIngredient.of(GTLMaterials.RawStarMatter.getFluid(FluidStorageKeys.PLASMA, IHarmonyMachineExtension.CREATE_DATA_PLASMA)),
                10000,
                10000,
                0,
                null,
                null);
        modified.outputs.put(fluidCapability, List.of(fluidContent));
        return modified;
    }

    @Unique
    public boolean gtladditions$shouldDisplayInternalGasStorage() {
        return true;
    }

    @Unique
    public @NotNull BigInteger gtladditions$getDisplayStartupEnergy() {
        return BigInteger.valueOf(getStartupEnergy());
    }

    @Redirect(
              method = "recipeModifier",
              at = @At(
                       value = "INVOKE",
                       target = "Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;copy()Lcom/gregtechceu/gtceu/api/recipe/GTRecipe;"),
              remap = false)
    private static @NotNull GTRecipe redirectCreateDataOutput(
                                                              GTRecipe instance,
                                                              @Local(argsOnly = true, ordinal = 0) MetaMachine machine) {
        return ((IHarmonyMachineExtension) machine).applyCreateDataOutput(instance);
    }

    @Override
    public @NotNull Widget createUIWidget() {
        WidgetGroup group = (WidgetGroup) super.createUIWidget();
        SlotWidget slot = new SlotWidget(
                gtladditions$machineStorage,
                0,
                group.getSizeWidth() - 30,
                group.getSizeHeight() - 30,
                true,
                true);
        slot.setBackground(GuiTextures.SLOT);
        slot.setHoverTooltips(
                Component.translatable("gtladditions.recipe.cosmos_simulation.create_data.slot",
                        GTLAddItems.INSTANCE.getCREATE_DATA().asStack().getHoverName()).withStyle(ChatFormatting.AQUA),
                Component.translatable("gtladditions.recipe.cosmos_simulation.create_data.1",
                        FormattingUtil.formatNumbers(IHarmonyMachineExtension.CREATE_DATA_PLASMA),
                        FluidHelper.getDisplayName(GTLMaterials.RawStarMatter.getFluid(FluidStorageKeys.PLASMA, IHarmonyMachineExtension.CREATE_DATA_PLASMA)))
                        .withStyle(ChatFormatting.GRAY));
        group.addWidget(slot);
        return group;
    }

    @Override
    public void addDisplayText(@NotNull List<Component> textList) {
        super.addDisplayText(textList);
        if (this.isFormed()) {
            if (userid != null) {
                var totalEu = WirelessEnergyManager.getUserEU(userid);
                textList.add(Component.translatable("gtmthings.machine.wireless_energy_monitor.tooltip.0",
                        TeamUtil.GetName(getLevel(), userid)));
                textList.add(Component.translatable("gtmthings.machine.wireless_energy_monitor.tooltip.1",
                        Component.literal(CommonUtils.formatBigIntegerFixed(totalEu)).withStyle(ChatFormatting.RED)));
            }
            IHarmonyMachineExtension extension = (IHarmonyMachineExtension) this;
            textList.add(Component.translatable("tooltip.gtlcore.startup_energy_cost",
                    CommonUtils.formatBigIntegerFixed(extension.getDisplayStartupEnergy())));
            if (extension.shouldDisplayInternalGasStorage()) {
                textList.add(Component.translatable("tooltip.gtlcore.hydrogen_storage", FormattingUtil.formatNumbers(hydrogen)));
                textList.add(Component.translatable("tooltip.gtlcore.helium_storage", FormattingUtil.formatNumbers(helium)));
            }
        }
    }
}
