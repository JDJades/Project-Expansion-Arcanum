package com.wjx.neoforge.projectexa.net.packets.to_server;

import com.wjx.neoforge.projectexa.Main;
import com.wjx.neoforge.projectexa.gui.container.ContainerEmcPricing;
import com.wjx.neoforge.projectexa.net.packets.IPacket;
import com.wjx.neoforge.projectexa.net.packets.to_client.PacketEmcPricingReload;
import com.wjx.neoforge.projectexa.net.packets.to_client.PacketEmcPricingReload.Stage;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record PacketEmcPricingAction(int containerId, Action action, int page, ItemStack target, long price)
        implements IPacket {
    public static final Type<PacketEmcPricingAction> TYPE = new Type<>(Main.rl("emc_pricing_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PacketEmcPricingAction> STREAM_CODEC =
            StreamCodec.ofMember(PacketEmcPricingAction::encode, PacketEmcPricingAction::decode);

    @Override
    public Type<PacketEmcPricingAction> type() {
        return TYPE;
    }

    public static PacketEmcPricingAction page(int containerId, int page) {
        return new PacketEmcPricingAction(containerId, Action.PAGE, page, ItemStack.EMPTY, 0);
    }

    public static PacketEmcPricingAction reload(int containerId) {
        return new PacketEmcPricingAction(containerId, Action.RELOAD, 0, ItemStack.EMPTY, 0);
    }

    public static PacketEmcPricingAction record(int containerId, ItemStack target, long price, boolean reload, boolean reset) {
        Action action;
        if (reset) {
            action = reload ? Action.RESET_AND_RELOAD : Action.RESET;
        } else {
            action = reload ? Action.RECORD_AND_RELOAD : Action.RECORD;
        }
        return new PacketEmcPricingAction(containerId, action, 0, target, price);
    }

    public static PacketEmcPricingAction cancel(int containerId, ItemStack target, long price, boolean reset) {
        return new PacketEmcPricingAction(containerId, reset ? Action.CANCEL_RESET : Action.CANCEL, 0, target, price);
    }

    public static PacketEmcPricingAction preview(int containerId, ItemStack target, long requestId) {
        return new PacketEmcPricingAction(containerId, Action.PREVIEW_RESET, 0, target, requestId);
    }

    @Override
    public void handle(IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !(player.containerMenu instanceof ContainerEmcPricing menu)
                || menu.containerId != containerId) {
            return;
        }
        if (!menu.stillValid(player)) {
            if (action == Action.RELOAD || action == Action.RECORD_AND_RELOAD || action == Action.RESET_AND_RELOAD) {
                context.reply(new PacketEmcPricingReload(containerId, Stage.FAILED));
            }
            return;
        }
        switch (action) {
            case PAGE -> menu.showPage(player, page);
            case RELOAD -> menu.reload(player);
            case RECORD, RECORD_AND_RELOAD -> menu.record(player, target, price, action == Action.RECORD_AND_RELOAD, false);
            case RESET, RESET_AND_RELOAD -> menu.record(player, target, price, action == Action.RESET_AND_RELOAD, true);
            case CANCEL, CANCEL_RESET -> menu.cancel(player, target, price, action == Action.CANCEL_RESET);
            case PREVIEW_RESET -> menu.previewReset(player, target, price);
        }
    }

    private void encode(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(containerId);
        buffer.writeEnum(action);
        switch (action) {
            case PAGE -> buffer.writeVarInt(page);
            case RELOAD -> {}
            default -> {
                ItemStack.STREAM_CODEC.encode(buffer, target);
                buffer.writeLong(price);
            }
        }
    }

    private static PacketEmcPricingAction decode(RegistryFriendlyByteBuf buffer) {
        int containerId = buffer.readVarInt();
        Action action = buffer.readEnum(Action.class);
        return switch (action) {
            case PAGE -> page(containerId, buffer.readVarInt());
            case RELOAD -> reload(containerId);
            default -> new PacketEmcPricingAction(containerId, action, 0, ItemStack.STREAM_CODEC.decode(buffer), buffer.readLong());
        };
    }

    public enum Action {
        PAGE, RELOAD, RECORD, RECORD_AND_RELOAD, CANCEL, PREVIEW_RESET, RESET, RESET_AND_RELOAD, CANCEL_RESET
    }
}
