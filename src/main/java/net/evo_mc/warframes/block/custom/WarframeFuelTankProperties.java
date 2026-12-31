package net.evo_mc.warframes.block.custom;

import net.evo_mc.warframes.Warframes;
import net.evo_mc.warframes.block.aero.WarframeSlabStabilizerBlock;
import net.evo_mc.warframes.block.aero.WarframeSlabWingBlock;
import net.evo_mc.warframes.block.aero.WarframeVerticalSlabStabilizerBlock;
import net.evo_mc.warframes.block.entity.WarframeMimicBlockEntity;
import net.evo_mc.warframes.block.basic.WarframeCenteredStairsBlock;
import net.evo_mc.warframes.block.basic.WarframeSlabBlock;
import net.evo_mc.warframes.block.basic.WarframeStairsBlock;
import net.evo_mc.warframes.block.property.WarframeFuelTankType;
import net.evo_mc.warframes.block.property.WarframeHorizontalSlabPositionDouble;
import net.evo_mc.warframes.block.property.WarframeSlabType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.Set;

public final class WarframeFuelTankProperties {
    public static final BooleanProperty FUEL_TANK = BooleanProperty.create("fuel_tank");
    public static final TagKey<Block> CONVERTIBLE = TagKey.create(Registries.BLOCK, new ResourceLocation(Warframes.MOD_ID, "fuel_tank_convertible"));
    public static final String WARIUM = "crusty_chunks";
    public static final double BASE_MASS = 25.0;
    public static final double HEAVY_BASE_MASS = 700.0;
    public static final double FUEL_MASS_PER_BLOCK = 200.0;
    public static final int HOSE_RANGE = 25;

    private static final int MODULE_RATE = 250;
    private static final int INPUT_RATE = 1000;
    private static final int OUTPUT_RATE = 250;
    private static final ResourceLocation HOSE = id("fuel_hose");
    private static final ResourceLocation WARIUM_FUEL_TANK = id("fuel_tank");
    private static final ResourceLocation WARIUM_MODULE = id("fuel_tank_module");
    private static final ResourceLocation WARIUM_INPUT = id("fuel_tank_input");
    private static final ResourceLocation WARIUM_DAMAGED = id("damagedfueltank");
    private static final Set<ResourceLocation> CANISTERS = Set.of(
            id("hydrogen_canister"), id("oxygen_canister"), id("gas_canister"));
    private static final Set<ResourceLocation> FUELS = Set.of(
            id("oil"), id("flowing_oil"), id("diesel"), id("flowing_diesel"), id("kerosene"), id("flowing_kerosene"),
            id("petrolium"), id("flowing_petrolium"), id("liquid_hydrogen"), id("hydrazine"), id("liquid_oxygen"));
    private static final Neighbor RECEIVER = new Neighbor(true, 0, true);
    private static final Neighbor WARIUM_MODULE_SOURCE = new Neighbor(true, MODULE_RATE, true);
    private static final Neighbor WARIUM_INPUT_SOURCE = new Neighbor(false, INPUT_RATE, false);

    private WarframeFuelTankProperties() {
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(WARIUM, path);
    }

    public static boolean wariumLoaded() {
        return ModList.get().isLoaded(WARIUM);
    }

    public static boolean isTank(BlockState state) {
        return state.hasProperty(FUEL_TANK) && state.getValue(FUEL_TANK);
    }

    public static boolean isFuel(FluidStack stack) {
        return FUELS.contains(ForgeRegistries.FLUIDS.getKey(stack.getFluid()));
    }

    public static boolean isHose(ItemStack stack) {
        return HOSE.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    public static boolean isBucket(ItemStack stack) {
        return stack.getItem() instanceof BucketItem || CANISTERS.contains(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    public static double volume(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof WarframeSlabBlock) {
            return state.getValue(WarframeSlabBlock.TYPE) == WarframeSlabType.DOUBLE ? 1.0 : 0.5;
        }
        if (block instanceof WarframeSlabWingBlock) {
            return state.getValue(WarframeSlabWingBlock.TYPE) == WarframeHorizontalSlabPositionDouble.DOUBLE ? 1.0 : 0.5;
        }
        if (block instanceof WarframeSlabStabilizerBlock) {
            return state.getValue(WarframeSlabStabilizerBlock.TYPE) == WarframeHorizontalSlabPositionDouble.DOUBLE ? 1.0 : 0.5;
        }
        if (block instanceof WarframeVerticalSlabStabilizerBlock) {
            return 0.5;
        }
        if (block instanceof WarframeStairsBlock || block instanceof WarframeCenteredStairsBlock) {
            return 0.75;
        }
        return 1.0;
    }

    public static int capacity(BlockState state) {
        return (int) Math.round(volume(state) * 1000.0);
    }

    public static boolean isHeavy(BlockState state) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && id.getPath().startsWith("heavyframe_");
    }

    @Nullable
    public static Double mass(BlockState state) {
        if (!isTank(state)) {
            return null;
        }
        double base = isHeavy(state) ? HEAVY_BASE_MASS : BASE_MASS;
        return base + FUEL_MASS_PER_BLOCK * volume(state);
    }

    public static boolean survivesExplosion(BlockGetter level, BlockPos pos, BlockState state) {
        return isTank(state)
                && level.getBlockEntity(pos) instanceof WarframeMimicBlockEntity tank
                && tank.isFuelTank()
                && !tank.isFuelDamaged();
    }

    public static boolean damage(LevelAccessor world, BlockPos pos) {
        if (world.isClientSide()) {
            return false;
        }
        BlockState state = world.getBlockState(pos);
        if (!isTank(state) || !(world.getBlockEntity(pos) instanceof WarframeMimicBlockEntity tank) || !tank.isFuelTank()) {
            return false;
        }
        if (!tank.isFuelDamaged()) {
            tank.setFuelDamaged();
            if (world instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        15, 0.25, 0.25, 0.25, 0.1);
            }
        }
        return true;
    }

