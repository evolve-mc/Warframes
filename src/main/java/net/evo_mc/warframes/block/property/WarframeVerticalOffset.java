package net.evo_mc.warframes.block.property;

import net.minecraft.util.StringRepresentable;

public enum WarframeVerticalOffset implements StringRepresentable {
    DOWN_4("down_4", -4),
    DOWN_3("down_3", -3),
    DOWN_2("down_2", -2),
    DOWN_1("down_1", -1),
    NONE("none", 0),
    UP_1("up_1", 1),
    UP_2("up_2", 2),
    UP_3("up_3", 3),
    UP_4("up_4", 4);

    private final String name;
    private final int pixels;

    WarframeVerticalOffset(String name, int pixels) {
        this.name = name;
        this.pixels = pixels;
    }

    public int getPixels() {
        return pixels;
    }

    public static WarframeVerticalOffset fromPixels(int pixels) {
        for (WarframeVerticalOffset offset : values()) {
            if (offset.pixels == pixels) {
                return offset;
            }
        }
        return NONE;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
