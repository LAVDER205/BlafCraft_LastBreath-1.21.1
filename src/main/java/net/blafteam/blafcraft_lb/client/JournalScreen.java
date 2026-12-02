package net.blafteam.blafcraft_lb.client;

import net.blafteam.blafcraft_lb.BlafCraft_LB;
import net.blafteam.blafcraft_lb.expedition.ExpeditionMap;
import net.blafteam.blafcraft_lb.network.ExpeditionNetwork.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

final class JournalScreen extends InstrumentScreen {
    private static final ResourceLocation SECTION = BlafCraft_LB.id("textures/gui/mine_section.png");
    private static final int PAGES = 5;
    private final Journal entry;
    private int page;

    JournalScreen(Journal entry) {
        super("fog.journal");
        this.entry = entry;
    }

    @Override protected void init() {
        super.init();
        button(10, 177, 41, "fog.prev", () -> page = Math.floorMod(page - 1, PAGES));
        button(54, 177, 41, "fog.next", () -> page = (page + 1) % PAGES);
        button(101, 177, 193, entry.inside() ? "fog.exit" : "fog.enter", () -> {
            PacketDistributor.sendToServer(new Cross());
            onClose();
        });
    }

    @Override protected void drawInstrument(GuiGraphics g) {
        g.drawString(font, (page + 1) + " / " + PAGES, left + 260, top + 12, COPPER, false);
        if (page == PAGES - 1) {
            drawSurfaceMap(g);
            return;
        }
        int x = left + 10, y = top + 37;
        g.blit(SECTION, x, y, 0, 0, 92, 128, 92, 128);
        g.drawString(font, Component.translatable("fog.map"), x + 4, y + 4, LIGHT, true);
        String[] levels = {entry.surface() == 0 ? "?" : Integer.toString(entry.surface()), "23", "-24", "-61"};
        for (int i = 0; i < levels.length; i++) {
            boolean open = i < 2 || i <= entry.chapter();
            g.drawString(font, levels[i], x + 5, y + 21 + i * 30, open ? PAPER : 0xff839792, true);
        }
        int tx = left + 111;
        g.drawString(font, Component.translatable("fog.page." + page), tx, y + 2, LIGHT, false);
        String text = page == 0 ? "fog.objective." + entry.chapter() : "fog.guide." + page;
        g.drawWordWrap(font, Component.translatable(text), tx, y + 20, 181, PAPER);
    }

    private void drawSurfaceMap(GuiGraphics g) {
        int cx = left + PANEL_W / 2, cz = top + 100;
        int scale = 5;
        g.fill(left + 10, top + 37, left + PANEL_W - 10, top + 166, 0xff102429);
        for (int i = -5; i <= 5; i++) {
            g.fill(cx + i * 25, top + 40, cx + i * 25 + 1, top + 164, 0xff1e3639);
        }
        for (int i = -2; i <= 2; i++) {
            g.fill(left + 12, cz + i * 25, left + PANEL_W - 12, cz + i * 25 + 1, 0xff1e3639);
        }
        g.drawString(font, Component.translatable("fog.surface_map"), left + 16, top + 42, LIGHT, false);
        g.fill(cx - 120, cz - 6, cx + 121, cz + 7, 0xff475451);
        for (int x : new int[]{ExpeditionMap.WEST_WORKS, ExpeditionMap.EAST_DEPOT}) {
            int mx = cx + x * scale;
            g.renderOutline(mx - 20, cz - 25, 41, 51, COPPER);
            g.fill(mx - 2, cz + 8, mx + 3, cz + 13, 0xffefb56d);
            g.drawCenteredString(font, Component.translatable(x < 0 ? "fog.workshop" : "fog.depot"), mx, cz + 31, PAPER);
        }
        g.fill(cx - 3, cz + 7, cx + 4, cz + 14, LIGHT);
        g.drawCenteredString(font, Component.translatable("block.blafcraft_lb.shaft_lift"), cx, cz - 23, PAPER);
        if (entry.inside() && minecraft.player != null && minecraft.player.getBlockY() >= entry.surface() - 4) {
            int x = minecraft.player.getBlockX(), z = minecraft.player.getBlockZ();
            if (Math.abs(x) <= 26 && Math.abs(z) <= 9) {
                int px = cx + x * scale, pz = cz + z * scale;
                g.renderOutline(px - 3, pz - 3, 7, 7, 0xfff5f3d8);
            }
        }
        g.drawString(font, Component.translatable("fog.scale"), left + 17, top + 151, LIGHT, false);
    }
}
