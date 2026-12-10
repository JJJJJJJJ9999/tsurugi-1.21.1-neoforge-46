package net.tsurugi.suit;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.tsurugi.item.BurroughsCrossbowItem;

/**
 * The Burroughs crossbow's bolts leave already aimed: at the target you are locked onto, else at the nearest hostile
 * mob in sight. The aim is set once as the bolt is made (gravity allowed for); nothing steers it afterwards.
 */
public final class BurroughsAim {
    public static final double RANGE = 64.0;

    private BurroughsAim() {}

    /** Called as a projectile joins the world, before its first tick. */
    public static void retarget(Entity e) {
        if (!(e instanceof Projectile proj) || e.tickCount != 0) return;
        if (!(proj.getOwner() instanceof ServerPlayer p)) return;
        if (!(p.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof BurroughsCrossbowItem)
                && !(p.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof BurroughsCrossbowItem)) return;
        double speed = proj.getDeltaMovement().length();
        if (speed < 0.1) return;
        LivingEntity t = Moves.lockedOf(p);
        if (t == null || t.level() != p.level()) t = nearest(p);
        if (t == null) return;
        Vec3 from = proj.position();
        Vec3 to = t.getBoundingBox().getCenter();
        double dist = to.subtract(from).length();
        double ticks = dist / speed;
        // an arrow loses about 0.05 a tick of height squared over its flight; aim that much higher
        Vec3 aim = to.add(0.0, 0.025 * ticks * ticks, 0.0).subtract(from).normalize();
        proj.setDeltaMovement(aim.scale(speed));
        proj.setYRot((float) (Math.atan2(-aim.x, aim.z) * 57.29577951308232));
        proj.setXRot((float) (-Math.asin(Math.max(-1.0, Math.min(1.0, aim.y))) * 57.29577951308232));
        proj.yRotO = proj.getYRot();
        proj.xRotO = proj.getXRot();
    }

    /** Where a bolt goes: the locked target, else the nearest hostile mob in sight, else nothing. */
    public static LivingEntity pick(ServerPlayer p) {
        LivingEntity t = Moves.lockedOf(p);
        if (t != null && t.level() == p.level()) return t;
        return nearest(p);
    }

    private static LivingEntity nearest(ServerPlayer p) {
        List<Mob> mobs = p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(RANGE));
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (Mob m : mobs) {
            if (!(m instanceof Enemy) || !m.isAlive() || m.isSpectator() || !p.hasLineOfSight(m)) continue;
            double d = m.distanceToSqr(p);
            if (d < bd) {
                bd = d;
                best = m;
            }
        }
        return best;
    }
}
