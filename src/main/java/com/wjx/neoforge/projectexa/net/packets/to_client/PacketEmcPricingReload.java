package com.wjx.neoforge.projectexa.net.packets.to_client;

import com.wjx.neoforge.projectexa.Main;
import com.wjx.neoforge.projectexa.gui.container.ContainerEmcPricing;
import com.wjx.neoforge.projectexa.net.packets.IPacket;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketEmcPricingReload(int containerId, Stage stage, long elapsedMillis) implements IPacket {
    public static final Type<PacketEmcPricingReload> TYPE = new Type<>(Main.rl("emc_pricing_reload"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PacketEmcPricingReload> STREAM_CODEC =
            StreamCodec.ofMember(PacketEmcPricingReload::encode, PacketEmcPricingReload::decode);

    @Override
    public Type<PacketEmcPricingReload> type() {
        return TYPE;
    }

    public PacketEmcPricingReload(int containerId, Stage stage) {
        this(containerId, stage, 0);
    }

    @Override
    public void handle(IPayloadContext context) {
        if (context.player().containerMenu instanceof ContainerEmcPricing menu && menu.containerId == containerId) {
            menu.acceptReloadStage(stage, elapsedMillis);
        }
    }

    private void encode(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeEnum(stage);
        buffer.writeVarLong(elapsedMillis);
    }

    private static PacketEmcPricingReload decode(RegistryFriendlyByteBuf buffer) {
        return new PacketEmcPricingReload(buffer.readVarInt(), buffer.readEnum(Stage.class), buffer.readVarLong());
    }

    public enum Stage {
        PREPARING(0), MAPPING(1), SYNCING(2), COMPLETE(3), FAILED(0);

        private final int completedSteps;

        Stage(int completedSteps) {
            this.completedSteps = completedSteps;
        }

        public int completedSteps() {
            return completedSteps;
        }

        public boolean isFinished() {
            return this == COMPLETE || this == FAILED;
        }
    }
}
