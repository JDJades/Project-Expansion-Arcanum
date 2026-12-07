package com.wjx.forge.projectexa.config;

import com.wjx.forge.projectexa.Main;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client input remains untouched until the server has supplied its setting. */
@Mod.EventBusSubscriber(modid = Main.MOD_ID, value = Dist.CLIENT)
public final class EmcClientState {
    private static volatile boolean jeiRetrievalEnabled;
    private static volatile boolean worldPickEnabled;
    private static volatile boolean enchantedShiftProtectionEnabled;

    private EmcClientState() { }
    public static boolean isJeiRetrievalEnabled() { return jeiRetrievalEnabled; }
    public static boolean isWorldPickEnabled() { return worldPickEnabled; }
    public static boolean isEnchantedShiftProtectionEnabled() { return enchantedShiftProtectionEnabled; }

    public static void update(boolean jeiRetrieval, boolean worldPick, boolean enchantedShiftProtection) {
        jeiRetrievalEnabled = jeiRetrieval;
        worldPickEnabled = worldPick;
        enchantedShiftProtectionEnabled = enchantedShiftProtection;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        update(false, false, false);
    }
}
