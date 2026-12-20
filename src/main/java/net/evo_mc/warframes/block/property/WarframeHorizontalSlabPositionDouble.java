package net.evo_mc.warframes.block.property;

import net.minecraft.util.StringRepresentable;

public enum WarframeHorizontalSlabPositionDouble implements StringRepresentable {
    TOP("top"),
    BOTTOM("bottom"),
    CENTER("center"),
    DOUBLE("double");

    private final String name;

    WarframeHorizontalSlabPositionDouble(String pName) {
        this.name = pName;
    }

    public String toString() {
        return this.name;
    }

    public String getSerializedName() {
        return this.name;
    }
}