package com.wjx.forge.projectexa.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.wjx.forge.projectexa.integrations.forgematica.ForgematicaPrinterGuide;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Pseudo
@Mixin(targets = "me.aleksilassila.litematica.printer.guides.Guide", remap = false)
public abstract class ForgematicaPrinterGuideMixin implements ForgematicaPrinterGuide {
    @Shadow protected abstract List<ItemStack> getRequiredItems();
    @Shadow public abstract boolean canExecute(LocalPlayer player);

    @Unique private boolean projectexa$missingItem;
    @Unique private ItemStack projectexa$preview;

    @ModifyReturnValue(method = "playerHasRightItem", at = @At("RETURN"), remap = false)
    private boolean projectexa$rememberMissingItem(boolean available) {
        projectexa$missingItem = !available;
        return available;
    }

    @Override
    public List<ItemStack> projectexa$missingItems() {
        return projectexa$missingItem ? getRequiredItems() : List.of();
    }

    @Override
    public boolean projectexa$canExecuteWith(LocalPlayer player, ItemStack stack) {
        // Run the guide's placement checks without changing the inventory or queuing actions.
        projectexa$preview = stack;
        try {
            return canExecute(player);
        } finally {
            projectexa$preview = null;
        }
    }

    @ModifyReturnValue(method = "getSlotWithItem", at = @At("RETURN"), remap = false)
    private int projectexa$previewSlot(int slot, LocalPlayer player, ItemStack stack) {
        return slot == -1 && projectexa$preview != null && ItemStack.isSameItemSameTags(stack, projectexa$preview)
                ? player.getInventory().getFreeSlot() : slot;
    }
}
