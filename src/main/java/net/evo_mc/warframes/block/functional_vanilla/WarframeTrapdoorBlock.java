package net.evo_mc.warframes.block.functional_vanilla;

import net.evo_mc.warframes.block.shared.WarframeInsetShiftableBlock;
import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.evo_mc.warframes.block.shared.WarframeShift;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class WarframeTrapdoorBlock extends TrapDoorBlock implements WarframeMimicable, WarframeInsetShiftableBlock {

    public WarframeTrapdoorBlock(BlockSetType pType, Properties pProperties) {
        super(pProperties, pType);
        this.registerDefaultState(this.defaultBlockState().setValue(SHIFT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder);
        pBuilder.add(SHIFT);
    }

    @Override
    public int getShiftPixels(BlockState pState) {
        int pixels = pState.getValue(SHIFT);
        if (pState.getValue(HALF) == Half.TOP) {
            pixels = -pixels;
        }
        return pixels;
    }

    @Override
    public int getHeight(BlockState pState) {
        int height = pState.getValue(SHIFT);
        if (pState.getValue(HALF) == Half.TOP) {
            height = MAX_SHIFT - height;
        }
        return height;
    }

    @Override
    public BlockState withHeight(BlockState pState, int pHeight) {
        int shift = pHeight;
        if (pState.getValue(HALF) == Half.TOP) {
            shift = MAX_SHIFT - pHeight;
        }
        return pState.setValue(SHIFT, shift);
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return WarframeShift.shape(pState, super.getShape(pState, pLevel, pPos, pContext));
    }

    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer,
                                 InteractionHand pHand, BlockHitResult pHitResult) {
        InteractionResult mimicResult = mimicUse(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
        if (mimicResult != InteractionResult.PASS) {
            return mimicResult;
        }
        return super.use(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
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
}
