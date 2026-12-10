package net.tsurugi.world;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.tsurugi.entity.EnemyTsurugi;
import net.tsurugi.entity.RokuharaSoldier;

/**
 * Soldier shots: very fast bullets that are drawn as a trail of particles. They are not entities: each lives in this
 * list, moves 4 blocks a tick in 1-block steps, stops on blocks and hurts the first living thing it touches.
 */
public final class Bullets {
    private static final double SPEED = 4.0;
    private static final int LIFE = 40;
    private static final List<Bullet> LIVE = new ArrayList<>();

    private Bullets() {}

    private static final class Bullet {
        final ServerLevel level;
        final LivingEntity owner;
        Vec3 pos;
        final Vec3 vel;
        final float damage;
        int life = LIFE;

        Bullet(ServerLevel level, LivingEntity owner, Vec3 pos, Vec3 vel, float damage) {
            this.level = level;
            this.owner = owner;
            this.pos = pos;
            this.vel = vel;
            this.damage = damage;
        }
    }

    public static void fire(ServerLevel level, LivingEntity owner, Vec3 from, Vec3 dir, float damage) {
        LIVE.add(new Bullet(level, owner, from, dir.normalize().scale(SPEED), damage));
    }

    private static boolean hittable(Bullet b, Entity e) {
        return e.isAlive() && !e.isSpectator() && e != b.owner && e instanceof LivingEntity
                && !(e instanceof net.tsurugi.entity.BurroughsRifles) && !(b.owner instanceof net.tsurugi.entity.BurroughsRifles r && e.getUUID().equals(r.getOwnerId())) && !(e instanceof RokuharaSoldier) && !(e instanceof net.tsurugi.entity.FlyingTsurugi);
    }

    public static void tick(ServerLevel sl) {
        if (LIVE.isEmpty()) return;
        List<Bullet> mine = new ArrayList<>();
        for (Bullet b : LIVE) if (b.level == sl) mine.add(b);
        for (Bullet b : mine) {
            boolean done = --b.life <= 0;
            Vec3 step = b.vel.scale(0.25);
            for (int i = 0; i < 4 && !done; i++) {
                Vec3 next = b.pos.add(step);
                var block = sl.clip(new ClipContext(b.pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, b.owner));
                Vec3 end = block.getType() == HitResult.Type.MISS ? next : block.getLocation();
                EntityHitResult hit = ProjectileUtil.getEntityHitResult(sl, b.owner, b.pos, end,
                        new AABB(b.pos, end).inflate(0.5), e -> hittable(b, e));
                if (hit != null) {
                    Entity e = hit.getEntity();
                    boolean fire = b.owner instanceof net.tsurugi.entity.BurroughsRifles;
                    if (fire) e.setRemainingFireTicks(160); // alight before the hit, so a kill drops cooked food
                    var src = b.owner.isAlive() ? sl.damageSources().mobAttack(b.owner) : sl.damageSources().generic();
                    e.hurt(src, b.damage);
                    sl.sendParticles(ParticleTypes.CRIT, hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, 6, 0.1, 0.1, 0.1, 0.2);
                    done = true;
                    break;
                }
                sl.sendParticles(b.owner instanceof net.tsurugi.entity.BurroughsRifles ? ParticleTypes.FLAME : ParticleTypes.END_ROD, b.pos.x, b.pos.y, b.pos.z, 1, 0.0, 0.0, 0.0, 0.0);
                if (block.getType() != HitResult.Type.MISS) {
                    sl.sendParticles(ParticleTypes.SMOKE, end.x, end.y, end.z, 3, 0.05, 0.05, 0.05, 0.01);
                    done = true;
                    break;
                }
                b.pos = next;
            }
            if (done) LIVE.remove(b);
        }
    }
}
