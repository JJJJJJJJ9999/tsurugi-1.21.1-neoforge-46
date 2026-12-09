package net.tsurugi.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.tsurugi.suit.Moves;

/** Client side of Shinkai's moves: the selected move, cooldowns reported by the server, and the vacuum slow-down. */
public final class MoveClient {
    public static int selected = 0;
    private static final long[] END = new long[Moves.COUNT];
    private static long slowUntil;

    private static int lastLock = -1;

    private MoveClient() {}

    /** Tells the server which entity is locked on to (the geyser homes in on it); only sends changes. */
    public static void syncLock() {
        int id = LockOn.id();
        if (id != lastLock) {
            lastLock = id;
            net.tsurugi.net.MoveNet.lock(id);
        }
    }

    private static long now() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? 0L : mc.level.getGameTime();
    }

    public static void setCooldown(int move, int ticks) {
        if (move >= 0 && move < Moves.COUNT) END[move] = now() + ticks;
    }

    /** Remaining cooldown of a move in ticks (0 when ready). */
    public static int left(int move) {
        return (int) Math.max(0L, END[move] - now());
    }

    public static void slow(int ticks) {
        slowUntil = now() + ticks;
    }

    /** Booster speed factor: 0.6 while caught in a vacuum (not applied to its caster). */
    public static double speedFactor() {
        return now() < slowUntil ? 0.6 : 1.0;
    }

    public static void select(int move) {
        selected = Math.floorMod(move, Moves.COUNT);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.translatable("msg.tsurugi.move.selected", Component.translatable("move.tsurugi." + selected)), true);
        }
    }

    /** The selected move, with its cooldown, above the hotbar. */
    public static void draw(GuiGraphics g, Minecraft mc, int w, int h) {
        Font font = mc.font;
        int left = left(selected);
        Component name = Component.translatable("move.tsurugi." + selected);
        Component state = left > 0 ? Component.literal((left + 19) / 20 + "s") : Component.translatable("msg.tsurugi.move.ready");
        g.drawCenteredString(font, Component.empty().append(name).append(" - ").append(state), w / 2, h - 64, left > 0 ? 0xFFE0A040 : 0xFFE6F5B0);
    }
}
