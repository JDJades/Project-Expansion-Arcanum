package com.wjx.neoforge.projectexa.events;

import com.wjx.neoforge.projectexa.Main;
import com.wjx.neoforge.projectexa.block.BlockCompactSun;
import com.wjx.neoforge.projectexa.registries.Advancements;
import com.wjx.neoforge.projectexa.registries.DamageSources;
import com.wjx.neoforge.projectexa.registries.Items;
import com.wjx.neoforge.projectexa.util.SunExposureHelper;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;

@EventBusSubscriber(modid = Main.MOD_ID)
public class ServerEvents {
    static final ArrayList<SunExposureTimer> timers = new ArrayList<>();

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (ServerPlayer player: event.getServer().getPlayerList().getPlayers()) {
            if (player.isCreative() || player.gameMode.getGameModeForPlayer().equals(GameType.SPECTATOR)) continue;
            handleSunExposure(event, player);
            handleWeighedDown(event, player);
        }
    }

    private static void handleWeighedDown(@SuppressWarnings("unused") ServerTickEvent.Post event, ServerPlayer player) {
        int protectionAmount = SunExposureHelper.getProtectionAmount(player);
        int protectionLevel = SunExposureHelper.getProtectionLevel(player);

        boolean hasCompactSun = player.isHolding(Items.COMPACT_SUN.get());

        if (protectionAmount >= 100) return;

        if(!hasCompactSun) {
            for (ItemStack stack : player.getInventory().items) {
                if (stack.getItem() == Items.COMPACT_SUN.get()) {
                    hasCompactSun = true;
                    break;
                }
            }
        }

        if (hasCompactSun) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 3 - protectionLevel, false, false));
        }
    }

    private static int getFireTime(ServerPlayer player) {
        int time = 10;
        int protectionLevel = SunExposureHelper.getProtectionLevel(player);
        if (protectionLevel > 0) {
            time -= 2 + (2 * protectionLevel);
        }

        return time;
    }

    private static void handleSunExposure(ServerTickEvent.Post event, ServerPlayer player) {
        Block block = SunExposureRay.pick(player);
        if (!(block instanceof BlockCompactSun)) {
            boolean applyEffects = false;
            for (var iterator = timers.iterator(); iterator.hasNext();) {
                SunExposureTimer timer = iterator.next();
                if (timer.player != player) continue;
                applyEffects |= timer.over();
                iterator.remove();
            }
            if (applyEffects) {
                int fireTime = getFireTime(player);
                if (fireTime != 0) player.setRemainingFireTicks(fireTime);
            }
            return;
        }

        SunExposureTimer timer = SunExposureTimer.addOrIncrement(player, block);
        if (!timer.over() || SunExposureHelper.getProtectionAmount(player) >= 100) return;

        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 50, 0, false, false));
        // Prevent fire damage while looking at the sun.
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 2, 0, false, false));
        player.setRemainingFireTicks(2);
        if (timer.time() % 15 == 0) {
            DamageSources damage = DamageSources.fromServer(event.getServer());
            player.hurt(damage.stareAtSun(), player.getMaxHealth() * 0.4f);
        }
        AdvancementHolder advancement = event.getServer().getAdvancements().get(Advancements.BLINDED_BY_THE_LIGHT);
        if (advancement != null) {
            player.getAdvancements().award(advancement, "blinded_by_the_light");
        }
    }

    public record SunExposureTimer(int time, ServerPlayer player, Block block) {
        public void increment() {
            SunExposureTimer newTimer = new SunExposureTimer(time + 1, player, block);
            timers.remove(this);
            timers.add(newTimer);
        }

        @SuppressWarnings("unused")
        public void reset() {
            timers.remove(this);
        }

        public boolean over() {
            return time >= 60;
        }

        public static SunExposureTimer addOrIncrement(ServerPlayer player, Block block) {
            for (SunExposureTimer timer: timers) {
                if (timer.player == player && timer.block == block) {
                    timer.increment();
                    return timer;
                }
            }
            SunExposureTimer newTimer = new SunExposureTimer(1, player, block);
            timers.add(newTimer);
            return newTimer;
        }
    }
}
