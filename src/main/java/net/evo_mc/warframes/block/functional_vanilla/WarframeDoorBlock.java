package net.evo_mc.warframes.block.functional_vanilla;

import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.evo_mc.warframes.block.entity.WarframeMimicBlockEntity;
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
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;


import javax.annotation.Nullable;
import java.util.List;

public class WarframeDoorBlock extends DoorBlock implements WarframeMimicable {
    public static final BooleanProperty SEAMED = BooleanProperty.create("seamed");
    public static final BooleanProperty CENTERED = BooleanProperty.create("centered");

    private static final double DOOR_THICKNESS = 4.0D;
    private static final double CENTER_MIN = 8.0D - DOOR_THICKNESS / 2.0D;
    private static final VoxelShape[] CENTERED_SHAPES = new VoxelShape[16];
    static {
        for (int rotation = 0; rotation < 4; rotation++) {
            VoxelShape closed = rotated(rotation, CENTER_MIN, 0.0D, CENTER_MIN + DOOR_THICKNESS, 16.0D);
            CENTERED_SHAPES[shapeIndex(rotation, false, false)] = closed;
            CENTERED_SHAPES[shapeIndex(rotation, false, true)] = closed;
            CENTERED_SHAPES[shapeIndex(rotation, true, false)] = rotated(rotation, CENTER_MIN, 0.0D, 16.0D, DOOR_THICKNESS);
            CENTERED_SHAPES[shapeIndex(rotation, true, true)] = rotated(rotation, CENTER_MIN, 16.0D - DOOR_THICKNESS, 16.0D, 16.0D);
        }
    }

    private static int shapeIndex(int rotation, boolean open, boolean rightHinge) {
        return rotation * 4 + (open ? 2 : 0) + (rightHinge ? 1 : 0);
    }

    private static VoxelShape rotated(int rotation, double x0, double z0, double x1, double z1) {
        for (int i = 0; i < rotation; i++) {
            double nx0 = 16.0D - z1;
            double nx1 = 16.0D - z0;
            z0 = x0;
            z1 = x1;
            x0 = nx0;
            x1 = nx1;
        }
        return Block.box(x0, 0.0D, z0, x1, 16.0D, z1);
    }

    private static int rotationOf(Direction facing) {
        return switch (facing) {
            case SOUTH -> 1;
            case WEST -> 2;
            case NORTH -> 3;
            default -> 0;
        };
    }

    public WarframeDoorBlock(BlockSetType pType, Properties pProperties) {
        super(pProperties, pType);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(SEAMED, Boolean.valueOf(true))
                .setValue(CENTERED, Boolean.valueOf(false)));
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
        pBuilder.add(SEAMED, CENTERED);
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
        if (!pState.getValue(CENTERED)) {
            return super.getShape(pState, pLevel, pPos, pContext);
        }
        return CENTERED_SHAPES[shapeIndex(rotationOf(pState.getValue(FACING)), pState.getValue(OPEN),
                pState.getValue(HINGE) == DoorHingeSide.RIGHT)];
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