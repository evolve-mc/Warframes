package net.evo_mc.warframes.block.custom;

import com.mojang.logging.LogUtils;
import net.evo_mc.warframes.Warframes;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import net.evo_mc.warframes.block.shared.WarframeEraBlock;

import static net.evo_mc.warframes.block.custom.WarframeFuelTankProperties.mass;

public final class WarframeFuelMassProvider {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int PRIORITY = 200;
    private static boolean registered = false;

    private WarframeFuelMassProvider() {
    }

    public static void register() {
        if (registered || !ModList.get().isLoaded("valkyrienskies")) {
            return;
        }
        try {
            ClassLoader loader = WarframeFuelMassProvider.class.getClassLoader();
            Class<?> providerType = Class.forName("org.valkyrienskies.mod.common.BlockStateInfoProvider", true, loader);
            Class<?> infoType = Class.forName("org.valkyrienskies.mod.common.BlockStateInfo", true, loader);
            Object info = infoType.getField("INSTANCE").get(null);
            Object registry = infoType.getMethod("getREGISTRY").invoke(info);
            Object provider = Proxy.newProxyInstance(loader, new Class<?>[]{providerType}, WarframeFuelMassProvider::invoke);
            Registry.register(asRegistry(registry), new ResourceLocation(Warframes.MOD_ID, "fuel_tank_mass"), provider);
            registered = true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LOGGER.warn("Warframes fuel tank mass provider could not be registered with Valkyrien Skies", e);
        }
    }

    @SuppressWarnings("unchecked")
    private static Registry<Object> asRegistry(Object registry) {
        return (Registry<Object>) registry;
    }

    private static Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        switch (method.getName()) {
            case "getPriority":
                return PRIORITY;
            case "getBlockStateMass":
                return args != null && args.length == 1 && args[0] instanceof BlockState state ? mass(state) : null;
            case "getBlockStateType":
                return null;
            case "hashCode":
                return System.identityHashCode(proxy);
            case "equals":
                return args != null && args.length == 1 && proxy == args[0];
            case "toString":
                return "WarframeFuelMassProvider";
            default:
                break;
        }
        if (method.isDefault()) {
            return InvocationHandler.invokeDefault(proxy, method, args);
        }
        Class<?> type = method.getReturnType();
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == double.class) {
            return 0.0;
        }
        if (type == float.class) {
            return 0.0f;
        }
        return null;
    }

    private static Double mass(BlockState state) {
        Double result = WarframeFuelTankProperties.mass(state);
        if (result == null && state.getBlock() instanceof WarframeEraBlock era) {
            result = era.getEraMass(state);
        }
        return result;
    }
}