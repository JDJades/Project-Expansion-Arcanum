package com.wjx.neoforge.projectexa.gui;

import com.wjx.neoforge.projectexa.Main;
import com.wjx.neoforge.projectexa.config.Config;
import com.wjx.neoforge.projectexa.util.EMCFormat;
import com.wjx.neoforge.projectexa.util.Lang;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.capabilities.PECapabilities;
import moze_intel.projecte.utils.text.ILangEntry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.common.TranslatableEnum;
import net.neoforged.neoforge.event.level.LevelEvent;

import javax.annotation.Nullable;
import java.math.BigInteger;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Main.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class EMCDisplay {
    public static final Overlay INSTANCE = new Overlay();
    private static boolean openEditor;
    private static BigInteger emc = BigInteger.ZERO;
    private static final BigInteger[] history = new BigInteger[]{BigInteger.ZERO, BigInteger.ZERO};
    private static BigInteger lastEMC = BigInteger.ZERO;
    private static int tick = 0;
    private static int repeatedFailures = 0;

    private static @Nullable LocalPlayer getPlayer() {
        return Minecraft.getInstance().player;
    }

    @SubscribeEvent
    public static void registerCommands(RegisterClientCommandsEvent event) {
        for (String root : new String[]{"pex", "projectexa", "projectexpansion", "px"}) {
            event.getDispatcher().register(Commands.literal(root)
                    .then(Commands.literal("emcdisplay").executes(context -> {
                        // The chat screen closes after submitting the command.
                        openEditor = true;
                        return 1;
                    })));
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        LocalPlayer player = getPlayer();
        if (openEditor) {
            openEditor = false;
            if (player != null) Minecraft.getInstance().setScreen(new Editor());
        }
        if (!Config.client.Spec.isLoaded() || !Config.client.emcDisplay.get()) return;
        tick++;
        if (player != null && tick >= 20) {
            tick = 0;
            IKnowledgeProvider provider = player.getCapability(PECapabilities.KNOWLEDGE_CAPABILITY);
            if (provider == null) {
                ++repeatedFailures;
                if (repeatedFailures < 10) {
                    Main.Logger.warn("Failed to get provider in EMCDisplay");
                } else if (repeatedFailures == 10) {
                    Main.Logger.error("Failed to get provider in EMCDisplay 10 times in a row, assuming error and no longer logging.");
                }
                return;
            }

            repeatedFailures = 0;
            emc = provider.getEmc();
            history[1] = history[0];
            history[0] = emc.subtract(lastEMC);
            lastEMC = emc;
        }
    }

    private static void reset() {
        emc = lastEMC = BigInteger.ZERO;
        tick = 0;
    }

    @SubscribeEvent
    public static void clientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        if (!Config.client.emcDisplay.get()) return;
        reset();
    }

    @SubscribeEvent
    public static void onWorldUnload(LevelEvent.Unload event) {
        if (!Config.client.emcDisplay.get()) return;
        reset();
    }

    @EventBusSubscriber(modid = Main.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Overlay implements LayeredDraw.Layer {
        @SubscribeEvent
        public static void onRegisterLayers(RegisterGuiLayersEvent event) {
            event.registerAboveAll(Main.rl("emc_display"), INSTANCE);
        }

        @Override
        public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
            Minecraft mc = Minecraft.getInstance();
            if (!Config.client.Spec.isLoaded() || !Config.client.emcDisplay.get()
                    || mc.options.hideGui || mc.screen instanceof Editor) return;
            String label = text();
            int x = displayX(graphics.guiWidth() - mc.font.width(label));
            int y = displayY(graphics.guiHeight() - mc.font.lineHeight);
            graphics.drawString(mc.font, label, x, y, 0xFFFFFF);
        }
    }

    private static String text() {
        BigInteger avg = history[0].add(history[1]);
        String label = "EMC: " + EMCFormat.format(emc);
        if (avg.signum() == 0) return label;
        return label + " " + (avg.signum() > 0 ? ChatFormatting.GREEN + "+" : ChatFormatting.RED + "-")
                + EMCFormat.format(avg.abs()) + "/s";
    }

    private static int displayX(int maxX) {
        int offset = Math.min(maxX, Config.client.emcDisplayOffsetX.get());
        return Math.max(0, Config.client.emcDisplayPosition.get().isRight() ? maxX - offset : offset);
    }

    private static int displayY(int maxY) {
        int offset = Math.min(maxY, Config.client.emcDisplayOffsetY.get());
        return Math.max(0, Config.client.emcDisplayPosition.get().isBottom() ? maxY - offset : offset);
    }

    private static final class Editor extends Screen {
        private boolean dragging;
        private int grabX, grabY;
        private int left, top;

        private Editor() {
            super(Component.translatable("gui.projectexa.emc_display_editor"));
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(font, Component.translatable("gui.projectexa.emc_display_drag"),
                    width / 2, height / 2 - 20, 0xFFFFFF);
            String label = text();
            if (!dragging) {
                left = displayX(width - font.width(label));
                top = displayY(height - font.lineHeight);
            }
            graphics.fill(left - 2, top - 2, left + font.width(label) + 2, top + font.lineHeight + 2, 0x99000000);
            graphics.drawString(font, label, left, top, 0xFFFFFF);
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button == 0 && mouseX >= left && mouseX < left + font.width(text())
                    && mouseY >= top && mouseY < top + font.lineHeight) {
                dragging = true;
                grabX = (int) mouseX - left;
                grabY = (int) mouseY - top;
                return true;
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }

        @Override
        public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
            if (dragging && button == 0) {
                left = Math.max(0, Math.min(width - font.width(text()), (int) mouseX - grabX));
                top = Math.max(0, Math.min(height - font.lineHeight, (int) mouseY - grabY));
                return true;
            }
            return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        }

        @Override
        public boolean mouseReleased(double mouseX, double mouseY, int button) {
            if (button == 0 && dragging) {
                savePosition();
                return true;
            }
            return super.mouseReleased(mouseX, mouseY, button);
        }

        private void savePosition() {
            dragging = false;
            int maxX = Math.max(0, width - font.width(text()));
            int maxY = Math.max(0, height - font.lineHeight);
            left = Math.min(left, maxX);
            top = Math.min(top, maxY);
            boolean right = left > maxX / 2;
            boolean bottom = top > maxY / 2;
            Config.client.emcDisplayPosition.set(bottom
                    ? (right ? EmcDisplayPosition.BOTTOM_RIGHT : EmcDisplayPosition.BOTTOM_LEFT)
                    : (right ? EmcDisplayPosition.TOP_RIGHT : EmcDisplayPosition.TOP_LEFT));
            Config.client.emcDisplayOffsetX.set(right ? maxX - left : left);
            Config.client.emcDisplayOffsetY.set(bottom ? maxY - top : top);
            Config.client.Spec.save();
        }

        @Override
        public void onClose() {
            if (dragging) savePosition();
            super.onClose();
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }

    public enum EmcDisplayPosition implements TranslatableEnum, ILangEntry {
        TOP_LEFT(Lang.Configuration.EMC_DISPLAY_POSITION_TOP_LEFT, true, true),
        TOP_RIGHT(Lang.Configuration.EMC_DISPLAY_POSITION_TOP_RIGHT, true, false),
        BOTTOM_LEFT(Lang.Configuration.EMC_DISPLAY_POSITION_BOTTOM_LEFT, false, true),
        BOTTOM_RIGHT(Lang.Configuration.EMC_DISPLAY_POSITION_BOTTOM_RIGHT, false, false);

        private final ILangEntry translation;
        private final boolean top;
        private final boolean left;

        EmcDisplayPosition(ILangEntry translation, boolean top, boolean left) {
            this.translation = translation;
            this.top = top;
            this.left = left;
        }

        @Override
        public Component getTranslatedName() {
            return this.translation.translate();
        }

        @Override
        public String getTranslationKey() {
            return this.translation.getTranslationKey();
        }

        public boolean isTop() {
            return top;
        }

        public boolean isBottom() {
            return !top;
        }

        public boolean isLeft() {
            return left;
        }

        public boolean isRight() {
            return !left;
        }
    }
}

