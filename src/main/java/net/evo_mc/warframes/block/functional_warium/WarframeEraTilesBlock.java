package net.evo_mc.warframes.block.functional_warium;

import net.evo_mc.warframes.Warframes;
import net.evo_mc.warframes.block.shared.WarframeEraBlock;
import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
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
import java.util.Set;

public class WarframeEraTilesBlock extends Block implements WarframeMimicable, WarframeEraBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty TOP_LEFT = BooleanProperty.create("top_left");
    public static final BooleanProperty TOP_RIGHT = BooleanProperty.create("top_right");
    public static final BooleanProperty BOTTOM_LEFT = BooleanProperty.create("bottom_left");
    public static final BooleanProperty BOTTOM_RIGHT = BooleanProperty.create("bottom_right");

    public static final int TILE_COUNT = 4;
    public static final double TILE_DEPTH = 2.0D;

    private static final Set<ResourceLocation> EXCLUDED_TEXTURES = Set.of(
            new ResourceLocation(Warframes.MOD_ID, "block/era_tile_details"));

    private final Map<BlockState, VoxelShape> shapesCache;

    public WarframeEraTilesBlock(BlockBehaviour.Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(TOP_LEFT, false)
                .setValue(TOP_RIGHT, false)
                .setValue(BOTTOM_LEFT, false)
                .setValue(BOTTOM_RIGHT, false));
        this.shapesCache = this.getShapeForEachState(WarframeEraTilesBlock::calculateShape);
    }

    public static BooleanProperty getTileProperty(int tile) {
        BooleanProperty property;
        if (tile == 0) {
            property = TOP_LEFT;
        } else if (tile == 1) {
            property = TOP_RIGHT;
        } else if (tile == 2) {
            property = BOTTOM_LEFT;
        } else {
            property = BOTTOM_RIGHT;
        }
        return property;
    }

    private static boolean isTop(int tile) {
        return tile == 0 || tile == 1;
    }

    private static boolean isLeft(int tile) {
        return tile == 0 || tile == 2;
    }

    public static Direction getUp(Direction facing) {
        Direction up;
        if (facing == Direction.UP) {
            up = Direction.SOUTH;
        } else if (facing == Direction.DOWN) {
            up = Direction.NORTH;
        } else {
            up = Direction.UP;
        }
        return up;
    }

    public static Direction getLeft(Direction facing) {
        Direction left;
        if (facing.getAxis() == Direction.Axis.Y) {
            left = Direction.EAST;
        } else {
            left = facing.getClockWise();
        }
        return left;
    }

    private static void setRange(double[] min, double[] max, Direction direction, double from, double to) {
        int index = direction.getAxis().ordinal();
        if (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            min[index] = from;
            max[index] = to;
        } else {
            min[index] = 16.0D - to;
            max[index] = 16.0D - from;
        }
    }

    public static VoxelShape faceBox(Direction facing, double leftFrom, double leftTo, double upFrom, double upTo,
                                     double depthFrom, double depthTo) {
        double[] min = {0.0D, 0.0D, 0.0D};
        double[] max = {16.0D, 16.0D, 16.0D};
        setRange(min, max, getLeft(facing), leftFrom, leftTo);
        setRange(min, max, getUp(facing), upFrom, upTo);
        setRange(min, max, facing, depthFrom, depthTo);
        return Block.box(min[0], min[1], min[2], max[0], max[1], max[2]);
    }

    public static VoxelShape tileBox(Direction facing, int tile, double depthFrom) {
        double leftFrom;
        double leftTo;
        if (isLeft(tile)) {
            leftFrom = 9.0D;
            leftTo = 15.0D;
        } else {
            leftFrom = 1.0D;
            leftTo = 7.0D;
        }
        double upFrom;
        double upTo;
        if (isTop(tile)) {
            upFrom = 8.0D;
            upTo = 15.0D;
        } else {
            upFrom = 0.0D;
            upTo = 7.0D;
        }
        return faceBox(facing, leftFrom, leftTo, upFrom, upTo, depthFrom, depthFrom + TILE_DEPTH);
    }

    private static VoxelShape calculateShape(BlockState state) {
        Direction facing = state.getValue(FACING);
        VoxelShape shape = Shapes.empty();
        for (int tile = 0; tile < TILE_COUNT; tile++) {
            if (state.getValue(getTileProperty(tile))) {
                shape = Shapes.or(shape, tileBox(facing, tile, 0.0D));
            }
        }
        return shape;
    }

    private static double along(Direction direction, Vec3 relative) {
        double value = direction.getAxis().choose(relative.x, relative.y, relative.z);
        double result;
        if (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            result = value;
        } else {
            result = 1.0D - value;
        }
        return result;
    }

    private static int getClickedTile(Direction facing, Vec3 relative) {
        boolean top = along(getUp(facing), relative) >= 0.5D;
        boolean left = along(getLeft(facing), relative) >= 0.5D;
        int tile;
        if (top && left) {
            tile = 0;
        } else if (top) {
            tile = 1;
        } else if (left) {
            tile = 2;
        } else {
            tile = 3;
        }
        return tile;
    }

    private static Vec3 stepInside(Vec3 click, Direction face) {
        return click.subtract(face.getStepX() * 0.001D, face.getStepY() * 0.001D, face.getStepZ() * 0.001D);
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return this.shapesCache.get(pState);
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
        int tile = getClickedTile(face, click.subtract(targetPos.getX(), targetPos.getY(), targetPos.getZ()));
        return !pState.getValue(getTileProperty(tile));
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Level level = pContext.getLevel();
        BlockPos pos = pContext.getClickedPos();
        BlockState existing = level.getBlockState(pos);
        Direction face = pContext.getClickedFace();
        Vec3 relative = pContext.getClickLocation().subtract(pos.getX(), pos.getY(), pos.getZ());

        if (!existing.is(this)) {
            return this.defaultBlockState()
                    .setValue(FACING, face)
                    .setValue(getTileProperty(getClickedTile(face, relative)), true);
        }
        if (pContext.replacingClickedOnBlock() || face != existing.getValue(FACING)) {
            return null;
        }
        int tile = getClickedTile(face, relative);
        if (existing.getValue(getTileProperty(tile))) {
            return null;
        }
        return existing.setValue(getTileProperty(tile), true);
    }

    @Override
    public BlockState afterEraHit(BlockState state) {
        BlockState result = null;
        for (int tile = 0; tile < TILE_COUNT && result == null; tile++) {
            if (state.getValue(getTileProperty(tile))) {
                result = state.setValue(getTileProperty(tile), false);
            }
        }
        boolean anyLeft = false;
        if (result != null) {
            for (int tile = 0; tile < TILE_COUNT; tile++) {
                if (result.getValue(getTileProperty(tile))) {
                    anyLeft = true;
                }
            }
        }
        if (!anyLeft) {
            result = Blocks.AIR.defaultBlockState();
        }
        return result;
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
        pBuilder.add(FACING, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT);
    }

    @Override
    public Set<ResourceLocation> getMimicExcludedTextures(BlockState state) {
        return EXCLUDED_TEXTURES;
    }

    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer,
                                 InteractionHand pHand, BlockHitResult pHitResult) {
        return mimicUse(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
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
    public void onRemove(BlockState pState, Level pLevel, BlockPos pPos, BlockState pNewState, boolean pMovedByPiston) {
        mimicOnRemove(pState, pLevel, pPos, pNewState, pMovedByPiston);
        super.onRemove(pState, pLevel, pPos, pNewState, pMovedByPiston);
    }

    @Override
    public RenderShape getRenderShape(BlockState pState) {
        return RenderShape.MODEL;
    }

    @Override
    public double getEraMass(BlockState state) {
        int count = 0;
        for (int tile = 0; tile < TILE_COUNT; tile++) {
            if (state.getValue(getTileProperty(tile))) {
                count++;
            }
        }
        return count * TILE_MASS;
    }
}