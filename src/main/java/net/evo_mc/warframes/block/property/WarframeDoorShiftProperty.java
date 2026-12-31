package net.evo_mc.warframes.block.property;

import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.Optional;

public class WarframeDoorShiftProperty extends IntegerProperty {

    private static final int OLD_CENTERED_SHIFT = 6;

    public WarframeDoorShiftProperty(int pMax) {
        super("centered", 0, pMax);
    }

    @Override
    public Optional<Integer> getValue(String pValue) {
        Optional<Integer> value;
        if (pValue.equals("true")) {
            value = Optional.of(OLD_CENTERED_SHIFT);
        } else if (pValue.equals("false")) {
            value = Optional.of(0);
        } else {
            value = super.getValue(pValue);
        }
        return value;
    }
}
