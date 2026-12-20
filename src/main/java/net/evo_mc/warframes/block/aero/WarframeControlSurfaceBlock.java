package net.evo_mc.warframes.block.aero;

import net.evo_mc.warframes.block.entity.WarframeControlSurfaceBlockEntity;
import net.evo_mc.warframes.block.property.WarframeHorizontalSlabPosition;
import net.evo_mc.warframes.block.property.WarframeVerticalOffset;
import net.evo_mc.warframes.block.shared.WarframeExtendableBlock;
import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.evo_mc.warframes.block.shared.WarframeShift;
import net.evo_mc.warframes.block.shared.WarframeShiftableBlock;
import net.evo_mc.warframes.util.WarframeAerodynamics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import java.util.List;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public class WarframeControlSurfaceBlock extends BaseEntityBlock implements EntityBlock, WarframeMimicable, WarframeExtendableBlock, WarframeShiftableBlock {
    public static final IntegerProperty ANIMATION = IntegerProperty.create("animation", 0, 4);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<WarframeHorizontalSlabPosition> HALF =
            EnumProperty.create("half", WarframeHorizontalSlabPosition.class);

    public static final int MAX_LAYERS = 13;
    public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 1, MAX_LAYERS);
    public static final BooleanProperty ALTERNATE = BooleanProperty.create("alternate");
    public static final int MIN_ALTERNATE_LAYERS = 6;

    private static final String[] MODEL_NAMES = new String[MAX_LAYERS + 1];
    static {
        MODEL_NAMES[1] = "airframe_control_surface_layer1";
        MODEL_NAMES[2] = "airframe_control_surface_layer2";
        MODEL_NAMES[3] = "airframe_control_surface_layer3";
        MODEL_NAMES[4] = "airframe_control_surface_layer4";
        MODEL_NAMES[5] = "airframe_control_surface";
        MODEL_NAMES[6] = "airframe_control_surface_layer6";
        MODEL_NAMES[7] = "airframe_control_surface_layer7";
        MODEL_NAMES[8] = "airframe_control_surface_layer8";
        MODEL_NAMES[9] = "airframe_control_surface_layer9";
        MODEL_NAMES[10] = "airframe_control_surface_layer10";
        MODEL_NAMES[11] = "airframe_control_surface_layer11";
        MODEL_NAMES[12] = "airframe_control_surface_layer12";
        MODEL_NAMES[13] = "airframe_control_surface_layer13";
    }

    public WarframeControlSurfaceBlock(Properties props) {
        super(props.sound(SoundType.ANVIL).strength(1.0F, 0.25F).noOcclusion());
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ANIMATION, 0)
                .setValue(HALF, WarframeHorizontalSlabPosition.CENTER)
                .setValue(LAYERS, 5)
                .setValue(ALTERNATE, false)
                .setValue(OFFSET, WarframeVerticalOffset.NONE));
    }

    public double getLength(BlockState state) {
        return 6.0D + 2.0D * state.getValue(LAYERS);
    }

    public String getModelName(BlockState state) {
        int layers = state.getValue(LAYERS);
        if (state.getValue(ALTERNATE) && layers >= MIN_ALTERNATE_LAYERS) {
            return MODEL_NAMES[layers] + "_alternate";
        }
        return MODEL_NAMES[layers];
    }

    @Override
    public int getLayers(BlockState state) {
        return state.getValue(LAYERS);
    }

    @Override
    public BlockState setLayers(BlockState state, int layers) {
        return state.setValue(LAYERS, layers);
    }

    @Override
    public int getMaxLayers() {
        return MAX_LAYERS;
    }

    @Override
    public int getPositionIndex(BlockState state) {
        return WarframeShift.index(state.getValue(HALF));
    }

    @Override
    public BlockState setPositionIndex(BlockState state, int index) {
        return state.setValue(HALF, WarframeShift.position(index));
    }

    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return WarframeShift.shape(state, getBaseShape(state));
    }

    private VoxelShape getBaseShape(BlockState state) {
        double zMax = 16.0D;
        double zMin = 16.0D - getLength(state);

        double xMin, xMax, zMinF, zMaxF;
        switch (state.getValue(FACING)) {
            case SOUTH -> {
                xMin = 0.0D;
                xMax = 16.0D;
                zMinF = 16.0D - zMax;
                zMaxF = 16.0D - zMin;
            }
            case EAST -> {
                xMin = 16.0D - zMax;
                xMax = 16.0D - zMin;
                zMinF = 0.0D;
                zMaxF = 16.0D;
            }
            case WEST -> {
                xMin = zMin;
                xMax = zMax;
                zMinF = 0.0D;
                zMaxF = 16.0D;
            }
            default -> {
                xMin = 0.0D;
                xMax = 16.0D;
                zMinF = zMin;
                zMaxF = zMax;
            }
        }

        return switch (state.getValue(HALF)) {
            case BOTTOM -> box(xMin, 2.0D, zMinF, xMax, 6.0D, zMaxF);
            case TOP -> box(xMin, 10.0D, zMinF, xMax, 14.0D, zMaxF);
            case CENTER -> box(xMin, 6.0D, zMinF, xMax, 10.0D, zMaxF);
        };
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WarframeControlSurfaceBlockEntity(pos, state);
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ANIMATION, HALF, LAYERS, OFFSET, ALTERNATE);
    }

    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        double clickY = context.getClickLocation().y - context.getClickedPos().getY();

        WarframeHorizontalSlabPosition half;
        if (clickY < 0.3D) {
            half = WarframeHorizontalSlabPosition.BOTTOM;
        } else if (clickY > 0.7D) {
            half = WarframeHorizontalSlabPosition.TOP;
        } else {
            half = WarframeHorizontalSlabPosition.CENTER;
        }

        return this.defaultBlockState().setValue(FACING, facing).setValue(HALF, half);
    }

    public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    public BlockState mirror(BlockState state, Mirror mirrorIn) {
        return state.rotate(mirrorIn.getRotation(state.getValue(FACING)));
    }

    public void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, world, pos, oldState, moving);
        world.scheduleTick(pos, this, 1);
    }

    public void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        super.tick(state, world, pos, random);
        if (net.minecraftforge.fml.ModList.get().isLoaded("valkyrien_warium")) {
            WarframeAerodynamics.controlSurfaceTick(world, pos, state);
        }
        world.scheduleTick(pos, this, 1);
    }

    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        InteractionResult mimic = mimicUse(state, world, pos, player, hand, hit);
        if (mimic != InteractionResult.PASS) {
            return mimic;
        }
        if (hand != InteractionHand.MAIN_HAND || !player.getItemInHand(hand).isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!world.isClientSide()) {
            world.setBlock(pos, state.cycle(ALTERNATE), Block.UPDATE_ALL);
            world.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, state.getValue(ALTERNATE) ? 0.8F : 1.1F);
        }
        return InteractionResult.sidedSuccess(world.isClientSide());
    }

    public void setPlacedBy(Level world, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        mimicSetPlacedBy(world, pos, state, placer, stack);
    }

    public void playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        mimicPlayerWillDestroy(world, pos, state, player);
        super.playerWillDestroy(world, pos, state, player);
    }

    public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean moving) {
        if (state.getBlock() != newState.getBlock()) {
            mimicOnRemove(state, world, pos, newState, moving);
        }
        super.onRemove(state, world, pos, newState, moving);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.warframes.wrench_hint")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.warframes.size_physics")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.warframes.alternate_style_hint")
                .withStyle(ChatFormatting.GRAY));
    }

}