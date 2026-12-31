package net.evo_mc.warframes.block.shared;

import net.evo_mc.warframes.block.property.WarframeHorizontalSlabPosition;
import net.evo_mc.warframes.block.property.WarframeHorizontalSlabPositionDouble;
import net.minecraft.core.Direction;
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
        int pixels = 0;
        if (pState != null && pState.getBlock() instanceof WarframeShiftableBlock shiftable) {
            pixels = shiftable.getShiftPixels(pState);
        }
        return pixels;
    }

    public static boolean isShifted(BlockState pState) {
        return pixels(pState) != 0;
    }

    public static VoxelShape shape(BlockState pState, VoxelShape pBase) {
        int pixels = pixels(pState);
        if (pixels == 0) {
            return pBase;
        }
        Direction direction = direction(pState);
        double amount = pixels / 16.0D;
        return SHAPES.computeIfAbsent(pState, state -> pBase.move(
                direction.getStepX() * amount, direction.getStepY() * amount, direction.getStepZ() * amount));
    }

    public static Direction direction(BlockState pState) {
        Direction direction;
        if (pState.getBlock() instanceof WarframeShiftableBlock shiftable) {
            direction = shiftable.getShiftDirection(pState);
        } else {
            direction = Direction.UP;
        }
        return direction;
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
