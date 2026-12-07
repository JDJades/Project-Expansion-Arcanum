package com.wjx.forge.projectexa.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.mojang.blaze3d.platform.InputConstants;
import com.wjx.forge.projectexa.gui.container.TransmutationShiftProtection;
import com.wjx.forge.projectexa.net.PacketHandler;
import com.wjx.forge.projectexa.net.packets.to_server.PacketTransmutationQuickMove;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MultiPlayerGameMode.class)
public abstract class TransmutationQuickMoveInputMixin {
    @WrapOperation(method = "handleInventoryMouseClick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;clicked(IILnet/minecraft/world/inventory/ClickType;Lnet/minecraft/world/entity/player/Player;)V"))
    private void projectexa$applyCtrlToClick(AbstractContainerMenu menu, int slotIndex, int button, ClickType type,
                                            Player player, Operation<Void> original,
                                            @Share("bypassProtection") LocalBooleanRef bypassProtection) {
        if (type == ClickType.QUICK_MOVE && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            Slot source = TransmutationShiftProtection.findPlayerSlot(player, slotIndex);
            long window = Minecraft.getInstance().getWindow().getWindow();
            if (source != null && (InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_CONTROL)
                    || InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_CONTROL))
                    && TransmutationShiftProtection.protects(player, source)) {
                bypassProtection.set(true);
                TransmutationShiftProtection.withoutProtection(source,
                        () -> original.call(menu, slotIndex, button, type, player));
                return;
            }
        }
        original.call(menu, slotIndex, button, type, player);
    }

    @WrapOperation(method = "handleInventoryMouseClick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void projectexa$sendCtrlClick(ClientPacketListener connection, Packet<?> packet, Operation<Void> original,
                                         @Share("bypassProtection") LocalBooleanRef bypassProtection) {
        if (bypassProtection.get() && packet instanceof ServerboundContainerClickPacket click) {
            PacketHandler.sendToServer(new PacketTransmutationQuickMove(click));
            return;
        }
        original.call(connection, packet);
    }
}
