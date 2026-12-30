package net.evo_mc.warframes.block.custom;


import net.mcreator.valkyrienwarium.procedures.PressureGetProcedure;
import net.mcreator.valkyrienwarium.procedures.ShipHeatProcedure;
import net.mcreator.valkyrienwarium.procedures.ShipHeatReturnProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Matrix4dc;
import org.joml.Vector3d;
import org.joml.Vector3dc;


import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;

public final class WarframeIntakeCoolingProcedure {
    private static final double COOLING = 3.0D;
    private static final double SPEED_FACTOR = 5.0D;
    private static final int BLOCKED_RANGE = 5;
    private static final double HISS_HEAT = 0.95D;

    private static boolean initialized;
    private static MethodHandle getShip;
    private static Method getVelocity;
    private static Method getWorldToShip;

    private WarframeIntakeCoolingProcedure() {
    }

    public static void execute(ServerLevel pLevel, BlockPos pPos, BlockState pState) {
        Direction facing = pState.getValue(BlockStateProperties.HORIZONTAL_FACING);
        for (int i = 1; i <= BLOCKED_RANGE; i++) {
            BlockPos ahead = pPos.relative(facing, i);
            if (pLevel.getBlockState(ahead).isFaceSturdy(pLevel, ahead, facing)) {
                return;
            }
        }

        double x = pPos.getX();
        double y = pPos.getY();
        double z = pPos.getZ();
        double heat = ShipHeatReturnProcedure.execute(pLevel, x, y, z);
        double pressure = PressureGetProcedure.execute(pLevel, x, y, z);
        double speed = getDirectionalSpeed(pLevel, pPos, facing);
        double cooling = (COOLING * Math.max(1.0D, Math.sqrt(speed) * SPEED_FACTOR) + heat) * pressure;
        ShipHeatProcedure.execute(pLevel, x, y, z, -cooling);

        if (heat > HISS_HEAT && pLevel.getRandom().nextInt(5) == 0) {
            pLevel.playSound(null, pPos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, (float) heat);
        }
    }

    private static double getDirectionalSpeed(ServerLevel pLevel, BlockPos pPos, Direction pFacing) {
        findShipMethods();
        if (getShip == null) {
            return 0.0D;
        }
        try {
            Object ship = getShip.invoke(pLevel, (Vec3i) pPos);
            if (ship == null) {
                return 0.0D;
            }
            Vector3dc velocity = (Vector3dc) getVelocity.invoke(ship);
            Matrix4dc worldToShip = (Matrix4dc) getWorldToShip.invoke(ship);
            Vector3d local = worldToShip.transformDirection(velocity, new Vector3d());
            return Math.abs(local.x * pFacing.getStepX() + local.z * pFacing.getStepZ());
        } catch (Throwable exception) {
            getShip = null;
            return 0.0D;
        }
    }

    private static void findShipMethods() {
        if (initialized) {
            return;
        }
        initialized = true;
        try {
            Class<?> utils = Class.forName("org.valkyrienskies.mod.common.VSGameUtilsKt");
            Class<?> ship = Class.forName("org.valkyrienskies.core.api.ships.LoadedServerShip");
            getVelocity = ship.getMethod("getVelocity");
            getWorldToShip = ship.getMethod("getWorldToShip");
            getShip = MethodHandles.publicLookup().findStatic(utils, "getLoadedShipManagingPos", MethodType.methodType(ship, ServerLevel.class, Vec3i.class));
        } catch (ReflectiveOperationException | LinkageError exception) {
            getShip = null;
        }
    }
}