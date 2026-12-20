package net.evo_mc.warframes.block.shared;

import net.evo_mc.warframes.block.property.WarframeVerticalOffset;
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

    default int getHeight(BlockState pState) {
        return getPositionIndex(pState) * 4 + pState.getValue(OFFSET).getPixels();
    }

    default BlockState withHeight(BlockState pState, int pHeight) {
        int index = pHeight <= 2 ? 0 : pHeight <= 6 ? 1 : 2;
        return setPositionIndex(pState, index).setValue(OFFSET, WarframeVerticalOffset.fromPixels(pHeight - index * 4));
    }
}