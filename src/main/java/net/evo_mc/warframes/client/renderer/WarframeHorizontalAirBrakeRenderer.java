package net.evo_mc.warframes.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.evo_mc.warframes.block.aero.WarframeHorizontalAirBrakeBlock;
import net.evo_mc.warframes.block.entity.WarframeHorizontalAirBrakeBlockEntity;
import net.evo_mc.warframes.block.property.WarframeHorizontalSlabPosition;
import net.evo_mc.warframes.block.shared.WarframeShift;
import net.evo_mc.warframes.client.model.WarframeHorizontalAirBrakeModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

public class WarframeHorizontalAirBrakeRenderer extends GeoBlockRenderer<WarframeHorizontalAirBrakeBlockEntity> {
    public WarframeHorizontalAirBrakeRenderer(BlockEntityRendererProvider.Context context) {
        super(new WarframeHorizontalAirBrakeModel());
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public void preRender(PoseStack poseStack, WarframeHorizontalAirBrakeBlockEntity animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick,
                          int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {

        BlockState state = animatable.getBlockState();
        WarframeHorizontalSlabPosition half = state.getValue(WarframeHorizontalAirBrakeBlock.HALF);

        double yOffset = switch (half) {
            case BOTTOM -> -4.0 / 16.0;
            case TOP -> 4.0 / 16.0;
            case CENTER -> 0.0;
        };
        double shift = WarframeShift.pixels(state) / 16.0;
        poseStack.translate(0, yOffset + shift, 0);

        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick,
                packedLight, packedOverlay, red, green, blue, alpha);
    }
}
