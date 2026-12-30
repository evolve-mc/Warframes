package net.evo_mc.warframes;


import net.evo_mc.warframes.client.renderer.*;
import net.evo_mc.warframes.registry.ModBlocks;
import net.evo_mc.warframes.block.custom.*;
import net.evo_mc.warframes.registry.ModBlockEntities;
import net.evo_mc.warframes.config.WarframesServerConfig;
import net.evo_mc.warframes.registry.ModCreativeModeTabs;
import net.evo_mc.warframes.registry.ModItems;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(Warframes.MOD_ID)
public class Warframes {
    public static final String MOD_ID = "warframes";


    public Warframes(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();

        ModCreativeModeTabs.register(modEventBus);

        ModItems.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);



        modEventBus.addListener(this::addCreative);
        modEventBus.addListener(this::commonSetup);

        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, WarframesServerConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(WarframeFuelMassProvider::register);
    }


    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if(event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.WRENCH);
        }
    }


}