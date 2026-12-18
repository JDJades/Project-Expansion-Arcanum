package com.wjx.forge.projectexa.integrations.forgematica;

import com.wjx.forge.projectexa.net.PacketHandler;
import com.wjx.forge.projectexa.net.packets.to_server.PacketForgematicaTransmute;
import com.wjx.forge.projectexa.net.packets.to_server.PacketOpenArcaneTransmutationTablet;
import fi.dy.masa.litematica.config.Configs;
import fi.dy.masa.litematica.util.EntityUtils;
import fi.dy.masa.litematica.util.RayTraceUtils;
import fi.dy.masa.litematica.util.WorldUtils;
import fi.dy.masa.malilib.config.options.ConfigBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class ForgematicaEasyPlace {
    public static final ConfigBoolean AUTO_TRANSMUTE = new ConfigBoolean(
            "easyPlaceArcaneTransmute", false,
            "Use a carried Arcane Transmutation Tablet to supply missing materials. The printer requests up to 4 of one material at a time and works with Easy Place mode off.",
            "config.projectexa.easy_place_arcane_transmute.name");
    private static final long RESPONSE_TIMEOUT_MS = 5000;
    private static final long RETRY_DELAY_MS = 1000;
    private static boolean pending;
    private static BlockPos pendingPosition;
    private static long lastRequest;

    private ForgematicaEasyPlace() {}

    public static boolean request(ItemStack stack, BlockPos pos, Minecraft mc) {
        if (!Configs.Generic.EASY_PLACE_MODE.getBooleanValue() || !canTransmute(mc.player) || stack.isEmpty()
                || EntityUtils.getUsedHandForItem(mc.player, stack) != null
                || mc.player.getInventory().findSlotMatchingItem(stack) != -1) return false;
        if (!canRequest()) return pos.equals(pendingPosition);

        sendRequest(stack, 1, pos.immutable());
        return true;
    }

    private static boolean canTransmute(LocalPlayer player) {
        return AUTO_TRANSMUTE.getBooleanValue() && player != null && !player.isCreative() && !player.isSpectator()
                && player.containerMenu == player.inventoryMenu && PacketOpenArcaneTransmutationTablet.hasTablet(player);
    }

    private static boolean canRequest() {
        return System.currentTimeMillis() - lastRequest >= (pending ? RESPONSE_TIMEOUT_MS : RETRY_DELAY_MS);
    }

    static boolean printerEnabled(LocalPlayer player) {
        return Minecraft.getInstance().screen == null && canTransmute(player);
    }

    static boolean canSupplyPrinter(LocalPlayer player) {
        return canRequest() && player.getInventory().getFreeSlot() >= 0;
    }

    static void requestForPrinter(ItemStack stack, int amount) {
        // The printer scans again on its next tick. Only Easy Place needs a crosshair retry.
        if (canRequest()) sendRequest(stack, amount, null);
    }

    private static void sendRequest(ItemStack stack, int amount, BlockPos position) {
        pending = true;
        pendingPosition = position;
        lastRequest = System.currentTimeMillis();
        PacketHandler.sendToServer(new PacketForgematicaTransmute(
                List.of(new PacketForgematicaTransmute.Demand(stack.copyWithCount(1), amount, amount)), true));
    }

    public static void onResult(boolean success) {
        Minecraft mc = Minecraft.getInstance();
        BlockPos position = pendingPosition;
        pending = false;
        pendingPosition = null;
        if (!success) return;
        lastRequest = 0;
        if (position == null || mc.player == null || mc.level == null || mc.screen != null
                || !AUTO_TRANSMUTE.getBooleanValue() || !Configs.Generic.EASY_PLACE_MODE.getBooleanValue()) return;
        double range = Configs.Generic.EASY_PLACE_VANILLA_REACH.getBooleanValue() ? 4.5 : 6.0;
        RayTraceUtils.RayTraceWrapper trace = Configs.Generic.EASY_PLACE_FIRST.getBooleanValue()
                ? RayTraceUtils.getGenericTrace(mc.level, mc.player, range, true,
                        Configs.InfoOverlays.INFO_OVERLAYS_TARGET_FLUIDS.getBooleanValue(), false)
                : RayTraceUtils.getFurthestSchematicWorldTraceBeforeVanilla(mc.level, mc.player, range);
        if (trace != null && trace.getHitType() == RayTraceUtils.RayTraceWrapper.HitType.SCHEMATIC_BLOCK
                && position.equals(trace.getBlockHitResult().getBlockPos())) {
            WorldUtils.handleEasyPlace(mc);
        }
    }
}
