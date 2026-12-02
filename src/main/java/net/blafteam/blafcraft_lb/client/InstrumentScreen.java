package net.blafteam.blafcraft_lb.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

abstract class InstrumentScreen extends Screen {
    protected static final int PANEL_W = 304, PANEL_H = 204;
    protected static final int PAPER = 0xffe1e1cb, COPPER = 0xffb78959, LIGHT = 0xff86d7ce, INK = 0xff172a30;
    protected int left, top;

    InstrumentScreen(String title) { super(Component.translatable(title)); }

    @Override protected void init() {
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
    }

    protected void button(int x, int y, int w, String key, Runnable action) {
        addRenderableWidget(new BrassButton(left + x, top + y, w, Component.translatable(key), action));
    }

    @Override public boolean isPauseScreen() { return false; }

    // Screen.render сначала вызывает этот метод, затем накладывает доступные с клавиатуры кнопки.
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float tick) {
        g.fill(0, 0, width, height, 0xa0081218);
        g.fill(left, top, left + PANEL_W, top + PANEL_H, COPPER);
        g.fill(left + 1, top + 1, left + PANEL_W - 1, top + PANEL_H - 1, INK);
        g.fill(left + 5, top + 5, left + PANEL_W - 5, top + 27, 0xff20373c);
        g.drawString(font, title, left + 13, top + 12, PAPER, false);
        g.fill(left + 10, top + 29, left + PANEL_W - 10, top + 30, COPPER);
        drawInstrument(g);
    }

    protected abstract void drawInstrument(GuiGraphics g);

    private static final class BrassButton extends Button {
        BrassButton(int x, int y, int w, Component text, Runnable action) {
            super(x, y, w, 17, text, b -> action.run(), DEFAULT_NARRATION);
        }

        @Override protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float tick) {
            int x = getX(), y = getY();
            g.fill(x, y, x + width, y + height, isHoveredOrFocused() ? LIGHT : 0xff6b6956);
            g.fill(x + 1, y + 1, x + width - 1, y + height - 1, isHoveredOrFocused() ? 0xff35585a : 0xff283d40);
            g.drawCenteredString(Minecraft.getInstance().font, getMessage(), x + width / 2, y + 5, PAPER);
        }
    }
}
