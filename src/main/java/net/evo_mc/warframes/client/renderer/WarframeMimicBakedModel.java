package net.evo_mc.warframes.client.renderer;

import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.evo_mc.warframes.block.shared.WarframeShift;
import net.evo_mc.warframes.block.entity.WarframeMimicProperties;
import net.evo_mc.warframes.util.WarframeResprite;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import java.util.Set;
import net.evo_mc.warframes.block.property.WarframeFuelTankType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import net.evo_mc.warframes.block.custom.WarframeFuelTankProperties;

public class WarframeMimicBakedModel extends BakedModelWrapper<BakedModel> {

    private static final ResourceLocation CRACK_TEXTURE = new ResourceLocation("warframes", "block/fuel_tank_cracks");
    private static final RenderType CRACK_LAYER = RenderType.cutout();

    public WarframeMimicBakedModel(BakedModel originalModel) {
        super(originalModel);
    }

    @Nonnull
    @Override
    public ModelData getModelData(@Nonnull BlockAndTintGetter level, @Nonnull BlockPos pos, @Nonnull BlockState state, @Nonnull ModelData modelData) {
        ModelData data = super.getModelData(level, pos, state, modelData);
        if (data.get(WarframeMimicProperties.MIMICKED_BLOCK) == null) {
            return data;
        }
        return WarframeMimicCulling.withNeighbors(level, pos, data);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction direction,
                                    RandomSource rand, ModelData extraData, @Nullable RenderType renderType) {
        int shift = WarframeShift.pixels(state);
        if (shift == 0) {
            return buildQuads(state, direction, rand, extraData, renderType, true);
        }
        if (direction != null) {
            return List.of();
        }
        float amount = shift / 16.0f;
        Direction shiftDirection = WarframeShift.direction(state);
        List<BakedQuad> result = new ArrayList<>();
        for (Direction side : Direction.values()) {
            for (BakedQuad quad : buildQuads(state, side, rand, extraData, renderType, false)) {
                result.add(WarframeResprite.shift(quad, shiftDirection, amount));
            }
        }
        for (BakedQuad quad : buildQuads(state, null, rand, extraData, renderType, false)) {
            result.add(WarframeResprite.shift(quad, shiftDirection, amount));
        }
        return result;
    }

    private List<BakedQuad> buildQuads(@Nullable BlockState state, @Nullable Direction direction,
                                       RandomSource rand, ModelData extraData, @Nullable RenderType renderType,
                                       boolean allowCulling) {
        if (!isCracked(extraData)) {
            return texturedQuads(state, direction, rand, extraData, renderType, allowCulling);
        }
        List<BakedQuad> result = new ArrayList<>();
        if (renderType == null || texturedRenderTypes(state, rand, extraData).contains(renderType)) {
            result.addAll(texturedQuads(state, direction, rand, extraData, renderType, allowCulling));
        }
        if (renderType == null || renderType == CRACK_LAYER) {
            result.addAll(crackQuads(state, direction, rand, extraData, allowCulling));
        }
        return result;
    }

    private static boolean isCracked(ModelData data) {
        return Boolean.TRUE.equals(data.get(WarframeMimicProperties.FUEL_DAMAGED));
    }

    private List<BakedQuad> crackQuads(@Nullable BlockState state, @Nullable Direction direction,
                                       RandomSource rand, ModelData extraData, boolean allowCulling) {
        BlockState mimicked = extraData.get(WarframeMimicProperties.MIMICKED_BLOCK);
        WarframeMimicCulling.Neighbor[] neighbors = extraData.get(WarframeMimicCulling.NEIGHBORS);
        TextureAtlasSprite cracks = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(CRACK_TEXTURE);
        List<BakedQuad> result = new ArrayList<>();
        for (BakedQuad quad : super.getQuads(state, direction, rand, extraData, null)) {
            if (allowCulling && mimicked != null && WarframeMimicCulling.isCulled(quad, mimicked, neighbors)) {
                continue;
            }
            result.add(WarframeResprite.resprite(quad, cracks, -1));
        }
        return result;
    }

