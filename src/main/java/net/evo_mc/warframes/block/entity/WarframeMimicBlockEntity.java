package net.evo_mc.warframes.block.entity;

import net.evo_mc.warframes.block.property.WarframeFuelTankType;
import net.evo_mc.warframes.block.custom.WarframeFuelTankProperties;
import net.evo_mc.warframes.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Containers;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

public class WarframeMimicBlockEntity extends BlockEntity implements WarframeMimicStorage {

    @Nullable
    private BlockState mimickedBlock = null;

    private boolean dropsSuppressed = false;

    private WarframeFuelTankType fuelTankType = WarframeFuelTankType.NONE;
    private boolean fuelDamaged = false;
    @Nullable
    private BlockPos fuelLink = null;
    private final FluidTank fuelTank = new FluidTank(1000, WarframeFuelTankProperties::isFuel) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    private LazyOptional<IFluidHandler> fuelHandler = LazyOptional.of(() -> fuelTank);

    public WarframeMimicBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(ModBlockEntities.WARFRAME_MIMIC_BLOCK_ENTITY.get(), pPos, pBlockState);
        fuelTank.setCapacity(WarframeFuelTankProperties.capacity(pBlockState));
    }

    @Override
    @Nullable
    public BlockState getMimickedBlock() {
        return mimickedBlock;
    }

    @Override
    public void setMimickedBlock(BlockState state) {
        this.mimickedBlock = state;
        setChanged();
        requestModelDataUpdate();
        notifyClientOfChange();
    }

    @Override
    public void clearMimickedBlock() {
        this.mimickedBlock = null;
        setChanged();
        requestModelDataUpdate();
        notifyClientOfChange();
    }

    private void notifyClientOfChange() {
        if(level != null) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_ALL_IMMEDIATE);
        }
    }

    @Override
    public void suppressDrops() {
        this.dropsSuppressed = true;
    }

    @Override
    public void drops() {
        if(dropsSuppressed || level == null || mimickedBlock == null) {
            return;
        }
        ItemStack stack = new ItemStack(mimickedBlock.getBlock());
        if(!stack.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
        }
    }

    public WarframeFuelTankType getFuelTankType() {
        return fuelTankType;
    }

    public boolean isFuelTank() {
        return fuelTankType != WarframeFuelTankType.NONE;
    }

    public boolean isFuelDamaged() {
        return fuelDamaged;
    }

    public FluidTank getFuelTank() {
        return fuelTank;
    }

    @Nullable
    public BlockPos getFuelLink() {
        return fuelLink;
    }

    public void setFuelTankType(WarframeFuelTankType type) {
        this.fuelTankType = type;
        this.fuelDamaged = false;
        this.fuelLink = null;
        this.fuelTank.setFluid(FluidStack.EMPTY);
        fuelHandler.invalidate();
        fuelHandler = LazyOptional.of(() -> fuelTank);
        setChanged();
        requestModelDataUpdate();
        notifyClientOfChange();
    }

    public void clearFuel() {
        setFuelTankType(WarframeFuelTankType.NONE);
    }

    public void setFuelLink(BlockPos offset) {
        this.fuelLink = offset.immutable();
        setChanged();
    }

    public void setFuelDamaged() {
        this.fuelDamaged = true;
        setChanged();
        notifyClientOfChange();
    }

    public void explodeFuel() {
        this.fuelDamaged = true;
        this.fuelTank.setFluid(FluidStack.EMPTY);
        setChanged();
        notifyClientOfChange();
    }

    public void dropFuelTank() {
        if(dropsSuppressed || level == null || level.isClientSide() || fuelDamaged) {
            return;
        }
        ResourceLocation id = fuelTankType.item();
        Item item = id == null ? null : ForgeRegistries.ITEMS.getValue(id);
        ItemStack stack = item == null ? ItemStack.EMPTY : new ItemStack(item);
        if(!stack.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
        }
    }

    public void fuelTick() {
        if(level == null || level.isClientSide() || fuelTankType == WarframeFuelTankType.NONE) {
            return;
        }
        int period = fuelDamaged ? 3 : 5;
        if(Math.floorMod(level.getGameTime() + worldPosition.hashCode(), period) != 0) {
            return;
        }
        WarframeFuelTankProperties.tick(level, worldPosition, this);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void setBlockState(BlockState pBlockState) {
        super.setBlockState(pBlockState);
        fuelTank.setCapacity(WarframeFuelTankProperties.capacity(pBlockState));
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if(cap == ForgeCapabilities.FLUID_HANDLER && fuelTankType != WarframeFuelTankType.NONE) {
            return fuelHandler.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fuelHandler.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        fuelHandler = LazyOptional.of(() -> fuelTank);
    }

    @Override
    protected void saveAdditional(CompoundTag pTag) {
        super.saveAdditional(pTag);
        if(mimickedBlock != null) {
            pTag.put("mimickedState", NbtUtils.writeBlockState(mimickedBlock));
        }
        if(fuelTankType != WarframeFuelTankType.NONE) {
            pTag.putString("FuelTankType", fuelTankType.getSerializedName());
            pTag.put("FuelTank", fuelTank.writeToNBT(new CompoundTag()));
            if(fuelDamaged) {
                pTag.putBoolean("FuelDamaged", true);
            }
            if(fuelLink != null) {
                pTag.putIntArray("FuelLink", new int[]{fuelLink.getX(), fuelLink.getY(), fuelLink.getZ()});
            }
        }
    }

    @Override
    public void load(CompoundTag pTag) {
        super.load(pTag);
        if(pTag.contains("mimickedState", Tag.TAG_COMPOUND)) {
            BlockState loaded = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), pTag.getCompound("mimickedState"));
            this.mimickedBlock = loaded.isAir() ? null : loaded;
        } else if(pTag.contains("mimickedBlock")) {
            Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.tryParse(pTag.getString("mimickedBlock")));
            this.mimickedBlock = block != null ? block.defaultBlockState() : null;
        } else {
            this.mimickedBlock = null;
        }
        this.fuelTankType = WarframeFuelTankType.byName(pTag.getString("FuelTankType"));
        this.fuelTank.setCapacity(WarframeFuelTankProperties.capacity(getBlockState()));
        this.fuelTank.setFluid(FluidStack.EMPTY);
        if(pTag.contains("FuelTank", Tag.TAG_COMPOUND)) {
            this.fuelTank.readFromNBT(pTag.getCompound("FuelTank"));
        }
        this.fuelDamaged = pTag.getBoolean("FuelDamaged");
        int[] link = pTag.getIntArray("FuelLink");
        this.fuelLink = link.length == 3 ? new BlockPos(link[0], link[1], link[2]) : null;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        BlockState previous = mimickedBlock;
        WarframeFuelTankType previousType = fuelTankType;
        boolean previousDamaged = fuelDamaged;
        super.onDataPacket(net, pkt);
        if(previous != mimickedBlock || previousType != fuelTankType || previousDamaged != fuelDamaged) {
            requestModelDataUpdate();
            if(level != null) {
                level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
            }
        }
    }

    @Override
    public ModelData getModelData() {
        return ModelData.builder()
                .with(WarframeMimicProperties.MIMICKED_BLOCK, mimickedBlock)
                .with(WarframeMimicProperties.FUEL_TANK_TYPE, fuelTankType)
                .with(WarframeMimicProperties.FUEL_DAMAGED, isFuelTank() && fuelDamaged)
                .build();
    }


}
