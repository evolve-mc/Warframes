package net.evo_mc.warframes.block.layer;

import net.evo_mc.warframes.block.property.WarframeCompassPosition;
import net.evo_mc.warframes.block.property.WarframeHorizontalSlabPosition;
import net.evo_mc.warframes.block.shared.WarframeWrenchRemovableBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class WarframeHalfStripLayerBlock extends WarframeWrenchRemovableBlock {
    public static final EnumProperty<WarframeHorizontalSlabPosition> HALF =
            EnumProperty.create("half", WarframeHorizontalSlabPosition.class);
    public static final EnumProperty<WarframeCompassPosition> POSITION =
            EnumProperty.create("position", WarframeCompassPosition.class);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

    private static final double ONE_THIRD = 1.0D / 3.0D;
    private static final double TWO_THIRDS = 2.0D / 3.0D;

    public WarframeHalfStripLayerBlock(BlockBehaviour.Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.defaultBlockState()
                .setValue(HALF, WarframeHorizontalSlabPosition.BOTTOM)
                .setValue(POSITION, WarframeCompassPosition.CENTER)
                .setValue(AXIS, Direction.Axis.Y));
    }

    private static int xSide(WarframeCompassPosition position) {
        int side;
        if (position == WarframeCompassPosition.EAST || position == WarframeCompassPosition.NORTHEAST
                || position == WarframeCompassPosition.SOUTHEAST) {
            side = 1;
        } else if (position == WarframeCompassPosition.WEST || position == WarframeCompassPosition.NORTHWEST
                || position == WarframeCompassPosition.SOUTHWEST) {
            side = -1;
        } else {
            side = 0;
        }
        return side;
    }

    private static int zSide(WarframeCompassPosition position) {
        int side;
        if (position == WarframeCompassPosition.SOUTH || position == WarframeCompassPosition.SOUTHEAST
                || position == WarframeCompassPosition.SOUTHWEST) {
            side = 1;
        } else if (position == WarframeCompassPosition.NORTH || position == WarframeCompassPosition.NORTHEAST
                || position == WarframeCompassPosition.NORTHWEST) {
            side = -1;
        } else {
            side = 0;
        }
        return side;
    }

    private static int ySide(WarframeHorizontalSlabPosition half) {
        int side;
        if (half == WarframeHorizontalSlabPosition.TOP) {
            side = 1;
        } else if (half == WarframeHorizontalSlabPosition.BOTTOM) {
            side = -1;
        } else {
            side = 0;
        }
        return side;
    }

    @Override
    protected VoxelShape calculateShape(BlockState state) {
        double size = state.getValue(LAYERS) * 2.0D;
        int[] sides = {xSide(state.getValue(POSITION)), ySide(state.getValue(HALF)), zSide(state.getValue(POSITION))};
        int axisIndex = state.getValue(AXIS).ordinal();
        double[] min = {0.0D, 0.0D, 0.0D};
        double[] max = {16.0D, 16.0D, 16.0D};
        for (int i = 0; i < 3; i++) {
            if (i == axisIndex) {
                if (sides[i] > 0) {
                    min[i] = 8.0D;
                } else {
                    max[i] = 8.0D;
                }
            } else if (sides[i] > 0) {
                min[i] = 16.0D - size;
            } else if (sides[i] < 0) {
                max[i] = size;
            } else {
                min[i] = 8.0D - size / 2.0D;
                max[i] = 8.0D + size / 2.0D;
            }
        }
        return Block.box(min[0], min[1], min[2], max[0], max[1], max[2]);
    }

    @Override
    protected BlockState getPlacementOrientation(BlockPlaceContext pContext, BlockState base) {
        BlockPos blockpos = pContext.getClickedPos();
        Direction clickedFace = pContext.getClickedFace();
        Vec3 hit = pContext.getClickLocation();
        double relX = hit.x - (double) blockpos.getX();
        double relY = hit.y - (double) blockpos.getY();
        double relZ = hit.z - (double) blockpos.getZ();

        WarframeHorizontalSlabPosition half;
        WarframeCompassPosition position;

        if (clickedFace == Direction.UP || clickedFace == Direction.DOWN) {
            if (clickedFace == Direction.DOWN) {
                half = WarframeHorizontalSlabPosition.TOP;
            } else {
                half = WarframeHorizontalSlabPosition.BOTTOM;
            }
            boolean eastEdge = relX > TWO_THIRDS;
            boolean westEdge = relX < ONE_THIRD;
            boolean southEdge = relZ > TWO_THIRDS;
            boolean northEdge = relZ < ONE_THIRD;

            if (eastEdge && southEdge) {
                position = WarframeCompassPosition.SOUTHEAST;
            } else if (eastEdge && northEdge) {
                position = WarframeCompassPosition.NORTHEAST;
            } else if (westEdge && southEdge) {
                position = WarframeCompassPosition.SOUTHWEST;
            } else if (westEdge && northEdge) {
                position = WarframeCompassPosition.NORTHWEST;
            } else if (northEdge) {
                position = WarframeCompassPosition.NORTH;
            } else if (southEdge) {
                position = WarframeCompassPosition.SOUTH;
            } else if (eastEdge) {
                position = WarframeCompassPosition.EAST;
            } else if (westEdge) {
                position = WarframeCompassPosition.WEST;
            } else {
                position = WarframeCompassPosition.CENTER;
            }
        } else {
            if (relY > TWO_THIRDS) {
                half = WarframeHorizontalSlabPosition.TOP;
            } else if (relY < ONE_THIRD) {
                half = WarframeHorizontalSlabPosition.BOTTOM;
            } else {
                half = WarframeHorizontalSlabPosition.CENTER;
            }

            if (clickedFace == Direction.SOUTH) {
                if (relX > TWO_THIRDS) {
                    position = WarframeCompassPosition.NORTHEAST;
                } else if (relX < ONE_THIRD) {
                    position = WarframeCompassPosition.NORTHWEST;
                } else {
                    position = WarframeCompassPosition.NORTH;
                }
            } else if (clickedFace == Direction.NORTH) {
                if (relX < ONE_THIRD) {
                    position = WarframeCompassPosition.SOUTHWEST;
                } else if (relX > TWO_THIRDS) {
                    position = WarframeCompassPosition.SOUTHEAST;
                } else {
                    position = WarframeCompassPosition.SOUTH;
                }
            } else if (clickedFace == Direction.EAST) {
                if (relZ < ONE_THIRD) {
                    position = WarframeCompassPosition.NORTHWEST;
                } else if (relZ > TWO_THIRDS) {
                    position = WarframeCompassPosition.SOUTHWEST;
                } else {
                    position = WarframeCompassPosition.WEST;
                }
            } else {
                if (relZ > TWO_THIRDS) {
                    position = WarframeCompassPosition.SOUTHEAST;
                } else if (relZ < ONE_THIRD) {
                    position = WarframeCompassPosition.NORTHEAST;
                } else {
                    position = WarframeCompassPosition.EAST;
                }
            }
        }

        return base
                .setValue(HALF, half)
                .setValue(POSITION, position)
                .setValue(AXIS, clickedFace.getAxis());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder);
        pBuilder.add(HALF, POSITION, AXIS);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.warframes.layer")
                .withStyle(ChatFormatting.GRAY));
    }
}