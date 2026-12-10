package net.tsurugi.suit;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tsurugi.item.TsurugiBladeItem;
import net.neoforged.neoforge.network.PacketDistributor;
import net.tsurugi.net.Packets;

/**
 * Sword stances. Freestyle: no buffs. Jodan: +10 on downward strikes while flying. Gedan: +10 on upward strikes
 * while flying (both stack with the speed scaling, up to 80 in total). Chudan: no normal swing; hold left click for a
 * long narrow thrust (20 + up to 100 by speed = 120) or right click for a short wide side stance (20 + up to 80 = 100).
 */
public final class Stances {
    public static final int FREESTYLE = 0;
    public static final int JODAN = 1;
    public static final int CHUDAN = 2;
    public static final int GEDAN = 3;
    /** Extra damage of jodan (looking down) and gedan (looking up) strikes. */
    public static final float BONUS = 10.0F;
    /** The look direction (y component) beyond which a strike counts as downward / upward. */
    public static final double STRIKE_SLOPE = 0.3;
    /** The chudan thrust: long (blocks) and a lot narrower than the slash (which is 11 wide). */
    public static final double THRUST_REACH = 16.0;
    public static final double THRUST_RADIUS = 0.2;
    /** The chudan side stance (right click): a lot wider and a lot shorter than the thrust. */
    public static final double SIDE_REACH = 5.0;
    public static final double SIDE_RADIUS = 0.4;
    /** The box counts this much wider than its drawn radius, so a player-sized target still sees the old 2.8 / 3.2 blocks. */
    public static final double WIDTH_PAD = 0.1;
    /**
     * Half the height of the chudan hitbox (both stances), measured up and down from the look line. With the padding a
     * player-sized target adds (1.1) the box is 2 x (0.9 + 1.1) = 4 blocks tall; the width stays the radius above.
     */
    public static final double VERT_RADIUS = 0.9;

    /** True when a target's centre offset {@code c} (with {@code a} along the look line) is inside the chudan box. */
    public static boolean inChudanBox(Vec3 c, Vec3 look, double a, double radius, double pad) {
        Vec3 perp = c.subtract(look.scale(a));
        Vec3 side = look.cross(new Vec3(0.0, 1.0, 0.0));
        if (side.lengthSqr() < 1.0E-6) return perp.length() <= Math.max(radius, VERT_RADIUS) + pad; // straight up or down
        side = side.normalize();
        Vec3 up = side.cross(look).normalize();
        return Math.abs(perp.dot(side)) <= radius + WIDTH_PAD + pad && Math.abs(perp.dot(up)) <= VERT_RADIUS + pad;
    }
    /** Damage on top of the 20 base at full speed: thrust (left click) +160 = 180, side stance (right click) +140 = 160. */
    public static final float THRUST_BONUS = 160.0F;
    public static final float SIDE_BONUS = 140.0F;
    /** How much of the gap between the chudan box's direction and the head's direction closes each tick (the drag). */
    public static final double DRAG_RATE = 0.3;
    /** Landing a chudan hit makes you untouchable for this long (0.5 s); each further hit renews it. */
    public static final int PARRY_TICKS = 10;
    private static final Map<UUID, Vec3> DRAG = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> PARRY = new ConcurrentHashMap<>();

    /** One tick of drag: the direction {@code cur} moves part of the way to {@code target}, so the box trails the head. */
    public static Vec3 drag(Vec3 cur, Vec3 target) {
        if (cur == null) return target;
        Vec3 n = cur.add(target.subtract(cur).scale(DRAG_RATE));
        return n.lengthSqr() > 1.0E-6 ? n.normalize() : target;
    }

