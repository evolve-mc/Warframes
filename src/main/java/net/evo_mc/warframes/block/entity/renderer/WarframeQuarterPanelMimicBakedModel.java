package net.evo_mc.warframes.block.entity.renderer;

import net.evo_mc.warframes.block.custom.WarframeQuarterPanelBlock;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.IQuadTransformer;

import javax.annotation.Nullable;

public class WarframeQuarterPanelMimicBakedModel extends WarframeMultiMimicBakedModel {

    private static final float EPSILON = 0.001F;

    public WarframeQuarterPanelMimicBakedModel(BakedModel originalModel) {
        super(originalModel);
    }

    @Nullable
    @Override
    protected BlockState getSlotOnlyState(BlockState state, int slot) {
        if (!(state.getBlock() instanceof WarframeQuarterPanelBlock)) {
            return null;
        }
        BlockState slotOnly = state;
        for (int other = 0; other < 4; other++) {
            if (other != slot) {
                slotOnly = slotOnly.setValue(WarframeQuarterPanelBlock.getQuarterProperty(other), false);
            }
        }
        return slotOnly;
    }

    @Override
    protected int getOwningSlot(BlockState state, BakedQuad quad) {
        if (!state.hasProperty(WarframeQuarterPanelBlock.FACING)) {
            return -1;
        }
        Direction facing = state.getValue(WarframeQuarterPanelBlock.FACING);
        int firstSide = getSide(quad, WarframeQuarterPanelBlock.getFirstAxis(facing));
        int secondSide = getSide(quad, WarframeQuarterPanelBlock.getSecondAxis(facing));
        if (firstSide < 0 || secondSide < 0) {
            return -1;
        }
        return firstSide * 2 + secondSide;
    }

    private static int getSide(BakedQuad quad, Direction.Axis axis) {
        int[] vertices = quad.getVertices();
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            int offset = i * IQuadTransformer.STRIDE + IQuadTransformer.POSITION;
            double coordinate = axis.choose(
                    Float.intBitsToFloat(vertices[offset]),
                    Float.intBitsToFloat(vertices[offset + 1]),
                    Float.intBitsToFloat(vertices[offset + 2]));
            min = Math.min(min, coordinate);
            max = Math.max(max, coordinate);
        }

        boolean belowSplit = max <= 0.5D + EPSILON;
        boolean aboveSplit = min >= 0.5D - EPSILON;

        if (belowSplit && aboveSplit) {
            return quad.getDirection().getAxisDirection() == Direction.AxisDirection.POSITIVE ? 0 : 1;
        }
        if (belowSplit) {
            return 0;
        }
        if (aboveSplit) {
            return 1;
        }
        return -1;
    }
}