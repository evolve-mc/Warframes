package net.evo_mc.warframes.block.shared;

import net.minecraft.world.level.block.state.BlockState;

public interface WarframeEraBlock {

    double TILE_MASS = 25.0D;

    BlockState afterEraHit(BlockState state);

    double getEraMass(BlockState state);
}