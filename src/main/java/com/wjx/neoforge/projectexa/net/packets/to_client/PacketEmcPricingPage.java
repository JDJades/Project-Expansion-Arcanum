package com.wjx.neoforge.projectexa.net.packets.to_client;

import com.wjx.neoforge.projectexa.Main;
import com.wjx.neoforge.projectexa.gui.container.ContainerEmcPricing;
import com.wjx.neoforge.projectexa.gui.container.ContainerEmcPricing.Change;
import com.wjx.neoforge.projectexa.net.packets.IPacket;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record PacketEmcPricingPage(int containerId, int page, int total, List<Change> changes, Component status)
        implements IPacket {
    public static final Type<PacketEmcPricingPage> TYPE = new Type<>(Main.rl("emc_pricing_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PacketEmcPricingPage> STREAM_CODEC =
            StreamCodec.ofMember(PacketEmcPricingPage::encode, PacketEmcPricingPage::decode);

    @Override
    public Type<PacketEmcPricingPage> type() {
        return TYPE;
    }

    @Override
    public void handle(IPayloadContext context) {
        if (context.player().containerMenu instanceof ContainerEmcPricing menu && menu.containerId == containerId) {
            menu.acceptPage(page, total, changes, status);
        }
    }

    private void encode(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeVarInt(page);
        buffer.writeVarInt(total);
        buffer.writeVarInt(changes.size());
        for (Change change : changes) {
            ItemStack.STREAM_CODEC.encode(buffer, change.item());
            buffer.writeLong(change.oldPrice());
            buffer.writeLong(change.newPrice());
            buffer.writeBoolean(change.reset());
        }
        ComponentSerialization.STREAM_CODEC.encode(buffer, status);
    }

    private static PacketEmcPricingPage decode(RegistryFriendlyByteBuf buffer) {
        int containerId = buffer.readVarInt();
        int page = buffer.readVarInt();
        int total = buffer.readVarInt();
        int size = buffer.readVarInt();
        if (size < 0 || size > ContainerEmcPricing.PAGE_SIZE) {
            throw new DecoderException("Invalid EMC pricing page size: " + size);
        }
        List<Change> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            entries.add(new Change(ItemStack.STREAM_CODEC.decode(buffer), buffer.readLong(), buffer.readLong(), buffer.readBoolean()));
        }
        return new PacketEmcPricingPage(containerId, page, total, entries, ComponentSerialization.STREAM_CODEC.decode(buffer));
    }
}
