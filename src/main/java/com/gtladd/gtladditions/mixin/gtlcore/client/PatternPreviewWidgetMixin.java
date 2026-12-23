package com.gtladd.gtladditions.mixin.gtlcore.client;

import org.gtlcore.gtlcore.api.gui.PatternPreviewWidget;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;

import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.util.ClickData;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.utils.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import appeng.api.stacks.GenericStack;
import com.gtladd.gtladditions.api.machine.feature.IStructureTierMachine;
import com.gtladd.gtladditions.api.pattern.StructureTierLayout;
import com.gtladd.gtladditions.client.gui.StructureTierPreview;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import kotlin.ranges.IntRange;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** A tier cut is composed like GTLCore's module choices, so bounds, layers, minimap and materials all read the cut. */
@Mixin(value = PatternPreviewWidget.class, remap = false)
public abstract class PatternPreviewWidgetMixin {

    @Shadow
    private int index;

    @Shadow
    @Final
    private MultiblockMachineDefinition controllerDefinition;

    /** Null for machines without tiers, like the layout. */
    @Unique
    private IntRange gtladditions$shown;

    @Unique
    private StructureTierLayout gtladditions$layout;

    @Unique
    private int gtladditions$controllerHeight;

    @Unique
    private boolean gtladditions$upgrade;

    @Unique
    private ButtonWidget gtladditions$upgradeButton;

    @Shadow
    public abstract void setPage(int index, ClickData x);

    @Shadow
    private IGuiTexture controlTexture(Supplier<String> label) {
        throw new AssertionError();
    }

    @ModifyExpressionValue(method = "ensurePreview",
                           at = @At(value = "INVOKE",
                                    target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"))
    private Object gtladditions$readTiers(Object patterns) {
        var pages = (Object[]) patterns;
        if (pages.length > 0 && ((PatternPreviewPatternAccessor) pages[0]).getControllerBase() instanceof IStructureTierMachine machine) {
            gtladditions$layout = machine.getStructureTierTrait().getLayout();
            gtladditions$shown = new IntRange(0, gtladditions$layout.getMinTier());
        }
        return patterns;
    }

    @Inject(method = "ensurePreview",
            at = @At(value = "FIELD",
                     target = "Lorg/gtlcore/gtlcore/api/gui/PatternPreviewWidget;previewControls:Lorg/gtlcore/gtlcore/client/preview/PreviewControls;",
                     opcode = Opcodes.PUTFIELD,
                     shift = At.Shift.AFTER),
            require = 1,
            allow = 1)
    private void gtladditions$addTierButtons(CallbackInfo ci) {
        if (gtladditions$shown == null) return;
        var layout = gtladditions$layout;
        var widget = (WidgetGroup) (Object) this;

        widget.addWidget(new ButtonWidget(138, 70, 18, 18, controlTexture(() -> "T:" + gtladditions$shown.getLast()), click -> {
            int tier = gtladditions$shown.getLast();
            if (click.isShiftClick) tier = layout.getMinTier();
            else tier = tier >= layout.getMaxTier() ? layout.getMinTier() : tier + 1;
            gtladditions$show(tier);
        }).setHoverBorderTexture(1, -1).setHoverTooltips(Component.translatable("gtladditions.structure_tier.preview")));

        gtladditions$upgradeButton = new ButtonWidget(138, 90, 18, 18, controlTexture(() -> StructureTierPreview.INSTANCE.upgradeLabel(layout, gtladditions$shown)), click -> {
            if (gtladditions$shown.getLast() == layout.getMinTier()) return;
            gtladditions$upgrade = !gtladditions$upgrade;
            gtladditions$show(gtladditions$shown.getLast());
        });
        gtladditions$upgradeButton.setHoverBorderTexture(1, -1).setHoverTooltips(StructureTierPreview.INSTANCE.upgradeTooltips(layout, gtladditions$shown));
        widget.addWidget(gtladditions$upgradeButton);
    }

    @Unique
    private void gtladditions$show(int tier) {
        gtladditions$shown = StructureTierPreview.INSTANCE.shown(gtladditions$layout, tier, gtladditions$upgrade);
        gtladditions$upgradeButton.setHoverTooltips(StructureTierPreview.INSTANCE.upgradeTooltips(gtladditions$layout, gtladditions$shown));
        setPage(index, null);
    }

    @Unique
    private boolean gtladditions$cut() {
        return gtladditions$shown != null && !StructureTierPreview.INSTANCE.whole(gtladditions$layout, gtladditions$shown);
    }

    @ModifyExpressionValue(method = "setPage", at = @At(value = "INVOKE", target = "Ljava/util/BitSet;isEmpty()Z"))
    private boolean gtladditions$composeTiers(boolean hostOnly) {
        return hostOnly && !gtladditions$cut();
    }

    @ModifyArg(method = "composeSelection",
               at = @At(value = "INVOKE",
                        target = "Lorg/gtlcore/gtlcore/api/gui/PatternPreviewWidget$MBPattern;<init>(Ljava/util/Map;Ljava/util/Map;Lcom/gregtechceu/gtceu/api/machine/feature/multiblock/IMultiController;Ljava/util/List;)V"),
               index = 0)
    private Map<BlockPos, BlockInfo> gtladditions$hideTiers(Map<BlockPos, BlockInfo> blocks, Map<BlockPos, TraceabilityPredicate> predicates,
                                                            IMultiController controller, List<?> modules) {
        if (gtladditions$cut()) gtladditions$controllerHeight = StructureTierPreview.INSTANCE.hideTiers(blocks, controller.self(), gtladditions$shown);
        return blocks;
    }

    /** Tiers stay below 16, so the shown ones fit in the scene cache key's layer. */
    @ModifyArg(method = "setupScene(Lorg/gtlcore/gtlcore/api/gui/PatternPreviewWidget$MBPattern;Z)V",
               at = @At(value = "INVOKE",
                        target = "Lorg/gtlcore/gtlcore/client/preview/PreviewScenes;configure(Lcom/lowdragmc/lowdraglib/gui/widget/SceneWidget;Lcom/gregtechceu/gtceu/api/machine/MultiblockMachineDefinition;IIZZ)V"),
               index = 3)
    private int gtladditions$tiersInKey(int layer) {
        if (gtladditions$shown == null) return layer;
        return (layer * 16 + gtladditions$shown.getFirst()) * 16 + gtladditions$shown.getLast();
    }

    @Inject(method = "controllerHeight", at = @At("HEAD"), cancellable = true)
    private void gtladditions$upgradeControllerHeight(CallbackInfoReturnable<Integer> cir) {
        if (gtladditions$shown != null && gtladditions$shown.getFirst() > 0) cir.setReturnValue(gtladditions$controllerHeight);
    }

    @Inject(method = "patternOutputs", at = @At("HEAD"), cancellable = true)
    private void gtladditions$tierOutputs(CallbackInfoReturnable<List<GenericStack>> cir) {
        if (gtladditions$cut()) cir.setReturnValue(StructureTierPreview.INSTANCE.outputs(controllerDefinition, gtladditions$shown));
    }
}
