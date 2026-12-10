package net.tsurugi.suit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.tsurugi.net.MoveNet;

/**
 * William Burroughs's only shinogi: "The Paradox of the Tell and the Apple". A large long bolt flies at very high speed and
 * corrects its course toward its target before every single step, so there is always another point between it and the
 * target to steer through (Zeno's arrow). It deals 125 damage on impact. While it flies the suit drains 5% of the hunger bar
 * a second; V again cancels it. The 20 second cooldown starts when the bolt ends, hit or cancelled.
 */
public final class BurroughsMoves {
    public static final int COUNT = 1;
    public static final int PARADOX = 0;
    public static final int COOLDOWN = 20 * 20;
    public static final float DAMAGE = 125.0F;
    /** Blocks per tick (60 blocks a second would be 3, so this outruns the suit). */
    public static final double SPEED = 4.0;
    public static final double RANGE = 160.0;
    /** Longest it can fly (ticks). */
    public static final int LIFE = 15 * 20;
    /** Exhaustion per tick: 4.0 is one hunger point, and a point is 5% of the bar, so this is 5% every second. */
    public static final float DRAIN_PER_TICK = 4.0F / 20.0F;

    private static MinecraftServer owner;
    private static final Map<UUID, Long> CD = new HashMap<>();
    private static final List<Bolt> BOLTS = new ArrayList<>();

    private BurroughsMoves() {}

    private static final class Bolt {
        final ServerLevel level;
        final UUID caster;
        final UUID target;
        Vec3 pos;
        Vec3 dir;
        int age;

        Bolt(ServerLevel level, UUID caster, UUID target, Vec3 pos, Vec3 dir) {
            this.level = level;
            this.caster = caster;
            this.target = target;
            this.pos = pos;
            this.dir = dir;
        }
    }

    private static void sync(ServerLevel sl) {
        if (owner != sl.getServer()) { // a new world: forget everything of the old one
            owner = sl.getServer();
            CD.clear();
            BOLTS.clear();
        }
    }

    private static Bolt boltOf(UUID id) {
        for (Bolt b : BOLTS) if (b.caster.equals(id)) return b;
        return null;
    }

    /** True while this player's bolt is in the air. */
    public static boolean active(ServerPlayer p) {
        return boltOf(p.getUUID()) != null;
    }

