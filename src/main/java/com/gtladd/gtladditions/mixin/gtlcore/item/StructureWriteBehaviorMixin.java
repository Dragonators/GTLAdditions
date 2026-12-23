package com.gtladd.gtladditions.mixin.gtlcore.item;

import org.gtlcore.gtlcore.GTLCore;
import org.gtlcore.gtlcore.api.pattern.DebugBlockPattern;
import org.gtlcore.gtlcore.common.item.StructureWriteBehavior;
import org.gtlcore.gtlcore.utils.DirectionalBlockStates;
import org.gtlcore.gtlcore.utils.Registries;

import com.gregtechceu.gtceu.common.block.LampBlock;

import com.lowdragmc.lowdraglib.gui.factory.HeldItemUIFactory;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.TreeMap;

@Mixin(value = StructureWriteBehavior.class, remap = false)
public abstract class StructureWriteBehaviorMixin {

    @Inject(method = "exportLog", at = @At("TAIL"), require = 1)
    private void gtladditions$exportKotlin(HeldItemUIFactory.HeldItemHolder playerInventoryHolder, CallbackInfo ci,
                                           @Local(name = "blockPattern") DebugBlockPattern blockPattern,
                                           @Local(name = "controllerSymbol") char controllerSymbol,
                                           @Local(name = "startDirs") String startDirs,
                                           @Local(name = "symbols") TreeMap<Character, BlockState> symbols) {
        var report = new StringBuilder("===== MultiBlockStructure.kt =====\n");
        report.append("    val EXPORTED_STRUCTURE: FactoryBlockPattern by lazy(LazyThreadSafetyMode.NONE) {\n");
        report.append("        ").append(startDirs).append('\n');
        for (String[] aisle : blockPattern.pattern) {
            report.append("            .aisle(").append(gtladditions$quote(String.join("\", \"", aisle))).append(")\n");
        }
        report.append("    }\n");

        report.append("===== MultiBlockMachine.kt =====\n");
        report.append("            .pattern { definition: MultiblockMachineDefinition? ->\n");
        report.append("                MultiBlockStructure.EXPORTED_STRUCTURE\n");
        symbols.forEach((symbol, state) -> {
            if (symbol == ' ') return;
            var predicate = symbol == controllerSymbol ? "controller(blocks(definition!!.get()))" : gtladditions$predicate(state);
            report.append("                    .where(").append(gtladditions$quote(symbol.toString())).append(", ").append(predicate).append(")\n");
        });
        report.append("                    .build()\n            }\n");

        if (controllerSymbol == 0) report.append("!! 选区内没找到控制器（IMultiController），控制器那片要手动改成 controller(blocks(definition!!.get()))\n");
        GTLCore.LOGGER.info(report.toString());
    }

    @Unique
    private static String gtladditions$predicate(BlockState state) {
        var block = state.getBlock();
        if (block instanceof LampBlock lamp) {
            return "LampPatternHelper.predicate(DyeColor.%s, %s, %s, %s, %s)".formatted(lamp.color.name(), !lamp.bordered,
                    state.getValue(LampBlock.LIGHT), state.getValue(LampBlock.INVERTED), state.getValue(LampBlock.BLOOM));
        }

        var getBlock = "getBlock(\"" + Registries.getBlockId(block) + "\")";
        return switch (block) {
            case StairBlock ignored -> "StairsPatternHelper.predicate(%s, RelativeDirection.%s, %s)".formatted(getBlock,
                    gtladditions$facing(state), state.getValue(StairBlock.HALF) == Half.TOP);
            case TrapDoorBlock ignored -> "TrapdoorPatternHelper.predicate(%s, RelativeDirection.%s, %s, %s)".formatted(getBlock,
                    gtladditions$facing(state), state.getValue(TrapDoorBlock.HALF) == Half.TOP, state.getValue(TrapDoorBlock.OPEN));
            case SlabBlock ignored -> "SlabPatternHelper.predicate(%s, SlabType.%s)".formatted(getBlock, state.getValue(SlabBlock.TYPE)
                    .name());
            default -> "blocks(" + getBlock + ")";
        };
    }

    @Unique
    private static String gtladditions$facing(BlockState state) {
        return DirectionalBlockStates.toRelative(state.getValue(BlockStateProperties.HORIZONTAL_FACING), Direction.NORTH).name();
    }

    // GTLCore's symbols include '$', which starts a template in a Kotlin string.
    @Unique
    private static String gtladditions$quote(String text) {
        return '"' + text.replace("$", "\\$") + '"';
    }
}
