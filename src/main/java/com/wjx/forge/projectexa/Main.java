package com.wjx.forge.projectexa;

import com.wjx.forge.projectexa.config.Config;
import com.wjx.forge.projectexa.config.ClientConfig;
import com.wjx.forge.projectexa.events.RepairTalismanEvents;
import com.wjx.forge.projectexa.integrations.rsi.RsiCompatibility;
import com.wjx.forge.projectexa.integrations.rsi.RsiCraftingKnowledge;
import com.wjx.forge.projectexa.integrations.rsi.RsiEmcMaterialSource;
import com.wjx.forge.projectexa.integrations.rsi.RsiItemRetrieval;
import com.wjx.forge.projectexa.item.ItemPersonalEmcWarehouse;
import com.wjx.forge.projectexa.net.PacketHandler;
import com.wjx.forge.projectexa.net.packets.to_client.PacketEmcConfig;
import com.wjx.forge.projectexa.registries.*;
import com.wjx.forge.projectexa.util.*;
import moze_intel.projecte.integration.IntegrationHelper;
import moze_intel.projecte.integration.curios.CuriosIntegration;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.minecraftforge.items.IItemHandler;
import org.apache.logging.log4j.LogManager;

import java.util.Objects;

@Mod(Main.MOD_ID)
public class Main {

    public static final String MOD_ID = "projectexa";
    @SuppressWarnings("unused")
    public static final org.apache.logging.log4j.Logger Logger = LogManager.getLogger();

    private PacketEmcConfig lastEmcConfig;

    public Main(FMLJavaModLoadingContext context) {
        PacketHandler.register();
        IEventBus bus = context.getModEventBus();
        BlockEntityTypes.Registry.register(bus);
        Blocks.Registry.register(bus);
        Enchantments.Registry.register(bus);
        Items.Registry.register(bus);
        SoundEvents.Registry.register(bus);
        MenuTypes.Registry.register(bus);
        CreativeTabs.Registry.register(bus);
        MinecraftForge.EVENT_BUS.addListener(this::serverTick);
        MinecraftForge.EVENT_BUS.addListener(this::onPlayerLogin);
        if (ModList.get().isLoaded("touhou_little_maid")) {
            MinecraftForge.EVENT_BUS.register(RepairTalismanEvents.class);
        }
        context.registerConfig(ModConfig.Type.COMMON, Config.Spec, "project-expansion.toml");
        context.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC, "projectexa-client.toml");
        bus.addListener(this::onCommonSetup);

        Fuel.registerAll();
        Matter.registerAll();
        Star.registerAll();
        AdvancedAlchemicalChest.register();
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        if (RsiCompatibility.isAvailable()) {
            event.enqueueWork(() -> {
                RsiEmcMaterialSource.register();
                RsiCompatibility.registerAutoEatFoodSourceIfAvailable();
                RsiCompatibility.registerContainerTransferProcessorIfAvailable();
                RsiCraftingKnowledge.register();
                RsiItemRetrieval.register();
            });
        }
    }

    private void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketHandler.sendTo(currentEmcConfig(), player);
        }
    }

    private static PacketEmcConfig currentEmcConfig() {
        return new PacketEmcConfig(Config.enableJeiEmcRetrieval.get(), Config.enableWorldEmcPick.get(),
                Config.protectEnchantedShiftTransfers.get());
    }

    private void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        PacketEmcConfig emcConfig = currentEmcConfig();
        if (!emcConfig.equals(lastEmcConfig)) {
            lastEmcConfig = emcConfig;
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
                PacketHandler.sendTo(emcConfig, player);
            }
        }
        AlchemicalCollectionCollector.process();
        for (ServerPlayer player : ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayers()) {
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (stack.getItem() instanceof ItemPersonalEmcWarehouse
                        && ItemPersonalEmcWarehouse.isBound(stack)
                        && ItemPersonalEmcWarehouse.refreshAvailability(stack)) {
                    player.getInventory().setChanged();
                    player.connection.send(new ClientboundContainerSetSlotPacket(
                            ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0, i, stack));
                }
                if (stack.getItem().equals(Items.INFINITE_FUEL.get())) {
                    stack.getOrCreateTag().putUUID(TagNames.OWNER, player.getUUID());
                    continue;
                }
                boolean hasEnch = EnchantmentHelper.getTagEnchantmentLevel(Enchantments.ALCHEMICAL_COLLECTION.get(), stack) > 0;
                if(hasEnch && !stack.getOrCreateTag().contains(TagNames.ALCHEMICAL_COLLECTION_ENABLED)) {
                    stack.getOrCreateTag().putBoolean(TagNames.ALCHEMICAL_COLLECTION_ENABLED, true);
                }
            }
            if (ModList.get().isLoaded(IntegrationHelper.CURIO_MODID)) {
                IItemHandler curios = CuriosIntegration.getAll(player);
                if (curios != null) {
                    for (int slot = 0; slot < curios.getSlots(); slot++) {
                        ItemStack stack = curios.getStackInSlot(slot);
                        if (stack.getItem() instanceof ItemPersonalEmcWarehouse
                                && ItemPersonalEmcWarehouse.isBound(stack)) {
                            ItemPersonalEmcWarehouse.refreshAvailability(stack);
                        }
                    }
                }
            }
        }
    }

    public static ResourceLocation rl(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
