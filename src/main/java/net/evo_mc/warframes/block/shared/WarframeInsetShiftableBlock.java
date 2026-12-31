package net.evo_mc.warframes.block.shared;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public interface WarframeInsetShiftableBlock extends WarframeShiftableBlock {

    int MAX_SHIFT = 13;
    IntegerProperty SHIFT = IntegerProperty.create("shift", 0, MAX_SHIFT);

    default IntegerProperty getShiftProperty() {
        return SHIFT;
    }

    @Override
    default int getShiftPixels(BlockState pState) {
        return pState.getValue(getShiftProperty());
    }

    @Override
    default int getMinHeight() {
        return 0;
    }

    @Override
    default int getMaxHeight() {
        return MAX_SHIFT;
    }

    @Override
    default int getHeight(BlockState pState) {
        return pState.getValue(getShiftProperty());
    }

    @Override
    default BlockState withHeight(BlockState pState, int pHeight) {
        return pState.setValue(getShiftProperty(), pHeight);
    }

    @Override
    default int getPositionIndex(BlockState pState) {
        return 0;
    }

    @Override
    default BlockState setPositionIndex(BlockState pState, int pIndex) {
        return pState;
    }
}
