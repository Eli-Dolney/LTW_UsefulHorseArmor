package com.elid3.usefulhorsearmor.client;

import java.util.List;
import java.util.Optional;

import com.elid3.usefulhorsearmor.HorseArmorTier;
import com.elid3.usefulhorsearmor.menu.HorseUtilityMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

public final class HorseUtilityScreen extends AbstractContainerScreen<HorseUtilityMenu> {
    private static final int PANEL = 0xFF20262C;
    private static final int BORDER = 0xFF71808D;
    private static final int SECTION = 0xFF151A1F;
    private static final int SLOT_BORDER = 0xFF0D1115;
    private static final int SLOT = 0xFF46515B;
    private static final int INACTIVE = 0xFF252C32;
    private static final int TEXT = 0xFFF0F3F5;
    private static final int MUTED = 0xFFAEB8C2;
    private static final int ACCENT = 0xFFE7BD4F;
    private static final int SUCCESS = 0xFF73D69A;
    private boolean showGuide;

    public HorseUtilityScreen(HorseUtilityMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = HorseUtilityMenu.WIDTH;
        imageHeight = HorseUtilityMenu.HEIGHT;
        titleLabelX = 46;
        titleLabelY = 5;
        inventoryLabelX = 210;
        inventoryLabelY = 113;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("screen.useful_horse_armor.guide"), button -> showGuide = !showGuide)
                .bounds(leftPos + imageWidth - 54, topPos + 4, 48, 16)
                .build());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, BORDER);
        graphics.fill(leftPos + 2, topPos + 2, leftPos + imageWidth - 2, topPos + imageHeight - 2, PANEL);
        graphics.fill(leftPos + 52, topPos + 24, leftPos + imageWidth - 52, topPos + 109, SECTION);
        graphics.fill(leftPos + 24, topPos + 122, leftPos + 194, topPos + 201, SECTION);
        graphics.fill(leftPos + 206, topPos + 122, leftPos + 376, topPos + 201, SECTION);

        for (Slot slot : menu.slots) {
            graphics.fill(leftPos + slot.x - 1, topPos + slot.y - 1,
                    leftPos + slot.x + 17, topPos + slot.y + 17, SLOT_BORDER);
            int color = slot.isActive() ? SLOT : INACTIVE;
            graphics.fill(leftPos + slot.x, topPos + slot.y,
                    leftPos + slot.x + 16, topPos + slot.y + 16, color);
        }

        for (int index = HorseUtilityMenu.MODULE_START;
                index < HorseUtilityMenu.MODULE_START + 8; index++) {
            Slot slot = menu.slots.get(index);
            if (slot.isActive() && !slot.hasItem()) {
                graphics.drawCenteredString(font, "+", leftPos + slot.x + 8, topPos + slot.y + 4, MUTED);
            }
        }

        if (menu.data().hasFurnace()) {
            int burn = menu.burnPixels();
            graphics.fill(leftPos + 226, topPos + 79 - burn, leftPos + 230, topPos + 79, 0xFFFF6A2A);
            int cook = menu.cookPixels();
            graphics.fill(leftPos + 226, topPos + 61, leftPos + 226 + cook, topPos + 65, ACCENT);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        HorseArmorTier tier = menu.horse() == null ? HorseArmorTier.NONE : HorseArmorTier.of(menu.horse());
        graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT, false);
        graphics.drawString(font,
                Component.translatable("screen.useful_horse_armor.tier_summary", tier.name(), tier.slotsPerSide()),
                46, 15, ACCENT, false);

        graphics.drawCenteredString(font, Component.translatable("screen.useful_horse_armor.crafting"), 108, 26, MUTED);
        graphics.drawCenteredString(font, Component.translatable("screen.useful_horse_armor.smelting"), 236, 26, MUTED);
        graphics.drawString(font, Component.translatable("screen.useful_horse_armor.modules_left"), 5, 26, MUTED, false);
        graphics.drawString(font, Component.translatable("screen.useful_horse_armor.modules_right"), 337, 26, MUTED, false);

        for (int sideIndex = 0; sideIndex < 4; sideIndex++) {
            int y = 39 + sideIndex * 18;
            graphics.drawString(font, "L" + (sideIndex + 1), 29, y, sideIndex < tier.slotsPerSide() ? TEXT : 0xFF606970, false);
            graphics.drawString(font, "R" + (sideIndex + 1), 336, y, sideIndex < tier.slotsPerSide() ? TEXT : 0xFF606970, false);
        }

        if (!menu.data().hasCrafting()) {
            graphics.renderFakeItem(new ItemStack(Blocks.CRAFTING_TABLE), 100, 49);
            graphics.drawCenteredString(font, Component.translatable("screen.useful_horse_armor.install"), 108, 69, MUTED);
            graphics.drawCenteredString(font, Component.translatable("screen.useful_horse_armor.crafting_table"), 108, 80, ACCENT);
        }
        if (!menu.data().hasFurnace()) {
            graphics.renderFakeItem(new ItemStack(Blocks.FURNACE), 228, 49);
            graphics.drawCenteredString(font, Component.translatable("screen.useful_horse_armor.install"), 236, 69, MUTED);
            graphics.drawCenteredString(font, Component.translatable("screen.useful_horse_armor.furnace"), 236, 80, ACCENT);
        }

        graphics.renderFakeItem(new ItemStack(Blocks.LANTERN), 60, 89);
        Component lightText = menu.data().hasLantern()
                ? Component.translatable("screen.useful_horse_armor.light_ready", menu.data().lightMode().name())
                : Component.translatable("screen.useful_horse_armor.light_locked");
        graphics.drawString(font, lightText, 80, 94, menu.data().hasLantern() ? SUCCESS : MUTED, false);

        int cargoSlots = menu.data().availableCargoSlots();
        graphics.drawString(font, Component.translatable("screen.useful_horse_armor.cargo"), 28, 113, TEXT, false);
        graphics.drawString(font,
                cargoSlots == 0
                        ? Component.translatable("screen.useful_horse_armor.cargo_short_locked")
                        : Component.translatable("screen.useful_horse_armor.cargo_status", cargoSlots),
                96, 113, cargoSlots == 0 ? MUTED : SUCCESS, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);

        if (cargoSlots == 0) {
            graphics.renderFakeItem(new ItemStack(Blocks.CHEST), 100, 151);
            graphics.drawCenteredString(font, Component.translatable("screen.useful_horse_armor.cargo_modules"), 109, 172, ACCENT);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (showGuide) {
            renderGuide(graphics);
        } else {
            renderTooltip(graphics, mouseX, mouseY);
            renderContextHelp(graphics, mouseX, mouseY);
        }
    }

    private void renderContextHelp(GuiGraphics graphics, int mouseX, int mouseY) {
        if (!menu.getCarried().isEmpty()) return;
        if (hoveredSlot != null && !hoveredSlot.hasItem()) {
            int index = menu.slots.indexOf(hoveredSlot);
            if (index >= HorseUtilityMenu.MODULE_START && index < HorseUtilityMenu.MODULE_START + 8) {
                graphics.renderTooltip(font, List.of(
                        Component.translatable("tooltip.useful_horse_armor.module_slot").withStyle(ChatFormatting.GOLD),
                        Component.translatable("tooltip.useful_horse_armor.module_items").withStyle(ChatFormatting.GRAY),
                        Component.translatable("tooltip.useful_horse_armor.module_more").withStyle(ChatFormatting.DARK_GRAY)
                ), Optional.empty(), mouseX, mouseY);
                return;
            }
            if (index >= HorseUtilityMenu.CARGO_START && index < HorseUtilityMenu.CARGO_START + 36) {
                graphics.renderTooltip(font, Component.translatable("tooltip.useful_horse_armor.cargo_slot"), mouseX, mouseY);
                return;
            }
            if (index >= HorseUtilityMenu.CRAFT_START && index < HorseUtilityMenu.CRAFT_START + 9) {
                graphics.renderTooltip(font, Component.translatable("tooltip.useful_horse_armor.crafting_slot"), mouseX, mouseY);
                return;
            }
            if (index >= HorseUtilityMenu.FURNACE_START && index < HorseUtilityMenu.FURNACE_START + 3) {
                graphics.renderTooltip(font, Component.translatable("tooltip.useful_horse_armor.furnace_slot"), mouseX, mouseY);
            }
        }

        int localX = mouseX - leftPos;
        int localY = mouseY - topPos;
        if (!menu.data().hasCrafting() && localX >= 54 && localX <= 172 && localY >= 30 && localY <= 88) {
            graphics.renderTooltip(font, Component.translatable("tooltip.useful_horse_armor.unlock_crafting"), mouseX, mouseY);
        } else if (!menu.data().hasFurnace() && localX >= 176 && localX <= 298 && localY >= 30 && localY <= 88) {
            graphics.renderTooltip(font, Component.translatable("tooltip.useful_horse_armor.unlock_furnace"), mouseX, mouseY);
        } else if (!menu.data().hasLantern() && localX >= 54 && localX <= 326 && localY >= 88 && localY <= 108) {
            graphics.renderTooltip(font, Component.translatable("tooltip.useful_horse_armor.unlock_light"), mouseX, mouseY);
        }
    }

    private void renderGuide(GuiGraphics graphics) {
        int x = leftPos + 16;
        int y = topPos + 23;
        int right = leftPos + imageWidth - 16;
        int bottom = topPos + imageHeight - 10;
        graphics.fill(x, y, right, bottom, 0xF5161B20);
        graphics.fill(x, y, right, y + 2, ACCENT);
        graphics.drawCenteredString(font, Component.translatable("guide.useful_horse_armor.title"), leftPos + imageWidth / 2, y + 7, TEXT);
        graphics.drawCenteredString(font, Component.translatable("guide.useful_horse_armor.subtitle"), leftPos + imageWidth / 2, y + 19, MUTED);

        int rowY = y + 38;
        guideRow(graphics, new ItemStack(Blocks.CHEST), Component.translatable("guide.useful_horse_armor.storage"), x + 14, rowY);
        guideRow(graphics, new ItemStack(Blocks.CRAFTING_TABLE), Component.translatable("guide.useful_horse_armor.crafting"), x + 14, rowY + 25);
        guideRow(graphics, new ItemStack(Blocks.FURNACE), Component.translatable("guide.useful_horse_armor.smelting"), x + 14, rowY + 50);
        guideRow(graphics, new ItemStack(Blocks.LANTERN), Component.translatable("guide.useful_horse_armor.lighting"), x + 14, rowY + 75);
        guideRow(graphics, new ItemStack(Blocks.HAY_BLOCK), Component.translatable("guide.useful_horse_armor.healing"), x + 14, rowY + 100);

        int controlsX = x + 202;
        graphics.drawString(font, Component.translatable("guide.useful_horse_armor.controls"), controlsX, rowY, ACCENT, false);
        graphics.drawString(font, Component.translatable("guide.useful_horse_armor.open"), controlsX, rowY + 17, TEXT, false);
        graphics.drawString(font, Component.translatable("guide.useful_horse_armor.cycle_short"), controlsX, rowY + 31, TEXT, false);
        graphics.drawString(font, Component.translatable("guide.useful_horse_armor.tiers"), controlsX, rowY + 56, ACCENT, false);
        graphics.drawString(font, Component.translatable("guide.useful_horse_armor.tiers_one"), controlsX, rowY + 70, TEXT, false);
        graphics.drawString(font, Component.translatable("guide.useful_horse_armor.tiers_two"), controlsX, rowY + 84, TEXT, false);
        graphics.drawString(font, Component.translatable("guide.useful_horse_armor.vanilla_short"), controlsX, rowY + 108, SUCCESS, false);
        graphics.drawCenteredString(font, Component.translatable("guide.useful_horse_armor.close"), leftPos + imageWidth / 2, bottom - 12, MUTED);
    }

    private void guideRow(GuiGraphics graphics, ItemStack icon, Component description, int x, int y) {
        graphics.renderFakeItem(icon, x, y);
        graphics.drawString(font, description, x + 23, y + 4, TEXT, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (showGuide && mouseY >= topPos + 23 && mouseY <= topPos + imageHeight - 10
                && mouseX >= leftPos + 16 && mouseX <= leftPos + imageWidth - 16) {
            showGuide = false;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (showGuide && keyCode == 256) {
            showGuide = false;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
