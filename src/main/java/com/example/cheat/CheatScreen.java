package com.example.cheat;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

public class CheatScreen extends Screen {
    private static final int W = 260, H = 228, ROW_H = 22;
    private static final int ACCENT = 0xFF3B82F6;
    private static final int GREEN = 0xFF22C55E;

    private int x0, y0;
    private int dragging = -1;

    public CheatScreen() {
        super(Text.literal("Cheat Menu"));
    }

    @Override
    protected void init() {
        x0 = (width - W) / 2;
        y0 = (height - H) / 2;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private int rowY(int i) {
        return y0 + 32 + i * 26 + (i >= 3 ? 6 : 0);
    }

    private boolean inside(double mx, double my, int i) {
        return mx >= x0 + 10 && mx <= x0 + W - 10 && my >= rowY(i) && my <= rowY(i) + ROW_H;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderBackground(ctx, mx, my, delta);

        ctx.fill(x0 - 1, y0 - 1, x0 + W + 1, y0 + H + 1, ACCENT);
        ctx.fill(x0, y0, x0 + W, y0 + H, 0xEE14161C);
        ctx.fill(x0, y0, x0 + W, y0 + 24, 0xFF1E2230);
        ctx.fill(x0, y0 + 24, x0 + W, y0 + 25, ACCENT);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal("§l⚔ CHEAT MENU"), x0 + W / 2, y0 + 8, 0xFFFFFF);

        drawToggle(ctx, mx, my, 0, "Aim", Settings.aim);
        drawToggle(ctx, mx, my, 1, "KillAura", Settings.aura);
        drawToggle(ctx, mx, my, 2, "ESP", Settings.esp);

        drawSlider(ctx, mx, my, 3, "Дальность", Settings.range, 2, 6, "%.1f");
        drawSlider(ctx, mx, my, 4, "Дальность ESP", Settings.espRange, 8, 64, "%.0f");
        drawSlider(ctx, mx, my, 5, "Плавность аима", Settings.aimSmooth, 0.05f, 1f, "%.2f");

        int y = rowY(6);
        ctx.fill(x0 + 10, y, x0 + W - 10, y + ROW_H, inside(mx, my, 6) ? 0xFF2A3042 : 0xFF1E2230);
        ctx.drawText(textRenderer, Text.literal("Цели"), x0 + 18, y + 7, 0xFFFFFF, true);
        ctx.drawText(textRenderer, Text.literal("§e< " + Settings.TARGET_NAMES[Settings.targetMode] + " >"),
                x0 + W - 18 - textRenderer.getWidth(Settings.TARGET_NAMES[Settings.targetMode]) - 12, y + 7, 0xFFFFFF, true);

        ctx.drawCenteredTextWithShadow(textRenderer,
                Text.literal("§7Только одиночный мир  |  Esc закрыть"), x0 + W / 2, y0 + H - 12, 0xAAAAAA);
    }

    private void drawToggle(DrawContext ctx, int mx, int my, int i, String name, boolean on) {
        int y = rowY(i);
        ctx.fill(x0 + 10, y, x0 + W - 10, y + ROW_H, inside(mx, my, i) ? 0xFF2A3042 : 0xFF1E2230);
        ctx.fill(x0 + 10, y, x0 + 13, y + ROW_H, on ? GREEN : 0xFF555B6B);
        ctx.drawText(textRenderer, Text.literal(name), x0 + 20, y + 7, 0xFFFFFF, true);

        int px = x0 + W - 48, py = y + 5;
        ctx.fill(px, py, px + 30, py + 12, on ? GREEN : 0xFF444A5A);
        int knob = on ? px + 18 : px;
        ctx.fill(knob, py, knob + 12, py + 12, 0xFFFFFFFF);
    }

    private void drawSlider(DrawContext ctx, int mx, int my, int i, String name,
                            float val, float min, float max, String fmt) {
        int y = rowY(i);
        int x1 = x0 + 10, x2 = x0 + W - 10;
        ctx.fill(x1, y, x2, y + ROW_H, inside(mx, my, i) || dragging == i ? 0xFF2A3042 : 0xFF1E2230);
        float t = (val - min) / (max - min);
        ctx.fill(x1, y + ROW_H - 4, x1 + (int) ((x2 - x1) * t), y + ROW_H - 1, ACCENT);
        ctx.drawText(textRenderer, Text.literal(name), x1 + 8, y + 4, 0xFFFFFF, true);
        String s = String.format(fmt, val);
        ctx.drawText(textRenderer, Text.literal("§b" + s), x2 - 8 - textRenderer.getWidth(s), y + 4, 0xFFFFFF, true);
    }

    private void updateSlider(int i, double mx) {
        float t = (float) MathHelper.clamp((mx - (x0 + 10)) / (W - 20), 0, 1);
        switch (i) {
            case 3 -> Settings.range = Math.round((2 + t * 4) * 10f) / 10f;
            case 4 -> Settings.espRange = Math.round(8 + t * 56);
            case 5 -> Settings.aimSmooth = Math.round((0.05f + t * 0.95f) * 100f) / 100f;
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i <= 6; i++) {
            if (!inside(mx, my, i)) continue;
            switch (i) {
                case 0 -> Settings.aim = !Settings.aim;
                case 1 -> Settings.aura = !Settings.aura;
                case 2 -> Settings.esp = !Settings.esp;
                case 3, 4, 5 -> {
                    dragging = i;
                    updateSlider(i, mx);
                }
                case 6 -> {
                    int n = Settings.TARGET_NAMES.length;
                    Settings.targetMode = (Settings.targetMode + (button == 1 ? n - 1 : 1)) % n;
                }
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging >= 0) {
            updateSlider(dragging, mx);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = -1;
        return super.mouseReleased(mx, my, button);
    }
}
