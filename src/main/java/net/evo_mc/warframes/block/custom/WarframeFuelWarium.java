package net.evo_mc.warframes.block.custom;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraftforge.fluids.FluidUtil;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.lang.reflect.Method;

public final class WarframeFuelWarium {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String PROCEDURES = "net.mcreator.crustychunks.procedures.";

    private static boolean initialized = false;
    @Nullable
    private static Method damageTick;
    @Nullable
    private static Method bucket;

    private WarframeFuelWarium() {
    }

    public static void damageTick(Level level, BlockPos pos) {
        init();
        if (damageTick == null) {
            return;
        }
        try {
            damageTick.invoke(null, level, (double) pos.getX(), (double) pos.getY(), (double) pos.getZ());
        } catch (ReflectiveOperationException | RuntimeException e) {
            damageTick = null;
            LOGGER.warn("Warframes fuel tank damage hook disabled after an error", e);
        }
    }

    public static void bucket(Level level, BlockPos pos, Player player) {
        init();
        if (bucket != null) {
            try {
                bucket.invoke(null, level, (double) pos.getX(), (double) pos.getY(), (double) pos.getZ(), player);
                return;
            } catch (ReflectiveOperationException | RuntimeException e) {
                bucket = null;
                LOGGER.warn("Warframes fuel tank bucket hook disabled after an error", e);
            }
        }
        FluidUtil.interactWithFluidHandler(player, InteractionHand.MAIN_HAND, level, pos, null);
    }

    private static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        damageTick = find("FuelTankDamageTickProcedure", LevelAccessor.class, double.class, double.class, double.class);
        bucket = find("BucketSystemProcedure", LevelAccessor.class, double.class, double.class, double.class, Entity.class);
    }

    @Nullable
    private static Method find(String name, Class<?>... parameters) {
        try {
            Class<?> type = Class.forName(PROCEDURES + name, true, WarframeFuelWarium.class.getClassLoader());
            return type.getMethod("execute", parameters);
        } catch (ReflectiveOperationException | LinkageError e) {
            LOGGER.info("Warframes fuel tanks: Warium {} not found, using fallback", name);
            return null;
        }
    }
}