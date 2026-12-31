package net.evo_mc.warframes.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

public final class WarframeTankBulletHit {

    private static final TagKey<Block> BREAKABLE_METAL = BlockTags.create(new ResourceLocation("crusty_chunks", "breakable_metal"));
    private static final ResourceLocation HIT_SOUND = new ResourceLocation("crusty_chunks", "thinmetalhit");
    private static final float HIT_VOLUME = 4.0F;
    private static final double MIN_PITCH = 0.8D;
    private static final double MAX_PITCH = 1.2D;

    private WarframeTankBulletHit() {
    }

    public static boolean absorb(LevelAccessor pLevel, BlockPos pPos) {
        BlockState state = pLevel.getBlockState(pPos);
        if (!WarframeFuelTankProperties.isTank(state) || !state.is(BREAKABLE_METAL)) {
            return false;
        }
        if (!pLevel.isClientSide()) {
            WarframeFuelTankProperties.damage(pLevel, pPos);
            playHitSound(pLevel, pPos);
        }
        return true;
    }

    private static void playHitSound(LevelAccessor pLevel, BlockPos pPos) {
        SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(HIT_SOUND);
        if (sound != null) {
            float pitch = (float) Mth.nextDouble(pLevel.getRandom(), MIN_PITCH, MAX_PITCH);
            pLevel.playSound(null, pPos, sound, SoundSource.BLOCKS, HIT_VOLUME, pitch);
        }
    }
}
