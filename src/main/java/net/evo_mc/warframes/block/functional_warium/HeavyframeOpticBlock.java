package net.evo_mc.warframes.block.functional_warium;

import net.evo_mc.warframes.block.basic.HeavyframeBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

public class HeavyframeOpticBlock extends WarframeOpticBlock {
    public HeavyframeOpticBlock(Properties pProperties) {
        super(pProperties);
        this.registerDefaultState(this.defaultBlockState().setValue(HeavyframeBlock.DAMAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder);
        pBuilder.add(HeavyframeBlock.DAMAGE);
    }
}