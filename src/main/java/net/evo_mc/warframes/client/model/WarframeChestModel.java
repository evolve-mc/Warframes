package net.evo_mc.warframes.client.model;

import net.evo_mc.warframes.Warframes;
import net.evo_mc.warframes.block.entity.WarframeChestBlockEntity;
import net.evo_mc.warframes.block.functional_vanilla.WarframeChestBlock;
import net.evo_mc.warframes.client.renderer.WarframeGeoMimicTextureCache;
import net.evo_mc.warframes.registry.ModBlocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import software.bernie.geckolib.model.GeoModel;

public class WarframeChestModel extends GeoModel<WarframeChestBlockEntity> {

    private static final ResourceLocation MODEL = new ResourceLocation(Warframes.MOD_ID, "geo/airframe_chest.geo.json");
    private static final ResourceLocation LEFT_MODEL = new ResourceLocation(Warframes.MOD_ID, "geo/airframe_double_chest_left.geo.json");
    private static final ResourceLocation RIGHT_MODEL = new ResourceLocation(Warframes.MOD_ID, "geo/airframe_double_chest_right.geo.json");
    private static final ResourceLocation DEFAULT_TEXTURE = new ResourceLocation(Warframes.MOD_ID, "textures/block/airframe_block.png");
    private static final ResourceLocation HEAVYFRAME_TEXTURE = new ResourceLocation(Warframes.MOD_ID, "textures/block/heavyframe_block.png");
    private static final ResourceLocation ANIMATIONS = new ResourceLocation(Warframes.MOD_ID, "animations/airframe_chest.animation.json");

    @Override
    public ResourceLocation getModelResource(WarframeChestBlockEntity animatable) {
        BlockState state = animatable.getBlockState();
        ResourceLocation model = MODEL;
        if (state.hasProperty(WarframeChestBlock.TYPE)) {
            ChestType type = state.getValue(WarframeChestBlock.TYPE);
            if (type == ChestType.LEFT) {
                model = LEFT_MODEL;
            } else if (type == ChestType.RIGHT) {
                model = RIGHT_MODEL;
            }
        }
        return model;
    }

    @Override
    public ResourceLocation getTextureResource(WarframeChestBlockEntity animatable) {
        BlockState mimicked = animatable.getMimickedBlock();
        if (mimicked == null) {
            return defaultTexture(animatable);
        }
        return WarframeGeoMimicTextureCache.getOrCreate(this, getModelResource(animatable), mimicked);
    }

    public static ResourceLocation defaultTexture(WarframeChestBlockEntity animatable) {
        return animatable.getBlockState().is(ModBlocks.HEAVYFRAME_CHEST.get()) ? HEAVYFRAME_TEXTURE : DEFAULT_TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(WarframeChestBlockEntity animatable) {
        return ANIMATIONS;
    }
}