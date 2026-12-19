package com.wjx.forge.projectexa.util;

import com.wjx.forge.projectexa.Main;
import com.wjx.forge.projectexa.net.PacketHandler;
import com.wjx.forge.projectexa.net.packets.to_server.PacketOpenArcaneTransmutationTablet;
import com.wjx.forge.projectexa.net.packets.to_server.PacketOpenEmcPricing;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import static com.wjx.forge.projectexa.util.ClientKeyMappings.OPEN_ARCANE_TRANSMUTATION_TABLE;
import static com.wjx.forge.projectexa.util.ClientKeyMappings.OPEN_EMC_PRICING;

@Mod.EventBusSubscriber(modid = Main.MOD_ID, value = Dist.CLIENT)
public final class ClientKeyHandler {
    private ClientKeyHandler() {
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        if (event.getAction() == GLFW.GLFW_REPEAT && OPEN_EMC_PRICING.matches(event.getKey(), event.getScanCode())) {
            OPEN_EMC_PRICING.consumeClick();
            return;
        }
        if (event.getAction() == GLFW.GLFW_REPEAT
                && OPEN_ARCANE_TRANSMUTATION_TABLE.matches(event.getKey(), event.getScanCode())) {
            OPEN_ARCANE_TRANSMUTATION_TABLE.consumeClick();
            return;
        }
        consumeOpenRequest();
    }

    @SubscribeEvent
    public static void onMouseInput(InputEvent.MouseButton.Post event) {
        consumeOpenRequest();
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        // Virtual controls can click the mapping without firing a keyboard or mouse event.
        if (event.phase == TickEvent.Phase.END) {
            consumeOpenRequest();
        }
    }

    private static void consumeOpenRequest() {
        if (OPEN_EMC_PRICING.consumeClick()) {
            while (OPEN_EMC_PRICING.consumeClick()) { }
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.screen == null) {
                PacketHandler.sendToServer(new PacketOpenEmcPricing());
            }
        }
        if (!OPEN_ARCANE_TRANSMUTATION_TABLE.consumeClick()) return;
        while (OPEN_ARCANE_TRANSMUTATION_TABLE.consumeClick()) {
            // Coalesce queued clicks into one menu request.
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.screen == null) {
            PacketHandler.sendToServer(new PacketOpenArcaneTransmutationTablet());
        }
    }
}
