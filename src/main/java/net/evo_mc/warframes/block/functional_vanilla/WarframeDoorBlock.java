package net.evo_mc.warframes.block.functional_vanilla;

import net.evo_mc.warframes.block.shared.WarframeInsetShiftableBlock;
import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.evo_mc.warframes.block.shared.WarframeShift;
import net.evo_mc.warframes.block.entity.WarframeMimicBlockEntity;
import net.evo_mc.warframes.block.property.WarframeDoorShiftProperty;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;

public class WarframeDoorBlock extends DoorBlock implements WarframeMimicable, WarframeInsetShiftableBlock {
    public static final BooleanProperty SEAMED = BooleanProperty.create("seamed");
    public static final IntegerProperty DOOR_SHIFT = new WarframeDoorShiftProperty(MAX_SHIFT);

    public WarframeDoorBlock(BlockSetType pType, Properties pProperties) {
        super(pProperties, pType);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(SEAMED, Boolean.valueOf(true))
                .setValue(DOOR_SHIFT, 0));
    }

    @Override
    public IntegerProperty getShiftProperty() {
        return DOOR_SHIFT;
    }

    @Override
    public Direction getShiftDirection(BlockState pState) {
        return pState.getValue(FACING);
    }

    @Override
    public BlockState updateShape(BlockState pState, Direction pFacing, BlockState pFacingState,
                                  LevelAccessor pLevel, BlockPos pCurrentPos, BlockPos pFacingPos) {
        BlockState updated = super.updateShape(pState, pFacing, pFacingState, pLevel, pCurrentPos, pFacingPos);
        Direction otherHalf = pState.getValue(HALF) == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN;
        if (pFacing == otherHalf && updated.is(this) && pFacingState.is(this)) {
            updated = updated.setValue(DOOR_SHIFT, pFacingState.getValue(DOOR_SHIFT));
        }
        return updated;
    }

    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer,
                                 InteractionHand pHand, BlockHitResult pHitResult) {
        if (pPlayer.isShiftKeyDown()) {
            if (!pLevel.isClientSide) {
                pLevel.setBlock(pPos, pState.setValue(SEAMED, !pState.getValue(SEAMED)), 3);
            }
            return InteractionResult.sidedSuccess(pLevel.isClientSide);
        }

        InteractionResult mimicResult = mimicUse(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
        if (mimicResult != InteractionResult.PASS) {
            return mimicResult;
        }
        return super.use(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
    }

    @Override
    public void playerWillDestroy(Level pLevel, BlockPos pPos, BlockState pState, Player pPlayer) {
        mimicPlayerWillDestroy(pLevel, pPos, pState, pPlayer);

        BlockPos otherHalfPos = pState.getValue(HALF) == DoubleBlockHalf.LOWER ? pPos.above() : pPos.below();
        BlockState otherHalfState = pLevel.getBlockState(otherHalfPos);
        if (otherHalfState.is(this)) {
            if (pLevel.getBlockEntity(otherHalfPos) instanceof WarframeMimicBlockEntity otherMimic) {
                if (pPlayer.getAbilities().instabuild) {
                    otherMimic.suppressDrops();
                } else {
                    otherMimic.drops();
                    otherMimic.suppressDrops();
                }
            }
        }

        super.playerWillDestroy(pLevel, pPos, pState, pPlayer);
    }

    @Override
    public void onRemove(BlockState pState, Level pLevel, BlockPos pPos,
                         BlockState pNewState, boolean pMovedByPiston) {
        mimicOnRemove(pState, pLevel, pPos, pNewState, pMovedByPiston);
        super.onRemove(pState, pLevel, pPos, pNewState, pMovedByPiston);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder);
        pBuilder.add(SEAMED, DOOR_SHIFT);
    }

    @Override
    public boolean canSurvive(BlockState pState, LevelReader pLevel, BlockPos pPos) {
        if (pState.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockState belowState = pLevel.getBlockState(pPos.below());
            return belowState.is(this);
        }
        return true;
    }

    @Override
    public RenderShape getRenderShape(BlockState pState) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        return WarframeShift.shape(pState, super.getShape(pState, pLevel, pPos, pContext));
    }

    @Override
    public void setPlacedBy(Level pLevel, BlockPos pPos, BlockState pState, @Nullable LivingEntity pPlacer, ItemStack pStack) {
        super.setPlacedBy(pLevel, pPos, pState, pPlacer, pStack);
        mimicSetPlacedBy(pLevel, pPos, pState, pPlacer, pStack);
    }
    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.warframes.seamless_texture").withStyle(ChatFormatting.GRAY));
    }
}
