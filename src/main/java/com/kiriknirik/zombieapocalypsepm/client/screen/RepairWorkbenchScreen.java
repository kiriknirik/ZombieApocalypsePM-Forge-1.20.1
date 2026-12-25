package com.kiriknirik.zombieapocalypsepm.client.screen;

import com.kiriknirik.zombieapocalypsepm.menu.RepairWorkbenchMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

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
        graphics.fill(left + 7, top + 79, left + 169, top + 159, 0xFF62686E);
        graphics.fill(left + 7, top + 79, left + 169, top + 80, 0xFF404040);

        // Dark backing plates separate all player inventory slots from the panel.
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                drawInventorySlotPlate(graphics,
                        left + 8 + column * 18, top + 84 + row * 18);
            }
        }
        for (int column = 0; column < 9; column++) {
            drawInventorySlotPlate(graphics, left + 8 + column * 18, top + 142);
        }

        // Contrasting metal plates remain visible around the three repair slots.
        drawSlotPlate(graphics, left + 44, top + 35, 0xFF42494F);
        drawSlotPlate(graphics, left + 80, top + 35, 0xFF4B5157);
        drawSlotPlate(graphics, left + 134, top + 35, 0xFF596168);
    }

    private static void drawInventorySlotPlate(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF30363B);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF4A5259);
        graphics.fill(x + 1, y + 1, x + 17, y + 2, 0xFF626B73);
        graphics.fill(x + 1, y + 1, x + 2, y + 17, 0xFF626B73);
        graphics.fill(x + 1, y + 16, x + 17, y + 17, 0xFF252A2F);
        graphics.fill(x + 16, y + 1, x + 17, y + 17, 0xFF252A2F);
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
