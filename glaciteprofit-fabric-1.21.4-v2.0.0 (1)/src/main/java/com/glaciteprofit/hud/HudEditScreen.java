package com.glaciteprofit.hud;

import com.glaciteprofit.config.ProfitConfig;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class HudEditScreen extends Screen {
    private final ProfitConfig config;
    private boolean dragging = false;

    public HudEditScreen(ProfitConfig config) {
        super(Text.literal("Edit Tracker HUD Position"));
        this.config = config;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            dragging = true;
            updatePos(mouseX, mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging && button == 0) {
            updatePos(mouseX, mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            dragging = false;
            config.save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void updatePos(double mouseX, double mouseY) {
        if (width <= 0 || height <= 0) return;
        config.xPercent = Math.max(0.0f, Math.min(82.0f, (float) ((mouseX / width) * 100.0)));
        config.yPercent = Math.max(0.0f, Math.min(84.0f, (float) ((mouseY / height) * 100.0)));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x77000000);
        int x = Math.round((config.xPercent / 100.0f) * width);
        int y = Math.round((config.yPercent / 100.0f) * height);
        int boxW = 190;
        int boxH = 68;

        context.fill(x, y, x + boxW, y + boxH, 0xCC0A0A0E);
        context.drawBorder(x, y, boxW, boxH, 0xFF38BDF8);
        context.drawText(textRenderer, "TRACKER HUD PREVIEW", x + 8, y + 10, 0xFF38BDF8, false);
        context.drawText(textRenderer, "Drag anywhere • ESC to save", x + 8, y + 28, 0xFFE4E4E7, false);
        context.drawText(textRenderer, "X: " + Math.round(config.xPercent) + "%  Y: " + Math.round(config.yPercent) + "%", x + 8, y + 46, 0xFFFACC15, false);

        context.drawCenteredTextWithShadow(textRenderer, "Click & drag to reposition your Tracker HUD. Press ESC to finish.", width / 2, height - 24, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        config.save();
        super.close();
    }
}
