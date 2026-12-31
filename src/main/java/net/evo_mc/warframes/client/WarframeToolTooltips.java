package net.evo_mc.warframes.client;

import net.evo_mc.warframes.block.basic.WarframeBoardBlock;
import net.evo_mc.warframes.block.basic.WarframeHalfPanelBlock;
import net.evo_mc.warframes.block.basic.WarframeQuarterPanelBlock;
import net.evo_mc.warframes.block.custom.WarframeFuelTankProperties;
import net.evo_mc.warframes.block.custom.WarframeFuelTankable;
import net.evo_mc.warframes.block.functional_vanilla.WarframeDoorBlock;
import net.evo_mc.warframes.block.functional_vanilla.WarframeHalfDoorBlock;
import net.evo_mc.warframes.block.shared.WarframeShiftableBlock;
import net.evo_mc.warframes.block.shared.WarframeSideShiftableBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@Mod.EventBusSubscriber(modid = "warframes", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class WarframeToolTooltips {

    private static final String MOD_ID = "warframes";
    private static final String KEY_PREFIX = "tooltip.warframes.";

    private WarframeToolTooltips() {
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent pEvent) {
        Block block = Block.byItem(pEvent.getItemStack().getItem());
        if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(MOD_ID)) {
            return;
        }
        List<Component> tooltip = pEvent.getToolTip();
        String toolKey = getToolKey(block);
        if (toolKey != null) {
            addLine(tooltip, toolKey);
        }
        if (block instanceof WarframeFuelTankable && WarframeFuelTankProperties.wariumLoaded()) {
            addLine(tooltip, "fuel_tank_hint");
        }
    }

    private static void addLine(List<Component> pTooltip, String pKey) {
        pTooltip.add(getInsertIndex(pTooltip), Component.translatable(KEY_PREFIX + pKey).withStyle(ChatFormatting.GRAY));
    }

    @Nullable
    private static String getToolKey(Block pBlock) {
        String key;
        if (pBlock instanceof WarframeDoorBlock || pBlock instanceof WarframeHalfDoorBlock) {
            key = "shift_door";
        } else if (pBlock instanceof WarframeSideShiftableBlock) {
            key = "shift_sideways";
        } else if (pBlock instanceof WarframeShiftableBlock) {
            key = "shift_vertical";
        } else if (pBlock instanceof WarframeQuarterPanelBlock || pBlock instanceof WarframeHalfPanelBlock
                || pBlock instanceof WarframeBoardBlock) {
            key = "remove_panel";
        } else {
            key = null;
        }
        return key;
    }

    private static int getInsertIndex(List<Component> pTooltip) {
        int index = Math.min(1, pTooltip.size());
        for (int i = 0; i < pTooltip.size(); i++) {
            if (pTooltip.get(i).getContents() instanceof TranslatableContents contents
                    && contents.getKey().startsWith(KEY_PREFIX)) {
                index = i + 1;
            }
        }
        return index;
    }
}
