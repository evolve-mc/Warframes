package net.evo_mc.warframes.util;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraftforge.client.model.IQuadTransformer;

import java.util.Arrays;

public final class WarframeResprite {

    private WarframeResprite() {
    }

    public static BakedQuad resprite(BakedQuad quad, TextureAtlasSprite newSprite, int tintIndex) {
        return new BakedQuad(respriteVertices(quad, newSprite), tintIndex, quad.getDirection(), newSprite, quad.isShade(), quad.hasAmbientOcclusion());
    }

    public static BakedQuad resprite(BakedQuad quad, BakedQuad source) {
        TextureAtlasSprite newSprite = source.getSprite();
        int[] vertices = respriteVertices(quad, newSprite);
        int light = bakedLight(source);
        if (light == 0) {
            return new BakedQuad(vertices, source.getTintIndex(), quad.getDirection(), newSprite, quad.isShade(), quad.hasAmbientOcclusion());
        }
        for (int i = 0; i < 4; i++) {
            vertices[i * IQuadTransformer.STRIDE + IQuadTransformer.UV2] = light;
        }
        return new BakedQuad(vertices, source.getTintIndex(), quad.getDirection(), newSprite, false, false);
    }

    public static BakedQuad shiftY(BakedQuad quad, float amount) {
        if (amount == 0.0F) {
            return quad;
        }
        int[] original = quad.getVertices();
        int[] vertices = Arrays.copyOf(original, original.length);
        for (int i = 0; i < 4; i++) {
            int offset = i * IQuadTransformer.STRIDE + IQuadTransformer.POSITION + 1;
            float y = Float.intBitsToFloat(vertices[offset]);
            vertices[offset] = Float.floatToRawIntBits(y + amount);
        }
        return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
    }

    public static BakedQuad shift(BakedQuad quad, Direction direction, float amount) {
        if (amount == 0.0F) {
            return quad;
        }
        int[] original = quad.getVertices();
        int[] vertices = Arrays.copyOf(original, original.length);
        float[] steps = {direction.getStepX() * amount, direction.getStepY() * amount, direction.getStepZ() * amount};
        for (int i = 0; i < 4; i++) {
            for (int axis = 0; axis < 3; axis++) {
                int offset = i * IQuadTransformer.STRIDE + IQuadTransformer.POSITION + axis;
                float value = Float.intBitsToFloat(vertices[offset]);
                vertices[offset] = Float.floatToRawIntBits(value + steps[axis]);
            }
        }
        return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade(), quad.hasAmbientOcclusion());
    }

    private static int[] respriteVertices(BakedQuad quad, TextureAtlasSprite newSprite) {
        TextureAtlasSprite oldSprite = quad.getSprite();
        int[] original = quad.getVertices();
        int[] vertices = Arrays.copyOf(original, original.length);

        for (int i = 0; i < 4; i++) {
            int offset = i * IQuadTransformer.STRIDE + IQuadTransformer.UV0;

            float u = Float.intBitsToFloat(vertices[offset]);
            float v = Float.intBitsToFloat(vertices[offset + 1]);

            float uFraction = (u - oldSprite.getU0()) / (oldSprite.getU1() - oldSprite.getU0());
            float vFraction = (v - oldSprite.getV0()) / (oldSprite.getV1() - oldSprite.getV0());

            float newU = newSprite.getU0() + uFraction * (newSprite.getU1() - newSprite.getU0());
            float newV = newSprite.getV0() + vFraction * (newSprite.getV1() - newSprite.getV0());

            vertices[offset] = Float.floatToRawIntBits(newU);
            vertices[offset + 1] = Float.floatToRawIntBits(newV);
        }
        return vertices;
    }

    private static int bakedLight(BakedQuad quad) {
        int[] vertices = quad.getVertices();
        int block = 0;
        int sky = 0;
        for (int i = 0; i < 4; i++) {
            int packed = vertices[i * IQuadTransformer.STRIDE + IQuadTransformer.UV2];
            block = Math.max(block, packed & 0xFFFF);
            sky = Math.max(sky, (packed >>> 16) & 0xFFFF);
        }
        return block == 0 && sky == 0 ? 0 : block | (sky << 16);
    }
}
