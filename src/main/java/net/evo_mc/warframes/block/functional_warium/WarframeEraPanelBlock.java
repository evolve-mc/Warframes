package net.evo_mc.warframes.block.functional_warium;

import net.evo_mc.warframes.Warframes;
import net.evo_mc.warframes.block.shared.WarframeEraBlock;
import net.evo_mc.warframes.block.shared.WarframeWrenchRemovable;
import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.evo_mc.warframes.registry.ModBlocks;
import net.minecraft.sounds.SoundSource;
import java.util.ArrayList;

public class WarframeEraPanelBlock extends Block implements WarframeMimicable, WarframeWrenchRemovable, WarframeEraBlock {
    public static final int MAX_LAYERS = 7;
    public static final int MAX_TILES = 4;
    public static final double PLATING_MASS = 700.0D;

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final IntegerProperty LAYERS = IntegerProperty.create("layers", 1, MAX_LAYERS);
    public static final IntegerProperty TILES = IntegerProperty.create("tiles", 1, MAX_TILES);

    private static final Set<ResourceLocation> EXCLUDED_TEXTURES = Set.of(
            new ResourceLocation(Warframes.MOD_ID, "block/era_tile_details"));

    private final Map<BlockState, VoxelShape> shapesCache;

    public WarframeEraPanelBlock(BlockBehaviour.Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LAYERS, 1)
                .setValue(TILES, MAX_TILES));
        this.shapesCache = this.getShapeForEachState(WarframeEraPanelBlock::calculateShape);
    }

    private static VoxelShape calculateShape(BlockState state) {
        double depth = state.getValue(LAYERS) * 2.0D + WarframeEraTilesBlock.TILE_DEPTH;
        return WarframeEraTilesBlock.faceBox(state.getValue(FACING), 0.0D, 16.0D, 0.0D, 16.0D, 0.0D, depth);
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return this.shapesCache.get(pState);
    }

    @Override
    public boolean useShapeForLightOcclusion(BlockState pState) {
        return true;
    }


    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext pContext) {
        return this.defaultBlockState().setValue(FACING, pContext.getClickedFace());
    }

    @Nullable
    @Override
    public BlockState removePiece(BlockState state, BlockHitResult hitResult) {
        int layers = state.getValue(LAYERS);
        BlockState result;
        if (layers > 1) {
            result = state.setValue(LAYERS, layers - 1);
        } else {
            result = Blocks.AIR.defaultBlockState();
        }
        return result;
    }

    @Override
    public BlockState afterEraHit(BlockState state) {
        int tiles = state.getValue(TILES);
        BlockState result;
        if (tiles > 1) {
            result = state.setValue(TILES, tiles - 1);
        } else {
            result = Blocks.AIR.defaultBlockState();
        }
        return result;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING, LAYERS, TILES);
    }

    @Override
    public Set<ResourceLocation> getMimicExcludedTextures(BlockState state) {
        return EXCLUDED_TEXTURES;
    }

    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer,
                                 InteractionHand pHand, BlockHitResult pHitResult) {
        ItemStack held = pPlayer.getItemInHand(pHand);
        BlockState upgraded = null;
        if (held.is(ModBlocks.HEAVYFRAME_LAYER.get().asItem()) && pState.getValue(LAYERS) < MAX_LAYERS) {
            upgraded = pState.setValue(LAYERS, pState.getValue(LAYERS) + 1);
        } else if (held.is(ModBlocks.HEAVYFRAME_ERA_TILES.get().asItem()) && pState.getValue(TILES) < MAX_TILES) {
            upgraded = pState.setValue(TILES, pState.getValue(TILES) + 1);
        }
        if (upgraded == null) {
            return mimicUse(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
        }
        if (!pLevel.isClientSide()) {
            pLevel.setBlock(pPos, upgraded, Block.UPDATE_ALL);
            if (!pPlayer.getAbilities().instabuild) {
                held.shrink(1);
            }
            pLevel.playSound(null, pPos, pState.getSoundType(pLevel, pPos, pPlayer).getPlaceSound(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.sidedSuccess(pLevel.isClientSide());
    }

    @Override
    public List<ItemStack> getRemovedPieceItems(BlockState state, BlockState reduced) {
        List<ItemStack> items = new ArrayList<>();
        if (!reduced.isAir()) {
            items.add(new ItemStack(ModBlocks.HEAVYFRAME_LAYER.get()));
        } else if (state.getValue(TILES) == MAX_TILES) {
            items.add(new ItemStack(this));
        } else {
            items.add(new ItemStack(ModBlocks.HEAVYFRAME_LAYER.get()));
            items.add(new ItemStack(ModBlocks.HEAVYFRAME_ERA_TILES.get(), state.getValue(TILES)));
        }
        return items;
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
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.warframes.layer")
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public double getEraMass(BlockState state) {
        return PLATING_MASS + state.getValue(TILES) * TILE_MASS;
    }
}