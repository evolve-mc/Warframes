package net.evo_mc.warframes.block.entity;

import net.evo_mc.warframes.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class WarframeQuarterPanelBlockEntity extends WarframeMultiMimicBlockEntity {

    private static final String[] QUARTER_KEYS = {"negative_negative", "negative_positive", "positive_negative", "positive_positive"};

    public WarframeQuarterPanelBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(ModBlockEntities.WARFRAME_QUARTER_PANEL_BLOCK_ENTITY.get(), pPos, pBlockState, 4);
    }

    @Override
    protected String getSlotKey(int slot) {
        return QUARTER_KEYS[slot];
    }
}