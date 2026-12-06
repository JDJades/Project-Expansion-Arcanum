package com.wjx.forge.projectexa.net.packets.to_server;

import com.wjx.forge.projectexa.integrations.terracurio.TerraCurioRecipeIntegration;
import com.wjx.forge.projectexa.net.packets.IPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.network.NetworkEvent;

/** Requests missing materials for a server-owned workshop recipe. */
public record PacketTerraCurioRecipeTransmutation(ResourceLocation recipeTypeId, ResourceLocation recipeId) implements IPacket {
    @Override
    public void handle(NetworkEvent.Context context) {
        ServerPlayer player = context.getSender();
        if (player != null && (ModList.get().isLoaded("confluence") || ModList.get().isLoaded("terra_curio"))
                && PacketOpenArcaneTransmutationTablet.hasTablet(player)) {
            TerraCurioRecipeIntegration.transmute(player, recipeTypeId, recipeId);
        }
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(recipeTypeId);
        buffer.writeResourceLocation(recipeId);
    }

    public static PacketTerraCurioRecipeTransmutation decode(FriendlyByteBuf buffer) {
        return new PacketTerraCurioRecipeTransmutation(buffer.readResourceLocation(), buffer.readResourceLocation());
    }
}
