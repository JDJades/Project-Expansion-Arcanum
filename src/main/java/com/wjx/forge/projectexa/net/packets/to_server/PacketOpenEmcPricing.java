package com.wjx.forge.projectexa.net.packets.to_server;

import com.wjx.forge.projectexa.commands.CommandEmcGui;
import com.wjx.forge.projectexa.gui.container.ContainerEmcPricing;
import com.wjx.forge.projectexa.net.packets.IPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record PacketOpenEmcPricing() implements IPacket {
    @Override
    public void handle(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null && ContainerEmcPricing.canEdit(player.createCommandSourceStack())) {
            CommandEmcGui.open(player);
        }
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
    }

    public static PacketOpenEmcPricing decode(FriendlyByteBuf buffer) {
        return new PacketOpenEmcPricing();
    }
}
