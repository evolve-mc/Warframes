package net.evo_mc.warframes.block.entity.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.evo_mc.warframes.block.custom.WarframeBombBayDoorBlock;
import net.evo_mc.warframes.block.entity.WarframeBombBayDoorBlockEntity;
import net.evo_mc.warframes.block.entity.WarframeBombBayDoorModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class WarframeBombBayDoorRenderer extends GeoBlockRenderer<WarframeBombBayDoorBlockEntity> {
    public WarframeBombBayDoorRenderer(BlockEntityRendererProvider.Context context) {
        super(new WarframeBombBayDoorModel());
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public void preRender(PoseStack poseStack, WarframeBombBayDoorBlockEntity animatable, BakedGeoModel model, MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        BlockState state = animatable.getBlockState();
        if (state.getBlock() instanceof WarframeBombBayDoorBlock door) {
            int drop = door.dropPixels(state);
            if (drop != 0) {
                poseStack.translate(0.0D, -drop / 16.0D, 0.0D);
            }
        }
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
    }
}