package net.evo_mc.warframes.block.shared;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.List;

public interface WarframeWrenchRemovable {

    @Nullable
    default BlockState removePiece(BlockState state, BlockHitResult hitResult) {
        if (!state.hasProperty(BlockStateProperties.LAYERS)) {
            return null;
        }
        int layers = state.getValue(BlockStateProperties.LAYERS);
        return layers > 1 ? state.setValue(BlockStateProperties.LAYERS, layers - 1) : Blocks.AIR.defaultBlockState();
    }

    default List<ItemStack> getRemovedPieceItems(BlockState state, BlockState reduced) {
        return List.of(new ItemStack(state.getBlock()));
    }

}