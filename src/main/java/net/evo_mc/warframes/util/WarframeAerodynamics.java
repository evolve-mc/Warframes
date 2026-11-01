package net.evo_mc.warframes.util;

import net.mcreator.valkyrienwarium.init.ValkyrienWariumModBlocks;
import net.mcreator.valkyrienwarium.init.ValkyrienWariumModGameRules;
import net.mcreator.valkyrienwarium.init.ValkyrienWariumModParticleTypes;
import net.mcreator.valkyrienwarium.procedures.ControlSurfaceTickProcedure;
import net.mcreator.valkyrienwarium.procedures.HorizontalStabilizerScriptProcedure;
import net.mcreator.valkyrienwarium.procedures.HorizontalWingScriptProcedure;
import net.mcreator.valkyrienwarium.procedures.PressureGetProcedure;
import net.mcreator.valkyrienwarium.procedures.VerticalControlSurfaceTickProcedure;
import net.mcreator.valkyrienwarium.procedures.VerticalWingScriptProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

public final class WarframeAerodynamics {
    public static final double REFERENCE_SPEED = 60.0;

    private WarframeAerodynamics() {
    }

    public static void wingTick(ServerLevel level, BlockPos pos, BlockState state) {
        if (WarframeAeroHooks.handle(level, pos, state, WarframeAeroHooks.Surface.WING)) {
            return;
        }
        HorizontalWingScriptProcedure.execute(level, pos.getX(), pos.getY(), pos.getZ(), state);
    }

    public static void stabilizerTick(ServerLevel level, BlockPos pos, BlockState state) {
        if (WarframeAeroHooks.handle(level, pos, state, WarframeAeroHooks.Surface.STABILIZER)) {
            return;
        }
        HorizontalStabilizerScriptProcedure.execute(level, pos.getX(), pos.getY(), pos.getZ(), state);
    }

    public static void finTick(ServerLevel level, BlockPos pos, BlockState state) {
        if (WarframeAeroHooks.handle(level, pos, state, WarframeAeroHooks.Surface.FIN)) {
            return;
        }
        VerticalWingScriptProcedure.execute(level, pos.getX(), pos.getY(), pos.getZ(), state);
    }

    public static void controlSurfaceTick(ServerLevel level, BlockPos pos, BlockState state) {
        if (WarframeAeroHooks.handle(level, pos, state, WarframeAeroHooks.Surface.CONTROL_SURFACE)) {
            return;
        }
        ControlSurfaceTickProcedure.execute(level, pos.getX(), pos.getY(), pos.getZ(), state);
    }

    public static void verticalControlSurfaceTick(ServerLevel level, BlockPos pos, BlockState state) {
        if (WarframeAeroHooks.handle(level, pos, state, WarframeAeroHooks.Surface.VERTICAL_CONTROL_SURFACE)) {
            return;
        }
        VerticalControlSurfaceTickProcedure.execute(level, pos.getX(), pos.getY(), pos.getZ(), state);
    }

    public static double pressure(ServerLevel level, BlockPos pos) {
        return PressureGetProcedure.execute(level, pos.getX(), pos.getY(), pos.getZ());
    }

    public static double speedMultiplier(ServerLevel level) {
        return Math.max(1, level.getGameRules().getInt(ValkyrienWariumModGameRules.AERODYNAMIC_SPEED_MULTIPLIER) / 100);
    }

    public static double speedOfSound(ServerLevel level) {
        return level.getGameRules().getInt(ValkyrienWariumModGameRules.SPEED_OF_SOUND);
    }

    public static boolean isControlNode(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(ValkyrienWariumModBlocks.VEHICLE_CONTROL_NODE.get());
    }

    public static void spawnVapor(ServerLevel level, BlockPos pos, int count) {
        SimpleParticleType particle = ValkyrienWariumModParticleTypes.VAPOR_PARTICLES.get();
        if (particle == null) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            level.sendParticles(player, particle, true, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, count, 0.25, 0.1, 0.25, 0.0);
        }
    }


}