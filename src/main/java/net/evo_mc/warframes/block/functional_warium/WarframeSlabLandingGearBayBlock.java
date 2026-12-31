package net.evo_mc.warframes.block.functional_warium;

import net.evo_mc.warframes.block.property.WarframeHorizontalSlabPosition;
import net.evo_mc.warframes.block.property.WarframeVerticalOffset;
import net.evo_mc.warframes.block.custom.WarframeLandingGearProperties;
import net.evo_mc.warframes.block.shared.WarframeShift;
import net.evo_mc.warframes.block.shared.WarframeShiftableBlock;
import net.evo_mc.warframes.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class WarframeSlabLandingGearBayBlock extends WarframeLandingGearBayBlock implements WarframeShiftableBlock {

    public static final EnumProperty<WarframeHorizontalSlabPosition> HALF = WarframeLandingGearProperties.HALF;

    private static final int MAX_BAY_HEIGHT = 8;

    private static final VoxelShape TOP_SHAPE = Block.box(0, 8, 0, 16, 16, 16);
    private static final VoxelShape CENTER_SHAPE = Block.box(0, 4, 0, 16, 12, 16);
    private static final VoxelShape BOTTOM_SHAPE = Block.box(0, 0, 0, 16, 8, 16);

    public WarframeSlabLandingGearBayBlock(Properties pProperties) {
        super(pProperties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(OPEN, false)
                .setValue(VARIANT, 1)
                .setValue(HALF, WarframeHorizontalSlabPosition.TOP)
                .setValue(OFFSET, WarframeVerticalOffset.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder);
        pBuilder.add(HALF, OFFSET);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        return defaultBlockState()
                .setValue(FACING, pContext.getHorizontalDirection())
                .setValue(HALF, getPlacementHalf(pContext));
    }

    private static WarframeHorizontalSlabPosition getPlacementHalf(BlockPlaceContext pContext) {
        Direction face = pContext.getClickedFace();
        if (face == Direction.DOWN) {
            return WarframeHorizontalSlabPosition.TOP;
        }
        if (face == Direction.UP) {
            return WarframeHorizontalSlabPosition.BOTTOM;
        }
        double y = pContext.getClickLocation().y - pContext.getClickedPos().getY();
        if (y > 2.0 / 3.0) {
            return WarframeHorizontalSlabPosition.TOP;
        }
        if (y < 1.0 / 3.0) {
            return WarframeHorizontalSlabPosition.BOTTOM;
        }
        return WarframeHorizontalSlabPosition.CENTER;
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        VoxelShape shape = switch (pState.getValue(HALF)) {
            case TOP -> TOP_SHAPE;
            case CENTER -> CENTER_SHAPE;
            case BOTTOM -> BOTTOM_SHAPE;
        };
        return WarframeShift.shape(pState, shape);
    }

    @Override
    public int getPositionIndex(BlockState pState) {
        return WarframeShift.index(pState.getValue(HALF));
    }

    @Override
    public BlockState setPositionIndex(BlockState pState, int pIndex) {
        return pState.setValue(HALF, WarframeShift.position(pIndex));
    }

    @Override
    public int getMinHeight() {
        return 0;
    }

    @Override
    public int getMaxHeight() {
        return MAX_BAY_HEIGHT;
    }

    private WarframeHorizontalSlabPosition getWheelHalf(BlockState pState) {
        WarframeHorizontalSlabPosition half = pState.getValue(HALF);
        if (half == WarframeHorizontalSlabPosition.TOP && getHeight(pState) < MAX_BAY_HEIGHT) {
            half = WarframeHorizontalSlabPosition.CENTER;
        }
        return half;
    }

    @Override
    public void onPlace(BlockState pState, Level pLevel, BlockPos pPos, BlockState pOldState, boolean pMovedByPiston) {
        super.onPlace(pState, pLevel, pPos, pOldState, pMovedByPiston);
        if (pLevel.isClientSide() || !pState.getValue(OPEN)) {
            return;
        }
        BlockPos wheelPos = pPos.below();
        BlockState wheelState = pLevel.getBlockState(wheelPos);
        WarframeHorizontalSlabPosition half = getWheelHalf(pState);
        if (wheelState.getBlock() instanceof WarframeLandingWheelBlock
                && wheelState.getValue(WarframeLandingWheelBlock.HALF) != half) {
            pLevel.setBlock(wheelPos, wheelState.setValue(WarframeLandingWheelBlock.HALF, half), Block.UPDATE_ALL);
        }
    }

    @Override
    protected BlockState createWheelState(BlockState bayState, int length) {
        return ModBlocks.AIRFRAME_LANDING_WHEEL.get().defaultBlockState()
                .setValue(WarframeLandingWheelBlock.FACING, bayState.getValue(FACING))
                .setValue(WarframeLandingWheelBlock.VARIANT, bayState.getValue(VARIANT))
                .setValue(WarframeLandingWheelBlock.HALF, getWheelHalf(bayState));
    }
}
