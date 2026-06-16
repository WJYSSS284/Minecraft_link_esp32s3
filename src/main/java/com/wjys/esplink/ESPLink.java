package com.wjys.esplink;

import com.mojang.logging.LogUtils;
import com.wjys.esplink.block.EspControllerBlock;
import com.wjys.esplink.block.EspControllerBlockEntity;
import com.wjys.esplink.block.EspControllerMenu;
import com.wjys.esplink.entity.EspCarEntity;
import com.wjys.esplink.item.RemoteControllerItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(ESPLink.MODID)
public class ESPLink {
    public static final String MODID = "esplink";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(BuiltInRegistries.MENU, MODID);

    // --- Blocks ---
    public static final DeferredBlock<EspControllerBlock> ESP_CONTROLLER_BLOCK = BLOCKS.register("esp_controller",
            () -> new EspControllerBlock(BlockBehaviour.Properties.of()
                    .strength(3f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    // --- Block Items ---
    public static final DeferredItem<BlockItem> ESP_CONTROLLER_ITEM = ITEMS.registerSimpleBlockItem("esp_controller", ESP_CONTROLLER_BLOCK);

    // --- Items ---
    public static final DeferredItem<RemoteControllerItem> REMOTE_CONTROLLER = ITEMS.register("remote_controller",
            () -> new RemoteControllerItem(new Item.Properties().stacksTo(1)));

    // --- Block Entities ---
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EspControllerBlockEntity>> ESP_CONTROLLER_BE =
            BLOCK_ENTITIES.register("esp_controller",
                    () -> BlockEntityType.Builder.of(EspControllerBlockEntity::new, ESP_CONTROLLER_BLOCK.get()).build(null));

    // --- Entities ---
    public static final DeferredHolder<EntityType<?>, EntityType<EspCarEntity>> ESP_CAR =
            ENTITY_TYPES.register("esp_car",
                    () -> EntityType.Builder.<EspCarEntity>of(EspCarEntity::new, MobCategory.MISC)
                            .sized(1.2f, 0.7f)
                            .clientTrackingRange(10)
                            .build("esp_car"));

    // --- Menu Types ---
    public static final DeferredHolder<MenuType<?>, MenuType<EspControllerMenu>> ESP_CONTROLLER_MENU =
            MENU_TYPES.register("esp_controller", () -> EspControllerMenu.TYPE);

    // --- Creative Tab ---
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ESPLINK_TAB = CREATIVE_MODE_TABS.register("esplink_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.esplink"))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> REMOTE_CONTROLLER.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(ESP_CONTROLLER_ITEM.get());
                        output.accept(REMOTE_CONTROLLER.get());
                    }).build());

    public ESPLink(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        MENU_TYPES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("ESP_Link mod initializing...");
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("ESP_Link ready on server");
    }
}
