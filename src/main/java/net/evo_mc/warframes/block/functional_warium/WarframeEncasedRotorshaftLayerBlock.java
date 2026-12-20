package net.evo_mc.warframes.block.functional_warium;

import net.evo_mc.warframes.Warframes;
import net.evo_mc.warframes.block.shared.WarframeExtendableBlock;
import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.mcreator.valkyrienwarium.procedures.RotorshaftTickProcedure;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Set;

public class WarframeEncasedRotorshaftLayerBlock extends Block implements WarframeMimicable, WarframeExtendableBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

    public static final int MAX_LAYERS = 5;
    public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 1, MAX_LAYERS);

    private static final int MIN_THICKNESS = 8;
    private static final int THICKNESS_STEP = 2;
    private static final int TICK_INTERVAL = 1;
    private static final String WARIUM_ID = "valkyrien_warium";

    private static final Set<ResourceLocation> EXCLUDED_TEXTURES = Set.of(
            new ResourceLocation(Warframes.MOD_ID, "block/kinetic_input_face"),
            new ResourceLocation(Warframes.MOD_ID, "block/kinetic_output_face"),
            new ResourceLocation(Warframes.MOD_ID, "block/shaft"));

    private static final VoxelShape[][] SHAPES = new VoxelShape[MAX_LAYERS + 1][Direction.Axis.values().length];
    static {
        for (int layers = 1; layers <= MAX_LAYERS; layers++) {
            double half = thickness(layers) / 2.0D;
            double min = 8.0D - half;
            double max = 8.0D + half;
            SHAPES[layers][Direction.Axis.X.ordinal()] = Block.box(min, 0.0D, 0.0D, max, 16.0D, 16.0D);
            SHAPES[layers][Direction.Axis.Y.ordinal()] = Block.box(0.0D, min, 0.0D, 16.0D, max, 16.0D);
            SHAPES[layers][Direction.Axis.Z.ordinal()] = Block.box(0.0D, 0.0D, min, 16.0D, 16.0D, max);
        }
    }

    public WarframeEncasedRotorshaftLayerBlock(BlockBehaviour.Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(AXIS, Direction.Axis.Y)
                .setValue(LAYERS, 1));
    }

    public static int thickness(int layers) {
        return MIN_THICKNESS + (layers - 1) * THICKNESS_STEP;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING, AXIS, LAYERS);
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return SHAPES[pState.getValue(LAYERS)][pState.getValue(AXIS).ordinal()];
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        Direction clickedFace = pContext.getClickedFace();
        Direction.Axis axis;
        if (clickedFace == Direction.UP || clickedFace == Direction.DOWN) {
            Direction.Axis playerAxis = pContext.getHorizontalDirection().getAxis();
            axis = playerAxis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        } else {
            axis = Direction.Axis.Y;
        }
        Direction facing = Direction.NORTH;
        Direction[] lookOrder = pContext.getPlayer() != null
                ? Direction.orderedByNearest(pContext.getPlayer())
                : pContext.getNearestLookingDirections();
        for (Direction looking : lookOrder) {
            if (looking.getAxis() != axis) {
                facing = looking.getOpposite();
                break;
            }
        }
        return this.defaultBlockState().setValue(AXIS, axis).setValue(FACING, facing);
    }

    @Override
    public BlockState rotate(BlockState pState, Rotation pRotation) {
        Direction.Axis axis = pState.getValue(AXIS);
        if (axis != Direction.Axis.Y
                && (pRotation == Rotation.CLOCKWISE_90 || pRotation == Rotation.COUNTERCLOCKWISE_90)) {
            axis = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        }
        return pState.setValue(FACING, pRotation.rotate(pState.getValue(FACING))).setValue(AXIS, axis);
    }

    @Override
    public BlockState mirror(BlockState pState, Mirror pMirror) {
        return pState.setValue(FACING, pMirror.mirror(pState.getValue(FACING)));
    }

    @Override
    public void onPlace(BlockState pState, Level pLevel, BlockPos pPos, BlockState pOldState, boolean pMovedByPiston) {
        super.onPlace(pState, pLevel, pPos, pOldState, pMovedByPiston);
        pLevel.scheduleTick(pPos, this, TICK_INTERVAL);
    }

    @Override
    public void tick(BlockState pState, ServerLevel pLevel, BlockPos pPos, RandomSource pRandom) {
        if (!ModList.get().isLoaded(WARIUM_ID)) {
            return;
        }
        RotorshaftTickProcedure.execute(pLevel, pPos.getX(), pPos.getY(), pPos.getZ(), pState);
        pLevel.scheduleTick(pPos, this, TICK_INTERVAL);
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
    public Set<ResourceLocation> getMimicExcludedTextures(BlockState state) {
        return EXCLUDED_TEXTURES;
    }

    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer,
                                 InteractionHand pHand, BlockHitResult pHit) {
        return mimicUse(pState, pLevel, pPos, pPlayer, pHand, pHit);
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
    public void appendHoverText(ItemStack pStack, @Nullable BlockGetter pLevel, List<Component> pTooltip, TooltipFlag pFlag) {
        super.appendHoverText(pStack, pLevel, pTooltip, pFlag);
        pTooltip.add(Component.translatable("tooltip.warframes.wrench_hint")
                .withStyle(ChatFormatting.GRAY));
    }
}