package com.wjx.forge.projectexa.integrations.forgematica;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public interface ForgematicaPrinterGuide {
    List<ItemStack> projectexa$missingItems();

    boolean projectexa$canExecuteWith(LocalPlayer player, ItemStack stack);
}
