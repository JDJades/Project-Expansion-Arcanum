package com.wjx.neoforge.projectexa.commands;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.wjx.neoforge.projectexa.Main;
import com.wjx.neoforge.projectexa.config.Config;
import com.wjx.neoforge.projectexa.gui.container.ContainerEmcPricing;
import com.wjx.neoforge.projectexa.net.packets.to_client.PacketEmcPricingReload.Stage;
import com.wjx.neoforge.projectexa.util.Lang;
import com.wjx.neoforge.projectexa.util.Util;
import moze_intel.projecte.emc.EMCMappingHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.MinecraftServer;

import java.util.function.Consumer;
import java.util.function.Supplier;

public final class CommandReloadEMC {
    private static final String NAME = "reloademc";
    private static final String COMMAND = "/" + CommandRegistry.COMMAND_BASE + " " + NAME;

    private CommandReloadEMC() {}

    public static LiteralArgumentBuilder<CommandSourceStack> getArguments() {
        return Commands.literal(NAME)
                .requires(CommandReloadEMC::canReload)
                .executes(ctx -> reloadWithProgress(ctx.getSource(), stage -> {}) >= 0 ? 1 : 0);
    }

    public static boolean canReload(CommandSourceStack source) {
        return Config.server.enableReloadEMCCommand.get() && Permissions.RELOAD_EMC.test(source);
    }

    public static Supplier<Component> reloadNotice(Supplier<Component> original) {
        if (!Config.server.enableReloadEMCCommand.get()) return original;
        return () -> Lang.Commands.RELOAD_NOTICE.translate(Component.literal(COMMAND)
                .withStyle(Util.suggestCommand(Style.EMPTY.withColor(ChatFormatting.RED), COMMAND)));
    }

    /** Returns the elapsed time in milliseconds, or -1 on failure. */
    public static long reloadWithProgress(CommandSourceStack source, Consumer<Stage> reportStage) {
        MinecraftServer server = source.getServer();
        source.sendSystemMessage(Lang.Commands.RELOAD_EMC_WARNING.translateColored(ChatFormatting.RED));
        source.sendSystemMessage(Lang.Commands.RELOADING_EMC.translate());
        try {
            long elapsed = Util.reloadEMC(server, reportStage);
            ContainerEmcPricing.onReload(server);
            source.sendSuccess(() -> Lang.Commands.RELOAD_EMC_SUCCESS.translate(
                    Component.literal(String.valueOf(EMCMappingHandler.getEmcMapSize())).withStyle(ChatFormatting.GREEN),
                    Component.literal(Long.toString(elapsed)).withStyle(ChatFormatting.GRAY)), true);
            return elapsed;
        } catch (RuntimeException error) {
            Main.Logger.error("Could not reload EMC values", error);
            source.sendFailure(Lang.Commands.RELOAD_EMC_FAIL.translateColored(ChatFormatting.RED));
            return -1;
        }
    }
}
