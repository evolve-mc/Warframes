package net.evo_mc.warframes.block.functional_warium;

import net.evo_mc.warframes.Warframes;
import net.evo_mc.warframes.block.property.WarframeBombBayDoorVariant;
import net.evo_mc.warframes.block.property.WarframeHorizontalSlabPosition;
import net.evo_mc.warframes.block.property.WarframeVerticalOffset;
import net.evo_mc.warframes.block.shared.WarframeExtendableBlock;
import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.evo_mc.warframes.block.shared.WarframeShift;
import net.evo_mc.warframes.block.shared.WarframeShiftableBlock;
import net.evo_mc.warframes.registry.ModBlockEntities;
import net.evo_mc.warframes.block.entity.WarframeBombBayDoorBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class WarframeBombBayDoorBlock extends BaseEntityBlock implements WarframeMimicable, WarframeExtendableBlock, WarframeShiftableBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<WarframeBombBayDoorVariant> VARIANT =
            EnumProperty.create("variant", WarframeBombBayDoorVariant.class);
    public static final EnumProperty<WarframeHorizontalSlabPosition> HALF =
            EnumProperty.create("half", WarframeHorizontalSlabPosition.class);
    public static final BooleanProperty SWING_UP = BooleanProperty.create("swing_up");
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    public static final TagKey<Block> SWING_UP_BELOW = TagKey.create(Registries.BLOCK, new ResourceLocation(Warframes.MOD_ID, "bomb_bay_door_swing_up"));
    public static final ResourceLocation LIFT_FAN = new ResourceLocation("warium_spare_parts", "lift_fan");
    public static final ResourceLocation VTOL_NOZZLE_DOWN = new ResourceLocation("warium_spare_parts", "vtol_afterburner_down");

    public static final double THICKNESS = 3.0D;
    public static final double OVERHANG = 8.0D;

    public static final int TOP_HEIGHT = 12;
    public static final int CENTER_HEIGHT = 6;
    public static final int BOTTOM_HEIGHT = -1;

    private static final int VARIANTS = WarframeBombBayDoorVariant.values().length;
    private static final VoxelShape[][] CLOSED_SHAPES = new VoxelShape[VARIANTS][4];
    private static final VoxelShape[][][] OPEN_SHAPES = new VoxelShape[VARIANTS][2][4];
    private static final Map<BlockState, VoxelShape> SHAPE_CACHE = new ConcurrentHashMap<>();

    static {
        double top = 16.0D - THICKNESS;
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            int f = facing.get2DDataValue();

            CLOSED_SHAPES[WarframeBombBayDoorVariant.SPLIT.ordinal()][f] = placed(facing, false, 0.0D, top, 0.0D, 16.0D, 16.0D, 16.0D);
            CLOSED_SHAPES[WarframeBombBayDoorVariant.TRAPDOOR.ordinal()][f] = placed(facing, false, 0.0D, top, 0.0D, 16.0D, 16.0D, 16.0D);
            CLOSED_SHAPES[WarframeBombBayDoorVariant.LONG.ordinal()][f] = placed(facing, false, 0.0D, top, -OVERHANG, 16.0D, 16.0D, 16.0D);

            for (int s = 0; s < 2; s++) {
                boolean up = s == 1;
                OPEN_SHAPES[WarframeBombBayDoorVariant.SPLIT.ordinal()][s][f] = Shapes.or(
                        placed(facing, up, -THICKNESS, 8.0D, 0.0D, 0.0D, 16.0D, 16.0D),
                        placed(facing, up, 16.0D, 8.0D, 0.0D, 16.0D + THICKNESS, 16.0D, 16.0D));
                OPEN_SHAPES[WarframeBombBayDoorVariant.TRAPDOOR.ordinal()][s][f] = placed(facing, up, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D, 16.0D + THICKNESS);
                OPEN_SHAPES[WarframeBombBayDoorVariant.LONG.ordinal()][s][f] = placed(facing, up, 0.0D, -OVERHANG, 16.0D, 16.0D, 16.0D, 16.0D + THICKNESS);
            }
        }
    }

    public WarframeBombBayDoorBlock(Properties props) {
        super(props);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(VARIANT, WarframeBombBayDoorVariant.SPLIT)
                .setValue(HALF, WarframeHorizontalSlabPosition.TOP)
                .setValue(OFFSET, WarframeVerticalOffset.UP_4)
                .setValue(SWING_UP, false)
                .setValue(OPEN, false));
    }

    private static VoxelShape placed(Direction facing, boolean up,
                                     double x1, double y1, double z1, double x2, double y2, double z2) {
        double low = up ? 32.0D - y2 : y1;
        double high = up ? 32.0D - y1 : y2;
        return oriented(facing, x1, low, z1, x2, high, z2);
    }

    public int dropPixels(BlockState state) {
        return TOP_HEIGHT - getHeight(state);
    }

    @Override
    public int getPositionIndex(BlockState state) {
        return WarframeShift.index(state.getValue(HALF));
    }

    @Override
    public BlockState setPositionIndex(BlockState state, int index) {
        return state.setValue(HALF, WarframeShift.position(index));
    }

    private static VoxelShape oriented(Direction facing, double x1, double y1, double z1, double x2, double y2, double z2) {
        return switch (facing) {
            case EAST -> box(16.0D - z2, y1, x1, 16.0D - z1, y2, x2);
            case SOUTH -> box(16.0D - x2, y1, 16.0D - z2, 16.0D - x1, y2, 16.0D - z1);
            case WEST -> box(z1, y1, 16.0D - x2, z2, y2, 16.0D - x1);
            default -> box(x1, y1, z1, x2, y2, z2);
        };
    }

    public static boolean isLong(BlockState state) {
        return state.getValue(VARIANT) == WarframeBombBayDoorVariant.LONG;
    }

    public static boolean swingsUp(LevelAccessor level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(SWING_UP_BELOW);
    }

    public static boolean vtolActive(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockPos neighbour = pos.relative(direction);
            if (!level.isLoaded(neighbour)) {
                continue;
            }
            BlockState state = level.getBlockState(neighbour);
            ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
            if (VTOL_NOZZLE_DOWN.equals(id)) {
                return true;
            }
            if (LIFT_FAN.equals(id)) {
                Property<?> engaged = state.getBlock().getStateDefinition().getProperty("engaged");
                if (engaged instanceof BooleanProperty flag && state.getValue(flag)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static List<BlockPos> connectedDoors(Level level, BlockPos pos, BlockState state) {
        List<BlockPos> result = new ArrayList<>();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos adjacent = pos.relative(dir);
            if (!level.isLoaded(adjacent)) {
                continue;
            }
            BlockState adjacentState = level.getBlockState(adjacent);
            if (adjacentState.getBlock() instanceof WarframeBombBayDoorBlock) {
                result.add(adjacent);
                continue;
            }
            BlockPos across = pos.relative(dir, 2);
            if (!level.isLoaded(across)) {
                continue;
            }
            BlockState acrossState = level.getBlockState(across);
            if (!(acrossState.getBlock() instanceof WarframeBombBayDoorBlock)) {
                continue;
            }
            boolean reachesAcross = isLong(state) && state.getValue(FACING) == dir;
            boolean reachedFrom = isLong(acrossState) && acrossState.getValue(FACING) == dir.getOpposite();
            if (reachesAcross || reachedFrom) {
                result.add(across);
            }
        }
        return result;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE_CACHE.computeIfAbsent(state, this::computeShape);
    }

    private VoxelShape computeShape(BlockState state) {
        int variant = state.getValue(VARIANT).ordinal();
        int facing = state.getValue(FACING).get2DDataValue();
        VoxelShape base = state.getValue(OPEN)
                ? OPEN_SHAPES[variant][state.getValue(SWING_UP) ? 1 : 0][facing]
                : CLOSED_SHAPES[variant][facing];
        int drop = dropPixels(state);
        return drop == 0 ? base : base.move(0.0D, -drop / 16.0D, 0.0D);
    }

    @Override
    public int getLayers(BlockState state) {
        return state.getValue(VARIANT).ordinal() + 1;
    }

    @Override
    public BlockState setLayers(BlockState state, int layers) {
        return state.setValue(VARIANT, WarframeBombBayDoorVariant.byIndex(layers - 1));
    }

    @Override
    public int getMaxLayers() {
        return WarframeBombBayDoorVariant.values().length;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WarframeBombBayDoorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null;
        }
        return createTickerHelper(type, ModBlockEntities.WARFRAME_BOMB_BAY_DOOR.get(), WarframeBombBayDoorBlockEntity::serverTick);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, VARIANT, HALF, OFFSET, SWING_UP, OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(SWING_UP, swingsUp(context.getLevel(), context.getClickedPos()));
        return withHeight(state, placementHeight(context));
    }

    private static int placementHeight(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (face == Direction.UP) {
            return BOTTOM_HEIGHT;
        }
        if (face == Direction.DOWN) {
            return TOP_HEIGHT;
        }
        double relY = context.getClickLocation().y - (double) context.getClickedPos().getY();
        if (relY > 2.0D / 3.0D) {
            return TOP_HEIGHT;
        }
        if (relY < 1.0D / 3.0D) {
            return BOTTOM_HEIGHT;
        }
        return CENTER_HEIGHT;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.DOWN) {
            boolean up = neighborState.is(SWING_UP_BELOW);
            if (up != state.getValue(SWING_UP)) {
                state = state.setValue(SWING_UP, up);
            }
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return mimicUse(state, level, pos, player, hand, hit);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        mimicSetPlacedBy(level, pos, state, placer, stack);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        mimicPlayerWillDestroy(level, pos, state, player);
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (state.getBlock() != newState.getBlock()) {
            mimicOnRemove(state, level, pos, newState, moving);
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.warframes.wrench_hint").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.warframes.bomb_bay_door_hint").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (context instanceof EntityCollisionContext entityContext && entityContext.getEntity() instanceof Projectile) {
            return Shapes.empty();
        }
        return getShape(state, level, pos, context);
    }


}