    public static void tick(Level level, BlockPos pos, WarframeMimicBlockEntity tank) {
        IFluidHandler self = tank.getFuelTank();
        if (tank.isFuelDamaged()) {
            if (wariumLoaded()) {
                WarframeFuelWarium.damageTick(level, pos);
            }
            if (!tank.isRemoved() && tank.isFuelTank()) {
                share(level, pos, self, MODULE_RATE, true, true);
            }
            return;
        }
        switch (tank.getFuelTankType()) {
            case MODULE -> share(level, pos, self, MODULE_RATE, true, true);
            case INPUT -> share(level, pos, self, INPUT_RATE, false, false);
            case OUTPUT -> {
                share(level, pos, self, 0, true, true);
                output(level, pos, tank, self);
            }
            default -> {
            }
        }
    }

    private static void share(Level level, BlockPos pos, IFluidHandler self, int pushRate, boolean receive, boolean evenOut) {
        for (BlockPos other : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (other.equals(pos)) {
                continue;
            }
            BlockEntity entity = level.getBlockEntity(other);
            if (entity == null) {
                continue;
            }
            Neighbor neighbor = neighbor(level.getBlockState(other), entity);
            if (neighbor == null) {
                continue;
            }
            IFluidHandler handler = handler(entity);
            if (handler == null) {
                continue;
            }
            if (pushRate > 0 && neighbor.receiver()) {
                move(self, handler, pushRate, evenOut);
            }
            if (receive && neighbor.sourceRate() > 0) {
                move(handler, self, neighbor.sourceRate(), neighbor.evenOut());
            }
        }
    }

    private static void output(Level level, BlockPos pos, WarframeMimicBlockEntity tank, IFluidHandler self) {
        BlockPos link = tank.getFuelLink();
        if (link == null) {
            return;
        }
        BlockEntity target = level.getBlockEntity(pos.offset(link));
        IFluidHandler handler = target == null ? null : handler(target);
        if (handler != null) {
            move(self, handler, OUTPUT_RATE, false);
        }
    }

    @Nullable
    private static Neighbor neighbor(BlockState state, BlockEntity entity) {
        if (entity instanceof WarframeMimicBlockEntity tank) {
            if (!isTank(state) || !tank.isFuelTank()) {
                return null;
            }
            WarframeFuelTankType type = tank.getFuelTankType();
            return tank.isFuelDamaged() || type == WarframeFuelTankType.MODULE || type == WarframeFuelTankType.OUTPUT ? RECEIVER : null;
        }
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (WARIUM_FUEL_TANK.equals(id)) {
            return RECEIVER;
        }
        if (WARIUM_MODULE.equals(id) || WARIUM_DAMAGED.equals(id)) {
            return WARIUM_MODULE_SOURCE;
        }
        if (WARIUM_INPUT.equals(id)) {
            return WARIUM_INPUT_SOURCE;
        }
        return null;
    }

    @Nullable
    private static IFluidHandler handler(BlockEntity entity) {
        return entity.getCapability(ForgeCapabilities.FLUID_HANDLER, null).resolve().orElse(null);
    }

    private static void move(IFluidHandler from, IFluidHandler to, int max, boolean evenOut) {
        FluidStack have = from.getFluidInTank(0);
        if (have.isEmpty()) {
            return;
        }
        FluidStack theirs = to.getFluidInTank(0);
        if (!theirs.isEmpty() && !theirs.isFluidEqual(have)) {
            return;
        }
        int amount;
        if (evenOut) {
            int difference = have.getAmount() - theirs.getAmount();
            if (difference <= 0) {
                return;
            }
            amount = Math.min(max, (difference + 1) / 2);
        } else {
            amount = Math.min(max, have.getAmount());
        }
        amount = to.fill(new FluidStack(have, amount), IFluidHandler.FluidAction.SIMULATE);
        if (amount <= 0) {
            return;
        }
        FluidStack drained = from.drain(new FluidStack(have, amount), IFluidHandler.FluidAction.EXECUTE);
        if (!drained.isEmpty()) {
            to.fill(drained, IFluidHandler.FluidAction.EXECUTE);
        }
    }

    private record Neighbor(boolean receiver, int sourceRate, boolean evenOut) {
    }
}
