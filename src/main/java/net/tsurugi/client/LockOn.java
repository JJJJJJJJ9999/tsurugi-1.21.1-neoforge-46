package net.tsurugi.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.tsurugi.suit.TsurugiSuit;

/**
 * Lock-on. L locks the entity (or player) closest to the crosshair, if one is within about 30 degrees of it;
 * L with nothing in that cone drops the lock. The locked entity's ESP box turns white, the middle of the HUD points
 * at it, and chasing it as it flies away no longer needs the crosshair on it, only for it to be on screen.
 */
public final class LockOn {
    /** cos of 30 degrees. */
    public static final double CONE_COS = 0.866;
    public static final double RANGE = 160.0;
    /** Ticks an out-of-view (not tracked) target is remembered before the lock is dropped. */
    private static final int LOST_TICKS = 20 * 60 * 30; // half an hour: a target far out of sight stays locked
    private static int lost;
    private static int targetId = -1;
    /** Last position the server reported for the locked entity (used when the client no longer holds it). */
    private static int ghostId = -1;
    private static double gx, gy, gz;
    private static float gw, gh;
    private static String gname = "";

    public static void setGhost(int id, double x, double y, double z, float w, float h, String name) {
        if (id != targetId) return;
        ghostId = id;
        gx = x;
        gy = y;
        gz = z;
        gw = w;
        gh = h;
        gname = name;
    }

    /** Box of the locked entity as the server last reported it, only while the client has no such entity. */
    public static net.minecraft.world.phys.AABB ghostBox() {
        if (targetId < 0 || ghostId != targetId || target() != null) return null;
        return new net.minecraft.world.phys.AABB(gx - gw / 2.0, gy, gz - gw / 2.0, gx + gw / 2.0, gy + gh, gz + gw / 2.0);
    }

    public static Vec3 ghostCenter() {
        net.minecraft.world.phys.AABB b = ghostBox();
        return b == null ? null : b.getCenter();
    }

    public static String ghostName() {
        return gname;
    }

    private LockOn() {}

    /** The locked entity, or null (also when it died, left, or the lock was dropped). */
    public static Entity target() {
        if (targetId < 0) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        Entity e = mc.level.getEntity(targetId);
        return e != null && e.isAlive() ? e : null;
    }

    /** Entity id of the lock-on (-1 for none). */
    public static int id() {
        return targetId;
    }

    public static void clear() {
        targetId = -1;
    }

    /** The L key. */
    public static void press(LocalPlayer p) {
        Entity best = pick(p);
        if (best == null) {
            if (targetId >= 0) {
                targetId = -1;
                p.displayClientMessage(Component.translatable("msg.tsurugi.lock.off"), true);
            } else {
                p.displayClientMessage(Component.translatable("msg.tsurugi.lock.none"), true);
            }
        } else {
            targetId = best.getId();
            lost = 0;
            p.displayClientMessage(Component.translatable("msg.tsurugi.lock.on", best.getName()), true);
        }
    }

    private static Entity pick(LocalPlayer p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Entity best = null;
        double bestCos = CONE_COS;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == p || !(e instanceof LivingEntity) || !e.isAlive() || e.isSpectator()) continue;
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.length();
            if (d < 1.0 || d > RANGE || !visible(mc, eye, e)) continue;
            double c = to.dot(look) / d;
            if (c > bestCos) {
                bestCos = c;
                best = e;
            }
        }
        return best;
    }

    /** In line of sight: a clear ray from the eye to the middle, head or feet of the entity (no wall in between). */
    private static boolean visible(Minecraft mc, Vec3 eye, Entity e) {
        net.minecraft.world.phys.AABB bb = e.getBoundingBox();
        Vec3[] pts = {bb.getCenter(), new Vec3(bb.getCenter().x, bb.maxY - 0.1, bb.getCenter().z),
                new Vec3(bb.getCenter().x, bb.minY + 0.1, bb.getCenter().z)};
        for (Vec3 pt : pts) {
            net.minecraft.world.phys.BlockHitResult hit = mc.level.clip(new net.minecraft.world.level.ClipContext(eye, pt,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS) return true;
        }
        return false;
    }

    /** Once per client tick: drop the lock when it can no longer hold. Distance never drops it. */
    public static void tick(LocalPlayer p) {
        if (targetId < 0) return;
        if (!TsurugiSuit.isPiloting(p)) {
            targetId = -1;
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Entity raw = mc.level == null ? null : mc.level.getEntity(targetId);
        if (raw != null && !raw.isAlive()) targetId = -1; // died
        else if (raw == null && ++lost > LOST_TICKS) targetId = -1; // gone for good
        else if (raw != null) lost = 0;
    }
}
