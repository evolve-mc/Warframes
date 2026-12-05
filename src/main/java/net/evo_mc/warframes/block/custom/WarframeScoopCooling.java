package net.evo_mc.warframes.block.custom;

import com.mojang.logging.LogUtils;
import net.mcreator.valkyrienwarium.procedures.PressureGetProcedure;
import net.mcreator.valkyrienwarium.procedures.ShipHeatProcedure;
import net.mcreator.valkyrienwarium.procedures.ShipHeatReturnProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.joml.Matrix4dc;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.slf4j.Logger;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;

public final class WarframeScoopCooling {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static boolean initialized = false;
    private static boolean available = false;
    private static MethodHandle getShip;
    private static Method getVelocity;
    private static Method getWorldToShip;

    private WarframeScoopCooling() {
    }

    public static void cool(ServerLevel level, BlockPos pos, Direction facing, double base, double heatFactor) {
        if (isBlocked(level, pos, facing)) {
            return;
        }
        double heatValue = ShipHeatReturnProcedure.execute(level, pos.getX(), pos.getY(), pos.getZ());
        double pressure = PressureGetProcedure.execute(level, pos.getX(), pos.getY(), pos.getZ());
        double speed = directionalSpeed(level, pos, facing);
        double efficiency = (base * Math.max(1.0, Math.sqrt(speed) * 5.0) + heatValue * heatFactor) * pressure;
        ShipHeatProcedure.execute(level, pos.getX(), pos.getY(), pos.getZ(), -efficiency);
        if (heatValue > 0.95 && level.getRandom().nextInt(5) == 0) {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, (float) heatValue);
        }
    }

    private static boolean isBlocked(ServerLevel level, BlockPos pos, Direction facing) {
        for (int i = 1; i <= 5; i++) {
            BlockPos ahead = pos.relative(facing, i);
            if (level.getBlockState(ahead).isFaceSturdy(level, ahead, facing)) {
                return true;
            }
        }
        return false;
    }

    private static double directionalSpeed(ServerLevel level, BlockPos pos, Direction facing) {
        if (!init()) {
            return 0.0;
        }
        try {
            Object ship = getShip.invoke(level, (Vec3i) pos);
            if (ship == null) {
                return 0.0;
            }
            Vector3dc velocity = (Vector3dc) getVelocity.invoke(ship);
            Matrix4dc worldToShip = (Matrix4dc) getWorldToShip.invoke(ship);
            Vector3d local = worldToShip.transformDirection(velocity, new Vector3d());
            return Math.abs(local.x * facing.getStepX() + local.y * facing.getStepY() + local.z * facing.getStepZ());
        } catch (Throwable e) {
            available = false;
            LOGGER.warn("Warframes scoop cooling speed disabled after an error", e);
            return 0.0;
        }
    }

    private static boolean init() {
        if (initialized) {
            return available;
        }
        initialized = true;
        try {
            ClassLoader loader = WarframeScoopCooling.class.getClassLoader();
            Class<?> gameUtils = Class.forName("org.valkyrienskies.mod.common.VSGameUtilsKt", true, loader);
            Class<?> loadedServerShip = Class.forName("org.valkyrienskies.core.api.ships.LoadedServerShip", true, loader);
            getShip = MethodHandles.publicLookup().findStatic(gameUtils, "getLoadedShipManagingPos",
                    MethodType.methodType(loadedServerShip, ServerLevel.class, Vec3i.class));
            getVelocity = loadedServerShip.getMethod("getVelocity");
            getWorldToShip = loadedServerShip.getMethod("getWorldToShip");
            available = true;
        } catch (ReflectiveOperationException | LinkageError e) {
            LOGGER.warn("Warframes scoop cooling speed disabled: Valkyrien Skies API not found", e);
        }
        return available;
    }
}