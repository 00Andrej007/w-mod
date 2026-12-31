package ds;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class Game {
    static final String[] MODES = {"Name Reel", "Horse Race", "Last Standing", "Fastest Typer", "Guess Number", "Quick Math"};
    enum State { IDLE, COUNTDOWN, PLAYING, DONE }
    static State state = State.IDLE;
    static int mode = 0;
    static final Set<String> players = new LinkedHashSet<>();
    static final List<String> shown = new ArrayList<>(), order = new ArrayList<>();
    static final double[] speed = new double[8];
    static final Random random = new Random();
    static String winner = "", answer = "", question = "";
    static long endsAt = 0, animStart = 0;
    static final long ANIM = 9000;

    static boolean joinGame() { return mode < 3; }

    static void start() {
        players.clear();
        winner = "";
        int seconds;
        try { seconds = Math.max(3, Math.min(600, Integer.parseInt(Mod.cfg.delay.trim()))); }
        catch (NumberFormatException e) { seconds = 30; }
        endsAt = System.currentTimeMillis() + seconds * 1000L;
        state = State.COUNTDOWN;
        String text = MODES[mode] + " starts in " + seconds + "s!";
        if (joinGame()) text += " Type " + Mod.cfg.keyword.trim() + " to join";
        if (!Mod.cfg.twitch.isBlank()) text += " | Twitch: " + Mod.cfg.twitch;
        if (!Mod.cfg.youtube.isBlank()) text += " | YT: " + Mod.cfg.youtube;
        say(text);
    }

    static void say(String text) {
        var player = Minecraft.getInstance().player;
        if (Mod.cfg.announce && player != null) player.connection.sendChat(text.substring(0, Math.min(256, text.length())));
    }

    static void delay() { if (state == State.COUNTDOWN) endsAt += 10000; }

    static void skip() { if (state == State.COUNTDOWN) endsAt = System.currentTimeMillis(); }

    static void stop() { state = State.IDLE; players.clear(); }

    static void chat(String name, String text) {
        var me = Minecraft.getInstance().player;
        if (me == null || name.equalsIgnoreCase(me.getName().getString())) return;
        String t = text.trim();
        if (state == State.COUNTDOWN && joinGame() && t.equalsIgnoreCase(Mod.cfg.keyword.trim())) players.add(name);
        if (state == State.PLAYING && !joinGame() && t.equalsIgnoreCase(answer)) finish(name);
    }

    static void finish(String name) {
        winner = name;
        state = State.DONE;
        endsAt = System.currentTimeMillis() + 10000;
    }

    static void tick() {
        if (Minecraft.getInstance().player == null) { state = State.IDLE; return; }
        long now = System.currentTimeMillis();
        if (state == State.COUNTDOWN && now >= endsAt) begin(now);
        else if (state == State.PLAYING && joinGame() && now - animStart >= ANIM) finish(order.get(0));
        else if (state == State.DONE && now >= endsAt) state = State.IDLE;
    }

    static void begin(long now) {
        state = State.PLAYING;
        animStart = now;
        if (joinGame()) {
            if (players.isEmpty()) { state = State.IDLE; Mod.show("Nobody joined"); return; }
            order.clear();
            order.addAll(players);
            Collections.shuffle(order, random);
            shown.clear();
            shown.addAll(order.subList(0, Math.min(8, order.size())));
            Collections.shuffle(shown, random);
            for (int i = 0; i < speed.length; i++) speed[i] = 0.55 + random.nextDouble() * 0.4;
            return;
        }
        if (mode == 3) {
            answer = Mod.cfg.keyword.trim();
            question = "Type " + answer;
        } else if (mode == 4) {
            answer = String.valueOf(1 + random.nextInt(100));
            question = "Guess a number 1-100";
        } else {
            int a = 10 + random.nextInt(90), b = 10 + random.nextInt(90);
            answer = String.valueOf(a + b);
            question = "What is " + a + " + " + b + "?";
        }
        say(question + " First one wins!");
    }

    static void box(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xD0141019);
        g.fill(x, y, x + w, y + 2, 0xFFFF6FB5);
    }

    static void draw(GuiGraphicsExtractor g) {
        if (state == State.IDLE) return;
        var font = Minecraft.getInstance().font;
        long now = System.currentTimeMillis();
        long left = Math.max(0, (endsAt - now + 999) / 1000);
        if (joinGame()) {
            int rows = Math.min(10, players.size()), x = g.guiWidth() - 138, i = 0;
            box(g, x, 6, 132, 48 + rows * 10);
            g.text(font, MODES[mode], x + 6, 12, 0xFFFF6FB5, true);
            g.text(font, state == State.COUNTDOWN ? "Starts in " + left + "s" : "Started!", x + 6, 24, 0xFFFFD166, true);
            g.text(font, "Players: " + players.size(), x + 6, 36, 0xFFFFFFFF, true);
            List<String> list = new ArrayList<>(players);
            for (String name : list.subList(list.size() - rows, list.size()))
                g.text(font, "+ " + name, x + 6, 48 + 10 * i++, 0xFF6CFF8E, true);
        }
        int cx = g.guiWidth() / 2, y = 40;
        if (state == State.DONE) {
            box(g, cx - 100, y, 200, 44);
            g.centeredText(font, "\u2726 WINNER \u2726", cx, y + 10, 0xFFFFD166);
            g.centeredText(font, winner, cx, y + 26, (now / 300) % 2 == 0 ? 0xFF6CFF8E : 0xFFFFFFFF);
            return;
        }
        if (state == State.COUNTDOWN) {
            box(g, cx - 80, y, 160, 40);
            g.centeredText(font, MODES[mode], cx, y + 9, 0xFFFF6FB5);
            g.centeredText(font, "Starting in " + left, cx, y + 24, 0xFFFFFFFF);
            return;
        }
        if (!joinGame()) {
            box(g, cx - 100, y, 200, 40);
            g.centeredText(font, MODES[mode], cx, y + 9, 0xFFFF6FB5);
            g.centeredText(font, question, cx, y + 24, 0xFFFFFFFF);
            return;
        }
        double t = Math.min(1, (now - animStart) / (double) (ANIM - 500));
        if (mode == 0) {
            int steps = 50, index = (int) ((1 - Math.pow(1 - t, 3)) * steps);
            box(g, cx - 90, y, 180, 62);
            g.fill(cx - 86, y + 23, cx + 86, y + 39, 0x80FF6FB5);
            for (int row = -1; row <= 1; row++)
                g.centeredText(font, order.get(Math.floorMod(index + row - steps, order.size())), cx, y + 27 + row * 18, row == 0 ? 0xFFFFFFFF : 0xFF888888);
        } else if (mode == 1) {
            box(g, cx - 120, y, 240, 14 + shown.size() * 14);
            g.fill(cx + 108, y + 6, cx + 110, y + 10 + shown.size() * 14, 0xFFFFFFFF);
            for (int i = 0; i < shown.size(); i++) {
                String name = shown.get(i);
                double s = name.equals(order.get(0)) ? 1 : speed[i];
                double p = Math.max(0, Math.min(1, t * s + 0.05 * Math.sin(t * 14 + i * 2) * (1 - t)));
                int row = y + 8 + i * 14, px = cx - 30 + (int) (p * 132);
                g.text(font, name, cx - 114, row, 0xFFFFFFFF, true);
                g.fill(cx - 30, row + 3, px, row + 5, 0x80FF6FB5);
                g.fill(px, row, px + 6, row + 8, 0xFF000000 | (name.hashCode() | 0x606060));
            }
        } else {
            List<String> ranked = order.subList(0, Math.min(8, order.size()));
            box(g, cx - 80, y, 160, 22 + shown.size() * 12);
            g.centeredText(font, "Last one standing", cx, y + 7, 0xFFFFD166);
            for (int i = 0; i < shown.size(); i++) {
                int rank = ranked.indexOf(shown.get(i));
                boolean out = rank > 0 && t >= 1 - rank / (double) ranked.size();
                g.centeredText(font, out ? "\u2716 " + shown.get(i) : shown.get(i), cx, y + 20 + i * 12, out ? 0xFFFF5555 : 0xFF6CFF8E);
            }
        }
    }
}
