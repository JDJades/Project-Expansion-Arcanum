package com.wjx.forge.projectexa.mixin;

import com.wjx.forge.projectexa.gui.container.TransmutationShiftProtection;
import moze_intel.projecte.gameObjs.container.TransmutationContainer;
import moze_intel.projecte.gameObjs.container.slots.transmutation.SlotInput;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(TransmutationContainer.class)
public abstract class TransmutationContainerMixin {
    @Shadow(remap = false) @Final private List<SlotInput> inputSlots;

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void projectexa$protectEnchantedItems(Player player, int slotIndex, CallbackInfoReturnable<ItemStack> cir) {
        TransmutationContainer menu = (TransmutationContainer) (Object) this;
        Slot source = menu.tryGetSlot(slotIndex);
        if (source != null && source.container == player.getInventory() && source.hasItem()
                && TransmutationShiftProtection.protects(player, source)) {
            cir.setReturnValue(TransmutationShiftProtection.moveToInputSlots(player, source, inputSlots));
        }
    }
}
