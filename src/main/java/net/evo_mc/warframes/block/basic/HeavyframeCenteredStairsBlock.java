package net.evo_mc.warframes.block.basic;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public class HeavyframeCenteredStairsBlock extends WarframeCenteredStairsBlock {
    public HeavyframeCenteredStairsBlock(Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.defaultBlockState().setValue(HeavyframeBlock.DAMAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder);
        pBuilder.add(HeavyframeBlock.DAMAGE);
    }
}