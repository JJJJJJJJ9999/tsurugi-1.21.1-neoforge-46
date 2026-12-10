package net.tsurugi.suit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.tsurugi.entity.FlyingTsurugi;
import net.tsurugi.net.MoveNet;

/**
 * Shinkai's five moves, for a player in the yellow Tsurugi and for Shinkai the blacksmith. Everything here is
 * server side: the client only picks a move (wheel) and asks to use it (key); cooldowns are sent back for the HUD.
 * Effects are plain objects ticked from the level tick ({@link #tick}).
 */
public final class Moves {
    public static final int GALE = 0;
    public static final int TORNADO = 1;
    public static final int VACUUM = 2;
    public static final int GEYSER = 3;
    public static final int BARRIER = 4;
    public static final int COUNT = 5;

    /** Hunger points (of 20) each move costs: a quarter, a half, three quarters, a half, a quarter. */
    public static final int[] COST = {5, 10, 15, 10, 5};
    /** Cooldown in ticks. For the vacuum, geyser and barrier it starts when the effect ends. */
    public static final int[] COOLDOWN = {25 * 20, 60 * 20, 45 * 20, 30 * 20, 25 * 20};

    public static final float GALE_DAMAGE = 50.0F;
    public static final double GALE_SPEED = 0.15; // 3 blocks a second
    public static final double GALE_LENGTH = 15.0;
    public static final double GALE_WIDTH = 10.0;
    public static final double GALE_HEIGHT = 6.0;
    public static final int GALE_LIFE = 220;

    public static final int TORNADO_TICKS = 30 * 20;
    public static final double TORNADO_HEIGHT = 75.0;
    public static final double TORNADO_TOP_RADIUS = 15.0; // 30 wide at the top
    public static final double TORNADO_BASE_RADIUS = 4.0;
    public static final double TORNADO_PULL_RANGE = 25.0; // extra reach of the pull around the funnel
    public static final float TORNADO_DAMAGE = 5.0F;
    public static final double TORNADO_AIM_RANGE = 100.0;
    public static final double TORNADO_FALLBACK = 60.0;

    public static final int VACUUM_TICKS = 45 * 20;
    public static final double VACUUM_HALF = 50.0; // 100 x 100 x 100

    public static final int GEYSER_TICKS = 20 * 20;
    /**
     * The jet is a chain of 20 x 20 blocks of water, each 4 long, added every 2 ticks at the far end in the direction
     * you aim, so it keeps growing (no length limit but this many pieces) and bends when you aim elsewhere.
     */
    public static final double GEYSER_SEG = 4.0;
    public static final int GEYSER_GROW_EVERY = 2;
    public static final int GEYSER_MAX_SEGS = 300;
    /** How far a new piece may turn away from the one before it (0..1 blend towards your aim). */
    public static final double GEYSER_TURN = 0.5;
    public static final int GEYSER_MAX_WATER = 4000;
    /** How far away the block under the crosshair can be for the jet to head for it. */
    public static final double GEYSER_AIM_RANGE = 256.0;
    public static final double GEYSER_HALF = 10.0; // 20 x 20 across
    public static final float GEYSER_DAMAGE = 6.0F;

    public static final int BARRIER_TICKS = 30 * 20;
    public static final float BARRIER_REDUCTION = 10.0F;

    public static final int WATER_RANGE = 30;
    /** Ticks Shinkai the blacksmith waits between one move and the next. */
    public static final int NPC_GAP = 6 * 20;

    private static MinecraftServer owner;
    private static final Map<UUID, long[]> CD = new HashMap<>();
    private static final Map<UUID, Long> GAP = new HashMap<>();
    private static final List<Gale> GALES = new ArrayList<>();
    private static final List<Tornado> TORNADOES = new ArrayList<>();
    private static final List<Vacuum> VACUUMS = new ArrayList<>();
    private static final List<Geyser> GEYSERS = new ArrayList<>();
    private static final List<Barrier> BARRIERS = new ArrayList<>();

    private Moves() {}

    // ------------------------------------------------------------------ casting

