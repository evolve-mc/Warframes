package net.evo_mc.warframes.block.entity;

import net.evo_mc.warframes.block.property.WarframeFuelTankType;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraft.world.level.block.state.BlockState;

public class WarframeMimicProperties {
    public static final ModelProperty<BlockState> MIMICKED_BLOCK = new ModelProperty<>();
    public static final ModelProperty<WarframeFuelTankType> FUEL_TANK_TYPE = new ModelProperty<>();
    public static final ModelProperty<Boolean> FUEL_DAMAGED = new ModelProperty<>();
}
