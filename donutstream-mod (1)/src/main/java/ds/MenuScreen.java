package ds;

import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    private int x, y;

    public MenuScreen() { super(Component.literal("Donut Stream")); }

    @Override
    protected void init() {
        x = width / 2 - 150;
        y = Math.max(4, height / 2 - 119);
        field(44, "Twitch", Mod.cfg.twitch, v -> Mod.cfg.twitch = v);
        field(66, "YouTube", Mod.cfg.youtube, v -> Mod.cfg.youtube = v);
        field(88, "Join word", Mod.cfg.keyword, v -> Mod.cfg.keyword = v);
        field(110, "Pay alert from", Mod.cfg.minPay, v -> Mod.cfg.minPay = v);
        field(132, "Start delay (sec)", Mod.cfg.delay, v -> Mod.cfg.delay = v);
        button(10, 156, 135, "Game: " + Game.MODES[Game.mode], () -> { Game.stop(); Game.mode = (Game.mode + 1) % Game.MODES.length; });
        button(155, 156, 135, "Announce: " + (Mod.cfg.announce ? "On" : "Off"), () -> Mod.cfg.announce = !Mod.cfg.announce);
        button(10, 178, 135, "\u25b6 Start", () -> { if (!Mod.cfg.keyword.isBlank()) { Game.start(); onClose(); } });
        button(155, 178, 135, "\u25a0 Cancel", Game::stop);
        button(10, 200, 88, "Delay +10s", Game::delay);
        button(106, 200, 88, "Start now", Game::skip);
        button(202, 200, 88, "Reset profit", () -> { Mod.in = 0; Mod.out = 0; });
    }

    private void field(int dy, String label, String value, Consumer<String> set) {
        EditBox box = new EditBox(font, x + 100, y + dy, 190, 18, Component.literal(label));
        box.setMaxLength(40);
        box.setValue(value);
        box.setResponder(set);
        addRenderableWidget(box);
    }

    private void button(int dx, int dy, int w, String label, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> { action.run(); if (minecraft.gui.screen() == this) rebuildWidgets(); })
                .bounds(x + dx, y + dy, w, 20).build());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
        super.extractBackground(g, mx, my, a);
        g.fill(x, y, x + 300, y + 238, 0xF0141019);
        g.fill(x, y, x + 300, y + 3, 0xFFFF6FB5);
        g.fill(x, y + 24, x + 300, y + 25, 0x60FF6FB5);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        super.extractRenderState(g, mx, my, a);
        g.centeredText(font, "\u2726 DONUT STREAM \u2726", x + 150, y + 11, 0xFFFF6FB5);
        g.text(font, "Profit: $" + Mod.format(Mod.in - Mod.out), x + 10, y + 32, Mod.in >= Mod.out ? 0xFF6CFF8E : 0xFFFF6C6C, true);
        g.text(font, "+" + Mod.format(Mod.in) + "  -" + Mod.format(Mod.out), x + 170, y + 32, 0xFFAAAAAA, true);
        String[] labels = {"Twitch", "YouTube", "Join word", "Pay alert from", "Start delay (sec)"};
        for (int i = 0; i < labels.length; i++) g.text(font, labels[i], x + 10, y + 49 + i * 22, 0xFFFFFFFF, true);
        g.text(font, "Status: " + Game.state + "  Players: " + Game.players.size(), x + 10, y + 224, 0xFFFFD166, true);
    }

    @Override
    public void removed() { Mod.save(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