    /** The V key. */
    public static void use(ServerPlayer p, int move) {
        if (TsurugiSuit.isBurroughs(p)) { // William Burroughs has just the one
            BurroughsMoves.use(p, move);
            return;
        }
        if (TsurugiSuit.isMasamune(p)) { // the dark blue Tsurugi has its own six (so a sixth move is fine here)
            MasamuneMoves.use(p, move);
            return;
        }
        if (move < 0 || move >= COUNT) return;
        if (!TsurugiSuit.isPiloting(p) || !TsurugiSuit.isShinkai(p)) return;
        if (move == GEYSER && geyserOf(p) != null) {
            end(geyserOf(p));
            return;
        }
        if (move == BARRIER && barrierOf(p) != null) {
            end(barrierOf(p));
            return;
        }
        cast(p, move);
    }

    /** Set while Masamune's Power Copying casts one of these: missing hunger is paid for with health. */
    private static boolean payWithHealth;

    /** Power Copying casts a Shinkai move. */
    public static boolean castCopied(LivingEntity c, int move) {
        payWithHealth = true;
        try {
            return cast(c, move);
        } finally {
            payWithHealth = false;
        }
    }

    /** The entity this caster has locked on to, if it is in the same level and alive. */
    public static LivingEntity lockedOf(LivingEntity c) {
        Integer id = LOCK.get(c.getUUID());
        return id != null && id >= 0 && c.level().getEntity(id) instanceof LivingEntity t && t.isAlive() && t != c ? t : null;
    }

