package net.evo_mc.warframes.block.shared;

import net.evo_mc.warframes.block.property.WarframeVerticalSlabPosition;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public interface WarframeSideShiftableBlock extends WarframeShiftableBlock {

    EnumProperty<WarframeVerticalSlabPosition> SIDE = EnumProperty.create("aerofoil", WarframeVerticalSlabPosition.class);

    @Override
    default int getMinHeight() {
        return -4;
    }

    @Override
    default Direction getShiftDirection(BlockState pState) {
        return pState.getValue(BlockStateProperties.HORIZONTAL_FACING).getClockWise();
    }

    @Override
    default int getPositionIndex(BlockState pState) {
        WarframeVerticalSlabPosition side = pState.getValue(SIDE);
        int index;
        if (side == WarframeVerticalSlabPosition.LEFT) {
            index = 0;
        } else if (side == WarframeVerticalSlabPosition.CENTER) {
            index = 1;
        } else {
            index = 2;
        }
        return index;
    }

    @Override
    default BlockState setPositionIndex(BlockState pState, int pIndex) {
        WarframeVerticalSlabPosition side;
        if (pIndex == 0) {
            side = WarframeVerticalSlabPosition.LEFT;
        } else if (pIndex == 1) {
            side = WarframeVerticalSlabPosition.CENTER;
        } else {
            side = WarframeVerticalSlabPosition.RIGHT;
        }
        return pState.setValue(SIDE, side);
    }
}
