package net.evo_mc.warframes.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.evo_mc.warframes.block.functional_warium.WarframeBombBayDoorBlock;
import net.evo_mc.warframes.block.entity.WarframeBombBayDoorBlockEntity;
import net.evo_mc.warframes.client.model.WarframeBombBayDoorModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class WarframeBombBayDoorRenderer extends GeoBlockRenderer<WarframeBombBayDoorBlockEntity> {
    public WarframeBombBayDoorRenderer(BlockEntityRendererProvider.Context context) {
        super(new WarframeBombBayDoorModel());
    }

    @Override
    protected void rotateBlock(Direction facing, PoseStack poseStack) {
        super.rotateBlock(facing, poseStack);
        WarframeBombBayDoorBlockEntity door = getAnimatable();
        if (door == null) {
            return;
        }
        BlockState state = door.getBlockState();
        if (state.getBlock() instanceof WarframeBombBayDoorBlock block) {
            poseStack.translate(0.0D, -block.dropPixels(state) / 16.0D, 0.0D);
        }
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}