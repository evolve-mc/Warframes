package net.evo_mc.warframes.block.basic;

import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.Map;

public class WarframeShortPanelBlock extends Block implements WarframeMimicable {
    public static final double THICKNESS = 3.0D;
    public static final double LENGTH = 12.0D;

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final DirectionProperty POSITION = DirectionProperty.create("position");

    private final Map<BlockState, VoxelShape> shapesCache;

    public WarframeShortPanelBlock(BlockBehaviour.Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(POSITION, Direction.DOWN));
        this.shapesCache = this.getShapeForEachState(WarframeShortPanelBlock::calculateShape);
    }

    private static VoxelShape calculateShape(BlockState state) {
        Direction attached = state.getValue(FACING).getOpposite();
        Direction position = state.getValue(POSITION);
        double[] min = {0.0D, 0.0D, 0.0D};
        double[] max = {16.0D, 16.0D, 16.0D};
        int attachedIndex = attached.getAxis().ordinal();
        if (attached.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            min[attachedIndex] = 16.0D - THICKNESS;
        } else {
            max[attachedIndex] = THICKNESS;
        }
        if (position.getAxis() != attached.getAxis()) {
            int positionIndex = position.getAxis().ordinal();
            if (position.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                min[positionIndex] = 16.0D - LENGTH;
            } else {
                max[positionIndex] = LENGTH;
            }
        }
        return Block.box(min[0], min[1], min[2], max[0], max[1], max[2]);
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return this.shapesCache.get(pState);
    }

    private static Direction getClickedHalf(Direction face, Vec3 relative) {
        return switch (face.getAxis()) {
            case Y -> pickHalf(relative.x, relative.z, Direction.Axis.X, Direction.Axis.Z);
            case Z -> pickHalf(relative.x, relative.y, Direction.Axis.X, Direction.Axis.Y);
            case X -> pickHalf(relative.z, relative.y, Direction.Axis.Z, Direction.Axis.Y);
        };
    }

    private static Direction pickHalf(double first, double second, Direction.Axis firstAxis, Direction.Axis secondAxis) {
        double firstOffset = first - 0.5D;
        double secondOffset = second - 0.5D;
        if (Math.abs(firstOffset) >= Math.abs(secondOffset)) {
            return Direction.fromAxisAndDirection(firstAxis,
                    firstOffset >= 0.0D ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
        }
        return Direction.fromAxisAndDirection(secondAxis,
                secondOffset >= 0.0D ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Direction face = pContext.getClickedFace();
        BlockPos pos = pContext.getClickedPos();
        Vec3 relative = pContext.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
        return this.defaultBlockState()
                .setValue(FACING, face)
                .setValue(POSITION, getClickedHalf(face, relative));
    }

    @Override
    public boolean canSurvive(BlockState pState, LevelReader pLevel, BlockPos pPos) {
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING, POSITION);
    }

    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer,
                                 InteractionHand pHand, BlockHitResult pHitResult) {
        InteractionResult mimicResult = mimicUse(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
        if (mimicResult != InteractionResult.PASS) {
            return mimicResult;
        }
        return super.use(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
    }

    @Override
    public void setPlacedBy(Level pLevel, BlockPos pPos, BlockState pState, @Nullable LivingEntity pPlacer, ItemStack pStack) {
        super.setPlacedBy(pLevel, pPos, pState, pPlacer, pStack);
        mimicSetPlacedBy(pLevel, pPos, pState, pPlacer, pStack);
    }

    @Override
    public void playerWillDestroy(Level pLevel, BlockPos pPos, BlockState pState, Player pPlayer) {
        mimicPlayerWillDestroy(pLevel, pPos, pState, pPlayer);
        super.playerWillDestroy(pLevel, pPos, pState, pPlayer);
    }

    @Override
    public void onRemove(BlockState pState, Level pLevel, BlockPos pPos,
                         BlockState pNewState, boolean pMovedByPiston) {
        mimicOnRemove(pState, pLevel, pPos, pNewState, pMovedByPiston);
        super.onRemove(pState, pLevel, pPos, pNewState, pMovedByPiston);
    }

    @Override
    public RenderShape getRenderShape(BlockState pState) {
        return RenderShape.MODEL;
    }
}