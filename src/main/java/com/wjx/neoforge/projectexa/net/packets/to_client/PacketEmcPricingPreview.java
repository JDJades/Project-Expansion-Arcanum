package com.wjx.neoforge.projectexa.net.packets.to_client;

import com.wjx.neoforge.projectexa.Main;
import com.wjx.neoforge.projectexa.gui.container.ContainerEmcPricing;
import com.wjx.neoforge.projectexa.net.packets.IPacket;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketEmcPricingPreview(int containerId, long requestId, long price) implements IPacket {
    public static final Type<PacketEmcPricingPreview> TYPE = new Type<>(Main.rl("emc_pricing_preview"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PacketEmcPricingPreview> STREAM_CODEC =
            StreamCodec.ofMember(PacketEmcPricingPreview::encode, PacketEmcPricingPreview::decode);

    @Override
    public Type<PacketEmcPricingPreview> type() {
        return TYPE;
    }

    public static final long FAILED = -1;
    public static final long DENIED = -2;

    @Override
    public void handle(IPayloadContext context) {
        if (context.player().containerMenu instanceof ContainerEmcPricing menu && menu.containerId == containerId) {
            menu.acceptPreview(this);
        }
    }

    private void encode(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeLong(requestId);
        buffer.writeLong(price);
    }

    private static PacketEmcPricingPreview decode(RegistryFriendlyByteBuf buffer) {
        return new PacketEmcPricingPreview(buffer.readVarInt(), buffer.readLong(), buffer.readLong());
    }
}
