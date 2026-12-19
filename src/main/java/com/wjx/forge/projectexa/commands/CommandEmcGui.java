package com.wjx.forge.projectexa.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.wjx.forge.projectexa.gui.container.ContainerEmcPricing;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkHooks;

public final class CommandEmcGui {
    private CommandEmcGui() {}

    public static LiteralArgumentBuilder<CommandSourceStack> getArguments() {
        return Commands.literal("guiEMC")
                .requires(ContainerEmcPricing::canEdit)
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    open(player);
                    return 1;
                });
    }

    public static void open(ServerPlayer player) {
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (id, inventory, owner) -> new ContainerEmcPricing(id, inventory),
                Component.translatable("gui.projectexa.emc_pricing.title")));
    }
}
