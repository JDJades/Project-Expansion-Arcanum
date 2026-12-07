package com.wjx.forge.projectexa.net.packets.to_server;

import com.wjx.forge.projectexa.gui.container.TransmutationShiftProtection;
import com.wjx.forge.projectexa.net.packets.IPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.network.NetworkEvent;

public record PacketTransmutationQuickMove(ServerboundContainerClickPacket click) implements IPacket {
    @Override
    public void handle(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player == null || player.containerMenu.containerId != click.getContainerId()
                || click.getClickType() != ClickType.QUICK_MOVE || click.getButtonNum() != 0) {
            return;
        }
        Slot source = TransmutationShiftProtection.findPlayerSlot(player, click.getSlotNum());
        if (source != null) {
            // Use the normal server handler for click validation and inventory synchronization.
            TransmutationShiftProtection.withoutProtection(source, () -> click.handle(player.connection));
        }
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        click.write(buffer);
    }

    public static PacketTransmutationQuickMove decode(FriendlyByteBuf buffer) {
        return new PacketTransmutationQuickMove(new ServerboundContainerClickPacket(buffer));
    }
}
