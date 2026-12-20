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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class WarframeAdjustableEncasedRotorshaftBlock extends Block implements WarframeMimicable, WarframeExtendableBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public static final int MAX_SIZE = 9;
    public static final int FULL_SIZE = 5;
    public static final IntegerProperty SIZE = IntegerProperty.create("size", 1, MAX_SIZE);

    private static final double SIZE_STEP = 2.0D;
    private static final int TICK_INTERVAL = 1;
    private static final String WARIUM_ID = "valkyrien_warium";

    private static final Set<ResourceLocation> EXCLUDED_TEXTURES = Set.of(
            new ResourceLocation(Warframes.MOD_ID, "block/kinetic_input_face"),
            new ResourceLocation(Warframes.MOD_ID, "block/kinetic_output_face"),
            new ResourceLocation(Warframes.MOD_ID, "block/shaft"));

    private final Map<BlockState, VoxelShape> shapesCache;

    public WarframeAdjustableEncasedRotorshaftBlock(BlockBehaviour.Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(SIZE, FULL_SIZE));
        this.shapesCache = this.getShapeForEachState(WarframeAdjustableEncasedRotorshaftBlock::calculateShape);
    }

    private static VoxelShape calculateShape(BlockState state) {
        Direction facing = state.getValue(FACING);
        int size = state.getValue(SIZE);
        double width = 16.0D;
        double height = 16.0D;
        if (size > FULL_SIZE) {
            width = 16.0D - (size - FULL_SIZE) * SIZE_STEP;
        } else if (size < FULL_SIZE) {
            height = 16.0D - (FULL_SIZE - size) * SIZE_STEP;
        }
        Direction.Axis widthAxis;
        Direction.Axis heightAxis;
        if (facing.getAxis() == Direction.Axis.Y) {
            widthAxis = Direction.Axis.X;
            heightAxis = Direction.Axis.Z;
        } else {
            widthAxis = facing.getClockWise().getAxis();
            heightAxis = Direction.Axis.Y;
        }
        double[] min = {0.0D, 0.0D, 0.0D};
        double[] max = {16.0D, 16.0D, 16.0D};
        min[widthAxis.ordinal()] = (16.0D - width) / 2.0D;
        max[widthAxis.ordinal()] = 16.0D - min[widthAxis.ordinal()];
        min[heightAxis.ordinal()] = (16.0D - height) / 2.0D;
        max[heightAxis.ordinal()] = 16.0D - min[heightAxis.ordinal()];
        return Block.box(min[0], min[1], min[2], max[0], max[1], max[2]);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING, SIZE);
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return this.shapesCache.get(pState);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        return this.defaultBlockState().setValue(FACING, pContext.getClickedFace());
    }

    @Override
    public BlockState rotate(BlockState pState, Rotation pRotation) {
        return pState.setValue(FACING, pRotation.rotate(pState.getValue(FACING)));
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
        return state.getValue(SIZE);
    }

    @Override
    public BlockState setLayers(BlockState state, int layers) {
        return state.setValue(SIZE, layers);
    }

    @Override
    public int getMaxLayers() {
        return MAX_SIZE;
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