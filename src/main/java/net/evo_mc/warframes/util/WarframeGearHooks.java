package net.evo_mc.warframes.util;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

public final class WarframeGearHooks {

    @FunctionalInterface
    public interface Handler {
        boolean tick(ServerLevel level, BlockPos bayPos, BlockState bayState, BlockPos wheelPos, BlockState wheelState, @Nullable BlockPos nodePos);
    }

    private static volatile Handler handler;

    private WarframeGearHooks() {
    }

    public static void register(Handler newHandler) {
        handler = newHandler;
    }

    public static boolean handle(ServerLevel level, BlockPos bayPos, BlockState bayState, BlockPos wheelPos, BlockState wheelState, @Nullable BlockPos nodePos) {
        Handler current = handler;
        return current != null && current.tick(level, bayPos, bayState, wheelPos, wheelState, nodePos);
    }
}