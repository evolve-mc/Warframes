package net.evo_mc.warframes.block.layer;

import net.evo_mc.warframes.block.property.WarframeEdgePosition;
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
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class WarframeInnerEdgeLayerBlock extends WarframeWrenchRemovableBlock {
    public static final EnumProperty<WarframeEdgePosition> POSITION = EnumProperty.create("position", WarframeEdgePosition.class);
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;

    public WarframeInnerEdgeLayerBlock(BlockBehaviour.Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.defaultBlockState()
                .setValue(POSITION, WarframeEdgePosition.NORTH)
                .setValue(HALF, Half.BOTTOM));
    }

    @Override
    protected VoxelShape calculateShape(BlockState state) {
        double thickness = state.getValue(LAYERS) * 2.0D;
        WarframeEdgePosition position = state.getValue(POSITION);
        VoxelShape shape;
        if (position.isCorner()) {
            Direction northSouth;
            if (position == WarframeEdgePosition.NORTHEAST || position == WarframeEdgePosition.NORTHWEST) {
                northSouth = Direction.NORTH;
            } else {
                northSouth = Direction.SOUTH;
            }
            Direction eastWest;
            if (position == WarframeEdgePosition.NORTHEAST || position == WarframeEdgePosition.SOUTHEAST) {
                eastWest = Direction.EAST;
            } else {
                eastWest = Direction.WEST;
            }
            shape = Shapes.or(wallBox(northSouth, thickness), wallBox(eastWest, thickness));
        } else {
            shape = Shapes.or(floorBox(state.getValue(HALF), thickness), wallBox(edgeDirection(position), thickness));
        }
        return shape;
    }

    private static VoxelShape floorBox(Half half, double thickness) {
        VoxelShape box;
        if (half == Half.TOP) {
            box = Block.box(0.0D, 16.0D - thickness, 0.0D, 16.0D, 16.0D, 16.0D);
        } else {
            box = Block.box(0.0D, 0.0D, 0.0D, 16.0D, thickness, 16.0D);
        }
        return box;
    }

    private static VoxelShape wallBox(Direction side, double thickness) {
        VoxelShape box;
        if (side == Direction.NORTH) {
            box = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, thickness);
        } else if (side == Direction.SOUTH) {
            box = Block.box(0.0D, 0.0D, 16.0D - thickness, 16.0D, 16.0D, 16.0D);
        } else if (side == Direction.WEST) {
            box = Block.box(0.0D, 0.0D, 0.0D, thickness, 16.0D, 16.0D);
        } else {
            box = Block.box(16.0D - thickness, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);
        }
        return box;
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

    private static WarframeEdgePosition edgeFromFacing(Direction facing) {
        WarframeEdgePosition position;
        if (facing == Direction.SOUTH) {
            position = WarframeEdgePosition.SOUTH;
        } else if (facing == Direction.EAST) {
            position = WarframeEdgePosition.EAST;
        } else if (facing == Direction.WEST) {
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
    protected BlockState getPlacementOrientation(BlockPlaceContext pContext, BlockState base) {
        Direction face = pContext.getClickedFace();
        BlockPos pos = pContext.getClickedPos();
        Vec3 hit = pContext.getClickLocation();
        double relX = hit.x - pos.getX();
        double relY = hit.y - pos.getY();
        double relZ = hit.z - pos.getZ();

        WarframeEdgePosition position = edgeFromFacing(pContext.getHorizontalDirection());
        Half half = Half.BOTTOM;

        if (face == Direction.DOWN) {
            half = Half.TOP;
        } else if (face != Direction.UP) {
            double across;
            if (face.getAxis() == Direction.Axis.Z) {
                across = relX - 0.5D;
            } else {
                across = relZ - 0.5D;
            }
            double height = relY - 0.5D;
            if (Math.abs(height) >= Math.abs(across)) {
                if (height > 0.0D) {
                    half = Half.TOP;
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

        return base.setValue(POSITION, position).setValue(HALF, half);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder);
        pBuilder.add(POSITION, HALF);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.warframes.layer")
                .withStyle(ChatFormatting.GRAY));
    }
}