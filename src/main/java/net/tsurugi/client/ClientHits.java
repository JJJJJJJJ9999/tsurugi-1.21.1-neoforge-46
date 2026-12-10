package net.tsurugi.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import net.tsurugi.suit.SlashHandler;
import net.tsurugi.suit.Stances;

/**
 * Client-side hit registration: the client works out what its own view says the slash / thrust touches (so what you
 * see is what you hit, whatever the lag) and reports the entity ids. The server re-checks every one of them against
 * its own copy of the volume with a small tolerance before any damage is done.
 */
public final class ClientHits {
    private static final double SLACK = 0.3;
    private static final double RANGE = 20.0;

    private ClientHits() {}

    private static boolean candidate(LocalPlayer p, Entity e) {
        return e instanceof LivingEntity && e != p && e.isAlive() && !e.isSpectator() && !(e instanceof ArmorStand)
                && e.distanceToSqr(p) <= RANGE * RANGE;
    }

    /** What the slash at this angle touches, as the client sees it. */
    public static int[] slash(LocalPlayer p, int angleDeg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return new int[0];
        double rad = Math.toRadians(SlashHandler.snap(angleDeg));
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        Vec3 look = p.getLookAngle();
        float yaw = p.getYRot() * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Mth.cos(yaw), 0, -Mth.sin(yaw));
        Vec3 up = right.cross(look).normalize();
        Vec3 eye = p.getEyePosition();
        List<Integer> ids = new ArrayList<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!candidate(p, e)) continue;
            Vec3 c = e.getBoundingBox().getCenter().subtract(eye);
            double a = c.dot(look);
            double x = c.dot(right);
            double y = c.dot(up);
            double along = x * cos + y * sin;
            double across = -x * sin + y * cos;
            double pad = Math.max(e.getBbWidth(), e.getBbHeight()) * 0.5 + 0.3 + SLACK;
            boolean in = a >= -pad && a <= SlashHandler.REACH + pad
                    && Math.abs(along) <= SlashHandler.HALF_LENGTH + pad && Math.abs(across) <= SlashHandler.HALF_THICKNESS + pad;
            if (in || Stances.inVerticalReach(p, Stance.current, (LivingEntity) e, eye, pad)) {
                ids.add(e.getId());
                if (ids.size() >= 32) break;
            }
        }
        return ids.stream().mapToInt(Integer::intValue).toArray();
    }

    private static Vec3 drag;
    private static long dragTime = Long.MIN_VALUE;

    /** The chudan box's direction: it trails the head the same way the server's does. */
    private static Vec3 dragged(LocalPlayer p, long now) {
        Vec3 target = p.getLookAngle();
        if (drag == null || now - dragTime > 3) drag = target;
        else if (now != dragTime) drag = Stances.drag(drag, target);
        dragTime = now;
        return drag;
    }

    /** What the chudan thrust (mode 1) or side stance (mode 2) touches right now, as the client sees it. */
    public static int[] thrust(LocalPlayer p, int mode) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return new int[0];
        double reach = mode == 1 ? Stances.THRUST_REACH : Stances.SIDE_REACH;
        double radius = mode == 1 ? Stances.THRUST_RADIUS : Stances.SIDE_RADIUS;
        Vec3 eye = p.getEyePosition();
        Vec3 look = dragged(p, mc.level.getGameTime());
        List<Integer> ids = new ArrayList<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!candidate(p, e)) continue;
            Vec3 c = e.getBoundingBox().getCenter().subtract(eye);
            double a = c.dot(look);
            double pad = Math.max(e.getBbWidth(), e.getBbHeight()) * 0.5 + 0.2 + SLACK;
            if (a < -pad || a > reach + pad) continue;
            if (!Stances.inChudanBox(c, look, a, radius, pad)) continue;
            ids.add(e.getId());
            if (ids.size() >= 32) break;
        }
        return ids.stream().mapToInt(Integer::intValue).toArray();
    }
}
