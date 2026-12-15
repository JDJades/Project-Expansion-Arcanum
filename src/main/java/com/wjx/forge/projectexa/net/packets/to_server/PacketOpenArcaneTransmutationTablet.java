package com.wjx.forge.projectexa.net.packets.to_server;

import com.wjx.forge.projectexa.gui.container.ContainerArcaneTransmutationTablet;
import com.wjx.forge.projectexa.item.ItemArcaneTransmutationTablet;
import com.wjx.forge.projectexa.net.packets.IPacket;
import com.wjx.forge.projectexa.registries.Items;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.gameObjs.registries.PEItems;
import moze_intel.projecte.integration.IntegrationHelper;
import moze_intel.projecte.integration.curios.CuriosIntegration;
import moze_intel.projecte.utils.text.PELang;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;
import top.theillusivec4.curios.api.CuriosApi;

public record PacketOpenArcaneTransmutationTablet() implements IPacket {
    @Override
    public void handle(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || player.containerMenu instanceof TransmutationContainer
                || player.containerMenu instanceof ContainerArcaneTransmutationTablet) {
            return;
        }

        Item portableTablet = PEItems.TRANSMUTATION_TABLET.get();
        if (hasEquippedTablet(player, portableTablet)) {
            openPortableTablet(player, portableTablet);
        } else if (hasTablet(player)) {
            ItemArcaneTransmutationTablet.openFromInventory(player);
        } else if (hasTablet(player, portableTablet)) {
            openPortableTablet(player, portableTablet);
        }
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
    }

    public static PacketOpenArcaneTransmutationTablet decode(FriendlyByteBuf buffer) {
        return new PacketOpenArcaneTransmutationTablet();
    }

    public static boolean hasTablet(Player player) {
        if (player == null) return false;
        return hasTablet(player, Items.ARCANE_TRANSMUTATION_TABLET.get());
    }

    private static boolean hasTablet(Player player, Item tablet) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(tablet)) {
                return true;
            }
        }

        return ModList.get().isLoaded(IntegrationHelper.CURIO_MODID)
                && containsTablet(CuriosIntegration.getAll(player), tablet);
    }

    private static boolean containsTablet(IItemHandler stacks, Item tablet) {
        if (stacks == null) return false;
        for (int slot = 0; slot < stacks.getSlots(); slot++) {
            if (stacks.getStackInSlot(slot).is(tablet)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasEquippedTablet(Player player, Item tablet) {
        return ModList.get().isLoaded(IntegrationHelper.CURIO_MODID)
                && Curios.hasTabletInTabletSlot(player, tablet);
    }

    private static void openPortableTablet(ServerPlayer player, Item tablet) {
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (windowId, inventory, owner) -> new TransmutationContainer(windowId, inventory) {
                    @Override
                    public boolean stillValid(Player viewer) {
                        return hasEquippedTablet(viewer, tablet) || hasTablet(viewer, tablet);
                    }
                },
                PELang.TRANSMUTATION_TRANSMUTE.translate()),
                buffer -> buffer.writeBoolean(false));
    }

    private static final class Curios {
        private static boolean hasTabletInTabletSlot(Player player, Item tablet) {
            return CuriosApi.getCuriosInventory(player)
                    .resolve()
                    .flatMap(inventory -> inventory.getStacksHandler(ItemArcaneTransmutationTablet.CURIOS_SLOT))
                    .map(handler -> containsTablet(handler.getStacks(), tablet))
                    .orElse(false);
        }
    }
}