    /** True while this player's parry frames last. Plays the clash (when something hit them) and the caller cancels the damage. */
    public static boolean parry(ServerPlayer p, net.minecraft.world.damagesource.DamageSource src) {
        Long until = PARRY.get(p.getUUID());
        if (until == null) return false;
        ServerLevel level = p.serverLevel();
        if (level.getGameTime() > until) {
            PARRY.remove(p.getUUID());
            return false;
        }
        if (src.getEntity() != null || src.getDirectEntity() != null) {
            level.playSound(null, p.getX(), p.getY(), p.getZ(), net.minecraft.sounds.SoundEvents.SHIELD_BLOCK, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.5F);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), net.minecraft.sounds.SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.PLAYERS, 0.35F, 2.0F);
            level.sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1.0, p.getZ(), 14, 0.4, 0.5, 0.4, 0.4);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.0, p.getZ(), 10, 0.4, 0.5, 0.4, 0.2);
        }
        return true;
    }

    /** Extra tolerance (blocks) on targets the client reported, on top of the padding the server uses itself. */
    public static final double LAG_PAD = 1.5;
    /** The client's reports are only believed this close (blocks) and for this long (ticks). */
    public static final double REPORT_RANGE = 24.0;
    public static final int REPORT_TICKS = 8;
    /** Ticks before the thrust can hurt the same target again. */
    public static final int THRUST_INTERVAL = 6;
    /** Jodan / gedan: how far above / below you the slash can reach, and how far ahead and to the side of you. */
    public static final double VERT_REACH = 8.0;
    public static final double VERT_HORIZ = 6.0;
    public static final double VERT_SIDE = 3.0;

    private static final Map<UUID, Integer> STANCE = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> MODE = new ConcurrentHashMap<>();
    private static final Map<Long, Long> HITS = new HashMap<>();
    private static final Map<UUID, Report> REPORTS = new ConcurrentHashMap<>();

    private record Report(int[] ids, long time) {}

    private Stances() {}

    public static int get(Player p) {
        return STANCE.getOrDefault(p.getUUID(), FREESTYLE);
    }

    /** Chudan hold state of this player: 0 nothing, 1 left click (thrust), 2 right click (side stance). */
    public static int mode(Player p) {
        return MODE.getOrDefault(p.getUUID(), 0);
    }

    /** {@code id} is the stance in the low 4 bits and the chudan hold state above them. */
    public static void set(ServerPlayer p, int id) {
        int v = Mth.clamp(id & 15, FREESTYLE, GEDAN);
        int m = v == CHUDAN ? Mth.clamp((id >> 4) & 3, 0, 2) : 0;
        int packed = v | (m << 4);
        Integer old = STANCE.put(p.getUUID(), v);
        Integer oldMode = MODE.put(p.getUUID(), m);
        int oldPacked = (old == null ? 0 : old) | ((oldMode == null ? 0 : oldMode) << 4);
        if (oldPacked != packed) {
            PacketDistributor.sendToPlayersTrackingEntity(p, new Packets.StanceSync(p.getId(), packed));
        }
    }

    /** Tells a player who has just started to see {@code target} which stance it is in. */
    public static void sendTo(ServerPlayer viewer, ServerPlayer target) {
        int s = get(target);
        if (s != FREESTYLE) {
            int packed = s | (mode(target) << 4);
            PacketDistributor.sendToPlayer(viewer, new Packets.StanceSync(target.getId(), packed));
        }
    }

    /** The client's own view of what its thrust / side stance touches; used (checked) by the next ticks. */
    public static void clientHits(ServerPlayer p, int[] ids) {
        if (ids == null || ids.length == 0 || ids.length > 32) return;
        REPORTS.put(p.getUUID(), new Report(ids.clone(), p.serverLevel().getGameTime()));
    }

    /** Jodan reaches up, gedan reaches down: targets in a column in front of you, beyond the normal slash plane. */
    public static boolean inVerticalReach(Player p, LivingEntity t, Vec3 eye, double pad) {
        return inVerticalReach(p, get(p), t, eye, pad);
    }

    public static boolean inVerticalReach(Player p, int s, LivingEntity t, Vec3 eye, double pad) {
        if (s != JODAN && s != GEDAN) return false;
        Vec3 c = t.getBoundingBox().getCenter().subtract(eye);
        boolean inY = s == JODAN ? (c.y >= -pad && c.y <= VERT_REACH + pad) : (c.y <= pad && c.y >= -VERT_REACH - pad);
        if (!inY) return false;
        Vec3 look = p.getLookAngle();
        double lh = Math.sqrt(look.x * look.x + look.z * look.z);
        double fx = lh > 1.0E-4 ? look.x / lh : -Mth.sin(p.getYRot() * Mth.DEG_TO_RAD);
        double fz = lh > 1.0E-4 ? look.z / lh : Mth.cos(p.getYRot() * Mth.DEG_TO_RAD);
        double ahead = c.x * fx + c.z * fz;
        double side = c.x * fz - c.z * fx;
        return ahead >= -pad && ahead <= VERT_HORIZ + pad && Math.abs(side) <= VERT_SIDE + pad;
    }

    public static void forget(UUID id) {
        STANCE.remove(id);
        MODE.remove(id);
        TRAIL.remove(id);
        REPORTS.remove(id);
        DRAG.remove(id);
        PARRY.remove(id);
    }

    /** Extra damage this stance adds to a strike made while flying, looking along {@code lookY}. */
    public static float bonus(Player p, double lookY) {
        int s = get(p);
        if (s == JODAN && lookY < -STRIKE_SLOPE) return BONUS;
        if (s == GEDAN && lookY > STRIKE_SLOPE) return BONUS;
        return 0.0F;
    }

    /** Per player: x, y, z of last tick, last measured speed, ticks since the position last changed, ticks of zeros before that. */
    private static final Map<UUID, double[]> TRAIL = new ConcurrentHashMap<>();
    /** A measured speed is kept this many ticks while no new movement comes in (move packets do not arrive every tick). */
    private static final int KEEP_TICKS = 3;

    /** Records this tick's movement. Called every tick for every player. */
    private static void track(ServerPlayer p) {
        double[] t = TRAIL.get(p.getUUID());
        if (t == null) {
            TRAIL.put(p.getUUID(), new double[]{p.getX(), p.getY(), p.getZ(), 0.0, 99.0, 0.0});
            return;
        }
        double d = Math.sqrt(Mth.square(p.getX() - t[0]) + Mth.square(p.getY() - t[1]) + Mth.square(p.getZ() - t[2]));
        if (d > 1.0E-4) {
            // the position moved: speed is that distance over the ticks since the last change (several ticks of movement
            // can arrive in one go), so it is current straight away instead of an average over a window
            t[3] = Math.min(d / (t[5] + 1.0), 4.0); // a teleport is not speed
            t[4] = 0.0;
            t[5] = 0.0;
        } else {
            t[4] += 1.0;
            t[5] += 1.0;
        }
        t[0] = p.getX();
        t[1] = p.getY();
        t[2] = p.getZ();
    }

    /**
     * How fast the player is moving, in blocks per tick: the latest measured speed, held for a few ticks while no
     * new movement arrives. (Reading "this tick's movement" at the moment a click arrives gave 0 whenever no move
     * packet had come in that tick, which is why strikes only ever got the base damage plus the stance bonus.)
     */
    public static double speed(ServerPlayer p) {
        double[] t = TRAIL.get(p.getUUID());
        if (t == null || t[4] > KEEP_TICKS) return 0.0;
        return t[3];
    }

    /** Damage of the chudan hold: 20 base plus the bonus scaled by speed (full bonus at full speed). */
    public static float chudanDamage(ServerPlayer p, int mode) {
        float f = (float) Mth.clamp(speed(p) / Stat.maxSpeed(p), 0.0, 1.0);
        return Math.max(1.0F, SlashHandler.base(p) + (mode == 1 ? THRUST_BONUS : SIDE_BONUS) * f + Stat.bladeDelta(p));
    }

    /** Every tick, from the suit tick. */
    public static void tick(ServerPlayer p) {
        track(p);
        int mode = mode(p);
        if (get(p) != CHUDAN || mode == 0 || !TsurugiSuit.isPiloting(p) || !TsurugiSuit.hasPower(p)
                || !(p.getMainHandItem().getItem() instanceof TsurugiBladeItem)
                // chudan only does anything while boosting: it tunnels and it hurts, and without a boost it is harmless
                || !SuitEvents.isBoosting(p)) {
            DRAG.remove(p.getUUID());
            return;
        }
        SlashHandler.tunnel(p);
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        Vec3 eye = p.getEyePosition();
        Vec3 look = drag(DRAG.get(p.getUUID()), p.getLookAngle()); // the box trails the head a little
        DRAG.put(p.getUUID(), look);
        double reach = mode == 1 ? THRUST_REACH : SIDE_REACH;
        double radius = mode == 1 ? THRUST_RADIUS : SIDE_RADIUS;
        float dmg = chudanDamage(p, mode);
        AABB area = new AABB(eye, eye.add(look.scale(reach))).inflate(Math.max(radius, VERT_RADIUS) + 2.0);
        Set<LivingEntity> cands = new LinkedHashSet<>(level.getEntitiesOfClass(LivingEntity.class, area));
        Set<Integer> reported = new HashSet<>();
        Report rep = REPORTS.get(p.getUUID());
        if (rep != null && now - rep.time() <= REPORT_TICKS) {
            for (int id : rep.ids()) {
                if (level.getEntity(id) instanceof LivingEntity le && le.distanceToSqr(p) <= REPORT_RANGE * REPORT_RANGE) {
                    cands.add(le);
                    reported.add(id);
                }
            }
        }
        for (LivingEntity t : cands) {
            if (t == p || !t.isAlive() || t.isSpectator() || t instanceof ArmorStand) continue;
            if (t.isAlliedTo(p) || (t instanceof TamableAnimal ta && ta.isOwnedBy(p))) continue;
            Vec3 c = t.getBoundingBox().getCenter().subtract(eye);
            double a = c.dot(look);
            double pad = Math.max(t.getBbWidth(), t.getBbHeight()) * 0.5 + 0.2 + (reported.contains(t.getId()) ? LAG_PAD : 0.0);
            if (a < -pad || a > reach + pad) continue;
            if (!inChudanBox(c, look, a, radius, pad)) continue;
            long key = ((long) p.getId() << 32) | (t.getId() & 0xFFFFFFFFL);
            Long last = HITS.get(key);
            if (last != null && now - last < THRUST_INTERVAL) continue;
            HITS.put(key, now);
            if (t.hurt(level.damageSources().playerAttack(p), dmg + MasamuneMoves.hotBonus(p))) {
                MasamuneMoves.onHotHit(p, t);
                PARRY.put(p.getUUID(), now + PARRY_TICKS);
                t.knockback(0.6, Mth.sin(p.getYRot() * Mth.DEG_TO_RAD), -Mth.cos(p.getYRot() * Mth.DEG_TO_RAD));
                level.sendParticles(ParticleTypes.CRIT, t.getX(), t.getY() + t.getBbHeight() * 0.5, t.getZ(), 6, 0.2, 0.2, 0.2, 0.2);
            }
        }
        if (now % 2 == 0) {
            Vec3 tip = eye.add(look.scale(mode == 1 ? 3.0 : 2.0));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, tip.x, tip.y, tip.z, 2, mode == 1 ? 0.1 : 0.8, mode == 1 ? 0.1 : 0.4, mode == 1 ? 0.1 : 0.8, 0.02);
        }
        if (now % 100 == 0) HITS.values().removeIf(v -> now - v > 100);
    }
}
