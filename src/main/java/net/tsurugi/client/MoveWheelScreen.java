package net.tsurugi.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.tsurugi.suit.Moves;

/**
 * Shinkai's move wheel (hold U). Five sectors, the first at the top, clockwise. Click a sector or scroll to pick a move;
 * hold U to keep it open (let go to close; Esc also closes). The game keeps running while it is open. V uses the selected move.
 */
public class MoveWheelScreen extends Screen {
    private int n = Moves.COUNT;
    private double step = 360.0;
    private static final int INNER = 30;
    private static final int OUTER = 110;
    private static final int DEAD = 16;

    public MoveWheelScreen() {
        super(Component.translatable("key.tsurugi.moves"));
        this.n = MoveClient.count();
        this.step = 360.0 / n;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int hovered(double mx, double my) {
        double dx = mx - width / 2.0;
        double dy = my - height / 2.0;
        if (Math.hypot(dx, dy) < DEAD) return -1;
        double ang = Math.toDegrees(Math.atan2(dx, -dy)); // 0 = up, clockwise
        if (ang < 0) ang += 360.0;
        return (int) (((ang + step / 2.0) % 360.0) / step);
    }

    /** Draws sector i as one fill per pixel row: the ring slice cut by the two edges of the wedge. */
    private void sector(GuiGraphics g, int i, int color) {
        double a0 = Math.toRadians(i * step - step / 2.0);
        double a1 = Math.toRadians(i * step + step / 2.0);
        double u0x = Math.sin(a0), u0y = -Math.cos(a0);
        double u1x = Math.sin(a1), u1y = -Math.cos(a1);
        int cx = width / 2;
        int cy = height / 2;
        for (int y = -OUTER; y < OUTER; y++) {
            double yy = y + 0.5;
            double xo = Math.sqrt(OUTER * OUTER - yy * yy);
            double xi = Math.abs(yy) < INNER ? Math.sqrt(INNER * INNER - yy * yy) : -1.0;
            // wedge: cross(u0,p) >= gap and cross(p,u1) >= gap, linear in x for a fixed y
            double[] lim = {-xo, xo};
            if (!edge(lim, -u0y, u0x, yy) || !edge(lim, u1y, -u1x, yy)) continue;
            if (xi < 0) {
                fill(g, cx, cy + y, lim[0], lim[1], color);
            } else {
                fill(g, cx, cy + y, lim[0], Math.min(lim[1], -xi), color);
                fill(g, cx, cy + y, Math.max(lim[0], xi), lim[1], color);
            }
        }
    }

    /** Intersects lim with {x : a*x + b*y >= 1.5}. False if nothing is left. */
    private static boolean edge(double[] lim, double a, double b, double y) {
        double rhs = 1.5 - b * y;
        if (Math.abs(a) < 1.0E-9) return rhs <= 0.0;
        double x = rhs / a;
        if (a > 0) lim[0] = Math.max(lim[0], x);
        else lim[1] = Math.min(lim[1], x);
        return lim[0] < lim[1];
    }

    private static void fill(GuiGraphics g, int cx, int y, double x1, double x2, int color) {
        int a = (int) Math.ceil(x1);
        int b = (int) Math.floor(x2);
        if (b > a) g.fill(cx + a, y, cx + b, y + 1, color);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        int hov = hovered(mx, my);
        for (int i = 0; i < n; i++) {
            sector(g, i, i == hov ? 0xE0B8A81E : i == MoveClient.selected ? 0xB0786A10 : 0xB0201C08);
        }
        int mid = (INNER + OUTER) / 2;
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(i * step);
            int x = width / 2 + (int) Math.round(Math.sin(a) * mid);
            int y = height / 2 - (int) Math.round(Math.cos(a) * mid);
            int left = MoveClient.left(i);
            int col = i == hov ? 0xFF0A1204 : 0xFFF5EBB0;
            g.drawCenteredString(font, Component.translatable(MoveClient.key(i)), x, y - 8, col);
            g.drawCenteredString(font, left > 0 ? Component.literal((left + 19) / 20 + "s") : Component.translatable("msg.tsurugi.move.ready"), x, y + 4,
                    left > 0 ? 0xFFE0A040 : col);
        }
        int shown = hov >= 0 ? hov : MoveClient.selected;
        g.drawCenteredString(font, Component.translatable(MoveClient.key(shown) + ".info"), width / 2, height / 2 + OUTER + 8, 0xFFE6F5B0);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = hovered(mx, my);
        if (i >= 0) {
            MoveClient.select(i);
            onClose();
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        MoveClient.select(MoveClient.selected + (dy < 0 ? 1 : -1));
        return true;
    }

    /** The wheel is only open while its key is held: closes the moment it is let go. */
    @Override
    public void tick() {
        super.tick();
        long win = net.minecraft.client.Minecraft.getInstance().getWindow().getWindow();
        com.mojang.blaze3d.platform.InputConstants.Key k = ClientModEvents.MOVES.getKey();
        boolean down = k.getType() == com.mojang.blaze3d.platform.InputConstants.Type.MOUSE
                ? org.lwjgl.glfw.GLFW.glfwGetMouseButton(win, k.getValue()) == org.lwjgl.glfw.GLFW.GLFW_PRESS
                : com.mojang.blaze3d.platform.InputConstants.isKeyDown(win, k.getValue());
        if (!down) onClose();
    }
}
