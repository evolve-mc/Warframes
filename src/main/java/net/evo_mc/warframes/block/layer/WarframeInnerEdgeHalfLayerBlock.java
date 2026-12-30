package net.evo_mc.warframes.block.layer;

import net.evo_mc.warframes.block.entity.WarframeHalfLayerBlockEntity;
import net.evo_mc.warframes.block.property.WarframeEdgePosition;
import net.evo_mc.warframes.block.shared.WarframeWrenchRemovable;
import net.evo_mc.warframes.block.shared.WarframeMultiMimicable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

public class WarframeInnerEdgeHalfLayerBlock extends Block implements WarframeMultiMimicable, WarframeWrenchRemovable {
    public static final int MAX_LAYERS = 8;
    public static final int NEGATIVE_HALF = 0;
    public static final int POSITIVE_HALF = 1;

    public static final EnumProperty<WarframeEdgePosition> POSITION = EnumProperty.create("position", WarframeEdgePosition.class);
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
    public static final IntegerProperty NEGATIVE_LAYERS = IntegerProperty.create("negative_layers", 0, MAX_LAYERS);
    public static final IntegerProperty POSITIVE_LAYERS = IntegerProperty.create("positive_layers", 0, MAX_LAYERS);

    private final Map<BlockState, VoxelShape> shapesCache;