    public static boolean cast(LivingEntity c, int move) {
        if (!(c.level() instanceof ServerLevel sl)) return false;
        sync(sl);
        long now = sl.getGameTime();
        Player pl = c instanceof Player pp ? pp : null;
        long left = cooldownEnd(c, move) - now;
        if (left > 0 || active(c, move)) {
            if (pl != null && left > 0) say(pl, "msg.tsurugi.move.cooldown", (left + 19) / 20);
            return false;
        }
        boolean free = pl == null || pl.getAbilities().instabuild;
        int missing = 0;
        if (!free && pl.getFoodData().getFoodLevel() < COST[move]) {
            missing = COST[move] - pl.getFoodData().getFoodLevel();
            if (!payWithHealth || pl.getHealth() <= missing) {
                say(pl, "msg.tsurugi.move.hunger");
                return false;
            }
        }
        BlockPos water = move == GEYSER || move == BARRIER ? nearestWater(sl, c.blockPosition()) : null;
        if ((move == GEYSER || move == BARRIER) && water == null) {
            if (pl != null) say(pl, "msg.tsurugi.move.nowater");
            return false;
        }
        Vec3 eye = c.getEyePosition();
        Vec3 dir = aim(c);
        switch (move) {
            case GALE -> GALES.add(new Gale(sl, c, eye.add(dir.scale(1.0)), dir));
            case TORNADO -> TORNADOES.add(new Tornado(sl, c, tornadoSpot(sl, c, eye, dir)));
            case VACUUM -> VACUUMS.add(new Vacuum(sl, c));
            case GEYSER -> GEYSERS.add(new Geyser(sl, c, Vec3.atCenterOf(water)));
            default -> BARRIERS.add(new Barrier(sl, c));
        }
        if (!free) {
            pl.getFoodData().setFoodLevel(Math.max(0, pl.getFoodData().getFoodLevel() - COST[move]));
            if (missing > 0) pl.hurt(pl.damageSources().starve(), missing);
        }
        if (move == GALE || move == TORNADO) setCooldown(c, move, COOLDOWN[move], now);
        sl.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.5F, 0.6F);
        return true;
    }

    /** Where the player aims; a mob aims at its target. */
    private static Vec3 aim(LivingEntity c) {
        Vec3 eye = c.getEyePosition();
        if (c instanceof Mob m && m.getTarget() != null) {
            LivingEntity t = m.getTarget();
            Vec3 d = t.position().add(0.0, t.getBbHeight() * 0.5, 0.0).subtract(eye);
            if (d.lengthSqr() > 1.0E-4) return d.normalize();
        }
        return c.getLookAngle();
    }

    /** The crosshair block if there is one in range, otherwise 60 blocks away along the aim. */
    private static Vec3 tornadoSpot(ServerLevel sl, LivingEntity c, Vec3 eye, Vec3 dir) {
        if (c instanceof Mob m && m.getTarget() != null) return m.getTarget().position();
        BlockHitResult hit = sl.clip(new ClipContext(eye, eye.add(dir.scale(TORNADO_AIM_RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, c));
        if (hit.getType() == HitResult.Type.BLOCK) return hit.getLocation();
        return eye.add(dir.scale(TORNADO_FALLBACK));
    }

    private static boolean affects(LivingEntity caster, LivingEntity e) {
        if (e == caster || !e.isAlive() || e.isSpectator()) return false;
        return caster instanceof Player || e instanceof Player; // Shinkai the blacksmith only fights players
    }

    private static void damage(LivingEntity caster, LivingEntity e, float amount) {
        DamageSource src = caster instanceof Player p ? e.level().damageSources().playerAttack(p)
                : e.level().damageSources().mobAttack(caster);
        e.hurt(src, amount);
    }

    /** A pull (tornado, geyser): a boosting Tsurugi and the flying Musha / Shinkai ignore it. */
    private static void pulled(LivingEntity e, Vec3 v) {
        if (e instanceof FlyingTsurugi) return;
        if (e instanceof ServerPlayer sp && SuitEvents.isBoosting(sp)) return;
        push(e, v);
    }

    private static void push(LivingEntity e, Vec3 v) {
        e.setDeltaMovement(v);
        e.hurtMarked = true;
    }

    private static void say(Player p, String key, Object... args) {
        p.displayClientMessage(Component.translatable(key, args), true);
    }

    /** The water block (source or flowing) nearest to a position within 30 blocks, or null. Only looks at loaded chunks. */
    public static BlockPos nearestWater(ServerLevel sl, BlockPos at) {
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        int lo = Math.max(sl.getMinBuildHeight(), at.getY() - WATER_RANGE);
        int hi = Math.min(sl.getMaxBuildHeight() - 1, at.getY() + WATER_RANGE);
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (int x = at.getX() - WATER_RANGE; x <= at.getX() + WATER_RANGE; x++) {
            for (int z = at.getZ() - WATER_RANGE; z <= at.getZ() + WATER_RANGE; z++) {
                if (!sl.hasChunk(x >> 4, z >> 4)) continue;
                for (int y = lo; y <= hi; y++) {
                    q.set(x, y, z);
                    double d = q.distSqr(at);
                    if (d < bestD && sl.getFluidState(q).is(FluidTags.WATER)) {
                        bestD = d;
                        best = q.immutable();
                    }
                }
            }
        }
        return best;
    }

    public static boolean waterNear(ServerLevel sl, BlockPos at) {
        return nearestWater(sl, at) != null;
    }

    // ------------------------------------------------------------------ cooldowns

    private static void sync(ServerLevel sl) {
        if (owner != sl.getServer()) { // a new world: forget everything of the old one
            owner = sl.getServer();
            CD.clear();
            GAP.clear();
            LOCK.clear();
            GALES.clear();
            TORNADOES.clear();
            VACUUMS.clear();
            GEYSERS.clear();
            BARRIERS.clear();
        }
    }

    public static long cooldownEnd(LivingEntity c, int move) {
        long[] a = CD.get(c.getUUID());
        return a == null ? 0L : a[move];
    }

    private static void setCooldown(LivingEntity c, int move, int ticks, long now) {
        CD.computeIfAbsent(c.getUUID(), k -> new long[COUNT])[move] = now + ticks;
        if (c instanceof ServerPlayer sp) MoveNet.cooldown(sp, move, ticks);
    }

    private static boolean active(LivingEntity c, int move) {
        return switch (move) {
            case TORNADO, GALE -> false;
            case VACUUM -> vacuumOf(c) != null;
            case GEYSER -> geyserOf(c) != null;
            default -> barrierOf(c) != null;
        };
    }

    // ------------------------------------------------------------------ Shinkai the blacksmith

    /** Called every few ticks by the blacksmith: maybe starts a move against his target. */
    public static void think(LivingEntity b) {
        if (!(b.level() instanceof ServerLevel sl) || !(b instanceof Mob m) || m.getTarget() == null) return;
        sync(sl);
        long now = sl.getGameTime();
        if (GAP.getOrDefault(b.getUUID(), 0L) > now) return;
        double d = b.distanceTo(m.getTarget());
        boolean water = waterNear(sl, b.blockPosition());
        List<Integer> ok = new ArrayList<>();
        for (int mv = 0; mv < COUNT; mv++) {
            if (cooldownEnd(b, mv) > now || active(b, mv)) continue;
            boolean fits = switch (mv) {
                case GALE -> d < 45.0;
                case TORNADO -> d < 90.0;
                case VACUUM -> d < 45.0;
                case GEYSER -> d < 35.0 && water;
                default -> d < 30.0 && water && b.getHealth() < b.getMaxHealth() * 0.9F;
            };
            if (fits) ok.add(mv);
        }
        if (ok.isEmpty()) return;
        if (cast(b, ok.get(b.getRandom().nextInt(ok.size())))) GAP.put(b.getUUID(), now + NPC_GAP);
    }

    // ------------------------------------------------------------------ damage hook

    /** Water barrier: incoming damage is lowered by 10 (never below 0). */
    public static float reduce(LivingEntity e, float amount) {
        return barrierOf(e) != null ? Math.max(0.0F, amount - BARRIER_REDUCTION) : amount;
    }

    // ------------------------------------------------------------------ tick

    public static void tick(ServerLevel sl) {
        MasamuneMoves.tick(sl);
        BurroughsMoves.tick(sl);
        sync(sl);
        if (sl.getGameTime() % 5 == 0) {
            // tell each locked-on player where the target is, so the lock stays visible beyond the client's tracking range
            for (ServerPlayer sp : sl.players()) {
                Integer lid = LOCK.get(sp.getUUID());
                if (lid != null && sl.getEntity(lid) instanceof LivingEntity le && le.isAlive() && le != sp) {
                    net.tsurugi.net.MoveNet.lockPos(sp, new net.tsurugi.net.Packets.LockPos(lid, le.getX(), le.getY(), le.getZ(),
                            le.getBbWidth(), le.getBbHeight(), le.getName().getString()));
                }
            }
        }
        for (Iterator<Gale> it = GALES.iterator(); it.hasNext();) {
            Gale g = it.next();
            if (g.level == sl && !g.tick()) it.remove();
        }
        for (Iterator<Tornado> it = TORNADOES.iterator(); it.hasNext();) {
            Tornado t = it.next();
            if (t.level == sl && !t.tick()) it.remove();
        }
        for (Iterator<Vacuum> it = VACUUMS.iterator(); it.hasNext();) {
            Vacuum v = it.next();
            if (v.level == sl && !v.tick()) {
                it.remove();
                v.collapse();
            }
        }
        for (Iterator<Geyser> it = GEYSERS.iterator(); it.hasNext();) {
            Geyser g = it.next();
            if (g.level == sl && !g.tick()) {
                it.remove();
                g.collapse();
            }
        }
        for (Iterator<Barrier> it = BARRIERS.iterator(); it.hasNext();) {
            Barrier b = it.next();
            if (b.level == sl && !b.tick()) {
                it.remove();
                b.collapse();
            }
        }
    }

    private static Vacuum vacuumOf(LivingEntity c) {
        for (Vacuum v : VACUUMS) if (v.caster.equals(c.getUUID())) return v;
        return null;
    }

    private static Geyser geyserOf(LivingEntity c) {
        for (Geyser g : GEYSERS) if (g.caster.equals(c.getUUID())) return g;
        return null;
    }

    private static Barrier barrierOf(LivingEntity c) {
        for (Barrier b : BARRIERS) if (b.caster.equals(c.getUUID())) return b;
        return null;
    }

    /** Ask a geyser / barrier to stop; it collapses on its next tick. */
    private static void end(Geyser g) {
        g.age = GEYSER_TICKS;
    }

    private static void end(Barrier b) {
        b.age = BARRIER_TICKS;
    }

    private static LivingEntity casterOf(ServerLevel sl, UUID id) {
        Entity e = sl.getEntity(id);
        return e instanceof LivingEntity le && le.isAlive() ? le : null;
    }

    private static void particles(ServerLevel sl, ParticleOptions type, Vec3 at, Vec3 vel, double speed) {
        sl.sendParticles(type, at.x, at.y, at.z, 0, vel.x, vel.y, vel.z, speed);
    }

    // ------------------------------------------------------------------ 1. cutting gale

    private static final class Gale {
        final ServerLevel level;
        final UUID caster;
        Vec3 pos;
        final Vec3 dir;
        final Vec3 right;
        final Vec3 up;
        final Set<Integer> hit = new HashSet<>();
        int age;

        Gale(ServerLevel level, LivingEntity c, Vec3 pos, Vec3 dir) {
            this.level = level;
            this.caster = c.getUUID();
            this.pos = pos;
            this.dir = dir;
            Vec3 r = dir.cross(new Vec3(0.0, 1.0, 0.0));
            this.right = r.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : r.normalize();
            this.up = right.cross(dir).normalize();
        }

        boolean tick() {
            LivingEntity c = casterOf(level, caster);
            if (++age > GALE_LIFE) return false;
            pos = pos.add(dir.scale(GALE_SPEED));
            Vec3 center = pos.add(dir.scale(GALE_LENGTH * 0.5));
            for (int i = 0; i < 40; i++) {
                Vec3 q = center.add(dir.scale((level.random.nextDouble() - 0.5) * GALE_LENGTH))
                        .add(right.scale((level.random.nextDouble() - 0.5) * GALE_WIDTH))
                        .add(up.scale((level.random.nextDouble() - 0.5) * GALE_HEIGHT));
                particles(level, ParticleTypes.CLOUD, q, dir, 0.25);
            }
            if (c == null) return true; // the wind carries on even if its caster died, but hurts nobody new
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(GALE_LENGTH))) {
                if (!affects(c, e) || hit.contains(e.getId())) continue;
                Vec3 d = e.getBoundingBox().getCenter().subtract(center);
                if (Math.abs(d.dot(dir)) <= GALE_LENGTH * 0.5 + e.getBbWidth() * 0.5
                        && Math.abs(d.dot(right)) <= GALE_WIDTH * 0.5 + e.getBbWidth() * 0.5
                        && Math.abs(d.dot(up)) <= GALE_HEIGHT * 0.5 + e.getBbHeight() * 0.5) {
                    hit.add(e.getId());
                    MasamuneMoves.record(e, 0, GALE, 1.0F);
                    damage(c, e, GALE_DAMAGE);
                }
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ 2. tornado

    private static final class Tornado {
        final ServerLevel level;
        final UUID caster;
        final Vec3 base;
        int age;

        Tornado(ServerLevel level, LivingEntity c, Vec3 base) {
            this.level = level;
            this.caster = c.getUUID();
            this.base = base;
        }

        static double radius(double h) {
            return TORNADO_BASE_RADIUS + (TORNADO_TOP_RADIUS - TORNADO_BASE_RADIUS) * Mth.clamp(h / TORNADO_HEIGHT, 0.0, 1.0);
        }

        boolean tick() {
            if (++age > TORNADO_TICKS) return false;
            LivingEntity c = casterOf(level, caster);
            for (int i = 0; i < 90; i++) {
                double h = level.random.nextDouble() * TORNADO_HEIGHT;
                double ang = level.random.nextDouble() * Math.PI * 2.0;
                double r = radius(h) * (0.75 + 0.25 * level.random.nextDouble());
                Vec3 q = base.add(Math.cos(ang) * r, h, Math.sin(ang) * r);
                particles(level, i % 5 == 0 ? ParticleTypes.POOF : ParticleTypes.CLOUD, q, new Vec3(-Math.sin(ang), 0.1, Math.cos(ang)), 0.6);
            }
            if (c == null) return true;
            double reach = TORNADO_TOP_RADIUS + TORNADO_PULL_RANGE;
            AABB box = new AABB(base.x - reach, base.y - 8.0, base.z - reach, base.x + reach, base.y + TORNADO_HEIGHT, base.z + reach);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (!affects(c, e)) continue;
                double dx = base.x - e.getX();
                double dz = base.z - e.getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);
                double h = e.getY() - base.y;
                double r = radius(h);
                if (dist > r + TORNADO_PULL_RANGE) continue;
                double nx = dist < 1.0E-3 ? 0.0 : dx / dist;
                double nz = dist < 1.0E-3 ? 0.0 : dz / dist;
                // pull in, spin around and lift a little; a boosting Tsurugi is a lot faster than this and can get out
                Vec3 v = e.getDeltaMovement().scale(0.9).add(nx * 0.06 - nz * 0.1, dist < r ? 0.03 : 0.0, nz * 0.06 + nx * 0.1);
                double hs = Math.sqrt(v.x * v.x + v.z * v.z);
                if (hs > 1.2) v = new Vec3(v.x * 1.2 / hs, v.y, v.z * 1.2 / hs);
                pulled(e, v);
                MasamuneMoves.record(e, 0, TORNADO, 1.0F);
                if (dist < r + 2.0 && (age + e.getId()) % 20 == 0) damage(c, e, TORNADO_DAMAGE);
            }
            return true;
        }
    }

    // ------------------------------------------------------------------ 3. vacuum

    private static final class Vacuum {
        final ServerLevel level;
        final UUID caster;
        final AABB box;
        final Vec3 center;
        int age;

        Vacuum(ServerLevel level, LivingEntity c) {
            this.level = level;
            this.caster = c.getUUID();
            this.center = c.position();
            this.box = new AABB(center, center).inflate(VACUUM_HALF);
        }

        boolean tick() {
            LivingEntity c = casterOf(level, caster);
            if (c == null || ++age > VACUUM_TICKS) return false;
            boolean inside = box.contains(c.position());
            boolean looking = box.contains(c.getEyePosition());
            if (!inside && !looking) {
                if (c instanceof Mob m) looking = m.getTarget() != null && m.getTarget().isAlive();
                else looking = box.clip(c.getEyePosition(), c.getEyePosition().add(aim(c).scale(300.0))).isPresent();
            }
            if (!inside && !looking) return false; // eye contact broken and out of the region: it collapses
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                if (e.isSpectator() || !e.isAlive()) continue;
                // no air: suffocation like being stuck in gravel (1 damage a tick that ignores armour), but never for
                // Shinkai users (a player in the yellow suit, Shinkai the blacksmith) or the caster
                if (e != c && !TsurugiSuit.isShinkai(e) && !(e instanceof net.tsurugi.entity.ShinkaiBlacksmith)) {
                    e.hurt(level.damageSources().inWall(), 1.0F);
                }
                if (e != c) {
                    MasamuneMoves.record(e, 0, VACUUM, 1.0F);
                    if (e instanceof ServerPlayer sp) {
                        if (age % 5 == 0) MoveNet.slow(sp, 12);
                    } else if (e instanceof FlyingTsurugi f) {
                        f.slow(12);
                    }
                }
            }
            if (age % 2 == 0) faceFx();
            return true;
        }

        /** Air being pushed out of the cube: streaks of wind on its six faces, blowing outwards, near each player. */
        void faceFx() {
            for (ServerPlayer sp : level.players()) {
                if (sp.position().distanceTo(center) > VACUUM_HALF + 110.0) continue;
                for (int face = 0; face < 6; face++) {
                    int axis = face / 2;
                    double sign = face % 2 == 0 ? 1.0 : -1.0;
                    for (int i = 0; i < 8; i++) {
                        double[] pos = {sp.getX(), sp.getY() + 1.0, sp.getZ()};
                        double[] mid = {center.x, center.y, center.z};
                        double[] q = new double[3];
                        for (int k = 0; k < 3; k++) {
                            double v = pos[k] + (level.random.nextDouble() - 0.5) * 36.0; // near the player, on the face
                            q[k] = Mth.clamp(v, mid[k] - VACUUM_HALF, mid[k] + VACUUM_HALF);
                        }
                        q[axis] = mid[axis] + sign * VACUUM_HALF;
                        double[] n = new double[3];
                        n[axis] = sign;
                        level.sendParticles(sp, i % 3 == 0 ? ParticleTypes.POOF : ParticleTypes.CLOUD, true,
                                q[0], q[1], q[2], 0, n[0], n[1], n[2], 0.6);
                    }
                }
            }
        }

        void collapse() {
            LivingEntity c = casterOf(level, caster);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1.0, center.z, 3, 6.0, 3.0, 6.0, 0.0);
            level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 8.0F, 0.5F);
            long now = level.getGameTime();
            if (c != null) setCooldown(c, VACUUM, COOLDOWN[VACUUM], now);
            else CD.computeIfAbsent(caster, k -> new long[COUNT])[VACUUM] = now + COOLDOWN[VACUUM];
        }
    }

    // ------------------------------------------------------------------ 4. geyser

    private static final class Geyser {
        final ServerLevel level;
        final UUID caster;
        /** The chain: point 0 is the water block the jet comes out of, piece i runs from pts[i] to pts[i+1]. */
        final List<Vec3> pts = new ArrayList<>();
        Vec3 tipDir;
        int age;
        /** Water blocks the jet has placed (and will take away again). */
        final Set<Long> placed = new HashSet<>();

        Geyser(ServerLevel level, LivingEntity c, Vec3 origin) {
            this.level = level;
            this.caster = c.getUUID();
            pts.add(origin);
            this.tipDir = aim(c);
        }

        static Vec3 side(Vec3 dir) {
            Vec3 r0 = dir.cross(new Vec3(0.0, 1.0, 0.0));
            return r0.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : r0.normalize();
        }

        boolean tick() {
            LivingEntity c = casterOf(level, caster);
            if (c == null || ++age > GEYSER_TICKS) return false;
            // grow: a new piece at the far end, heading towards where you aim now (bent a limited amount)
            if (age % GEYSER_GROW_EVERY == 0 && pts.size() <= GEYSER_MAX_SEGS) {
                Vec3 from = pts.get(pts.size() - 1);
                Vec3 goal = geyserGoal(c);
                Vec3 want = null;
                if (goal == null) {
                    want = aim(c); // nothing to aim at: straight out along your look
                } else if (goal.distanceTo(from) > GEYSER_SEG * 0.75) {
                    want = goal.subtract(from).normalize(); // head for the block / locked entity
                } // else: it has arrived and waits
                if (want != null) {
                    Vec3 d = tipDir.scale(1.0 - GEYSER_TURN).add(want.scale(GEYSER_TURN));
                    tipDir = d.lengthSqr() < 1.0E-4 ? want : d.normalize();
                    Vec3 to = from.add(tipDir.scale(GEYSER_SEG));
                    pts.add(to);
                    fillWater(from, to);
                }
            }
            int n = pts.size() - 1;
            if (n < 1) return true;
            for (int i = 0; i < 110; i++) {
                int s = level.random.nextInt(n);
                Vec3 a = pts.get(s);
                Vec3 b = pts.get(s + 1);
                Vec3 dir = b.subtract(a).normalize();
                Vec3 right = side(dir);
                Vec3 up = right.cross(dir).normalize();
                Vec3 q = a.add(b.subtract(a).scale(level.random.nextDouble()))
                        .add(right.scale((level.random.nextDouble() - 0.5) * 2.0 * GEYSER_HALF))
                        .add(up.scale((level.random.nextDouble() - 0.5) * 2.0 * GEYSER_HALF));
                particles(level, i % 4 == 0 ? ParticleTypes.BUBBLE_POP : ParticleTypes.SPLASH, q, dir, 0.5);
            }
            if (age % 2 != 0) return true;
            // everything inside any piece is sucked towards that piece's middle and back down towards the water
            double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
            for (Vec3 v : pts) {
                minX = Math.min(minX, v.x); maxX = Math.max(maxX, v.x);
                minY = Math.min(minY, v.y); maxY = Math.max(maxY, v.y);
                minZ = Math.min(minZ, v.z); maxZ = Math.max(maxZ, v.z);
            }
            double pad = GEYSER_HALF + 3.0;
            AABB all = new AABB(minX - pad, minY - pad, minZ - pad, maxX + pad, maxY + pad, maxZ + pad);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, all)) {
                if (!affects(c, e)) continue;
                Vec3 ec = e.getBoundingBox().getCenter();
                for (int s = 0; s < n; s++) {
                    Vec3 a = pts.get(s);
                    Vec3 b = pts.get(s + 1);
                    Vec3 dir = b.subtract(a).normalize();
                    Vec3 d = ec.subtract(a);
                    double along = d.dot(dir);
                    if (along < -1.0 || along > GEYSER_SEG + 1.0) continue;
                    Vec3 right = side(dir);
                    Vec3 up = right.cross(dir).normalize();
                    if (Math.abs(d.dot(right)) > GEYSER_HALF || Math.abs(d.dot(up)) > GEYSER_HALF) continue;
                    Vec3 toAxis = a.add(dir.scale(along)).subtract(ec);
                    Vec3 pull = toAxis.lengthSqr() < 1.0E-4 ? Vec3.ZERO : toAxis.normalize().scale(0.16);
                    pulled(e, e.getDeltaMovement().scale(0.9).add(pull).add(dir.scale(-0.12)));
                    MasamuneMoves.record(e, 0, GEYSER, 1.0F);
                    if ((age + e.getId()) % 20 < 2) damage(c, e, GEYSER_DAMAGE);
                    break;
                }
            }
            return true;
        }

        /** Water blocks along one piece (a plus shape, only into air); stops at a limit so a long jet stays cheap. */
        void fillWater(Vec3 from, Vec3 to) {
            BlockPos last = null;
            Vec3 step = to.subtract(from);
            for (double s = 0.0; s <= 1.0; s += 0.125) {
                BlockPos c = BlockPos.containing(from.add(step.scale(s)));
                if (c.equals(last)) continue;
                last = c;
                for (BlockPos q : new BlockPos[]{c, c.above(), c.below(), c.north(), c.south(), c.east(), c.west()}) {
                    if (placed.size() >= GEYSER_MAX_WATER || !level.hasChunkAt(q) || placed.contains(q.asLong())) continue;
                    if (level.getBlockState(q).isAir()) {
                        level.setBlock(q, Blocks.WATER.defaultBlockState(), 2);
                        placed.add(q.asLong());
                    }
                }
            }
        }

        /** Takes every water block of the jet away again. */
        void clearTube() {
            for (long l : placed) {
                BlockPos q = BlockPos.of(l);
                if (level.hasChunkAt(q) && level.getBlockState(q).is(Blocks.WATER)) level.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
            }
            placed.clear();
        }

        /** The jet falls apart into puddles around the caster, which can feed the next geyser or barrier. */
        void collapse() {
            clearTube();
            LivingEntity c = casterOf(level, caster);
            BlockPos at = c != null ? c.blockPosition() : BlockPos.ZERO;
            if (c != null) {
                int placed = 0;
                for (int i = 0; i < 30 && placed < 5; i++) {
                    int x = at.getX() + level.random.nextInt(17) - 8;
                    int z = at.getZ() + level.random.nextInt(17) - 8;
                    if (!level.hasChunk(x >> 4, z >> 4)) continue;
                    BlockPos q = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
                    if (level.getBlockState(q).isAir() && level.getBlockState(q.below()).isSolidRender(level, q.below())) {
                        level.setBlock(q, Blocks.WATER.defaultBlockState(), 3);
                        placed++;
                    }
                }
                level.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 2.0F, 0.7F);
                setCooldown(c, GEYSER, COOLDOWN[GEYSER], level.getGameTime());
            } else {
                CD.computeIfAbsent(caster, k -> new long[COUNT])[GEYSER] = level.getGameTime() + COOLDOWN[GEYSER];
            }
        }
    }

    /**
     * Where a geyser should end up: the entity the caster has locked on to (homing), a mob's target, or the block
     * under the caster's crosshair. Null when it is pointing at nothing (then it just keeps going outward).
     */
    private static Vec3 geyserGoal(LivingEntity c) {
        if (c instanceof Mob m) {
            LivingEntity t = m.getTarget();
            return t != null && t.isAlive() ? t.position().add(0.0, t.getBbHeight() * 0.5, 0.0) : null;
        }
        Integer id = LOCK.get(c.getUUID());
        if (id != null && id >= 0 && c.level().getEntity(id) instanceof LivingEntity t && t.isAlive() && t != c
                && t.distanceTo(c) < 400.0) {
            return t.position().add(0.0, t.getBbHeight() * 0.5, 0.0);
        }
        Vec3 eye = c.getEyePosition();
        BlockHitResult hit = ((ServerLevel) c.level()).clip(new ClipContext(eye, eye.add(c.getLookAngle().scale(GEYSER_AIM_RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, c));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : null;
    }

    /** The entity each player has locked on to (client id, -1 for none), as reported by the client. */
    private static final Map<UUID, Integer> LOCK = new HashMap<>();

    public static void setLock(ServerPlayer p, int id) {
        if (id < 0) LOCK.remove(p.getUUID());
        else LOCK.put(p.getUUID(), id);
    }

    // ------------------------------------------------------------------ 5. water barrier

    private static final class Barrier {
        final ServerLevel level;
        final UUID caster;
        int age;

        Barrier(ServerLevel level, LivingEntity c) {
            this.level = level;
            this.caster = c.getUUID();
        }

        boolean tick() {
            LivingEntity c = casterOf(level, caster);
            if (c == null || ++age > BARRIER_TICKS) return false;
            Vec3 mid = c.position().add(0.0, c.getBbHeight() * 0.5, 0.0);
            double r = 2.2 + c.getBbWidth();
            for (int i = 0; i < 45; i++) {
                double yaw = level.random.nextDouble() * Math.PI * 2.0;
                double y = level.random.nextDouble() * 2.0 - 1.0;
                double rr = Math.sqrt(1.0 - y * y);
                Vec3 q = mid.add(Math.cos(yaw) * rr * r, y * r, Math.sin(yaw) * rr * r);
                particles(level, i % 3 == 0 ? ParticleTypes.BUBBLE_POP : ParticleTypes.SPLASH, q, Vec3.ZERO, 0.0);
            }
            return true;
        }

        void collapse() {
            LivingEntity c = casterOf(level, caster);
            long now = level.getGameTime();
            if (c != null) {
                level.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 1.5F, 1.0F);
                setCooldown(c, BARRIER, COOLDOWN[BARRIER], now);
            } else {
                CD.computeIfAbsent(caster, k -> new long[COUNT])[BARRIER] = now + COOLDOWN[BARRIER];
            }
        }
    }
}
