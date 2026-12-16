package com.wjx.neoforge.projectexa.gui.container;

import com.mojang.serialization.JsonOps;
import com.wjx.neoforge.projectexa.Main;
import com.wjx.neoforge.projectexa.commands.CommandReloadEMC;
import com.wjx.neoforge.projectexa.net.packets.to_client.PacketEmcPricingPage;
import com.wjx.neoforge.projectexa.net.packets.to_client.PacketEmcPricingPreview;
import com.wjx.neoforge.projectexa.net.packets.to_client.PacketEmcPricingReload;
import com.wjx.neoforge.projectexa.net.packets.to_client.PacketEmcPricingReload.Stage;
import com.wjx.neoforge.projectexa.registries.MenuTypes;
import com.wjx.neoforge.projectexa.util.EmcResetPreview;
import moze_intel.projecte.PEPermissions;
import moze_intel.projecte.api.nss.NSSItem;
import moze_intel.projecte.api.proxy.IEMCProxy;
import moze_intel.projecte.config.CustomEMCParser;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

public final class ContainerEmcPricing extends ContainerBase {
    public static final int INVENTORY_X = 130;
    public static final int INVENTORY_Y = 166;
    public static final int PAGE_SIZE = 8;
    public static final int MAX_ITEM_KEY_LENGTH = 8192;

    // One list per logical server, shared by operators and kept when they close the menu.
    private static final Map<MinecraftServer, Map<NSSItem, PendingChange>> PENDING =
            Collections.synchronizedMap(new WeakHashMap<>());

    private int page;
    private int total;
    private List<Change> changes = List.of();
    private Component status = Component.empty();
    private PacketEmcPricingPreview receivedPreview;
    private @Nullable Stage reloadStage;
    private Stage reloadWorkStage = Stage.PREPARING;
    private long reloadStageChangedAt;
    private long reloadElapsedMillis;
    private NSSItem previewedItem;
    private long previewedPrice;

    public ContainerEmcPricing(int id, Inventory inventory) {
        super(MenuTypes.EMC_PRICING.get(), id, inventory);
        addPlayerInventory(INVENTORY_X, INVENTORY_Y);
    }

    public static boolean canEdit(CommandSourceStack source) {
        return PEPermissions.COMMAND.test(source) && PEPermissions.COMMAND_SET_EMC.test(source)
                && CommandReloadEMC.canReload(source);
    }

