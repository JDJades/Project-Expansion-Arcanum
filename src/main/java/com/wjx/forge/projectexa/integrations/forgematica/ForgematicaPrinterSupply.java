package com.wjx.forge.projectexa.integrations.forgematica;

import com.wjx.forge.projectexa.net.packets.to_server.PacketForgematicaTransmute;
import com.wjx.forge.projectexa.util.Util;
import me.aleksilassila.litematica.printer.SchematicBlockState;
import me.aleksilassila.litematica.printer.config.Configs;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.proxy.IEMCProxy;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;

/** One instance per printer. A scan starts only after the previous action queue drains. */
public final class ForgematicaPrinterSupply {
    private static final int RETRY_TICKS = 5;
    private record Attempt(BlockState before, BlockState target, int retryAt) {}

    private final Map<BlockPos, Attempt> attempts = new HashMap<>();
    private BlockPos queuedPos;
    private BlockState queuedBefore;
    private BlockState queuedTarget;
    private boolean enabled;
    private IKnowledgeProvider knowledge;
    private ItemStack material;
    private BlockPos lastCounted;
    private int count;
    private int limit;

    public void begin(LocalPlayer player) {
        enabled = Configs.INTERACT_BLOCKS.getBooleanValue() && ForgematicaEasyPlace.printerEnabled(player);
        knowledge = enabled && ForgematicaEasyPlace.canSupplyPrinter(player) ? Util.getKnowledgeProvider(player) : null;
        material = ItemStack.EMPTY;
        lastCounted = null;
        count = 0;
        limit = PacketForgematicaTransmute.MAX_PLACEMENT_BATCH;
        if (!enabled) {
            attempts.clear();
        } else {
            attempts.values().removeIf(attempt -> player.tickCount >= attempt.retryAt());
            // Start the retry delay after the action queue drains, regardless of printingInterval.
            if (queuedPos != null && player.level().getBlockState(queuedPos) == queuedBefore) {
                attempts.put(queuedPos, new Attempt(queuedBefore, queuedTarget, player.tickCount + RETRY_TICKS));
            }
        }
        queuedPos = null;
    }

    public boolean waitingForPlacement(SchematicBlockState state) {
        Attempt attempt = attempts.get(state.blockPos);
        return attempt != null && attempt.before() == state.currentState && attempt.target() == state.targetState;
    }

    public void queuedPlacement(SchematicBlockState state) {
        if (!enabled) return;
        queuedPos = state.blockPos.immutable();
        queuedBefore = state.currentState;
        queuedTarget = state.targetState;
    }

    public void consider(ForgematicaPrinterGuide guide, LocalPlayer player, BlockPos pos) {
        // All alternative guides for a position are visited together.
        if (knowledge == null || count >= limit || pos.equals(lastCounted)) return;
        for (ItemStack stack : guide.projectexa$missingItems()) {
            int capacity = capacityFor(player, stack);
            if (capacity <= count || !guide.projectexa$canExecuteWith(player, stack)) continue;
            material = stack;
            limit = capacity;
            lastCounted = pos.immutable();
            count++;
            return;
        }
    }

    private int capacityFor(LocalPlayer player, ItemStack stack) {
        if (!material.isEmpty()) return ItemStack.isSameItemSameTags(material, stack) ? limit : 0;
        // Skip empty-hand interactions and tools such as axes and hoes.
        if (stack.isEmpty() || stack.isDamageableItem() || ItemStack.isSameItem(player.getOffhandItem(), stack)) return 0;
        ItemStack output = Util.cleanStack(stack);
        if (!ItemStack.isSameItemSameTags(stack, output) || !knowledge.hasKnowledge(output)) return 0;
        long cost = IEMCProxy.INSTANCE.getValue(output);
        if (cost <= 0) return 0;
        int affordable = Util.safeIntValue(knowledge.getEmc().max(BigInteger.ZERO).divide(BigInteger.valueOf(cost)));
        return Math.min(limit, Math.min(output.getMaxStackSize(), affordable));
    }

    public void finish() {
        if (count > 0) ForgematicaEasyPlace.requestForPrinter(material, count);
    }
}
