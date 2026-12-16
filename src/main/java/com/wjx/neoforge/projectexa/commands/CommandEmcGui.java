package com.wjx.neoforge.projectexa.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.wjx.neoforge.projectexa.gui.container.ContainerEmcPricing;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;

public final class CommandEmcGui {
    private CommandEmcGui() {}

    public static LiteralArgumentBuilder<CommandSourceStack> getArguments() {
        return Commands.literal("guiEMC")
                .requires(ContainerEmcPricing::canEdit)
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    player.openMenu(new SimpleMenuProvider(
                            (id, inventory, owner) -> new ContainerEmcPricing(id, inventory),
                            Component.translatable("gui.projectexa.emc_pricing.title")));
                    return 1;
                });
    }
}
