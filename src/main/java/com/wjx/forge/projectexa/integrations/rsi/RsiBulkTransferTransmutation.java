package com.wjx.forge.projectexa.integrations.rsi;

import com.huanghuang.rsintegration.api.transfer.RSIContainerTransferProcessors;
import com.huanghuang.rsintegration.api.transfer.RSIContainerTransferProcessors.CommitResult;
import com.huanghuang.rsintegration.api.transfer.RSIContainerTransferProcessors.Consumption;
import com.huanghuang.rsintegration.api.transfer.RSIContainerTransferProcessors.Context;
import com.huanghuang.rsintegration.api.transfer.RSIContainerTransferProcessors.Modifier;
import com.wjx.forge.projectexa.Main;
import com.wjx.forge.projectexa.config.Config;
import com.wjx.forge.projectexa.gui.container.TransmutationShiftProtection;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.api.proxy.IEMCProxy;
import moze_intel.projecte.emc.nbt.NBTManager;
import moze_intel.projecte.gameObjs.items.Tome;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.math.BigInteger;
import java.util.Optional;

final class RsiBulkTransferTransmutation {
    private static final ResourceLocation ID = Main.rl("arcane_transmutation");

    private RsiBulkTransferTransmutation() {}

    static void register() {
        if (!RSIContainerTransferProcessors.register(ID, RsiBulkTransferTransmutation::prepare)) {
            Main.Logger.warn("RSI bulk transfer processor {} is already registered", ID);
        }
    }

    private static Optional<Consumption> prepare(Context context, ItemStack offered) {
        var modifiers = context.modifiers();
        if (modifiers.contains(Modifier.SHIFT)) return Optional.empty();
        boolean bypassEnchantedProtection = modifiers.contains(Modifier.SPACE);

        ServerPlayer player = context.player();
        if (sellValue(player, offered, bypassEnchantedProtection) <= 0 || RsiEmcMaterialSource.provider(player) == null) {
            return Optional.empty();
        }
        return Optional.of(new Sale(player, offered.getCount(), bypassEnchantedProtection));
    }

    private static long sellValue(ServerPlayer player, ItemStack stack, boolean bypassEnchantedProtection) {
        if (!Config.rsiBulkTransferAutoTransmute.get() || stack.isEmpty()
                || (!bypassEnchantedProtection && TransmutationShiftProtection.protectsStack(player, stack))
                || stack.getItem() instanceof Tome
                || stack.getCapability(PECapabilities.EMC_HOLDER_ITEM_CAPABILITY).isPresent()) return 0;
        return IEMCProxy.INSTANCE.getSellValue(stack);
    }

    private record Sale(ServerPlayer player, int count, boolean bypassEnchantedProtection) implements Consumption {
        @Override
        public CommitResult commit(ItemStack detached) {
            if (detached.getCount() != count) return CommitResult.DECLINED;

            IKnowledgeProvider provider;
            BigInteger newBalance;
            try {
                long value = sellValue(player, detached, bypassEnchantedProtection);
                if (value <= 0) return CommitResult.DECLINED;
                provider = RsiEmcMaterialSource.provider(player);
                if (provider == null) return CommitResult.DECLINED;
                BigInteger earned = BigInteger.valueOf(value).multiply(BigInteger.valueOf(detached.getCount()));
                newBalance = provider.getEmc().add(earned);
            } catch (RuntimeException | LinkageError | AssertionError failure) {
                Main.Logger.warn("Could not check an RSI bulk transfer sale for {}", player.getUUID(), failure);
                return CommitResult.DECLINED;
            }

            // RSI stops the batch if the balance write throws and the outcome is unknown.
            provider.setEmc(newBalance);
            syncSale(player, provider, detached);
            return CommitResult.CONSUMED;
        }
    }

    private static void syncSale(ServerPlayer player, IKnowledgeProvider provider, ItemStack stack) {
        // Keep synchronization or learning failures separate from an already credited sale.
        try {
            provider.syncEmc(player);
        } catch (RuntimeException | LinkageError | AssertionError failure) {
            Main.Logger.warn("Could not sync EMC after an RSI bulk transfer sale for {}", player.getUUID(), failure);
        }
        try {
            ItemInfo raw = ItemInfo.fromStack(stack);
            RsiCraftingKnowledge.learnAndSync(player, provider, raw, NBTManager.getPersistentInfo(raw));
        } catch (RuntimeException | LinkageError | AssertionError failure) {
            Main.Logger.warn("Could not learn an item after an RSI bulk transfer sale for {}", player.getUUID(), failure);
        }
    }
}