    /** The V key. */
    public static void use(ServerPlayer p, int move) {
        if (move != PARADOX || !TsurugiSuit.isPiloting(p) || !TsurugiSuit.isBurroughs(p)) return;
        ServerLevel sl = p.serverLevel();
        sync(sl);
        Bolt live = boltOf(p.getUUID());
        if (live != null) { // pressing V again cancels it
            end(live, "msg.tsurugi.burroughs.cancelled");
            return;
        }
        long now = sl.getGameTime();
        long left = CD.getOrDefault(p.getUUID(), 0L) - now;
        if (left > 0) {
            p.displayClientMessage(Component.translatable("msg.tsurugi.move.cooldown", (left + 19) / 20), true);
            return;
        }
        if (!TsurugiSuit.hasPower(p)) return;
        LivingEntity t = pick(p);
        if (t == null) {
            p.displayClientMessage(Component.translatable("msg.tsurugi.burroughs.notarget"), true);
            return;
        }
        Vec3 from = p.getEyePosition().add(p.getLookAngle().scale(1.2));
        Vec3 dir = center(t).subtract(from).normalize();
        BOLTS.add(new Bolt(sl, p.getUUID(), t.getUUID(), from, dir));
        sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 2.0F, 0.5F);
        p.displayClientMessage(Component.translatable("msg.tsurugi.burroughs.fired", t.getDisplayName()), true);
    }

    private static Vec3 center(Entity e) {
        return e.getBoundingBox().getCenter();
    }

    private static boolean ok(ServerPlayer p, LivingEntity e) {
        return MasamuneMoves.valid(p, e) && !(e instanceof TamableAnimal ta && ta.isOwnedBy(p));
    }

    /** The locked-on target first, then whatever is in the crosshair, then the nearest enemy. */
    private static LivingEntity pick(ServerPlayer p) {
        LivingEntity locked = Moves.lockedOf(p);
        if (locked != null && ok(p, locked) && locked.distanceTo(p) <= RANGE) return locked;
        LivingEntity t = MasamuneMoves.target(p, RANGE, false);
        if (t != null && ok(p, t)) return t;
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (Mob m : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(60.0))) {
            if (!(m instanceof Enemy) || !ok(p, m)) continue;
            double d = m.distanceToSqr(p);
            if (d < bd) {
                bd = d;
                best = m;
            }
        }
        return best;
    }

    private static void end(Bolt b, String msgKey) {
        BOLTS.remove(b);
        long now = b.level.getGameTime();
        CD.put(b.caster, now + COOLDOWN);
        if (b.level.getPlayerByUUID(b.caster) instanceof ServerPlayer sp) {
            MoveNet.cooldown(sp, PARADOX, COOLDOWN);
            if (msgKey != null) sp.displayClientMessage(Component.translatable(msgKey), true);
        }
    }

    /** Every level tick. */
    public static void tick(ServerLevel sl) {
        sync(sl);
        if (BOLTS.isEmpty()) return;
        List<Bolt> mine = new ArrayList<>();
        for (Bolt b : BOLTS) if (b.level == sl) mine.add(b);
        for (Bolt b : mine) step(sl, b);
    }

    private static void step(ServerLevel sl, Bolt b) {
        if (!(sl.getPlayerByUUID(b.caster) instanceof ServerPlayer p) || !TsurugiSuit.isPiloting(p) || !TsurugiSuit.isBurroughs(p)) {
            end(b, null);
            return;
        }
        if (!TsurugiSuit.hasPower(p)) {
            end(b, "msg.tsurugi.burroughs.drained");
            return;
        }
        TsurugiSuit.drain(p, DRAIN_PER_TICK);
        Entity te = sl.getEntity(b.target);
        if (!(te instanceof LivingEntity t) || !t.isAlive() || ++b.age > LIFE) {
            end(b, "msg.tsurugi.burroughs.lost");
            return;
        }
        // four 1-block steps a tick, and the heading is re-aimed at the target before each of them
        for (int i = 0; i < 4; i++) {
            Vec3 goal = center(t);
            Vec3 to = goal.subtract(b.pos);
            double dist = to.length();
            if (dist < 1.0E-4) {
                hit(sl, b, p, t);
                return;
            }
            b.dir = to.scale(1.0 / dist);
            Vec3 next = b.pos.add(b.dir.scale(Math.min(1.0, dist)));
            var block = sl.clip(new ClipContext(b.pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (block.getType() != HitResult.Type.MISS) {
                sl.sendParticles(ParticleTypes.CRIT, block.getLocation().x, block.getLocation().y, block.getLocation().z, 12, 0.2, 0.2, 0.2, 0.3);
                end(b, "msg.tsurugi.burroughs.blocked");
                return;
            }
            AABB box = t.getBoundingBox().inflate(0.4);
            if (box.contains(next) || box.clip(b.pos, next).isPresent()) {
                b.pos = next;
                hit(sl, b, p, t);
                return;
            }
            b.pos = next;
        }
        // the long bolt: a line of light about 5 blocks long
        for (int k = 0; k < 10; k++) {
            Vec3 q = b.pos.subtract(b.dir.scale(k * 0.5));
            sl.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        sl.sendParticles(ParticleTypes.CRIT, b.pos.x, b.pos.y, b.pos.z, 2, 0.05, 0.05, 0.05, 0.1);
    }

    private static void hit(ServerLevel sl, Bolt b, ServerPlayer p, LivingEntity t) {
        t.setLastHurtByMob(p);
        t.invulnerableTime = 0;
        t.hurt(sl.damageSources().playerAttack(p), DAMAGE);
        sl.sendParticles(ParticleTypes.EXPLOSION, b.pos.x, b.pos.y, b.pos.z, 1, 0.0, 0.0, 0.0, 0.0);
        sl.sendParticles(ParticleTypes.CRIT, b.pos.x, b.pos.y, b.pos.z, 30, 0.3, 0.3, 0.3, 0.6);
        sl.playSound(null, b.pos.x, b.pos.y, b.pos.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 1.2F, 1.6F);
        end(b, null);
    }
}