    @Override
    public boolean stillValid(Player player) {
        return player == playerInv.player
                && (!(player instanceof ServerPlayer serverPlayer) || canEdit(serverPlayer.createCommandSourceStack()));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = tryGetSlot(index);
        if (slot == null || !slot.hasItem() || !stillValid(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int mainInventorySize = 27;
        boolean moved = index < mainInventorySize
                ? moveItemStackTo(stack, mainInventorySize, slots.size(), false)
                : moveItemStackTo(stack, 0, mainInventorySize, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }

    public void showPage(ServerPlayer player, int requestedPage) {
        var pending = pending(player.server);
        page = Math.max(0, Math.min(requestedPage, lastPage(pending.size())));
        List<Change> entries = pending.values().stream().skip((long) page * PAGE_SIZE).limit(PAGE_SIZE)
                .map(PendingChange::change).toList();
        PacketDistributor.sendToPlayer(player, new PacketEmcPricingPage(containerId, page, pending.size(), entries, status));
    }

    public void previewReset(ServerPlayer player, ItemStack stack, long requestId) {
        previewedItem = null;
        long price = PacketEmcPricingPreview.FAILED;
        if (!canReset(player)) {
            price = PacketEmcPricingPreview.DENIED;
        } else if (!stack.isEmpty()) {
            NSSItem key = NSSItem.createItem(stack);
            if (keyLength(key, player.registryAccess()) <= MAX_ITEM_KEY_LENGTH) {
                try {
                    price = Math.max(0, EmcResetPreview.calculate(player.server, stack, key));
                    previewedItem = key;
                    previewedPrice = price;
                } catch (RuntimeException error) {
                    Main.Logger.error("Could not preview EMC after resetting {}", key, error);
                }
            }
        }
        PacketDistributor.sendToPlayer(player, new PacketEmcPricingPreview(containerId, requestId, price));
    }

    private static boolean canReset(ServerPlayer player) {
        return PEPermissions.COMMAND_RESET_EMC.test(player.createCommandSourceStack());
    }

    public void record(ServerPlayer player, ItemStack stack, long price, boolean reload, boolean reset) {
        if (stack.isEmpty() || price < 0) {
            reportRecordFailure(player, "invalid", reload);
            return;
        }

        ItemStack target = stack.copyWithCount(1);
        NSSItem key = NSSItem.createItem(target);
        if (keyLength(key, player.registryAccess()) > MAX_ITEM_KEY_LENGTH) {
            reportRecordFailure(player, "invalid", reload);
            return;
        }

        var pending = pending(player.server);
        PendingChange existing = pending.get(key);
        if (reset && !canReset(player)) {
            reportRecordFailure(player, "reset_denied", reload);
            return;
        }
        if (reset && !(key.equals(previewedItem) && price == previewedPrice)
                && !(existing != null && existing.change().reset() && price == existing.change().newPrice())) {
            reportRecordFailure(player, "reset_refresh", reload);
            return;
        }
        try {
            long oldPrice = IEMCProxy.INSTANCE.getValue(target);
            Long previousOverride = configuredPrice(key);
            if (existing != null && Objects.equals(previousOverride, existing.recordedOverride())) {
                previousOverride = existing.previousOverride();
            }
            if (reset) {
                CustomEMCParser.removeFromFile(key);
            } else {
                CustomEMCParser.addToFile(key, price);
            }
            CustomEMCParser.flush(player.registryAccess());
            pending.put(key, new PendingChange(new Change(target, oldPrice, price, reset), previousOverride));
        } catch (RuntimeException error) {
            Main.Logger.error("Could not record a custom EMC value", error);
            reportRecordFailure(player, "record_failed", reload);
            return;
        }
        if (reload) {
            reload(player);
        } else {
            status = message("recorded");
            updateViewers(player.server);
        }
    }

    public void cancel(ServerPlayer player, ItemStack stack, long expectedPrice, boolean reset) {
        if (stack.isEmpty()) {
            return;
        }
        NSSItem key = NSSItem.createItem(stack);
        var pending = pending(player.server);
        PendingChange entry = pending.get(key);
        if (entry == null || entry.change().newPrice() != expectedPrice || entry.change().reset() != reset) {
            showPage(player, page);
            return;
        }

        try {
            // A ProjectE command may have changed this override after it was recorded here.
            if (Objects.equals(configuredPrice(key), entry.recordedOverride())) {
                if (entry.previousOverride() == null) {
                    CustomEMCParser.removeFromFile(key);
                } else {
                    CustomEMCParser.addToFile(key, entry.previousOverride());
                }
                CustomEMCParser.flush(player.registryAccess());
            }
        } catch (RuntimeException error) {
            Main.Logger.error("Could not cancel a pending EMC change", error);
            report(player, "cancel_failed");
            return;
        }
        pending.remove(key);
        status = message("cancelled");
        updateViewers(player.server);
    }

    public static int keyLength(NSSItem key, HolderLookup.Provider registries) {
        return NSSItem.CODEC.codec().encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), key)
                .result().map(json -> json.toString().length()).orElse(Integer.MAX_VALUE);
    }

    private static @Nullable Long configuredPrice(NSSItem key) {
        var entries = CustomEMCParser.currentEntries.entries();
        return entries.containsKey(key) ? entries.getLong(key) : null;
    }

    public void reload(ServerPlayer player) {
        long elapsedMillis = CommandReloadEMC.reloadWithProgress(player.createCommandSourceStack().withSuppressedOutput(),
                stage -> sendReloadStage(player, stage));
        boolean applied = elapsedMillis >= 0 && pending(player.server).isEmpty();
        report(player, applied ? "reloaded" : "reload_failed");
        Stage result = applied ? Stage.COMPLETE : Stage.FAILED;
        PacketDistributor.sendToPlayer(player, new PacketEmcPricingReload(containerId, result, applied ? elapsedMillis : 0));
    }

    public static void onReload(MinecraftServer server) {
        var pending = pending(server);
        pending.entrySet().removeIf(entry -> Objects.equals(configuredPrice(entry.getKey()),
                entry.getValue().recordedOverride()));
        updateViewers(server);
    }

    private static Map<NSSItem, PendingChange> pending(MinecraftServer server) {
        return PENDING.computeIfAbsent(server, ignored -> new LinkedHashMap<>());
    }

    private static void updateViewers(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.containerMenu instanceof ContainerEmcPricing menu && menu.stillValid(player)) {
                menu.showPage(player, menu.page);
            }
        }
    }

    private void report(ServerPlayer player, String key) {
        status = message(key);
        showPage(player, page);
    }

    private void reportRecordFailure(ServerPlayer player, String key, boolean reload) {
        report(player, key);
        if (reload) {
            sendReloadStage(player, Stage.FAILED);
        }
    }

    private void sendReloadStage(ServerPlayer player, Stage stage) {
        PacketDistributor.sendToPlayer(player, new PacketEmcPricingReload(containerId, stage));
    }

    private static Component message(String key) {
        return Component.translatable("gui.projectexa.emc_pricing." + key);
    }

    public void acceptPage(int page, int total, List<Change> changes, Component status) {
        this.page = page;
        this.total = total;
        this.changes = changes;
        this.status = status;
    }

    public void acceptPreview(PacketEmcPricingPreview result) {
        receivedPreview = result;
    }

    public @Nullable PacketEmcPricingPreview takePreview() {
        PacketEmcPricingPreview result = receivedPreview;
        receivedPreview = null;
        return result;
    }

    public void acceptReloadStage(Stage stage, long elapsedMillis) {
        reloadStage = stage;
        reloadElapsedMillis = elapsedMillis;
        reloadStageChangedAt = Util.getMillis();
        if (!stage.isFinished()) {
            reloadWorkStage = stage;
        }
    }

    public @Nullable Stage reloadStage() {
        return reloadStage;
    }

    public long reloadStageChangedAt() {
        return reloadStageChangedAt;
    }

    public long reloadElapsedMillis() {
        return reloadElapsedMillis;
    }

    public Stage reloadWorkStage() {
        return reloadWorkStage;
    }

    public boolean isReloading() {
        return reloadStage != null && !reloadStage.isFinished();
    }

    public int page() {
        return page;
    }

    public int total() {
        return total;
    }

    public static int lastPage(int total) {
        return Math.max(0, (total - 1) / PAGE_SIZE);
    }

    public List<Change> changes() {
        return changes;
    }

    public Component status() {
        return status;
    }

    public record Change(ItemStack item, long oldPrice, long newPrice, boolean reset) {}

    private record PendingChange(Change change, @Nullable Long previousOverride) {
        private @Nullable Long recordedOverride() {
            return change.reset() ? null : change.newPrice();
        }
    }
}
