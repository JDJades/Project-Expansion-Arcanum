package com.wjx.forge.projectexa.gui.container;

import com.wjx.forge.projectexa.config.Config;
import com.wjx.forge.projectexa.config.EmcClientState;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.gameObjs.container.slots.transmutation.SlotInput;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class TransmutationShiftProtection {
    private static final ThreadLocal<Slot> BYPASSED_SLOT = new ThreadLocal<>();

    private TransmutationShiftProtection() { }

    public static boolean protects(Player player, Slot source) {
        return BYPASSED_SLOT.get() != source && protectsStack(player, source.getItem());
    }

    public static boolean protectsStack(Player player, ItemStack stack) {
        boolean enabled = player.level().isClientSide ? EmcClientState.isEnchantedShiftProtectionEnabled()
                : Config.protectEnchantedShiftTransfers.get();
        return enabled && (stack.isEnchanted() || !EnchantedBookItem.getEnchantments(stack).isEmpty());
    }

    public static @Nullable Slot findPlayerSlot(Player player, int slotIndex) {
        AbstractContainerMenu menu = player.containerMenu;
        if (!(menu instanceof TransmutationContainer || menu instanceof ContainerArcaneTransmutationTablet)
                || slotIndex < 0 || slotIndex >= menu.slots.size()) {
            return null;
        }
        Slot slot = menu.getSlot(slotIndex);
        return slot.container == player.getInventory() && slot.isActive() ? slot : null;
    }

    public static void withoutProtection(Slot source, Runnable click) {
        Slot previous = BYPASSED_SLOT.get();
        BYPASSED_SLOT.set(source);
        try {
            click.run();
        } finally {
            if (previous == null) BYPASSED_SLOT.remove();
            else BYPASSED_SLOT.set(previous);
        }
    }

    public static ItemStack moveToInputSlots(Player player, Slot source, List<SlotInput> inputSlots) {
        if (!source.mayPickup(player)) return ItemStack.EMPTY;

        ItemStack stack = source.getItem();
        int remaining = stack.getCount();
        for (SlotInput input : inputSlots) {
            if (remaining == 0) break;
            if (input.isActive() && !input.hasItem()) {
                // Each ProjectE input slot holds one item. This path also accepts enchantments without EMC.
                input.set(stack.copyWithCount(1));
                remaining--;
            }
        }

        int moved = stack.getCount() - remaining;
        if (moved == 0) return ItemStack.EMPTY;
        ItemStack transferred = source.remove(moved);
        source.onTake(player, transferred);
        return transferred;
    }
}
