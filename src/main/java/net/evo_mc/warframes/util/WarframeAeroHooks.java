package net.evo_mc.warframes.util;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public final class WarframeAeroHooks {
    public enum Surface {
        WING,
        STABILIZER,
        FIN,
        CONTROL_SURFACE,
        VERTICAL_CONTROL_SURFACE
    }

    @FunctionalInterface
    public interface Handler {
        boolean tick(ServerLevel level, BlockPos pos, BlockState state, Surface surface);
    }

    private static volatile Handler handler;

    private WarframeAeroHooks() {
    }

    public static void register(Handler newHandler) {
        handler = newHandler;
    }

    static boolean handle(ServerLevel level, BlockPos pos, BlockState state, Surface surface) {
        Handler current = handler;
        return current != null && current.tick(level, pos, state, surface);
    }
}