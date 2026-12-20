package net.evo_mc.warframes.block.custom;

import net.evo_mc.warframes.block.entity.WarframeMimicBlockEntity;
import net.evo_mc.warframes.block.property.WarframeFuelTankType;
import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.evo_mc.warframes.item.WrenchItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

public interface WarframeFuelTankable extends WarframeMimicable {

    default InteractionResult fuelUse(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer,
                                      InteractionHand pHand, BlockHitResult pHitResult) {
        if (!(pLevel.getBlockEntity(pPos) instanceof WarframeMimicBlockEntity tank)) {
            return mimicUse(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
        }
        ItemStack stack = pPlayer.getItemInHand(pHand);
        boolean client = pLevel.isClientSide();

        WarframeFuelTankType itemType = WarframeFuelTankType.fromItem(stack);
        if (itemType != WarframeFuelTankType.NONE) {
            if (!pState.is(WarframeFuelTankProperties.CONVERTIBLE)) {
                return mimicUse(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
            }
            if (!client) {
                convertToTank(pState, pLevel, pPos, pPlayer, stack, itemType, tank);
            }
            return InteractionResult.sidedSuccess(client);
        }

        if (!WarframeFuelTankProperties.isTank(pState) || !tank.isFuelTank()) {
            return mimicUse(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
        }

        if (WarframeFuelTankProperties.isHose(stack)) {
            if (!client) {
                linkHose(pLevel, pPos, pPlayer, stack, tank);
            }
            return InteractionResult.sidedSuccess(client);
        }

        if (stack.getItem() instanceof WrenchItem) {
            InteractionResult mimicResult = mimicUse(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
            if (mimicResult != InteractionResult.PASS) {
                return mimicResult;
            }
            if (!client) {
                removeTank(pState, pLevel, pPos, pPlayer, tank);
            }
            return InteractionResult.sidedSuccess(client);
        }

        if (WarframeFuelTankProperties.isBucket(stack)) {
            if (!client && pHand == InteractionHand.MAIN_HAND && WarframeFuelTankProperties.wariumLoaded()) {
                WarframeFuelWarium.bucket(pLevel, pPos, pPlayer);
            }
            return InteractionResult.sidedSuccess(client);
        }

        return mimicUse(pState, pLevel, pPos, pPlayer, pHand, pHitResult);
    }

    private void convertToTank(BlockState state, Level level, BlockPos pos, Player player, ItemStack stack,
                               WarframeFuelTankType type, WarframeMimicBlockEntity tank) {
        if (WarframeFuelTankProperties.isTank(state) || tank.isFuelTank()) {
            player.displayClientMessage(Component.translatable("message.warframes.fuel_tank.already"), true);
            return;
        }
        tank.setFuelTankType(type);
        level.setBlock(pos, state.setValue(WarframeFuelTankProperties.FUEL_TANK, true), Block.UPDATE_ALL);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        level.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 1f, 1f);
    }

    private void removeTank(BlockState state, Level level, BlockPos pos, Player player, WarframeMimicBlockEntity tank) {
        WarframeFuelTankType type = tank.getFuelTankType();
        boolean damaged = tank.isFuelDamaged();
        tank.clearFuel();
        level.setBlock(pos, state.setValue(WarframeFuelTankProperties.FUEL_TANK, false), Block.UPDATE_ALL);
        if (!player.getAbilities().instabuild && !damaged && type.item() != null) {
            Item item = ForgeRegistries.ITEMS.getValue(type.item());
            ItemStack returned = item == null ? ItemStack.EMPTY : new ItemStack(item);
            if (!returned.isEmpty() && !player.getInventory().add(returned)) {
                player.drop(returned, false);
            }
        }
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 1f, 1f);
    }

    private void linkHose(Level level, BlockPos pos, Player player, ItemStack stack, WarframeMimicBlockEntity tank) {
        if (tank.getFuelTankType() != WarframeFuelTankType.OUTPUT) {
            player.displayClientMessage(Component.translatable("message.warframes.fuel_tank.output_only"), true);
            return;
        }
        CompoundTag tag = stack.getTag();
        double sx = tag == null ? 0.0 : tag.getDouble("SelectedX");
        double sy = tag == null ? 0.0 : tag.getDouble("SelectedY");
        double sz = tag == null ? 0.0 : tag.getDouble("SelectedZ");
        if (tag == null || (sx == 0.0 && sy == 0.0 && sz == 0.0)) {
            player.displayClientMessage(Component.translatable("message.warframes.fuel_tank.select_engine"), true);
            return;
        }
        if (Math.abs(pos.getX() - sx) > WarframeFuelTankProperties.HOSE_RANGE
                || Math.abs(pos.getY() - sy) > WarframeFuelTankProperties.HOSE_RANGE
                || Math.abs(pos.getZ() - sz) > WarframeFuelTankProperties.HOSE_RANGE) {
            player.displayClientMessage(Component.translatable("message.warframes.fuel_tank.out_of_range"), true);
            level.playSound(null, pos, SoundEvents.ITEM_BREAK, SoundSource.NEUTRAL, 3f, 1f);
            return;
        }
        tank.setFuelLink(BlockPos.containing(sx, sy, sz).subtract(pos));
        tag.putDouble("SelectedX", 0.0);
        tag.putDouble("SelectedY", 0.0);
        tag.putDouble("SelectedZ", 0.0);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        player.displayClientMessage(Component.translatable("message.warframes.fuel_tank.link_ok"), true);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    25, 0.25, 0.25, 0.25, 0.0);
        }
        level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.NEUTRAL, 1f, 1f);
    }

    @Nullable
    @Override
    default <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level pLevel, BlockState pState, BlockEntityType<T> pBlockEntityType) {
        if (pLevel.isClientSide() || !WarframeFuelTankProperties.isTank(pState)) {
            return null;
        }
        return (level, pos, state, entity) -> {
            if (entity instanceof WarframeMimicBlockEntity tank) {
                tank.fuelTick();
            }
        };
    }

    @Override
    default boolean canDropFromExplosion(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        if (WarframeFuelTankProperties.survivesExplosion(level, pos, state)) {
            return false;
        }
        return WarframeMimicable.super.canDropFromExplosion(state, level, pos, explosion);
    }

    @Override
    default void onBlockExploded(BlockState state, Level level, BlockPos pos, Explosion explosion) {
        if (WarframeFuelTankProperties.survivesExplosion(level, pos, state)) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof WarframeMimicBlockEntity tank) {
                tank.explodeFuel();
                level.sendBlockUpdated(pos, state, state, Block.UPDATE_ALL);
            }
            return;
        }
        WarframeMimicable.super.onBlockExploded(state, level, pos, explosion);
    }
}