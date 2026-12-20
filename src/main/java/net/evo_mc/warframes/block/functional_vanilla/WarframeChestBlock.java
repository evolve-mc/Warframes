package net.evo_mc.warframes.block.functional_vanilla;

import net.evo_mc.warframes.block.entity.WarframeChestBlockEntity;
import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class WarframeChestBlock extends BaseEntityBlock implements WarframeMimicable {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<ChestType> TYPE = BlockStateProperties.CHEST_TYPE;

    private static final VoxelShape SINGLE_SHAPE = Block.box(1, 0, 1, 15, 14, 15);
    private static final VoxelShape NORTH_SHAPE = Block.box(1, 0, 0, 15, 14, 15);
    private static final VoxelShape SOUTH_SHAPE = Block.box(1, 0, 1, 15, 14, 16);
    private static final VoxelShape WEST_SHAPE = Block.box(0, 0, 1, 15, 14, 15);
    private static final VoxelShape EAST_SHAPE = Block.box(1, 0, 1, 16, 14, 15);

    public WarframeChestBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(TYPE, ChestType.SINGLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TYPE);
    }

    public static Direction getConnectedDirection(BlockState state) {
        Direction facing = state.getValue(FACING);
        Direction connected;
        if (state.getValue(TYPE) == ChestType.LEFT) {
            connected = facing.getClockWise();
        } else {
            connected = facing.getCounterClockWise();
        }
        return connected;
    }

    @Nullable
    private Direction candidatePartnerFacing(BlockPlaceContext context, Direction direction) {
        BlockState neighbor = context.getLevel().getBlockState(context.getClickedPos().relative(direction));
        Direction partnerFacing = null;
        if (neighbor.is(this) && neighbor.getValue(TYPE) == ChestType.SINGLE) {
            partnerFacing = neighbor.getValue(FACING);
        }
        return partnerFacing;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        ChestType type = ChestType.SINGLE;
        Direction clickedFace = context.getClickedFace();
        boolean sneaking = context.isSecondaryUseActive();

        if (clickedFace.getAxis().isHorizontal() && sneaking) {
            Direction partnerFacing = candidatePartnerFacing(context, clickedFace.getOpposite());
            if (partnerFacing != null && partnerFacing.getAxis() != clickedFace.getAxis()) {
                facing = partnerFacing;
                if (partnerFacing.getCounterClockWise() == clickedFace.getOpposite()) {
                    type = ChestType.RIGHT;
                } else {
                    type = ChestType.LEFT;
                }
            }
        }

        if (type == ChestType.SINGLE && !sneaking) {
            if (facing == candidatePartnerFacing(context, facing.getClockWise())) {
                type = ChestType.LEFT;
            } else if (facing == candidatePartnerFacing(context, facing.getCounterClockWise())) {
                type = ChestType.RIGHT;
            }
        }

        return this.defaultBlockState().setValue(FACING, facing).setValue(TYPE, type);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                  LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (neighborState.is(this) && direction.getAxis().isHorizontal()) {
            ChestType neighborType = neighborState.getValue(TYPE);
            if (state.getValue(TYPE) == ChestType.SINGLE
                    && neighborType != ChestType.SINGLE
                    && state.getValue(FACING) == neighborState.getValue(FACING)
                    && getConnectedDirection(neighborState) == direction.getOpposite()) {
                return state.setValue(TYPE, neighborType.getOpposite());
            }
        } else if (state.getValue(TYPE) != ChestType.SINGLE && getConnectedDirection(state) == direction) {
            return state.setValue(TYPE, ChestType.SINGLE);
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Nullable
    public static Container getContainer(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof WarframeChestBlockEntity chest)) {
            return null;
        }
        ChestType type = state.getValue(TYPE);
        if (type == ChestType.SINGLE) {
            return chest;
        }
        BlockPos partnerPos = pos.relative(getConnectedDirection(state));
        BlockState partnerState = level.getBlockState(partnerPos);
        if (!partnerState.is(state.getBlock())
                || partnerState.getValue(TYPE) != type.getOpposite()
                || partnerState.getValue(FACING) != state.getValue(FACING)
                || !(level.getBlockEntity(partnerPos) instanceof WarframeChestBlockEntity partner)) {
            return chest;
        }
        Container container;
        if (type == ChestType.RIGHT) {
            container = new CompoundContainer(chest, partner);
        } else {
            container = new CompoundContainer(partner, chest);
        }
        return container;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(TYPE) == ChestType.SINGLE) {
            return SINGLE_SHAPE;
        }
        return switch (getConnectedDirection(state)) {
            case NORTH -> NORTH_SHAPE;
            case SOUTH -> SOUTH_SHAPE;
            case WEST -> WEST_SHAPE;
            default -> EAST_SHAPE;
        };
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WarframeChestBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        InteractionResult mimicResult = mimicUse(state, level, pos, player, hand, hit);
        if (mimicResult != InteractionResult.PASS) {
            return mimicResult;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Container container = getContainer(state, level, pos);
        if (container instanceof CompoundContainer compound) {
            Component name = Component.translatable("container.warframes.large_chest", this.getName());
            player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> ChestMenu.sixRows(id, inventory, compound), name));
        } else if (container instanceof WarframeChestBlockEntity chest) {
            player.openMenu(chest);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof WarframeChestBlockEntity chest) {
            chest.recheckOpen();
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (stack.hasCustomHoverName() && level.getBlockEntity(pos) instanceof WarframeChestBlockEntity chest) {
            chest.setCustomName(stack.getHoverName());
        }
        mimicSetPlacedBy(level, pos, state, placer, stack);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        mimicPlayerWillDestroy(level, pos, state, player);
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof Container container) {
                Containers.dropContents(level, pos, container);
                level.updateNeighbourForOutputSignal(pos, this);
            }
            mimicOnRemove(state, level, pos, newState, isMoving);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return AbstractContainerMenu.getRedstoneSignalFromContainer(getContainer(state, level, pos));
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        BlockState rotated = state.rotate(mirror.getRotation(state.getValue(FACING)));
        ChestType type = state.getValue(TYPE);
        if (mirror != Mirror.NONE && type != ChestType.SINGLE) {
            rotated = rotated.setValue(TYPE, type.getOpposite());
        }
        return rotated;
    }
}