package net.evo_mc.warframes.block.basic;

import net.evo_mc.warframes.block.shared.WarframeMultiMimicable;
import net.evo_mc.warframes.block.entity.WarframeQuarterPanelBlockEntity;
import net.evo_mc.warframes.block.shared.WarframeWrenchRemovable;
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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.Map;

public class WarframeQuarterPanelBlock extends Block implements WarframeMultiMimicable, WarframeWrenchRemovable {
    public static final int NEGATIVE_NEGATIVE_QUARTER = 0;
    public static final int NEGATIVE_POSITIVE_QUARTER = 1;
    public static final int POSITIVE_NEGATIVE_QUARTER = 2;
    public static final int POSITIVE_POSITIVE_QUARTER = 3;
    public static final double THICKNESS = 3.0D;

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty NEGATIVE_NEGATIVE = BooleanProperty.create("negative_negative");
    public static final BooleanProperty NEGATIVE_POSITIVE = BooleanProperty.create("negative_positive");
    public static final BooleanProperty POSITIVE_NEGATIVE = BooleanProperty.create("positive_negative");
    public static final BooleanProperty POSITIVE_POSITIVE = BooleanProperty.create("positive_positive");

    private final Map<BlockState, VoxelShape> shapesCache;

    public WarframeQuarterPanelBlock(BlockBehaviour.Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(NEGATIVE_NEGATIVE, false)
                .setValue(NEGATIVE_POSITIVE, false)
                .setValue(POSITIVE_NEGATIVE, false)
                .setValue(POSITIVE_POSITIVE, false));
        this.shapesCache = this.getShapeForEachState(WarframeQuarterPanelBlock::calculateShape);
    }

    public static BooleanProperty getQuarterProperty(int quarter) {
        return switch (quarter) {
            case NEGATIVE_NEGATIVE_QUARTER -> NEGATIVE_NEGATIVE;
            case NEGATIVE_POSITIVE_QUARTER -> NEGATIVE_POSITIVE;
            case POSITIVE_NEGATIVE_QUARTER -> POSITIVE_NEGATIVE;
            default -> POSITIVE_POSITIVE;
        };
    }

    public static boolean hasQuarter(BlockState state, int quarter) {
        return state.getValue(getQuarterProperty(quarter));
    }

    public static Direction.Axis getFirstAxis(Direction face) {
        return switch (face.getAxis()) {
            case Y, Z -> Direction.Axis.X;
            case X -> Direction.Axis.Z;
        };
    }

    public static Direction.Axis getSecondAxis(Direction face) {
        return switch (face.getAxis()) {
            case Y -> Direction.Axis.Z;
            case Z, X -> Direction.Axis.Y;
        };
    }

    private static int getQuarterIndex(double first, double second) {
        int quarter = first < 0.5D ? NEGATIVE_NEGATIVE_QUARTER : POSITIVE_NEGATIVE_QUARTER;
        return second < 0.5D ? quarter : quarter + 1;
    }

    private static int getClickedQuarter(Direction face, Vec3 relative) {
        double first = getFirstAxis(face).choose(relative.x, relative.y, relative.z);
        double second = getSecondAxis(face).choose(relative.x, relative.y, relative.z);
        return getQuarterIndex(first, second);
    }

    private static VoxelShape calculateShape(BlockState state) {
        Direction attached = state.getValue(FACING).getOpposite();
        VoxelShape shape = Shapes.empty();
        for (int quarter = 0; quarter < 4; quarter++) {
            if (hasQuarter(state, quarter)) {
                shape = Shapes.or(shape, quarterBox(attached, quarter));
            }
        }
        return shape;
    }

    private static VoxelShape quarterBox(Direction attached, int quarter) {
        double[] min = {0.0D, 0.0D, 0.0D};
        double[] max = {16.0D, 16.0D, 16.0D};
        int attachedIndex = attached.getAxis().ordinal();
        if (attached.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            min[attachedIndex] = 16.0D - THICKNESS;
        } else {
            max[attachedIndex] = THICKNESS;
        }
        int firstIndex = getFirstAxis(attached).ordinal();
        if (quarter >= POSITIVE_NEGATIVE_QUARTER) {
            min[firstIndex] = 8.0D;
        } else {
            max[firstIndex] = 8.0D;
        }
        int secondIndex = getSecondAxis(attached).ordinal();
        if (quarter % 2 == 1) {
            min[secondIndex] = 8.0D;
        } else {
            max[secondIndex] = 8.0D;
        }
        return Block.box(min[0], min[1], min[2], max[0], max[1], max[2]);
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return this.shapesCache.get(pState);
    }

    private static Vec3 stepInside(Vec3 click, Direction face) {
        return click.subtract(face.getStepX() * 0.001D, face.getStepY() * 0.001D, face.getStepZ() * 0.001D);
    }

    private static int getHitQuarter(BlockState state, BlockPos pos, Vec3 click, Direction face) {
        Vec3 inside = stepInside(click, face);
        return getClickedQuarter(state.getValue(FACING), inside.subtract(pos.getX(), pos.getY(), pos.getZ()));
    }

    @Override
    public boolean canBeReplaced(BlockState pState, BlockPlaceContext pUseContext) {
        if (!pUseContext.getItemInHand().is(this.asItem())) {
            return false;
        }
        Level level = pUseContext.getLevel();
        Direction face = pUseContext.getClickedFace();
        Vec3 click = pUseContext.getClickLocation();
        BlockPos hitPos = BlockPos.containing(stepInside(click, face));

        if (level.getBlockState(hitPos) == pState) {
            return false;
        }

        if (face != pState.getValue(FACING)) {
            return false;
        }
        BlockPos targetPos = hitPos.relative(face);
        int quarter = getClickedQuarter(face, click.subtract(targetPos.getX(), targetPos.getY(), targetPos.getZ()));
        return !hasQuarter(pState, quarter);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Level level = pContext.getLevel();
        BlockPos pos = pContext.getClickedPos();
        BlockState existing = level.getBlockState(pos);
        Direction face = pContext.getClickedFace();
        Vec3 click = pContext.getClickLocation();

        if (!existing.is(this)) {
            int quarter = getClickedQuarter(face, click.subtract(pos.getX(), pos.getY(), pos.getZ()));
            return this.defaultBlockState()
                    .setValue(FACING, face)
                    .setValue(getQuarterProperty(quarter), true);
        }

        if (pContext.replacingClickedOnBlock()) {
            return null;
        }

        if (face != existing.getValue(FACING)) {
            return null;
        }
        int quarter = getClickedQuarter(face, click.subtract(pos.getX(), pos.getY(), pos.getZ()));
        if (hasQuarter(existing, quarter)) {
            return null;
        }
        return existing.setValue(getQuarterProperty(quarter), true);
    }

    @Override
    public boolean canSurvive(BlockState pState, LevelReader pLevel, BlockPos pPos) {
        return true;
    }

    @Override
    public BlockState updateShape(BlockState pState, Direction pDirection, BlockState pNeighborState,
                                  LevelAccessor pLevel, BlockPos pPos, BlockPos pNeighborPos) {
        return pState;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING, NEGATIVE_NEGATIVE, NEGATIVE_POSITIVE, POSITIVE_NEGATIVE, POSITIVE_POSITIVE);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new WarframeQuarterPanelBlockEntity(pPos, pState);
    }

    @Override
    public int getMimicSlotPresence(BlockState state, int slot) {
        return hasQuarter(state, slot) ? 1 : 0;
    }

    @Override
    public int getMimicSlotForHit(BlockState state, BlockPos pos, BlockHitResult hitResult) {
        return getHitQuarter(state, pos, hitResult.getLocation(), hitResult.getDirection());
    }

    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer,
                                 InteractionHand pHand, BlockHitResult pHitResult) {
        return multiMimicUse(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
    }

    @Override
    public void setPlacedBy(Level pLevel, BlockPos pPos, BlockState pState, @Nullable LivingEntity pPlacer, ItemStack pStack) {
        super.setPlacedBy(pLevel, pPos, pState, pPlacer, pStack);
        multiMimicSetPlacedBy(pLevel, pPos, pState, pPlacer);
    }

    @Override
    public void playerWillDestroy(Level pLevel, BlockPos pPos, BlockState pState, Player pPlayer) {
        multiMimicPlayerWillDestroy(pLevel, pPos, pPlayer);
        super.playerWillDestroy(pLevel, pPos, pState, pPlayer);
    }

    @Override
    public void onRemove(BlockState pState, Level pLevel, BlockPos pPos,
                         BlockState pNewState, boolean pMovedByPiston) {
        multiMimicOnRemove(pState, pLevel, pPos, pNewState);
        super.onRemove(pState, pLevel, pPos, pNewState, pMovedByPiston);
    }

    @Override
    public RenderShape getRenderShape(BlockState pState) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockState removePiece(BlockState state, BlockHitResult hitResult) {
        int hitQuarter = getHitQuarter(state, hitResult.getBlockPos(), hitResult.getLocation(), hitResult.getDirection());
        if (!hasQuarter(state, hitQuarter)) {
            return null;
        }
        BlockState reduced = state.setValue(getQuarterProperty(hitQuarter), false);
        for (int quarter = 0; quarter < 4; quarter++) {
            if (hasQuarter(reduced, quarter)) {
                return reduced;
            }
        }
        return Blocks.AIR.defaultBlockState();
    }
}