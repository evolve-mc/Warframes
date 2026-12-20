package net.evo_mc.warframes.block.property;

import net.evo_mc.warframes.Warframes;
import net.evo_mc.warframes.block.custom.WarframeFuelTankProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

public enum WarframeFuelTankType implements StringRepresentable {
    NONE("none", null, null),
    MODULE("module", "fuel_tank_module", "side"),
    INPUT("input", "fuel_tank_input", "input"),
    OUTPUT("output", "fuel_tank", "port");

    private final String name;
    @Nullable
    private final ResourceLocation item;
    @Nullable
    private final String endTexture;

    WarframeFuelTankType(String name, @Nullable String item, @Nullable String endTexture) {
        this.name = name;
        this.item = item == null ? null : new ResourceLocation(WarframeFuelTankProperties.WARIUM, item);
        this.endTexture = endTexture;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    @Nullable
    public ResourceLocation item() {
        return item;
    }

    public static ResourceLocation sideTexture(boolean heavy) {
        return texture(heavy, "side");
    }

    @Nullable
    public ResourceLocation endTexture(boolean heavy) {
        return endTexture == null ? null : texture(heavy, endTexture);
    }

    private static ResourceLocation texture(boolean heavy, String name) {
        return new ResourceLocation(Warframes.MOD_ID, "block/" + (heavy ? "heavyframe" : "airframe") + "_fuel_tank_" + name);
    }

    public static WarframeFuelTankType byName(String name) {
        for (WarframeFuelTankType type : values()) {
            if (type.name.equals(name)) {
                return type;
            }
        }
        return NONE;
    }

    public static WarframeFuelTankType fromItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return NONE;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        for (WarframeFuelTankType type : values()) {
            if (type.item != null && type.item.equals(id)) {
                return type;
            }
        }
        return NONE;
    }
}