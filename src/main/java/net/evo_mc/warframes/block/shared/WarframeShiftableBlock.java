package net.evo_mc.warframes.block.shared;

import net.evo_mc.warframes.block.property.WarframeVerticalOffset;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public interface WarframeShiftableBlock {

    EnumProperty<WarframeVerticalOffset> OFFSET = EnumProperty.create("offset", WarframeVerticalOffset.class);
    int MIN_HEIGHT = -3;
    int MAX_HEIGHT = 12;

    int getPositionIndex(BlockState pState);

    BlockState setPositionIndex(BlockState pState, int pIndex);

    default boolean canShift(BlockState pState) {
        return true;
    }

    default Direction getShiftDirection(BlockState pState) {
        return Direction.UP;
    }

    default int getShiftPixels(BlockState pState) {
        int pixels = 0;
        if (pState.hasProperty(OFFSET)) {
            pixels = pState.getValue(OFFSET).getPixels();
        }
        return pixels;
    }

    default int getPositionStep() {
        return 4;
    }

    default int getMinHeight() {
        return MIN_HEIGHT;
    }

    default int getMaxHeight() {
        return getPositionStep() * 2 + 4;
    }

    default int getHeight(BlockState pState) {
        return getPositionIndex(pState) * getPositionStep() + pState.getValue(OFFSET).getPixels();
    }

    default BlockState withHeight(BlockState pState, int pHeight) {
        int step = getPositionStep();
        int half = step / 2;
        int index;
        if (pHeight <= half) {
            index = 0;
        } else if (pHeight <= step + half) {
            index = 1;
        } else {
            index = 2;
        }
        return setPositionIndex(pState, index).setValue(OFFSET, WarframeVerticalOffset.fromPixels(pHeight - index * step));
    }
}
