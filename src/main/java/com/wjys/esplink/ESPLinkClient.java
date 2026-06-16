package com.wjys.esplink;

import com.wjys.esplink.block.EspControllerMenu;
import com.wjys.esplink.entity.EspCarModel;
import com.wjys.esplink.entity.EspCarRenderer;
import com.wjys.esplink.screen.EspControllerScreen;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@Mod(value = ESPLink.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = ESPLink.MODID, value = Dist.CLIENT)
public class ESPLinkClient {
    public ESPLinkClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        ESPLink.LOGGER.info("ESP_Link client initializing...");
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(EspControllerMenu.TYPE, EspControllerScreen::new);
    }

    @SubscribeEvent
    static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ESPLink.ESP_CAR.get(), EspCarRenderer::new);
    }

    @SubscribeEvent
    static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(EspCarModel.LAYER, EspCarModel::createBodyLayer);
    }
}
