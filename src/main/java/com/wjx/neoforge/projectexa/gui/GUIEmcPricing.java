package com.wjx.neoforge.projectexa.gui;

import com.wjx.neoforge.projectexa.gui.EmcPricingWarnings.Severity;
import com.wjx.neoforge.projectexa.gui.EmcPricingWarnings.Warning;
import com.wjx.neoforge.projectexa.gui.container.ContainerEmcPricing;
import com.wjx.neoforge.projectexa.gui.container.ContainerEmcPricing.Change;
import com.wjx.neoforge.projectexa.net.packets.to_client.PacketEmcPricingPreview;
import com.wjx.neoforge.projectexa.net.packets.to_client.PacketEmcPricingReload.Stage;
import com.wjx.neoforge.projectexa.net.packets.to_server.PacketEmcPricingAction;
import moze_intel.projecte.api.proxy.IEMCProxy;
import moze_intel.projecte.emc.EMCMappingHandler;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class GUIEmcPricing extends AbstractContainerScreen<ContainerEmcPricing> {
    // Layout, relative to leftPos/topPos. The sidebar and the editor share one window.
    private static final int WIDTH = 306;
    private static final int HEIGHT = 250;
    private static final int HEADER_HEIGHT = 22;
    private static final int SIDE_WIDTH = 116;
    private static final int CONTENT_X = ContainerEmcPricing.INVENTORY_X;
    private static final int CONTENT_WIDTH = 162;
    private static final int CARD_Y = 28;
    private static final int CARD_HEIGHT = 38;
    private static final int TARGET_X = CONTENT_X + 10;
    private static final int TARGET_Y = CARD_Y + 11;
    private static final int CARD_TEXT_X = CONTENT_X + 36;
    private static final int CARD_TEXT_WIDTH = CONTENT_WIDTH - 36 - 7;
    private static final int FIELD_Y = 71;
    private static final int FIELD_HEIGHT = 18;
    private static final int FIELD_WIDTH = CONTENT_WIDTH - FIELD_HEIGHT - 4;
    private static final int STATUS_Y = 93;
    private static final int ACTIONS_Y = 104;
    private static final int WARNING_Y = 126;
    private static final int WARNING_HEIGHT = 25;
    private static final int ROW_X = 6;
    private static final int ROW_WIDTH = SIDE_WIDTH - 12;
    private static final int ROW_START = 44;
    private static final int ROW_HEIGHT = 20;
    private static final int CANCEL_SIZE = 11;
    private static final int PAGER_Y = 208;
    private static final int RELOAD_POPUP_MARGIN = 8;
    private static final int RELOAD_POPUP_HEIGHT = 27;
    private static final long RELOAD_MIN_LOADING_MS = 350;
    private static final long RELOAD_RESULT_MS = 1600;
    private static final long RELOAD_SLIDE_MS = 200;
    private static final String EMC_SUFFIX = "EMC";

    // Palette.
    private static final int BORDER = 0xFF2C3242;
    private static final int SIDEBAR = 0xFF14171F;
    private static final int MAIN = 0xFF1A1E28;
    private static final int HEADER = 0xFF1F2430;
    private static final int DIVIDER = 0xFF2A3040;
    private static final int CARD = 0xFF222838;
    private static final int CARD_HOVER = 0xFF2C3346;
    private static final int SLOT = 0xFF10131A;
    private static final int TEXT = 0xFFE7EAF0;
    private static final int TEXT_2 = 0xFFA3ABBD;
    private static final int TEXT_3 = 0xFF6C7488;
    private static final int ACCENT = 0xFF8B5CF6;
    private static final int ACCENT_HOVER = 0xFFA07CFA;
    private static final int GOLD = 0xFFF5C451;
    private static final int SUCCESS = 0xFF4ADE80;
    private static final int ERROR = 0xFFF87171;
    private static final int WARN = 0xFFFBBF24;
    private static final int INFO = 0xFF60A5FA;
    private static final int CYAN = 0xFF67E8F9;

    private final NumberFormat numbers = NumberFormat.getIntegerInstance(Locale.ROOT);
    private final FlatButton[] cancelButtons = new FlatButton[ContainerEmcPricing.PAGE_SIZE];
    private ItemStack target = ItemStack.EMPTY;
    private EditBox priceBox;
    private FlatButton record;
    private FlatButton recordAndReload;
    private FlatButton reset;
    private FlatButton previousPage;
    private FlatButton nextPage;
    private FlatButton reload;
    private boolean pickingWithMouse;
    private boolean resetSelected;
    private boolean waitingForPreview;
    private long previewRequestId;
    private Component previewStatus;
    private long reloadStartedAt;
    private List<Warning> warnings = List.of();
    private int warningIndex;
    private ItemStack checkedTarget = ItemStack.EMPTY;
    private long checkedPrice = Long.MIN_VALUE;
    private boolean checkedReset;
    private int checkedLoadIndex = -1;

    public GUIEmcPricing(ContainerEmcPricing menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
    }

    @Override
    protected void init() {
        String input = priceBox == null ? "" : priceBox.getValue();
        super.init();

        int fieldX = leftPos + CONTENT_X;
        int fieldY = topPos + FIELD_Y;
        int suffixWidth = font.width(EMC_SUFFIX) + 6;
        priceBox = addRenderableWidget(new EditBox(font, fieldX + 6, fieldY + 5,
                FIELD_WIDTH - 12 - suffixWidth, 10, text("new_price")));
        priceBox.setBordered(false);
        priceBox.setTextColor(TEXT);
        priceBox.setHint(colored(text("new_price_hint"), TEXT_3));
        priceBox.setMaxLength(64);
        priceBox.setFilter(value -> value.chars().allMatch(character -> character >= '0' && character <= '9'));
        priceBox.setValue(input);
        priceBox.setResponder(value -> {
            clearResetPreview();
            updateButtons();
        });

        reset = addRenderableWidget(new FlatButton(fieldX + CONTENT_WIDTH - FIELD_HEIGHT, fieldY,
                FIELD_HEIGHT, FIELD_HEIGHT, text("reset"), Tone.SECONDARY, button -> requestResetPreview())
                .icon(GUIEmcPricing::drawResetIcon).tip(text("reset")));
        record = addRenderableWidget(new FlatButton(leftPos + CONTENT_X, topPos + ACTIONS_Y, 79, 18,
                text("record"), Tone.SECONDARY, button -> submit(false)));
        recordAndReload = addRenderableWidget(new FlatButton(leftPos + CONTENT_X + 83, topPos + ACTIONS_Y, 79, 18,
                text("record_and_reload"), Tone.PRIMARY, button -> submit(true)));

        previousPage = addRenderableWidget(new FlatButton(leftPos + ROW_X, topPos + PAGER_Y, 16, 16,
                Component.literal("<"), Tone.GHOST, button -> turnPage(-1))
                .icon((graphics, x, y, color) -> drawChevron(graphics, x, y, color, true)));
        nextPage = addRenderableWidget(new FlatButton(leftPos + ROW_X + ROW_WIDTH - 16, topPos + PAGER_Y, 16, 16,
                Component.literal(">"), Tone.GHOST, button -> turnPage(1))
                .icon((graphics, x, y, color) -> drawChevron(graphics, x, y, color, false)));
        reload = addRenderableWidget(new FlatButton(leftPos + ROW_X, topPos + PAGER_Y + 20, ROW_WIDTH, 16,
                text("reload"), Tone.SECONDARY, button -> requestReload()));
        addRenderableWidget(new FlatButton(leftPos + WIDTH - 19, topPos + 4, 14, 14,
                CommonComponents.GUI_DONE, Tone.GHOST, button -> onClose()).icon(GUIEmcPricing::drawCross));

        for (int row = 0; row < cancelButtons.length; row++) {
            int index = row;
            cancelButtons[row] = addRenderableWidget(new FlatButton(
                    leftPos + ROW_X + ROW_WIDTH - CANCEL_SIZE - 3, changeRowY(row) + 4, CANCEL_SIZE, CANCEL_SIZE,
                    text("cancel"), Tone.DANGER, button -> cancelChange(index))
                    .icon(GUIEmcPricing::drawCross).tip(text("cancel")));
        }
        updateButtons();
        updateWarnings();
        requestPage(menu.page());
    }

    public Rect2i getChangesArea() {
        return new Rect2i(leftPos, topPos, SIDE_WIDTH, imageHeight);
    }

    public void selectFromJei(ItemStack stack) {
        pickingWithMouse = true;
        selectItem(stack);
    }

    private void selectItem(ItemStack stack) {
        if (!stack.isEmpty()) {
            long price = IEMCProxy.INSTANCE.getValue(stack);
            selectItem(stack, price > 0 ? Long.toString(price) : "");
        }
    }

    private void selectItem(ItemStack stack, String price) {
        clearResetPreview();
        target = stack.copyWithCount(1);
        priceBox.setValue(price);
        setFocused(priceBox);
        priceBox.setCursorPosition(0);
        priceBox.setHighlightPos(priceBox.getValue().length());
        updateButtons();
    }

    private void clearTarget() {
        target = ItemStack.EMPTY;
        priceBox.setValue("");
        setFocused(null);
        updateButtons();
    }

    private void submit(boolean reload) {
        long price = parsedPrice();
        if (!target.isEmpty() && price >= 0 && !waitingForPreview && (!reload || !menu.isReloading())) {
            if (reload) {
                beginReload();
            }
            PacketDistributor.sendToServer(PacketEmcPricingAction.record(menu.containerId, target, price, reload, resetSelected));
            previewStatus = null;
            setFocused(null);
        }
    }

    private void requestReload() {
        if (!menu.isReloading()) {
            beginReload();
            PacketDistributor.sendToServer(PacketEmcPricingAction.reload(menu.containerId));
        }
    }

    private void beginReload() {
        reloadStartedAt = Util.getMillis();
        menu.acceptReloadStage(Stage.PREPARING, 0);
        updateButtons();
    }

    private void requestResetPreview() {
        previewRequestId++;
        waitingForPreview = true;
        previewStatus = text("reset_calculating");
        PacketDistributor.sendToServer(PacketEmcPricingAction.preview(menu.containerId, target, previewRequestId));
        updateButtons();
    }

    private void acceptResetPreview(long requestId, long price) {
        if (!waitingForPreview || requestId != previewRequestId) {
            return;
        }
        waitingForPreview = false;
        if (price >= 0) {
            priceBox.setValue(Long.toString(price));
            resetSelected = true;
            previewStatus = text("reset_preview");
        } else {
            previewStatus = text(price == PacketEmcPricingPreview.DENIED ? "reset_denied" : "reset_failed");
        }
        updateButtons();
    }

    private void clearResetPreview() {
        previewRequestId++;
        waitingForPreview = false;
        resetSelected = false;
        previewStatus = null;
    }

    private long parsedPrice() {
        try {
            return Long.parseLong(priceBox.getValue());
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    private void cancelChange(int index) {
        if (index < menu.changes().size()) {
            Change change = menu.changes().get(index);
            PacketDistributor.sendToServer(PacketEmcPricingAction.cancel(menu.containerId, change.item(),
                    change.newPrice(), change.reset()));
        }
    }

    private void updateButtons() {
        boolean reloading = menu.isReloading();
        boolean valid = !target.isEmpty() && parsedPrice() >= 0 && !waitingForPreview;
        record.active = valid;
        recordAndReload.active = valid && !reloading;
        reset.active = !target.isEmpty() && !waitingForPreview;
        previousPage.active = menu.page() > 0;
        nextPage.active = menu.page() < ContainerEmcPricing.lastPage(menu.total());
        reload.active = !reloading;
        reload.tone = menu.total() > 0 ? Tone.PRIMARY : Tone.SECONDARY;
        for (int i = 0; i < cancelButtons.length; i++) {
            cancelButtons[i].visible = i < menu.changes().size();
        }
    }

    private void requestPage(int page) {
        PacketDistributor.sendToServer(PacketEmcPricingAction.page(menu.containerId, page));
    }

    private boolean turnPage(int direction) {
        int page = menu.page() + direction;
        if (page < 0 || page > ContainerEmcPricing.lastPage(menu.total())) {
            return false;
        }
        requestPage(page);
        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        PacketEmcPricingPreview preview = menu.takePreview();
        if (preview != null) {
            acceptResetPreview(preview.requestId(), preview.price());
        }
        updateButtons();
        updateWarnings();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderReloadPopup(graphics);
        renderTooltip(graphics, mouseX, mouseY);

        if (!menu.getCarried().isEmpty()) {
            return;
        }
        if (overTarget(mouseX, mouseY)) {
            if (target.isEmpty()) {
                graphics.renderComponentTooltip(font, List.of(text("choose"), text("choose_hint")
                        .withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
            } else {
                List<Component> lines = new ArrayList<>(getTooltipFromContainerItem(target));
                lines.add(text("clear_hint").withStyle(ChatFormatting.DARK_GRAY));
                graphics.renderTooltip(font, lines, target.getTooltipImage(), mouseX, mouseY);
            }
        } else if (overWarningBar(mouseX, mouseY) && !warnings.isEmpty()) {
            renderWarningTooltip(graphics, mouseX, mouseY);
        }
        int row = changeRowAt(mouseX, mouseY);
        if (row >= 0 && !cancelButtons[row].isMouseOver(mouseX, mouseY)) {
            Change change = menu.changes().get(row);
            graphics.renderComponentTooltip(font, List.of(change.item().getHoverName(),
                    text("current", priceLabel(change.oldPrice())),
                    text(change.reset() ? "reset_price_value" : "new_price_value", priceLabel(change.newPrice()))),
                    mouseX, mouseY);
        }
    }

    private void renderReloadPopup(GuiGraphics graphics) {
        Stage stage = menu.reloadStage();
        if (stage == null) {
            return;
        }

        long now = Util.getMillis();
        long resultAt = Math.max(menu.reloadStageChangedAt(), reloadStartedAt + RELOAD_MIN_LOADING_MS);
        boolean showingResult = stage.isFinished() && now >= resultAt;

        int slide = 0;
        if (showingResult) {
            long slideElapsed = now - resultAt - RELOAD_RESULT_MS;
            if (slideElapsed >= RELOAD_SLIDE_MS) {
                return;
            }
            slide = (int) ((RELOAD_POPUP_HEIGHT + RELOAD_POPUP_MARGIN) * Math.max(0, slideElapsed) / RELOAD_SLIDE_MS);
        }

        Stage displayedStage = showingResult ? stage : menu.reloadWorkStage();
        Component label = switch (displayedStage) {
            case COMPLETE -> text("reload_complete_with_time", numbers.format(menu.reloadElapsedMillis()));
            case FAILED -> text("reload_incomplete");
            default -> text("reloading");
        };
        int color = switch (displayedStage) {
            case COMPLETE -> SUCCESS;
            case FAILED -> ERROR;
            default -> TEXT;
        };
        int x = RELOAD_POPUP_MARGIN;
        int y = height - RELOAD_POPUP_HEIGHT - RELOAD_POPUP_MARGIN + slide;
        int popupWidth = Math.min(Math.max(160, font.width(label) + 16), width - 2 * RELOAD_POPUP_MARGIN);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        roundRect(graphics, x, y, popupWidth, RELOAD_POPUP_HEIGHT, 3, BORDER);
        roundRect(graphics, x + 1, y + 1, popupWidth - 2, RELOAD_POPUP_HEIGHT - 2, 2, CARD);
        graphics.drawString(font, fit(label, popupWidth - 16), x + 8, y + 6, color, false);

        int barX = x + 8;
        int barY = y + 19;
        int barWidth = popupWidth - 16;
        int totalSteps = Stage.COMPLETE.completedSteps();
        int completedSteps = displayedStage == Stage.FAILED
                ? menu.reloadWorkStage().completedSteps() : displayedStage.completedSteps();
        graphics.fill(barX, barY, barX + barWidth, barY + 3, SLOT);
        int filled = barWidth * completedSteps / totalSteps;
        if (filled > 0) {
            graphics.fill(barX, barY, barX + filled, barY + 3, showingResult ? color : ACCENT);
        }
        graphics.pose().popPose();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawWindow(graphics, leftPos, topPos);
        drawChangeRows(graphics, mouseX, mouseY);

        // Target card.
        roundRect(graphics, leftPos + CONTENT_X, topPos + CARD_Y, CONTENT_WIDTH, CARD_HEIGHT, 3, CARD);
        boolean dropping = overTarget(mouseX, mouseY) && !menu.getCarried().isEmpty();
        int targetFrameX = leftPos + TARGET_X - 3;
        int targetFrameY = topPos + TARGET_Y - 3;
        drawSlot(graphics, targetFrameX, targetFrameY, 22, dropping ? ACCENT : target.isEmpty() ? DIVIDER : BORDER);
        if (target.isEmpty()) {
            int cx = targetFrameX + 11;
            int cy = targetFrameY + 11;
            int plus = dropping ? ACCENT : TEXT_3;
            graphics.fill(cx - 3, cy - 1, cx + 3, cy, plus);
            graphics.fill(cx - 1, cy - 3, cx, cy + 3, plus);
        }

        // Price field.
        boolean invalid = !priceBox.getValue().isEmpty() && parsedPrice() < 0;
        int fieldBorder = invalid ? ERROR : priceBox.isFocused() ? ACCENT : BORDER;
        roundRect(graphics, leftPos + CONTENT_X, topPos + FIELD_Y, FIELD_WIDTH, FIELD_HEIGHT, 2, fieldBorder);
        roundRect(graphics, leftPos + CONTENT_X + 1, topPos + FIELD_Y + 1, FIELD_WIDTH - 2, FIELD_HEIGHT - 2, 1, SLOT);

        drawWarningBarBg(graphics, mouseX, mouseY);

        for (Slot slot : menu.slots) {
            drawSlot(graphics, leftPos + slot.x - 1, topPos + slot.y - 1, 18, BORDER);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Header.
        drawGem(graphics, 9, 8, GOLD);
        graphics.drawString(font, fit(title, WIDTH - 50), 20, 7, TEXT, false);

        // Sidebar header and pager.
        String count = Integer.toString(menu.total());
        int badgeWidth = font.width(count) + 8;
        int badgeX = ROW_X + ROW_WIDTH - badgeWidth;
        roundRect(graphics, badgeX, 29, badgeWidth, 11, 2, menu.total() > 0 ? ACCENT : DIVIDER);
        graphics.drawString(font, count, badgeX + 4, 31, menu.total() > 0 ? 0xFFFFFFFF : TEXT_3, false);
        graphics.drawString(font, fit(text("pending_title"), badgeX - ROW_X - 4), ROW_X + 1, 31, TEXT_2, false);
        if (menu.total() == 0) {
            drawEmptyState(graphics);
        }
        String page = (menu.page() + 1) + " / " + (ContainerEmcPricing.lastPage(menu.total()) + 1);
        graphics.drawString(font, page, (SIDE_WIDTH - font.width(page)) / 2, PAGER_Y + 4, TEXT_2, false);

        // Target card contents.
        if (target.isEmpty()) {
            graphics.drawString(font, fit(text("choose"), CARD_TEXT_WIDTH), CARD_TEXT_X, CARD_Y + 9, TEXT_2, false);
        } else {
            graphics.renderItem(target, TARGET_X, TARGET_Y);
            graphics.drawString(font, fit(target.getHoverName(), CARD_TEXT_WIDTH), CARD_TEXT_X, CARD_Y + 4, TEXT, false);
            Component id = Component.literal(BuiltInRegistries.ITEM.getKey(target.getItem()).toString());
            graphics.drawString(font, fit(id, CARD_TEXT_WIDTH), CARD_TEXT_X, CARD_Y + 15, TEXT_3, false);

            int currentWidth = CARD_TEXT_WIDTH;
            Chip chip = priceChip();
            if (chip != null) {
                int chipWidth = font.width(chip.text()) + 6;
                int chipX = CONTENT_X + CONTENT_WIDTH - 7 - chipWidth;
                roundRect(graphics, chipX, CARD_Y + 25, chipWidth, 10, 2, (chip.color() & 0xFFFFFF) | 0x38000000);
                graphics.drawString(font, chip.text(), chipX + 3, CARD_Y + 26, chip.color(), false);
                currentWidth -= chipWidth + 4;
            }
            Component current = text("current", colored(priceLabel(IEMCProxy.INSTANCE.getValue(target)), GOLD));
            graphics.drawString(font, fit(current, currentWidth), CARD_TEXT_X, CARD_Y + 26, TEXT_2, false);
        }

        graphics.drawString(font, EMC_SUFFIX, CONTENT_X + FIELD_WIDTH - 6 - font.width(EMC_SUFFIX),
                FIELD_Y + 5, TEXT_3, false);

        Status status = status();
        if (status != null) {
            int x = CONTENT_X;
            if (status.dot()) {
                roundRect(graphics, x + 1, STATUS_Y + 2, 4, 4, 1, status.color());
                x += 9;
            }
            graphics.drawString(font, fit(status.text(), CONTENT_X + CONTENT_WIDTH - x), x, STATUS_Y,
                    status.color(), false);
        }

        drawWarningBarContent(graphics);

        // Inventory heading with a divider running to the edge of the grid.
        int inventoryLabelY = ContainerEmcPricing.INVENTORY_Y - 11;
        graphics.drawString(font, playerInventoryTitle, CONTENT_X, inventoryLabelY, TEXT_3, false);
        graphics.hLine(CONTENT_X + font.width(playerInventoryTitle) + 5, CONTENT_X + CONTENT_WIDTH - 1,
                inventoryLabelY + 4, DIVIDER);
    }

    private void drawWindow(GuiGraphics graphics, int x, int y) {
        int w = imageWidth;
        int h = imageHeight;
        roundRect(graphics, x - 2, y + 1, w + 4, h + 3, 3, 0x26000000);
        roundRect(graphics, x, y + 2, w, h, 3, 0x40000000);
        roundRect(graphics, x, y, w, h, 3, BORDER);
        roundRect(graphics, x + 1, y + 1, w - 2, h - 2, 2, SIDEBAR);

        // Editor area: only its bottom-right corner follows the window rounding.
        int mainX = x + SIDE_WIDTH + 1;
        int mainRight = x + w - 1;
        int mainY = y + HEADER_HEIGHT;
        int mainBottom = y + h - 1;
        graphics.fill(mainX, mainY, mainRight, mainBottom - 2, MAIN);
        graphics.fill(mainX, mainBottom - 2, mainRight - 1, mainBottom - 1, MAIN);
        graphics.fill(mainX, mainBottom - 1, mainRight - 2, mainBottom, MAIN);

        // Header with rounded top corners.
        graphics.fill(x + 3, y + 1, x + w - 3, y + 2, HEADER);
        graphics.fill(x + 2, y + 2, x + w - 2, y + 3, HEADER);
        graphics.fill(x + 1, y + 3, x + w - 1, y + HEADER_HEIGHT, HEADER);
        graphics.hLine(x + 1, x + w - 2, y + HEADER_HEIGHT, DIVIDER);
        graphics.fill(x + 9, y + HEADER_HEIGHT - 1, x + 22 + font.width(title), y + HEADER_HEIGHT + 1, ACCENT);
        graphics.vLine(x + SIDE_WIDTH, y + HEADER_HEIGHT, y + h - 1, DIVIDER);
    }

    private void drawChangeRows(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = leftPos + ROW_X;
        int hovered = changeRowAt(mouseX, mouseY);
        for (int i = 0; i < menu.changes().size(); i++) {
            Change change = menu.changes().get(i);
            int y = changeRowY(i);
            boolean selected = !target.isEmpty() && ItemStack.isSameItemSameComponents(change.item(), target);
            roundRect(graphics, x, y, ROW_WIDTH, ROW_HEIGHT - 1, 2, i == hovered ? CARD_HOVER : CARD);
            if (selected) {
                graphics.fill(x, y + 3, x + 2, y + ROW_HEIGHT - 4, ACCENT);
            }
            graphics.renderItem(change.item(), x + 3, y + 1);

            int textX = x + 22;
            int textWidth = cancelButtons[i].getX() - textX - 2;
            graphics.drawString(font, fit(change.item().getHoverName(), textWidth), textX, y + 1, TEXT, false);
            Component newPrice = colored(priceLabel(change.newPrice()), change.newPrice() == 0 ? ERROR : GOLD);
            Component prices = change.reset()
                    ? colored(text("reset_row", newPrice), CYAN)
                    : Component.literal(priceLabel(change.oldPrice()) + " → ").append(newPrice);
            graphics.drawString(font, fit(prices, textWidth), textX, y + 10, TEXT_3, false);
        }
    }

    private void drawEmptyState(GuiGraphics graphics) {
        int centerX = SIDE_WIDTH / 2;
        int y = ROW_START + 56;
        drawGem(graphics, centerX - 3, y - 14, TEXT_3);
        Component empty = text("empty");
        graphics.drawString(font, empty, centerX - font.width(empty) / 2, y, TEXT_2, false);
        List<FormattedCharSequence> lines = font.split(text("empty_hint"), ROW_WIDTH - 8);
        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            graphics.drawString(font, line, centerX - font.width(line) / 2, y + 14 + i * 10, TEXT_3, false);
        }
    }

    private void updateWarnings() {
        long price = parsedPrice();
        int loadIndex = EMCMappingHandler.getLoadIndex();
        boolean sameTarget = target.isEmpty() ? checkedTarget.isEmpty()
                : !checkedTarget.isEmpty() && ItemStack.isSameItemSameComponents(target, checkedTarget);
        if (sameTarget && price == checkedPrice && resetSelected == checkedReset && loadIndex == checkedLoadIndex) {
            return;
        }
        checkedTarget = target.isEmpty() ? ItemStack.EMPTY : target.copyWithCount(1);
        checkedPrice = price;
        checkedReset = resetSelected;
        checkedLoadIndex = loadIndex;
        warnings = EmcPricingWarnings.check(target, price, resetSelected);
        if (!sameTarget || warningIndex >= warnings.size()) {
            warningIndex = 0;
        }
    }

    private void drawWarningBarBg(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = leftPos + CONTENT_X;
        int y = topPos + WARNING_Y;
        if (target.isEmpty()) {
            roundRect(graphics, x, y, CONTENT_WIDTH, WARNING_HEIGHT, 2, 0xFF262C3B);
            roundRect(graphics, x + 1, y + 1, CONTENT_WIDTH - 2, WARNING_HEIGHT - 2, 1, 0xFF171B24);
            return;
        }
        if (warnings.isEmpty()) {
            roundRect(graphics, x, y, CONTENT_WIDTH, WARNING_HEIGHT, 2, 0xFF274A38);
            roundRect(graphics, x + 1, y + 1, CONTENT_WIDTH - 2, WARNING_HEIGHT - 2, 1, 0xFF1C2924);
            graphics.fill(x + 1, y + 3, x + 3, y + WARNING_HEIGHT - 3, SUCCESS);
            return;
        }
        Severity severity = warnings.get(warningIndex).severity();
        boolean hover = overWarningBar(mouseX, mouseY);
        int border = switch (severity) {
            case ERROR -> hover ? 0xFFA04046 : 0xFF703036;
            case WARNING -> hover ? 0xFF9E7828 : 0xFF6E5520;
            case INFO -> hover ? 0xFF4772A8 : 0xFF33527A;
        };
        int fill = switch (severity) {
            case ERROR -> hover ? 0xFF38232A : 0xFF2E1E24;
            case WARNING -> hover ? 0xFF342D1E : 0xFF2B261C;
            case INFO -> hover ? 0xFF233146 : 0xFF1E293B;
        };
        roundRect(graphics, x, y, CONTENT_WIDTH, WARNING_HEIGHT, 2, border);
        roundRect(graphics, x + 1, y + 1, CONTENT_WIDTH - 2, WARNING_HEIGHT - 2, 1, fill);
        graphics.fill(x + 1, y + 3, x + 3, y + WARNING_HEIGHT - 3, severityColor(severity));
    }

    private void drawWarningBarContent(GuiGraphics graphics) {
        int x = CONTENT_X;
        int y = WARNING_Y;
        int textX = x + 19;
        int rightX = x + CONTENT_WIDTH - 5;
        if (target.isEmpty()) {
            drawInfoIcon(graphics, x + 10, y + 12, TEXT_3);
            graphics.drawString(font, fit(text("warning.idle"), rightX - textX), textX, y + 9, TEXT_3, false);
            return;
        }
        if (warnings.isEmpty()) {
            drawCheckIcon(graphics, x + 10, y + 12, SUCCESS);
            graphics.drawString(font, fit(text("warning.ok"), rightX - textX), textX, y + 3, SUCCESS, false);
            Component detail = text(resetSelected ? "warning.ok_reset" : "warning.ok_detail");
            graphics.drawString(font, fit(detail, rightX - textX), textX, y + 14, TEXT_3, false);
            return;
        }
        Warning active = warnings.get(warningIndex);
        int color = severityColor(active.severity());
        if (active.severity() == Severity.INFO) {
            drawInfoIcon(graphics, x + 10, y + 12, color);
        } else {
            drawAlertIcon(graphics, x + 10, y + 12, color);
        }
        int titleWidth = rightX - textX;
        if (warnings.size() > 1) {
            String counter = (warningIndex + 1) + "/" + warnings.size();
            int badgeW = font.width(counter) + 6;
            int badgeX = rightX - badgeW;
            roundRect(graphics, badgeX, y + 2, badgeW, 10, 2, (color & 0xFFFFFF) | 0x30000000);
            graphics.drawString(font, counter, badgeX + 3, y + 3, color, false);
            titleWidth = badgeX - textX - 4;
        }
        graphics.drawString(font, fit(active.title(), titleWidth), textX, y + 3, color, false);
        graphics.drawString(font, fit(active.detail(), rightX - textX), textX, y + 14, TEXT_2, false);
    }

    private void renderWarningTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        int wrapWidth = 210;
        for (int i = 0; i < warnings.size(); i++) {
            if (i > 0) {
                lines.add(FormattedCharSequence.EMPTY);
            }
            Warning warning = warnings.get(i);
            int color = severityColor(warning.severity());
            String prefix = switch (warning.severity()) {
                case ERROR -> "× ";
                case WARNING -> "! ";
                case INFO -> "i ";
            };
            MutableComponent header = colored(prefix, color).append(colored(warning.title().copy(), color));
            lines.addAll(font.split(header, wrapWidth));
            lines.addAll(font.split(warning.detail().copy().withStyle(ChatFormatting.GRAY), wrapWidth));
        }
        if (warnings.size() > 1) {
            lines.add(FormattedCharSequence.EMPTY);
            lines.addAll(font.split(text("warning.cycle_hint").withStyle(ChatFormatting.DARK_GRAY), wrapWidth));
        }
        graphics.renderTooltip(font, lines, mouseX, mouseY);
    }

    private static int severityColor(Severity severity) {
        return switch (severity) {
            case ERROR -> ERROR;
            case WARNING -> WARN;
            case INFO -> INFO;
        };
    }

    private @Nullable Status status() {
        Component message;
        if (previewStatus != null) {
            message = previewStatus;
        } else if (!priceBox.getValue().isEmpty() && parsedPrice() < 0) {
            message = text("invalid");
        } else if (!resetSelected && !target.isEmpty() && parsedPrice() == 0 && priceBox.isFocused()) {
            message = text("disable_hint");
        } else {
            message = menu.status();
        }
        if (message.getString().isEmpty()) {
            return priceBox.isFocused() && !target.isEmpty() ? new Status(text("shortcut_hint"), TEXT_3, false) : null;
        }
        return new Status(message, statusColor(message), true);
    }

    private static int statusColor(Component message) {
        String key = message.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : "";
        String name = key.substring(key.lastIndexOf('.') + 1);
        return switch (name) {
            case "reloaded", "cancelled" -> SUCCESS;
            case "recorded", "reset_preview", "disable_hint" -> WARN;
            case "reset_calculating" -> INFO;
            default -> name.endsWith("failed") || name.endsWith("denied") || name.equals("invalid")
                    || name.equals("reset_refresh") ? ERROR : TEXT_2;
        };
    }

    private @Nullable Chip priceChip() {
        if (target.isEmpty() || waitingForPreview) {
            return null;
        }
        if (resetSelected) {
            return new Chip(text("delta_reset"), CYAN);
        }
        long next = parsedPrice();
        long now = IEMCProxy.INSTANCE.getValue(target);
        if (next < 0 || next == now) {
            return null;
        }
        if (next == 0) {
            return new Chip(text("delta_disable"), ERROR);
        }
        if (now <= 0) {
            return new Chip(text("delta_new"), SUCCESS);
        }
        double percent = (next - (double) now) * 100 / now;
        String label = percent >= 1000 ? ">+999%"
                : String.format(Locale.ROOT, Math.abs(percent) < 10 ? "%+.1f%%" : "%+.0f%%", percent);
        return new Chip(Component.literal(label), percent > 0 ? SUCCESS : WARN);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        pickingWithMouse = false;
        if (overTarget(mouseX, mouseY)
                && (button == GLFW.GLFW_MOUSE_BUTTON_LEFT || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT)) {
            pickingWithMouse = true;
            if (!menu.getCarried().isEmpty()) {
                selectItem(menu.getCarried());
            } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                clearTarget();
            }
            return true;
        }
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            if (warnings.size() > 1 && overWarningBar(mouseX, mouseY)) {
                pickingWithMouse = true;
                warningIndex = (warningIndex + 1) % warnings.size();
                return true;
            }
            if (overField(mouseX, mouseY) && !priceBox.isMouseOver(mouseX, mouseY)) {
                // The padding around the borderless text box still focuses it.
                pickingWithMouse = true;
                setFocused(priceBox);
                priceBox.setCursorPosition(priceBox.getValue().length());
                priceBox.setHighlightPos(priceBox.getValue().length());
                return true;
            }
            int row = changeRowAt(mouseX, mouseY);
            if (row >= 0) {
                pickingWithMouse = true;
                if (!cancelButtons[row].mouseClicked(mouseX, mouseY, button)) {
                    Change change = menu.changes().get(row);
                    selectItem(change.item(), Long.toString(change.newPrice()));
                    if (change.reset()) {
                        resetSelected = true;
                        previewStatus = text("reset_preview");
                    }
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        // This press never reached the container, so it has no inventory click to finish.
        if (pickingWithMouse) {
            pickingWithMouse = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (priceBox.isFocused()) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                submit(hasShiftDown());
                return true;
            }
            // Keep digits and the inventory key from triggering hotbar swaps or closing the screen.
            if (keyCode != GLFW.GLFW_KEY_ESCAPE && keyCode != GLFW.GLFW_KEY_TAB) {
                priceBox.keyPressed(keyCode, scanCode, modifiers);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double delta) {
        if (warnings.size() > 1 && overWarningBar(mouseX, mouseY) && delta != 0) {
            warningIndex = Math.floorMod(warningIndex + (delta < 0 ? 1 : -1), warnings.size());
            return true;
        }
        if (inChangesPanel(mouseX, mouseY)) {
            return delta != 0 && turnPage(delta < 0 ? 1 : -1);
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, delta);
    }

    private boolean overTarget(double mouseX, double mouseY) {
        return isHovering(TARGET_X - 3, TARGET_Y - 3, 22, 22, mouseX, mouseY);
    }

    private boolean overField(double mouseX, double mouseY) {
        return isHovering(CONTENT_X, FIELD_Y, FIELD_WIDTH, FIELD_HEIGHT, mouseX, mouseY);
    }

    private boolean overWarningBar(double mouseX, double mouseY) {
        return isHovering(CONTENT_X, WARNING_Y, CONTENT_WIDTH, WARNING_HEIGHT, mouseX, mouseY);
    }

    private boolean inChangesPanel(double mouseX, double mouseY) {
        return mouseX >= leftPos && mouseX < leftPos + SIDE_WIDTH
                && mouseY >= topPos + HEADER_HEIGHT && mouseY < topPos + imageHeight;
    }

    private int changeRowAt(double mouseX, double mouseY) {
        double x = mouseX - (leftPos + ROW_X);
        double y = mouseY - changeRowY(0);
        if (x < 0 || x >= ROW_WIDTH || y < 0) {
            return -1;
        }
        int index = (int) (y / ROW_HEIGHT);
        return index < menu.changes().size() && y - index * ROW_HEIGHT < ROW_HEIGHT - 1 ? index : -1;
    }

    private int changeRowY(int row) {
        return topPos + ROW_START + row * ROW_HEIGHT;
    }

    private FormattedCharSequence fit(Component text, int width) {
        return fit(font, text, width);
    }

    private static FormattedCharSequence fit(Font font, Component text, int width) {
        if (font.width(text) <= width) {
            return text.getVisualOrderText();
        }
        FormattedText cut = font.substrByWidth(text, Math.max(0, width - font.width("…")));
        return Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of("…")));
    }

    private String priceLabel(long price) {
        return numbers.format(price);
    }

    private static MutableComponent colored(String text, int color) {
        return colored(Component.literal(text), color);
    }

    private static MutableComponent colored(MutableComponent text, int color) {
        return text.withStyle(style -> style.withColor(color & 0xFFFFFF));
    }

    private static MutableComponent text(String key, Object... arguments) {
        return Component.translatable("gui.projectexa.emc_pricing." + key, arguments);
    }

    private static void drawSlot(GuiGraphics graphics, int x, int y, int size, int border) {
        roundRect(graphics, x, y, size, size, 1, border);
        graphics.fill(x + 1, y + 1, x + size - 1, y + size - 1, SLOT);
    }

    /** Fills a rectangle with pixel-stepped corners of radius 0 to 3, without overlapping fills. */
    private static void roundRect(GuiGraphics graphics, int x, int y, int width, int height, int radius, int color) {
        int[] insets = switch (Math.min(radius, 3)) {
            case 3 -> new int[]{3, 1, 1};
            case 2 -> new int[]{2, 1};
            case 1 -> new int[]{1};
            default -> new int[0];
        };
        int rows = insets.length;
        graphics.fill(x, y + rows, x + width, y + height - rows, color);
        for (int i = 0; i < rows; i++) {
            graphics.fill(x + insets[i], y + i, x + width - insets[i], y + i + 1, color);
            graphics.fill(x + insets[i], y + height - 1 - i, x + width - insets[i], y + height - i, color);
        }
    }

    private static void drawGem(GuiGraphics graphics, int x, int y, int color) {
        int[] widths = {2, 4, 6, 6, 4, 2};
        for (int i = 0; i < widths.length; i++) {
            int inset = (6 - widths[i]) / 2;
            graphics.fill(x + inset, y + i, x + inset + widths[i], y + i + 1, color);
        }
    }

    private static void drawResetIcon(GuiGraphics graphics, int centerX, int centerY, int color) {
        int x = centerX - 4;
        int y = centerY - 4;
        graphics.hLine(x + 2, x + 5, y, color);
        graphics.fill(x + 6, y + 1, x + 7, y + 2, color);
        graphics.vLine(x + 7, y + 2, y + 5, color);
        graphics.fill(x + 6, y + 6, x + 7, y + 7, color);
        graphics.hLine(x + 2, x + 5, y + 7, color);
        graphics.fill(x + 1, y + 6, x + 2, y + 7, color);
        graphics.vLine(x, y + 1, y + 4, color);
        graphics.hLine(x, x + 3, y + 4, color);
        graphics.fill(x + 1, y + 3, x + 2, y + 4, color);
    }

    private static void drawChevron(GuiGraphics graphics, int centerX, int centerY, int color, boolean left) {
        for (int i = 0; i < 4; i++) {
            int x = left ? centerX - 2 + i : centerX - i;
            graphics.fill(x, centerY - i, x + 2, centerY - i + 1, color);
            graphics.fill(x, centerY + i, x + 2, centerY + i + 1, color);
        }
    }

    private static void drawCross(GuiGraphics graphics, int centerX, int centerY, int color) {
        for (int i = 0; i < 5; i++) {
            graphics.fill(centerX - 2 + i, centerY - 2 + i, centerX - 1 + i, centerY - 1 + i, color);
            graphics.fill(centerX + 2 - i, centerY - 2 + i, centerX + 3 - i, centerY - 1 + i, color);
        }
    }

    private static void drawAlertIcon(GuiGraphics graphics, int centerX, int centerY, int color) {
        graphics.fill(centerX - 1, centerY - 3, centerX + 1, centerY + 1, color);
        graphics.fill(centerX - 1, centerY + 2, centerX + 1, centerY + 4, color);
    }

    private static void drawInfoIcon(GuiGraphics graphics, int centerX, int centerY, int color) {
        graphics.fill(centerX - 1, centerY - 3, centerX + 1, centerY - 1, color);
        graphics.fill(centerX - 1, centerY, centerX + 1, centerY + 4, color);
    }

    private static void drawCheckIcon(GuiGraphics graphics, int centerX, int centerY, int color) {
        graphics.fill(centerX - 3, centerY, centerX - 2, centerY + 1, color);
        graphics.fill(centerX - 2, centerY + 1, centerX - 1, centerY + 2, color);
        graphics.fill(centerX - 1, centerY + 2, centerX, centerY + 3, color);
        graphics.fill(centerX, centerY + 1, centerX + 1, centerY + 2, color);
        graphics.fill(centerX + 1, centerY, centerX + 2, centerY + 1, color);
        graphics.fill(centerX + 2, centerY - 1, centerX + 3, centerY, color);
    }

    private record Status(Component text, int color, boolean dot) {}

    private record Chip(Component text, int color) {}

    private enum Tone { PRIMARY, SECONDARY, GHOST, DANGER }

    @FunctionalInterface
    private interface Icon {
        void draw(GuiGraphics graphics, int centerX, int centerY, int color);
    }

    /** A flat, rounded button drawn without vanilla textures. */
    private static final class FlatButton extends Button {
        private Tone tone;
        private @Nullable Icon icon;

        private FlatButton(int x, int y, int width, int height, Component message, Tone tone, OnPress onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
            this.tone = tone;
        }

        private FlatButton icon(Icon icon) {
            this.icon = icon;
            return this;
        }

        private FlatButton tip(Component tooltip) {
            setTooltip(Tooltip.create(tooltip));
            return this;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            boolean hover = active && isHovered();
            int background = switch (tone) {
                case PRIMARY -> !active ? 0xFF2E2A45 : hover ? ACCENT_HOVER : ACCENT;
                case SECONDARY -> !active ? 0xFF1F2430 : hover ? 0xFF353C52 : 0xFF2A3042;
                case GHOST -> hover ? 0xFF2A3042 : 0;
                case DANGER -> hover ? 0x40F87171 : 0;
            };
            int foreground = !active ? TEXT_3 : switch (tone) {
                case PRIMARY -> 0xFFFFFFFF;
                case SECONDARY -> TEXT;
                case GHOST -> hover ? TEXT : TEXT_2;
                case DANGER -> hover ? ERROR : TEXT_3;
            };
            if (background != 0) {
                roundRect(graphics, getX(), getY(), width, height, 2, background);
            }
            if (icon != null) {
                icon.draw(graphics, getX() + width / 2, getY() + height / 2, foreground);
            } else {
                Font font = Minecraft.getInstance().font;
                FormattedCharSequence label = fit(font, getMessage(), width - 6);
                graphics.drawString(font, label, getX() + (width - font.width(label)) / 2,
                        getY() + (height - 8) / 2, foreground, false);
            }
        }
    }
}
