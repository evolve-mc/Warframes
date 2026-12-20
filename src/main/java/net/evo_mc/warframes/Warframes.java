package net.evo_mc.warframes;


import net.evo_mc.warframes.block.layer.WarframeHalfLayerBlock;
import net.evo_mc.warframes.block.basic.WarframeBoardBlock;
import net.evo_mc.warframes.block.basic.WarframeHalfPanelBlock;
import net.evo_mc.warframes.block.basic.WarframeQuarterPanelBlock;
import net.evo_mc.warframes.block.shared.WarframeMimicable;
import net.evo_mc.warframes.client.renderer.*;
import net.evo_mc.warframes.registry.ModBlocks;
import net.evo_mc.warframes.block.custom.*;
import net.evo_mc.warframes.registry.ModBlockEntities;
import net.evo_mc.warframes.block.entity.WarframeMimicBlockEntity;
import net.evo_mc.warframes.block.entity.WarframeMultiMimicBlockEntity;
import net.evo_mc.warframes.config.WarframesServerConfig;
import net.evo_mc.warframes.registry.ModCreativeModeTabs;
import net.evo_mc.warframes.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.RegistryObject;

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