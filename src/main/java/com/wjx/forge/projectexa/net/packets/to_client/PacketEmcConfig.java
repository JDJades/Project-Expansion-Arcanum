package com.wjx.forge.projectexa.net.packets.to_client;

import com.wjx.forge.projectexa.config.EmcClientState;
import com.wjx.forge.projectexa.net.packets.IPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public record PacketEmcConfig(boolean jeiRetrievalEnabled, boolean worldPickEnabled,
                             boolean enchantedShiftProtectionEnabled) implements IPacket {
    @Override
    public void handle(NetworkEvent.Context context) {
        EmcClientState.update(jeiRetrievalEnabled, worldPickEnabled, enchantedShiftProtectionEnabled);
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(jeiRetrievalEnabled);
        buffer.writeBoolean(worldPickEnabled);
        buffer.writeBoolean(enchantedShiftProtectionEnabled);
    }

    public static PacketEmcConfig decode(FriendlyByteBuf buffer) {
        return new PacketEmcConfig(buffer.readBoolean(), buffer.readBoolean(), buffer.readBoolean());
    }
}
