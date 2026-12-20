package net.evo_mc.warframes.block.shared;

import net.evo_mc.warframes.block.property.WarframeHorizontalSlabPosition;
import net.evo_mc.warframes.block.property.WarframeHorizontalSlabPositionDouble;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class WarframeShift {

    private static final Map<BlockState, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    private WarframeShift() {
    }

    public static int pixels(@Nullable BlockState pState) {
        return pState != null && pState.hasProperty(WarframeShiftableBlock.OFFSET)
                ? pState.getValue(WarframeShiftableBlock.OFFSET).getPixels()
                : 0;
    }

    public static boolean isShifted(BlockState pState) {
        return pixels(pState) != 0;
    }

    public static VoxelShape shape(BlockState pState, VoxelShape pBase) {
        int pixels = pixels(pState);
        if (pixels == 0) {
            return pBase;
        }
        return SHAPES.computeIfAbsent(pState, state -> pBase.move(0.0D, pixels / 16.0D, 0.0D));
    }

    public static int index(WarframeHorizontalSlabPosition pPosition) {
        return switch (pPosition) {
            case BOTTOM -> 0;
            case CENTER -> 1;
            case TOP -> 2;
        };
    }

    public static WarframeHorizontalSlabPosition position(int pIndex) {
        return pIndex == 2 ? WarframeHorizontalSlabPosition.TOP
                : pIndex == 1 ? WarframeHorizontalSlabPosition.CENTER
                : WarframeHorizontalSlabPosition.BOTTOM;
    }

    public static int index(WarframeHorizontalSlabPositionDouble pPosition) {
        return switch (pPosition) {
            case TOP -> 2;
            case CENTER -> 1;
            default -> 0;
        };
    }

    public static WarframeHorizontalSlabPositionDouble positionDouble(int pIndex) {
        return pIndex == 2 ? WarframeHorizontalSlabPositionDouble.TOP
                : pIndex == 1 ? WarframeHorizontalSlabPositionDouble.CENTER
                : WarframeHorizontalSlabPositionDouble.BOTTOM;
    }
}