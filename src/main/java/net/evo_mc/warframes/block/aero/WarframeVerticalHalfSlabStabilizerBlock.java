package net.evo_mc.warframes.block.aero;

import net.evo_mc.warframes.block.property.WarframeEdgePosition;
import net.evo_mc.warframes.block.property.WarframeVerticalSlabPosition;
import net.evo_mc.warframes.block.property.WarframeVerticalOffset;
import net.evo_mc.warframes.block.shared.WarframeShift;
import net.evo_mc.warframes.block.shared.WarframeSideShiftableBlock;
import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.evo_mc.warframes.util.WarframeAerodynamics;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.util.List;

public class WarframeVerticalHalfSlabStabilizerBlock extends Block implements WarframeMimicable, WarframeSideShiftableBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LYING = BooleanProperty.create("lying");
    public static final EnumProperty<WarframeEdgePosition> POSITION = EnumProperty.create("position", WarframeEdgePosition.class);
    public static final EnumProperty<WarframeVerticalSlabPosition> AEROFOIL = EnumProperty.create("aerofoil", WarframeVerticalSlabPosition.class);
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;

    private static final double ONE_THIRD = 1.0D / 3.0D;
    private static final double TWO_THIRDS = 2.0D / 3.0D;

    protected static final VoxelShape NORTH_AABB = Block.box(4.0D, 0.0D, 0.0D, 12.0D, 16.0D, 8.0D);
    protected static final VoxelShape SOUTH_AABB = Block.box(4.0D, 0.0D, 8.0D, 12.0D, 16.0D, 16.0D);
    protected static final VoxelShape EAST_AABB = Block.box(8.0D, 0.0D, 4.0D, 16.0D, 16.0D, 12.0D);
    protected static final VoxelShape WEST_AABB = Block.box(0.0D, 0.0D, 4.0D, 8.0D, 16.0D, 12.0D);
    protected static final VoxelShape NORTHEAST_AABB = Block.box(8.0D, 0.0D, 0.0D, 16.0D, 16.0D, 8.0D);
    protected static final VoxelShape NORTHWEST_AABB = Block.box(0.0D, 0.0D, 0.0D, 8.0D, 16.0D, 8.0D);
    protected static final VoxelShape SOUTHEAST_AABB = Block.box(8.0D, 0.0D, 8.0D, 16.0D, 16.0D, 16.0D);
    protected static final VoxelShape SOUTHWEST_AABB = Block.box(0.0D, 0.0D, 8.0D, 8.0D, 16.0D, 16.0D);

    protected static final VoxelShape LYING_NORTH_BOTTOM_AABB = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 8.0D, 8.0D);
    protected static final VoxelShape LYING_SOUTH_BOTTOM_AABB = Block.box(0.0D, 0.0D, 8.0D, 16.0D, 8.0D, 16.0D);
    protected static final VoxelShape LYING_EAST_BOTTOM_AABB = Block.box(8.0D, 0.0D, 0.0D, 16.0D, 8.0D, 16.0D);
    protected static final VoxelShape LYING_WEST_BOTTOM_AABB = Block.box(0.0D, 0.0D, 0.0D, 8.0D, 8.0D, 16.0D);
    protected static final VoxelShape LYING_CENTER_X_BOTTOM_AABB = Block.box(4.0D, 0.0D, 0.0D, 12.0D, 8.0D, 16.0D);
    protected static final VoxelShape LYING_CENTER_Z_BOTTOM_AABB = Block.box(0.0D, 0.0D, 4.0D, 16.0D, 8.0D, 12.0D);

    protected static final VoxelShape LYING_NORTH_TOP_AABB = Block.box(0.0D, 8.0D, 0.0D, 16.0D, 16.0D, 8.0D);
    protected static final VoxelShape LYING_SOUTH_TOP_AABB = Block.box(0.0D, 8.0D, 8.0D, 16.0D, 16.0D, 16.0D);
    protected static final VoxelShape LYING_EAST_TOP_AABB = Block.box(8.0D, 8.0D, 0.0D, 16.0D, 16.0D, 16.0D);
    protected static final VoxelShape LYING_WEST_TOP_AABB = Block.box(0.0D, 8.0D, 0.0D, 8.0D, 16.0D, 16.0D);
    protected static final VoxelShape LYING_CENTER_X_TOP_AABB = Block.box(4.0D, 8.0D, 0.0D, 12.0D, 16.0D, 16.0D);
    protected static final VoxelShape LYING_CENTER_Z_TOP_AABB = Block.box(0.0D, 8.0D, 4.0D, 16.0D, 16.0D, 12.0D);

    public WarframeVerticalHalfSlabStabilizerBlock(BlockBehaviour.Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LYING, false)
                .setValue(POSITION, WarframeEdgePosition.NORTH)
                .setValue(AEROFOIL, WarframeVerticalSlabPosition.CENTER)
                .setValue(HALF, Half.BOTTOM)
                .setValue(OFFSET, WarframeVerticalOffset.NONE));
    }

    private static Direction rightOf(Direction facing) {
        return facing.getClockWise();
    }

    private static WarframeVerticalSlabPosition aerofoilFor(Direction facing, Direction worldSide) {
        return rightOf(facing) == worldSide ? WarframeVerticalSlabPosition.RIGHT : WarframeVerticalSlabPosition.LEFT;
    }

    private static Direction worldSideFor(Direction facing, WarframeVerticalSlabPosition aerofoil) {
        Direction right = rightOf(facing);
        return aerofoil == WarframeVerticalSlabPosition.RIGHT ? right : right.getOpposite();
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        VoxelShape shape;
        if (pState.getValue(LYING)) {
            shape = lyingShape(pState);
        } else {
            shape = standingShape(pState);
        }
        return WarframeShift.shape(pState, shape);
    }

    @Override
    public int getPositionIndex(BlockState pState) {
        int index;
        if (pState.getValue(LYING)) {
            index = WarframeSideShiftableBlock.super.getPositionIndex(pState);
        } else {
            String position = pState.getValue(POSITION).name();
            Direction right = rightOf(pState.getValue(FACING));
            if (position.contains(right.name())) {
                index = 2;
            } else if (position.contains(right.getOpposite().name())) {
                index = 0;
            } else {
                index = 1;
            }
        }
        return index;
    }

    @Override
    public BlockState setPositionIndex(BlockState pState, int pIndex) {
        BlockState state;
        if (pState.getValue(LYING)) {
            state = WarframeSideShiftableBlock.super.setPositionIndex(pState, pIndex);
        } else {
            Direction right = rightOf(pState.getValue(FACING));
            Direction left = right.getOpposite();
            String along = pState.getValue(POSITION).name().replace(right.name(), "").replace(left.name(), "");
            String side;
            if (pIndex == 0) {
                side = left.name();
            } else if (pIndex == 1) {
                side = "";
            } else {
                side = right.name();
            }
            String position;
            if (right.getAxis() == Direction.Axis.Z) {
                position = side + along;
            } else {
                position = along + side;
            }
            state = pState.setValue(POSITION, WarframeEdgePosition.valueOf(position));
        }
        return state;
    }

    @Override
    public BlockState withHeight(BlockState pState, int pHeight) {
        BlockState state;
        if (!pState.getValue(LYING) && isSideMiddle(pState)) {
            int index = pHeight <= 4 ? 0 : 2;
            state = setPositionIndex(pState, index)
                    .setValue(OFFSET, WarframeVerticalOffset.fromPixels(pHeight - index * getPositionStep()));
        } else {
            state = WarframeSideShiftableBlock.super.withHeight(pState, pHeight);
        }
        return state;
    }

    private static boolean isSideMiddle(BlockState pState) {
        String position = pState.getValue(POSITION).name();
        Direction right = rightOf(pState.getValue(FACING));
        return position.equals(right.name()) || position.equals(right.getOpposite().name());
    }

    private static VoxelShape standingShape(BlockState pState) {
        return switch (pState.getValue(POSITION)) {
            case NORTH -> NORTH_AABB;
            case SOUTH -> SOUTH_AABB;
            case EAST -> EAST_AABB;
            case WEST -> WEST_AABB;
            case NORTHEAST -> NORTHEAST_AABB;
            case NORTHWEST -> NORTHWEST_AABB;
            case SOUTHEAST -> SOUTHEAST_AABB;
            case SOUTHWEST -> SOUTHWEST_AABB;
        };
    }

    private static VoxelShape lyingShape(BlockState pState) {
        Direction facing = pState.getValue(FACING);
        WarframeVerticalSlabPosition aerofoil = pState.getValue(AEROFOIL);
        boolean top = pState.getValue(HALF) == Half.TOP;

        VoxelShape shape;
        if (aerofoil == WarframeVerticalSlabPosition.CENTER) {
            if (facing.getAxis() == Direction.Axis.Z) {
                shape = top ? LYING_CENTER_X_TOP_AABB : LYING_CENTER_X_BOTTOM_AABB;
            } else {
                shape = top ? LYING_CENTER_Z_TOP_AABB : LYING_CENTER_Z_BOTTOM_AABB;
            }
        } else {
            Direction side = worldSideFor(facing, aerofoil);
            if (side == Direction.WEST) {
                shape = top ? LYING_WEST_TOP_AABB : LYING_WEST_BOTTOM_AABB;
            } else if (side == Direction.EAST) {
                shape = top ? LYING_EAST_TOP_AABB : LYING_EAST_BOTTOM_AABB;
            } else if (side == Direction.SOUTH) {
                shape = top ? LYING_SOUTH_TOP_AABB : LYING_SOUTH_BOTTOM_AABB;
            } else {
                shape = top ? LYING_NORTH_TOP_AABB : LYING_NORTH_BOTTOM_AABB;
            }
        }
        return shape;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Direction clickedFace = pContext.getClickedFace();
        BlockPos blockpos = pContext.getClickedPos();
        Vec3 hit = pContext.getClickLocation();
        double relX = hit.x - (double) blockpos.getX();
        double relY = hit.y - (double) blockpos.getY();
        double relZ = hit.z - (double) blockpos.getZ();

        Direction facing = pContext.getHorizontalDirection().getOpposite();
        boolean lying = (clickedFace.getAxis() == Direction.Axis.Y) != pContext.isSecondaryUseActive();
        BlockState state = this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(LYING, lying);

        if (lying) {
            state = state
                    .setValue(AEROFOIL, lyingAerofoil(facing, relX, relZ))
                    .setValue(HALF, lyingHalf(clickedFace, relY));
        } else {
            state = state.setValue(POSITION, standingPosition(clickedFace, relX, relZ));
        }
        return state;
    }

    private static Half lyingHalf(Direction clickedFace, double relY) {
        Half half;
        if (clickedFace == Direction.UP) {
            half = Half.BOTTOM;
        } else if (clickedFace == Direction.DOWN) {
            half = Half.TOP;
        } else {
            half = relY > 0.5D ? Half.TOP : Half.BOTTOM;
        }
        return half;
    }

    private static WarframeVerticalSlabPosition lyingAerofoil(Direction facing, double relX, double relZ) {
        WarframeVerticalSlabPosition aerofoil;
        if (facing.getAxis() == Direction.Axis.Z) {
            if (relX < ONE_THIRD) {
                aerofoil = aerofoilFor(facing, Direction.WEST);
            } else if (relX > TWO_THIRDS) {
                aerofoil = aerofoilFor(facing, Direction.EAST);
            } else {
                aerofoil = WarframeVerticalSlabPosition.CENTER;
            }
        } else {
            if (relZ < ONE_THIRD) {
                aerofoil = aerofoilFor(facing, Direction.NORTH);
            } else if (relZ > TWO_THIRDS) {
                aerofoil = aerofoilFor(facing, Direction.SOUTH);
            } else {
                aerofoil = WarframeVerticalSlabPosition.CENTER;
            }
        }
        return aerofoil;
    }

    private static WarframeEdgePosition standingPosition(Direction clickedFace, double relX, double relZ) {
        WarframeEdgePosition position;
        if (clickedFace == Direction.SOUTH) {
            if (relX < ONE_THIRD) {
                position = WarframeEdgePosition.NORTHWEST;
            } else if (relX > TWO_THIRDS) {
                position = WarframeEdgePosition.NORTHEAST;
            } else {
                position = WarframeEdgePosition.NORTH;
            }
        } else if (clickedFace == Direction.NORTH) {
            if (relX < ONE_THIRD) {
                position = WarframeEdgePosition.SOUTHWEST;
            } else if (relX > TWO_THIRDS) {
                position = WarframeEdgePosition.SOUTHEAST;
            } else {
                position = WarframeEdgePosition.SOUTH;
            }
        } else if (clickedFace == Direction.EAST) {
            if (relZ < ONE_THIRD) {
                position = WarframeEdgePosition.NORTHWEST;
            } else if (relZ > TWO_THIRDS) {
                position = WarframeEdgePosition.SOUTHWEST;
            } else {
                position = WarframeEdgePosition.WEST;
            }
        } else if (clickedFace == Direction.WEST) {
            if (relZ < ONE_THIRD) {
                position = WarframeEdgePosition.NORTHEAST;
            } else if (relZ > TWO_THIRDS) {
                position = WarframeEdgePosition.SOUTHEAST;
            } else {
                position = WarframeEdgePosition.EAST;
            }
        } else if (relZ < ONE_THIRD) {
            if (relX < ONE_THIRD) {
                position = WarframeEdgePosition.NORTHWEST;
            } else if (relX > TWO_THIRDS) {
                position = WarframeEdgePosition.NORTHEAST;
            } else {
                position = WarframeEdgePosition.NORTH;
            }
        } else if (relZ > TWO_THIRDS) {
            if (relX < ONE_THIRD) {
                position = WarframeEdgePosition.SOUTHWEST;
            } else if (relX > TWO_THIRDS) {
                position = WarframeEdgePosition.SOUTHEAST;
            } else {
                position = WarframeEdgePosition.SOUTH;
            }
        } else {
            position = relX < 0.5D ? WarframeEdgePosition.WEST : WarframeEdgePosition.EAST;
        }
        return position;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING, LYING, POSITION, AEROFOIL, HALF, OFFSET);
    }

    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer,
                                 InteractionHand pHand, BlockHitResult pHitResult) {
        return mimicUse(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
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

    @Override
    public void setPlacedBy(Level pLevel, BlockPos pPos, BlockState pState, @Nullable LivingEntity pPlacer, ItemStack pStack) {
        super.setPlacedBy(pLevel, pPos, pState, pPlacer, pStack);
        mimicSetPlacedBy(pLevel, pPos, pState, pPlacer, pStack);
    }

    @Override
    public void onPlace(BlockState pState, Level pLevel, BlockPos pPos, BlockState pOldState, boolean pMovedByPiston) {
        super.onPlace(pState, pLevel, pPos, pOldState, pMovedByPiston);
        if (!pLevel.isClientSide()) {
            pLevel.scheduleTick(pPos, this, 1);
        }
    }

    @Override
    public void tick(BlockState pState, ServerLevel pLevel, BlockPos pPos, RandomSource pRandom) {
        super.tick(pState, pLevel, pPos, pRandom);
        if (ModList.get().isLoaded("valkyrien_warium")) {
            WarframeAerodynamics.finTick(pLevel, pPos, pState);
        }
        pLevel.scheduleTick(pPos, this, 1);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.warframes.symmetric_aerofoil").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.warframes.provides_stabilization").withStyle(ChatFormatting.GRAY));
    }
}