package net.evo_mc.warframes.block.basic;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

import java.util.function.Supplier;

public class HeavyframeStairsBlock extends WarframeStairsBlock {
    public HeavyframeStairsBlock(Supplier<BlockState> pBaseState, Properties pProperties) {
        super(pBaseState, pProperties);
        this.registerDefaultState(this.defaultBlockState().setValue(HeavyframeBlock.DAMAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder);
        pBuilder.add(HeavyframeBlock.DAMAGE);
    }
}