    public WarframeInnerEdgeHalfLayerBlock(BlockBehaviour.Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(POSITION, WarframeEdgePosition.NORTH)
                .setValue(HALF, Half.BOTTOM)
                .setValue(NEGATIVE_LAYERS, 0)
                .setValue(POSITIVE_LAYERS, 0));
        this.shapesCache = this.getShapeForEachState(WarframeInnerEdgeHalfLayerBlock::calculateShape);
    }

    public static IntegerProperty getLayersProperty(int half) {
        return half == NEGATIVE_HALF ? NEGATIVE_LAYERS : POSITIVE_LAYERS;
    }

    public static int getLayers(BlockState state, int half) {
        return state.getValue(getLayersProperty(half));
    }

    public static Direction.Axis getSplitAxis(BlockState state) {
        WarframeEdgePosition position = state.getValue(POSITION);
        Direction.Axis axis;
        if (position.isCorner()) {
            axis = Direction.Axis.Y;
        } else if (position == WarframeEdgePosition.NORTH || position == WarframeEdgePosition.SOUTH) {
            axis = Direction.Axis.X;
        } else {
            axis = Direction.Axis.Z;
        }
        return axis;
    }

    private static boolean isFull(BlockState state) {
        return getLayers(state, NEGATIVE_HALF) == MAX_LAYERS && getLayers(state, POSITIVE_HALF) == MAX_LAYERS;
    }

    private static VoxelShape calculateShape(BlockState state) {
        WarframeEdgePosition position = state.getValue(POSITION);
        Direction first;
        Direction second;
        if (position.isCorner()) {
            if (position == WarframeEdgePosition.NORTHEAST || position == WarframeEdgePosition.NORTHWEST) {
                first = Direction.NORTH;
            } else {
                first = Direction.SOUTH;
            }
            if (position == WarframeEdgePosition.NORTHEAST || position == WarframeEdgePosition.SOUTHEAST) {
                second = Direction.EAST;
            } else {
                second = Direction.WEST;
            }
        } else {
            if (state.getValue(HALF) == Half.TOP) {
                first = Direction.UP;
            } else {
                first = Direction.DOWN;
            }
            second = edgeDirection(position);
        }
        Direction.Axis splitAxis = getSplitAxis(state);
        VoxelShape shape = Shapes.empty();
        for (int half = 0; half < 2; half++) {
            int layers = getLayers(state, half);
            if (layers > 0) {
                double thickness = layers * 2.0D;
                shape = Shapes.or(shape, halfBox(first, thickness, splitAxis, half), halfBox(second, thickness, splitAxis, half));
            }
        }
        return shape;
    }

    private static VoxelShape halfBox(Direction side, double thickness, Direction.Axis splitAxis, int half) {
        double[] min = {0.0D, 0.0D, 0.0D};
        double[] max = {16.0D, 16.0D, 16.0D};
        int sideIndex = side.getAxis().ordinal();
        if (side.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            min[sideIndex] = 16.0D - thickness;
        } else {
            max[sideIndex] = thickness;
        }
        int splitIndex = splitAxis.ordinal();
        if (half == POSITIVE_HALF) {
            min[splitIndex] = 8.0D;
        } else {
            max[splitIndex] = 8.0D;
        }
        return Block.box(min[0], min[1], min[2], max[0], max[1], max[2]);
    }

    private static Direction edgeDirection(WarframeEdgePosition position) {
        Direction direction;
        if (position == WarframeEdgePosition.SOUTH) {
            direction = Direction.SOUTH;
        } else if (position == WarframeEdgePosition.EAST) {
            direction = Direction.EAST;
        } else if (position == WarframeEdgePosition.WEST) {
            direction = Direction.WEST;
        } else {
            direction = Direction.NORTH;
        }
        return direction;
    }

    private static WarframeEdgePosition edgeFromDirection(Direction direction) {
        WarframeEdgePosition position;
        if (direction == Direction.SOUTH) {
            position = WarframeEdgePosition.SOUTH;
        } else if (direction == Direction.EAST) {
            position = WarframeEdgePosition.EAST;
        } else if (direction == Direction.WEST) {
            position = WarframeEdgePosition.WEST;
        } else {
            position = WarframeEdgePosition.NORTH;
        }
        return position;
    }

    private static WarframeEdgePosition cornerFrom(Direction first, Direction second) {
        boolean north = first == Direction.NORTH || second == Direction.NORTH;
        boolean east = first == Direction.EAST || second == Direction.EAST;
        WarframeEdgePosition corner;
        if (north && east) {
            corner = WarframeEdgePosition.NORTHEAST;
        } else if (north) {
            corner = WarframeEdgePosition.NORTHWEST;
        } else if (east) {
            corner = WarframeEdgePosition.SOUTHEAST;
        } else {
            corner = WarframeEdgePosition.SOUTHWEST;
        }
        return corner;
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return this.shapesCache.get(pState);
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState pState, BlockGetter pLevel, BlockPos pPos) {
        return isFull(pState) ? Shapes.block() : Shapes.empty();
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState pState) {
        return true;
    }

    private static Vec3 stepInside(Vec3 click, Direction face) {
        return click.subtract(face.getStepX() * 0.001D, face.getStepY() * 0.001D, face.getStepZ() * 0.001D);
    }

    private static int getHitHalf(BlockState state, BlockPos pos, Vec3 click, Direction face) {
        Vec3 inside = stepInside(click, face);
        double coordinate = getSplitAxis(state).choose(
                inside.x - pos.getX(), inside.y - pos.getY(), inside.z - pos.getZ());
        return coordinate < 0.5D ? NEGATIVE_HALF : POSITIVE_HALF;
    }

    @Override
    public boolean canBeReplaced(BlockState pState, BlockPlaceContext pUseContext) {
        if (!pUseContext.getItemInHand().is(this.asItem()) || pUseContext.isSecondaryUseActive()) {
            return false;
        }
        int half = getHitHalf(pState, pUseContext.getClickedPos(), pUseContext.getClickLocation(), pUseContext.getClickedFace());
        return getLayers(pState, half) < MAX_LAYERS;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Level level = pContext.getLevel();
        BlockPos pos = pContext.getClickedPos();
        BlockState existing = level.getBlockState(pos);
        Direction face = pContext.getClickedFace();
        Vec3 click = pContext.getClickLocation();

        if (existing.is(this)) {
            int half = getHitHalf(existing, pos, click, face);
            int layers = getLayers(existing, half);
            BlockState result = null;
            if (layers < MAX_LAYERS) {
                result = existing.setValue(getLayersProperty(half), layers + 1);
            }
            return result;
        }

        double relX = click.x - pos.getX();
        double relY = click.y - pos.getY();
        double relZ = click.z - pos.getZ();

        WarframeEdgePosition position;
        Half vertical = Half.BOTTOM;

        if (face == Direction.UP || face == Direction.DOWN) {
            position = edgeFromDirection(pContext.getHorizontalDirection());
            if (face == Direction.DOWN) {
                vertical = Half.TOP;
            }
        } else {
            double across;
            if (face.getAxis() == Direction.Axis.Z) {
                across = relX - 0.5D;
            } else {
                across = relZ - 0.5D;
            }
            double height = relY - 0.5D;
            if (Math.abs(height) >= Math.abs(across)) {
                position = edgeFromDirection(face.getOpposite());
                if (height > 0.0D) {
                    vertical = Half.TOP;
                }
            } else {
                Direction side;
                if (face.getAxis() == Direction.Axis.Z) {
                    side = across > 0.0D ? Direction.EAST : Direction.WEST;
                } else {
                    side = across > 0.0D ? Direction.SOUTH : Direction.NORTH;
                }
                position = cornerFrom(face.getOpposite(), side);
            }
        }

        BlockState placed = this.defaultBlockState()
                .setValue(POSITION, position)
                .setValue(HALF, vertical);
        int half = getHitHalf(placed, pos, click, face);
        return placed.setValue(getLayersProperty(half), 1);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(POSITION, HALF, NEGATIVE_LAYERS, POSITIVE_LAYERS);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pPos, BlockState pState) {
        return new WarframeHalfLayerBlockEntity(pPos, pState);
    }

    @Override
    public int getMimicSlotPresence(BlockState state, int slot) {
        return getLayers(state, slot);
    }

    @Override
    public int getMimicSlotForHit(BlockState state, BlockPos pos, BlockHitResult hitResult) {
        return getHitHalf(state, pos, hitResult.getLocation(), hitResult.getDirection());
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
        int half = getHitHalf(state, hitResult.getBlockPos(), hitResult.getLocation(), hitResult.getDirection());
        int layers = getLayers(state, half);
        if (layers <= 0) {
            return null;
        }
        BlockState reduced = state.setValue(getLayersProperty(half), layers - 1);
        if (getLayers(reduced, NEGATIVE_HALF) == 0 && getLayers(reduced, POSITIVE_HALF) == 0) {
            return Blocks.AIR.defaultBlockState();
        }
        return reduced;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.warframes.layer")
                .withStyle(ChatFormatting.GRAY));
    }
}