    private List<BakedQuad> texturedQuads(@Nullable BlockState state, @Nullable Direction direction,
                                          RandomSource rand, ModelData extraData, @Nullable RenderType renderType,
                                          boolean allowCulling) {
        BlockState mimicked = extraData.get(WarframeMimicProperties.MIMICKED_BLOCK);
        if (mimicked == null) {
            List<BakedQuad> quads = super.getQuads(state, direction, rand, extraData, renderType);
            WarframeFuelTankType role = extraData.get(WarframeMimicProperties.FUEL_TANK_TYPE);
            return role == null || role == WarframeFuelTankType.NONE ? quads : fuelTankQuads(quads, role, state);
        }

        List<BakedQuad> originalQuads = super.getQuads(state, direction, rand, extraData, null);
        if (originalQuads.isEmpty()) {
            return originalQuads;
        }

        BakedModel mimickedModel = mimickedModel(mimicked);
        ChunkRenderTypeSet mimicTypes = mimickedModel.getRenderTypes(mimicked, rand, ModelData.EMPTY);
        boolean mimicInLayer = renderType == null || mimicTypes.contains(renderType);
        WarframeMimicable mimicable = state != null && state.getBlock() instanceof WarframeMimicable m ? m : null;
        Set<ResourceLocation> excludedTextures = mimicable != null ? mimicable.getMimicExcludedTextures(state) : Set.of();
        ChunkRenderTypeSet baseTypes = null;

        List<BakedQuad> layerQuads = null;
        List<BakedQuad> allQuads = null;
        boolean primaryLayer = false;
        WarframeMimicCulling.Neighbor[] neighbors = extraData.get(WarframeMimicCulling.NEIGHBORS);

        List<BakedQuad> result = new ArrayList<>();
        for (BakedQuad quad : originalQuads) {
            if (!excludedTextures.isEmpty() && excludedTextures.contains(quad.getSprite().contents().name())) {
                if (baseTypes == null) {
                    baseTypes = super.getRenderTypes(state, rand, extraData);
                }
                if (renderType == null || baseTypes.contains(renderType)) {
                    result.add(quad);
                }
                continue;
            }
            if (!mimicInLayer) {
                continue;
            }
            if (allowCulling && WarframeMimicCulling.isCulled(quad, mimicked, neighbors)) {
                continue;
            }

            if (layerQuads == null) {
                layerQuads = collectQuads(mimickedModel, mimicked, rand, renderType);
                allQuads = renderType == null ? layerQuads : collectQuads(mimickedModel, mimicked, rand, null);
                primaryLayer = renderType == null || isPrimaryLayer(mimicTypes, renderType);
            }

            Direction face = quad.getDirection();
            List<BakedQuad> layerMatches = matching(layerQuads, face);

            if (!layerMatches.isEmpty()) {
                for (BakedQuad source : layerMatches) {
                    result.add(WarframeResprite.resprite(quad, source));
                }
            } else if (primaryLayer && matching(allQuads, face).isEmpty()) {
                if (allQuads.isEmpty()) {
                    result.add(WarframeResprite.resprite(quad, mimickedModel.getParticleIcon(ModelData.EMPTY), -1));
                } else {
                    BakedQuad source = allQuads.get(0);
                    result.add(WarframeResprite.resprite(quad, source));
                }
            }
        }
        return result;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(@Nonnull BlockState state, @Nonnull RandomSource rand, @Nonnull ModelData data) {
        ChunkRenderTypeSet types = texturedRenderTypes(state, rand, data);
        if (isCracked(data)) {
            types = ChunkRenderTypeSet.union(types, ChunkRenderTypeSet.of(CRACK_LAYER));
        }
        return types;
    }

    private ChunkRenderTypeSet texturedRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        BlockState mimicked = data.get(WarframeMimicProperties.MIMICKED_BLOCK);
        if (mimicked == null) {
            return super.getRenderTypes(state, rand, data);
        }
        ChunkRenderTypeSet mimicTypes = mimickedModel(mimicked).getRenderTypes(mimicked, rand, ModelData.EMPTY);
        if (hasExcludedTextures(state)) {
            return ChunkRenderTypeSet.union(mimicTypes, super.getRenderTypes(state, rand, data));
        }
        return mimicTypes;
    }

    private static boolean hasExcludedTextures(BlockState state) {
        return state.getBlock() instanceof WarframeMimicable mimicable
                && !mimicable.getMimicExcludedTextures(state).isEmpty();
    }

    private static List<BakedQuad> fuelTankQuads(List<BakedQuad> quads, WarframeFuelTankType type, @Nullable BlockState state) {
        boolean heavy = state != null && WarframeFuelTankProperties.isHeavy(state);
        ResourceLocation endTexture = type.endTexture(heavy);
        if (quads.isEmpty() || endTexture == null) {
            return quads;
        }
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(endTexture);
        List<BakedQuad> result = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            result.add(WarframeResprite.resprite(quad, sprite, -1));
        }
        return result;
    }

    private static BakedModel mimickedModel(BlockState mimicked) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(mimicked);
    }

    private static List<BakedQuad> collectQuads(BakedModel model, BlockState state, RandomSource rand, @Nullable RenderType renderType) {
        List<BakedQuad> quads = new ArrayList<>();
        for (Direction side : Direction.values()) {
            quads.addAll(model.getQuads(state, side, rand, ModelData.EMPTY, renderType));
        }
        quads.addAll(model.getQuads(state, null, rand, ModelData.EMPTY, renderType));
        return quads;
    }

    private static List<BakedQuad> matching(List<BakedQuad> quads, Direction face) {
        List<BakedQuad> matches = new ArrayList<>();
        for (BakedQuad quad : quads) {
            if (quad.getDirection() == face) {
                matches.add(quad);
            }
        }
        return matches;
    }

    private static boolean isPrimaryLayer(ChunkRenderTypeSet types, RenderType renderType) {
        Iterator<RenderType> layers = types.iterator();
        return !layers.hasNext() || layers.next() == renderType;
    }
}
