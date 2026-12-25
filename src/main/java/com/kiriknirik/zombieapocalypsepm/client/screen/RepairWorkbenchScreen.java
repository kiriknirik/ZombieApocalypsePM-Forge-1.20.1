package com.kiriknirik.zombieapocalypsepm.client.screen;

import com.kiriknirik.zombieapocalypsepm.menu.RepairWorkbenchMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public final class RepairWorkbenchScreen extends AbstractContainerScreen<RepairWorkbenchMenu> {
    public RepairWorkbenchScreen(RepairWorkbenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int left = (width - imageWidth) / 2;
        int top = (height - imageHeight) / 2;

        graphics.fill(left, top, left + imageWidth, top + imageHeight, 0xFFC6C6C6);
        graphics.fill(left, top, left + imageWidth, top + 1, 0xFF404040);
        graphics.fill(left, top, left + 1, top + imageHeight, 0xFF404040);
        graphics.fill(left + imageWidth - 1, top, left + imageWidth, top + imageHeight, 0xFFFFFFFF);
        graphics.fill(left, top + imageHeight - 1, left + imageWidth, top + imageHeight, 0xFFFFFFFF);
        graphics.fill(left + 7, top + 79, left + 169, top + 159, 0xFF8B8B8B);
        graphics.fill(left + 7, top + 79, left + 169, top + 80, 0xFF404040);

        // Metal backing plates make the three special-purpose slots stand apart
        // from the ordinary inventory grid beneath them.
        drawSlotPlate(graphics, left + 44, top + 35, 0xFF42494F);
        drawSlotPlate(graphics, left + 80, top + 35, 0xFF4B5157);
        drawSlotPlate(graphics, left + 134, top + 35, 0xFF596168);
    }

    @Override
    protected void renderSlot(GuiGraphics graphics, Slot slot) {
        super.renderSlot(graphics, slot);

        // The menu's first three slots are weapon input, repair part and output.
        // Tint only their empty interiors so inserted items remain crisp and readable.
        int specialSlot = menu.slots.indexOf(slot);
        if (specialSlot < 0 || specialSlot > 2) return;

        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        if (!slot.hasItem()) {
            int tint = switch (specialSlot) {
                case 0 -> 0x90778188;
                case 1 -> 0x90707880;
                default -> 0x908A9298;
            };
            graphics.fill(x + 1, y + 1, x + 17, y + 17, tint);
        }

        int edge = switch (specialSlot) {
            case 0 -> 0xFF414950;
            case 1 -> 0xFF4B535A;
            default -> 0xFF626B73;
        };
        graphics.fill(x - 1, y - 1, x + 17, y, edge);
        graphics.fill(x - 1, y + 17, x + 17, y + 18, 0xFF30363B);
        graphics.fill(x - 1, y, x, y + 17, edge);
        graphics.fill(x + 17, y, x + 18, y + 17, 0xFF30363B);
    }

    private static void drawSlotPlate(GuiGraphics graphics, int x, int y, int color) {
        graphics.fill(x - 2, y - 2, x + 20, y + 20, 0xFF30363B);
        graphics.fill(x - 1, y - 1, x + 19, y + 19, color);
        graphics.fill(x - 1, y - 1, x + 19, y, 0xFF8C949A);
        graphics.fill(x - 1, y - 1, x, y + 19, 0xFF8C949A);
        graphics.fill(x - 1, y + 18, x + 19, y + 19, 0xFF272C30);
        graphics.fill(x + 18, y - 1, x + 19, y + 19, 0xFF272C30);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, 0x404040, false);
        graphics.drawString(font, Component.translatable("gui.zombieapocalypsepm.repair_weapon"),
                30, 23, 0x404040, false);
        graphics.drawString(font, Component.translatable("gui.zombieapocalypsepm.repair_part"),
                69, 23, 0x404040, false);
        graphics.drawString(font, Component.translatable("gui.zombieapocalypsepm.repair_result"),
                121, 23, 0x404040, false);
    }
}
