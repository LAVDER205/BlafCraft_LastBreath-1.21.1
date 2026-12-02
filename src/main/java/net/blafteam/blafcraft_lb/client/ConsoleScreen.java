package net.blafteam.blafcraft_lb.client;

import net.blafteam.blafcraft_lb.network.ExpeditionNetwork.*;
import net.blafteam.blafcraft_lb.puppet.PuppetControl;
import net.blafteam.blafcraft_lb.puppet.PuppetControl.Action;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

final class ConsoleScreen extends InstrumentScreen {
    private Console data;
    private int ticks;

    ConsoleScreen(Console data) { super("fog.console"); this.data = data; }
    void update(Console packet) { data = packet; }

    @Override protected void init() {
        super.init();
        button(148, 96, 68, "fog.salvage", () -> send(Action.SALVAGE));
        button(216, 96, 78, data.induction() ? "fog.magnet" : "fog.scan", () -> send(Action.ABILITY));
        button(148, 116, 68, "fog.unload", () -> send(Action.UNLOAD));
        button(216, 116, 78, "fog.fuel", () -> send(Action.FUEL));
        button(199, 139, 42, "↑", () -> send(Action.NORTH));
        button(154, 159, 42, "←", () -> send(Action.WEST));
        button(199, 159, 42, "↓", () -> send(Action.SOUTH));
        button(244, 159, 42, "→", () -> send(Action.EAST));
    }

    @Override protected void drawInstrument(GuiGraphics g) {
        int x = left + 10, y = top + 36, cell = 8;
        g.fill(x, y, x + 128, y + 128, 0xff0c1c22);
        for (int i = 0; i < data.tiles().length(); i++) {
            int px = x + 4 + i % PuppetControl.GRID * cell;
            int py = y + 4 + i / PuppetControl.GRID * cell;
            int color = switch (data.tiles().charAt(i)) {
                case '#' -> 0xff526d6b;
                case 'C' -> 0xffe3ae65;
                case 'L' -> 0xff72c9cd;
                case '~' -> 0xff31536b;
                default -> 0xff213a3e;
            };
            g.fill(px, py, px + cell - 1, py + cell - 1, color);
        }
        g.fill(x + 61, y + 61, x + 66, y + 66, 0xffecf9d9);
        g.drawString(font, "X " + data.x() + "   Z " + data.z(), x + 2, y + 134, LIGHT, false);
        int tx = left + 149;
        g.drawString(font, Component.translatable("fog.puppet_charge", data.mana()), tx, y + 3, LIGHT, false);
        g.drawString(font, Component.translatable("fog.hull", data.hull()), tx, y + 20, PAPER, false);
        g.drawString(font, Component.translatable("fog.cargo", data.used(), data.slots()), tx, y + 37, PAPER, false);
        g.drawString(font, Component.translatable("fog.radar_key"), x, top + 185, COPPER, false);
    }

    @Override public void tick() {
        if (++ticks % 10 == 0) send(Action.POLL);
    }

    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        Action action = switch (key) {
            case GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_UP -> Action.NORTH;
            case GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_RIGHT -> Action.EAST;
            case GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_DOWN -> Action.SOUTH;
            case GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_LEFT -> Action.WEST;
            default -> null;
        };
        if (action == null) return super.keyPressed(key, scanCode, modifiers);
        send(action);
        return true;
    }

    @Override public void removed() {
        if (minecraft != null && minecraft.getConnection() != null) send(Action.CLOSE);
        super.removed();
    }

    private static void send(Action action) { PacketDistributor.sendToServer(new Input(action)); }
}
