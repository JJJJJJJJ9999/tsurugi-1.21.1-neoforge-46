package net.tsurugi.suit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.tsurugi.ModEntities;
import net.tsurugi.entity.GutsRope;
import net.tsurugi.entity.MasamuneBlacksmith;
import net.tsurugi.entity.MasamuneScorpion;
import net.tsurugi.net.MoveNet;

/**
 * Masamune's six shinogi, for a player in the dark blue Tsurugi and for Masamune the blacksmith. Server side only:
 * the client picks a move on the wheel and asks to use it (the same keys and packets as Shinkai's moves).
 * "Host health" below is the wearer's maximum health (the blacksmith counts as {@link #NPC_HOST}); the percentages of
 * it that Bad with the Bone, Finger Firearms and Gutted Like a Fish deal are true damage: armour, resistance and
 * enchantments do not reduce it.
 */
public final class MasamuneMoves {
    public static final int GRENADE = 0;
    public static final int BONE = 1;
    public static final int FINGERS = 2;
    public static final int GUTS = 3;
    public static final int HOT = 4;
    public static final int COPY = 5;
    public static final int COUNT = 6;

    /** Hunger points (of 20): 20%, 30%, 10%, 40%, 40%. Power Copying costs whatever the copied move costs. */
    public static final int[] COST = {4, 6, 2, 8, 8, 0};
    /** Share of the wielder's maximum health each move takes as true damage (armour does not reduce it). */
    public static final float[] HEALTH = {0.20F, 0.25F, 0.05F, 0.30F, 0.40F, 0.0F};
    public static final int[] COOLDOWN = {15 * 20, 20 * 20, 10 * 20, 40 * 20, 60 * 20, 30 * 20};

    /** Arm Cannon: the grenade flies this far, and then (or on contact) bursts over a bigger radius: it hurts the wielder too. */
    public static final double GRENADE_RANGE = 4.0;
    public static final double GRENADE_RADIUS = 8.0;
    public static final float GRENADE_DAMAGE = 40.0F;
    public static final double GRENADE_SPEED = 1.0;

    public static final float BONE_PERCENT = 0.25F;
    public static final double BONE_RANGE = 40.0;
    public static final double BONE_SPEED = 1.3;
    public static final double BONE_TURN = 0.35;

    public static final int FINGER_COUNT = 5;
    public static final float FINGER_PERCENT = 0.05F;
    public static final int FINGER_HOMING = 5 * 20;
    public static final int FINGER_STRAIGHT = 3 * 20;
    public static final double FINGER_SPEED = 1.4;
    public static final double FINGER_TURN = 0.2;

    public static final float GUTS_PERCENT = 0.30F;
    public static final double GUTS_RANGE = 20.0;
    /** The intestines are an entity with this much health; the bound one is held until it is cut through (no time limit). */
    public static final float GUTS_HEALTH = 150.0F;

    public static final int HOT_TICKS = 25 * 20;
    public static final float HOT_BONUS = 5.0F;
    /** "Tsurugi burn": one damage a second for this long after a hot hit; it works on Tsurugi, vanilla fire does not. */
    public static final int BURN_TICKS = 8 * 20;

    /** Masamune the blacksmith's health for the percentages (a player has 20; he gets two bars' worth). */
    public static final float NPC_HOST = 40.0F;
    public static final int NPC_GAP = 5 * 20;

    private static MinecraftServer owner;
    private static final Map<UUID, long[]> CD = new HashMap<>();
    private static final Map<UUID, Long> GAP = new HashMap<>();
    private static final Map<UUID, Long> HOT_UNTIL = new HashMap<>();
    private static final Map<UUID, Burn> BURNS = new HashMap<>();
    private static final Map<UUID, Bind> BINDS = new HashMap<>();
    private static final Map<UUID, Rec> LAST = new HashMap<>();
    private static final List<Shot> SHOTS = new ArrayList<>();

    private MasamuneMoves() {}

    /** What Power Copying remembers: who hit this entity, with which move, and how hard (host health of the caster). */
    private record Rec(int kind, int move, float host) {}

    // ------------------------------------------------------------------ use

    /** The V key. */
    public static void use(ServerPlayer p, int move) {
        if (move < 0 || move >= COUNT || !TsurugiSuit.isPiloting(p) || !TsurugiSuit.isMasamune(p)) return;
        cast(p, move, host(p), false);
    }

    public static float host(LivingEntity c) {
        return c instanceof Player p ? p.getMaxHealth() : NPC_HOST;
    }

    /** @param copied true when Power Copying is casting it: a missing hunger point is paid for with health instead */
    public static boolean cast(LivingEntity c, int move, float host, boolean copied) {
        if (!(c.level() instanceof ServerLevel sl)) return false;
        sync(sl);
        long now = sl.getGameTime();
        Player pl = c instanceof Player pp ? pp : null;
        long left = cooldownEnd(c, move) - now;
        if (left > 0) {
            if (pl != null) say(pl, "msg.tsurugi.move.cooldown", (left + 19) / 20);
            return false;
        }
        if (move == COPY) return copy(c, sl, now);
        LivingEntity gutted = null;
        if (move == GUTS) {
            gutted = target(c, GUTS_RANGE, true);
            if (gutted == null) {
                if (pl != null) say(pl, "msg.tsurugi.masamune.notarget");
                return false;
            }
        }
        if (!pay(c, COST[move], copied)) return false;
        bleed(c, HEALTH[move]);
        Vec3 eye = c.getEyePosition();
        Vec3 dir = aim(c);
        switch (move) {
            case GRENADE -> {
                SHOTS.add(new Shot(sl, c, GRENADE, eye.add(dir.scale(0.8)), dir.scale(GRENADE_SPEED), null, host));
                sl.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 1.5F, 0.6F);
            }
            case BONE -> {
                LivingEntity t = target(c, BONE_RANGE);
                SHOTS.add(new Shot(sl, c, BONE, eye.add(dir.scale(0.8)), dir.scale(BONE_SPEED), t == null ? null : t.getUUID(), host));
                sl.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.SKELETON_HURT, SoundSource.PLAYERS, 1.6F, 0.5F);
            }
            case FINGERS -> {
                LivingEntity t = target(c, 40.0);
                Vec3 side = dir.cross(new Vec3(0.0, 1.0, 0.0));
                side = side.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : side.normalize();
                for (int i = 0; i < FINGER_COUNT; i++) {
                    double k = (i - (FINGER_COUNT - 1) / 2.0) * 0.18;
                    Vec3 d = dir.add(side.scale(k)).add(0.0, (i % 2 == 0 ? 0.04 : -0.04), 0.0).normalize();
                    SHOTS.add(new Shot(sl, c, FINGERS, eye.add(dir.scale(0.7)).add(side.scale(k)), d.scale(FINGER_SPEED), t == null ? null : t.getUUID(), host));
                }
                sl.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.2F, 1.6F);
            }
            case GUTS -> {
                trueDamage(c, gutted, host * GUTS_PERCENT, GUTS, host);
                if (gutted.isAlive()) bind(sl, c, gutted);
                sl.playSound(null, gutted.getX(), gutted.getY(), gutted.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 1.5F, 0.5F);
            }
            default -> {
                HOT_UNTIL.put(c.getUUID(), now + HOT_TICKS);
                sl.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.4F, 0.6F);
            }
        }
        setCooldown(c, move, COOLDOWN[move], now);
        return true;
    }

    /** Power Copying: casts whatever shinogi last hit this entity, at the strength it had, at the price it cost. */
    private static boolean copy(LivingEntity c, ServerLevel sl, long now) {
        Player pl = c instanceof Player pp ? pp : null;
        Rec r = LAST.get(c.getUUID());
        if (r == null) {
            if (pl != null) say(pl, "msg.tsurugi.masamune.nocopy");
            return false;
        }
        boolean ok = r.kind() == 0 ? Moves.castCopied(c, r.move()) : cast(c, r.move(), r.host(), true);
        if (ok && r.kind() == 0) bleed(c, Moves.COST[r.move()] / 20.0F); // Masamune's own moves bled in cast
        if (ok) {
            setCooldown(c, COPY, COOLDOWN[COPY], now);
            if (pl != null) pl.displayClientMessage(Component.translatable("msg.tsurugi.masamune.copied",
                    Component.translatable((r.kind() == 0 ? "move.tsurugi." : "move.tsurugi.masamune.") + r.move())), true);
        }
        return ok;
    }

    /** Hunger first; a copied move takes the missing part from health (never the last point). */
    private static boolean pay(LivingEntity c, int cost, boolean copied) {
        if (!(c instanceof Player p) || p.getAbilities().instabuild || cost <= 0) return true;
        int food = p.getFoodData().getFoodLevel();
        if (food >= cost) {
            p.getFoodData().setFoodLevel(food - cost);
            return true;
        }
        int missing = cost - food;
        if (!copied || p.getHealth() <= missing) {
            say(p, "msg.tsurugi.move.hunger");
            return false;
        }
        p.getFoodData().setFoodLevel(0);
        p.hurt(p.damageSources().starve(), missing);
        return true;
    }

    /**
     * The wielder pays for the move in blood: this share of their maximum health, as true damage (no armour, resistance
     * or totem). It can never kill: the last half heart is always left. Creative players pay nothing.
     */
    private static void bleed(LivingEntity c, float share) {
        if (share <= 0.0F || (c instanceof Player p && p.getAbilities().instabuild)) return;
        float amount = host(c) * share;
        c.setHealth(Math.max(1.0F, c.getHealth() - amount));
        c.level().broadcastEntityEvent(c, (byte) 2); // the red flash
        if (c.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, c.getX(), c.getY() + c.getBbHeight() * 0.5, c.getZ(), 5, 0.25, 0.3, 0.25, 0.1);
        }
    }

    private static void say(Player p, String key, Object... args) {
        p.displayClientMessage(Component.translatable(key, args), true);
    }

    // ------------------------------------------------------------------ aiming and targets

    private static Vec3 aim(LivingEntity c) {
        if (c instanceof Mob m && m.getTarget() != null) {
            LivingEntity t = m.getTarget();
            Vec3 d = t.position().add(0.0, t.getBbHeight() * 0.5, 0.0).subtract(c.getEyePosition());
            if (d.lengthSqr() > 1.0E-4) return d.normalize();
        }
        return c.getLookAngle();
    }

    static boolean valid(LivingEntity c, Entity e) {
        if (!(e instanceof LivingEntity le) || e instanceof GutsRope || e == c || !le.isAlive() || le.isSpectator()) return false;
        if (le instanceof Player p && (p.isCreative() || p.getAbilities().invulnerable)) return false;
        if (!(c instanceof Player) && !(le instanceof Player)) return false; // the blacksmith only fights players
        if (le instanceof MasamuneScorpion s && c.getUUID().equals(s.getOwnerId())) return false;
        return !le.isAlliedTo(c);
    }

    /** The entity in the crosshair (in sight, no wall between), else the locked-on one, else a mob's own target. */
    public static LivingEntity target(LivingEntity c, double range) {
        return target(c, range, false);
    }

    /** @param strict you have to be looking straight at it (a narrow ray, and no falling back on the lock-on) */
    public static LivingEntity target(LivingEntity c, double range, boolean strict) {
        if (c instanceof Mob m) {
            LivingEntity t = m.getTarget();
            return t != null && valid(c, t) && t.distanceTo(c) <= range ? t : null;
        }
        Vec3 eye = c.getEyePosition();
        Vec3 look = c.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult wall = c.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, c));
        if (wall.getType() == HitResult.Type.BLOCK) end = wall.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(c.level(), c, eye, end,
                c.getBoundingBox().expandTowards(look.scale(range)).inflate(1.5), e -> valid(c, e), strict ? 0.1F : 0.6F);
        if (hit != null) return (LivingEntity) hit.getEntity();
        if (strict) return null;
        LivingEntity locked = Moves.lockedOf(c);
        if (locked != null && valid(c, locked) && locked.distanceTo(c) <= range && c.hasLineOfSight(locked)) return locked;
        return null;
    }

    private static LivingEntity nearest(ServerLevel sl, LivingEntity c, Vec3 at, double range) {
        LivingEntity best = null;
        double bd = Double.MAX_VALUE;
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(range))) {
            if (!valid(c, e)) continue;
            double d = e.distanceToSqr(at);
            if (d < bd) {
                bd = d;
                best = e;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ damage

    /** Damage that ignores armour, resistance and enchantments (but not invulnerability: creative players, a sleeping boss). */
    public static void trueDamage(LivingEntity caster, LivingEntity e, float amount, int move, float host) {
        if (amount <= 0.0F || !e.isAlive()) return;
        DamageSource src = caster instanceof Player p ? e.level().damageSources().playerAttack(p) : e.level().damageSources().mobAttack(caster);
        if (e.isInvulnerableTo(src)) return;
        record(e, 1, move, host);
        e.setLastHurtByMob(caster);
        e.invulnerableTime = 0;
        if (e.getHealth() - amount <= 0.0F) {
            e.hurt(e.level().damageSources().genericKill(), Float.MAX_VALUE);
        } else {
            e.hurt(src, 0.01F); // the red flash, the knockback frame and the "who hit me" bookkeeping
            e.setHealth(e.getHealth() - amount);
        }
        if (e.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 4, 0.25, 0.3, 0.25, 0.1);
        }
    }

    // ------------------------------------------------------------------ Power Copying bookkeeping

    private static boolean copier(LivingEntity e) {
        return e instanceof MasamuneBlacksmith || (e instanceof Player && TsurugiSuit.isMasamune(e));
    }

    /** A shinogi (kind 0 Shinkai's, 1 Masamune's) was used against this entity: Power Copying remembers the latest. */
    public static void record(LivingEntity victim, int kind, int move, float host) {
        if (move < 0 || (kind == 1 && move == COPY) || !copier(victim)) return;
        LAST.put(victim.getUUID(), new Rec(kind, move, host));
    }

    // ------------------------------------------------------------------ Gutted Like a Fish

    private static final class Bind {
        final ServerLevel level;
        final UUID caster;
        final UUID target;
        final Vec3 pos;
        final float yaw;
        final float pitch;
        final boolean hadNoGravity;
        final UUID rope;

        Bind(ServerLevel level, LivingEntity c, LivingEntity t, GutsRope rope) {
            this.rope = rope.getUUID();
            this.level = level;
            this.caster = c.getUUID();
            this.target = t.getUUID();
            this.pos = t.position();
            this.yaw = t.getYRot();
            this.pitch = t.getXRot();
            this.hadNoGravity = t.isNoGravity();
        }
    }

    private static void bind(ServerLevel sl, LivingEntity c, LivingEntity t) {
        GutsRope rope = ModEntities.GUTS_ROPE.get().create(sl);
        if (rope == null) return;
        rope.setCaster(c.getUUID());
        rope.moveTo(t.getX(), t.getY() + t.getBbHeight() * 0.5 - rope.getBbHeight() * 0.5, t.getZ(), t.getYRot(), 0.0F);
        sl.addFreshEntity(rope);
        Bind old = BINDS.get(t.getUUID());
        BINDS.put(t.getUUID(), new Bind(sl, c, t, rope));
        if (old != null) {
            t.setNoGravity(old.hadNoGravity);
            if (sl.getEntity(old.rope) instanceof GutsRope r) r.discard();
        }
    }

    /** A bound mob cuts at its intestines every 12 ticks with its own attack damage (at least 20), so it is never held for ever. */
    private static void breakFree(Mob m, Bind b) {
        if (m.tickCount % 12 != 0 || !(b.level.getEntity(b.rope) instanceof GutsRope rope) || !rope.isAlive()) return;
        double dmg = m.getAttributes().hasAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)
                ? m.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) : 0.0;
        m.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        rope.hurt(b.level.damageSources().mobAttack(m), (float) Math.max(20.0, dmg));
    }

    /** True while this entity is the intestines of a live bind. */
    public static boolean holds(UUID ropeId) {
        for (Bind b : BINDS.values()) {
            if (b.rope.equals(ropeId)) return true;
        }
        return false;
    }

    private static boolean ropeAlive(Bind b) {
        return b.level.getEntity(b.rope) instanceof LivingEntity r && r.isAlive();
    }

    /** Frozen in place by Gutted Like a Fish until the intestines are cut: cannot move, turn or boost (but can still swing). */
    public static boolean isBound(LivingEntity e) {
        Bind b = BINDS.get(e.getUUID());
        return b != null && ropeAlive(b);
    }

    private static boolean tickBind(Bind b) {
        Entity en = b.level.getEntity(b.target);
        if (!(en instanceof LivingEntity e) || !e.isAlive() || !ropeAlive(b)) {
            if (en instanceof LivingEntity le) le.setNoGravity(b.hadNoGravity);
            if (b.level.getEntity(b.rope) instanceof GutsRope r && r.isAlive()) r.discard(); // the target died: the gut goes too
            return false;
        }
        if (b.level.getEntity(b.rope) instanceof GutsRope r) { // the coil stays wrapped round the target
            r.setPos(e.getX(), e.getY() + e.getBbHeight() * 0.5 - r.getBbHeight() * 0.5, e.getZ());
        }
        e.setNoGravity(true);
        e.fallDistance = 0.0F;
        if (e.getDeltaMovement().lengthSqr() > 1.0E-6) {
            e.setDeltaMovement(Vec3.ZERO);
            e.hurtMarked = true;
        }
        if (e instanceof ServerPlayer sp) {
            boolean moved = sp.position().distanceToSqr(b.pos) > 0.01;
            boolean turned = Math.abs(sp.getYRot() - b.yaw) > 0.5F || Math.abs(sp.getXRot() - b.pitch) > 0.5F;
            if (moved || turned) sp.connection.teleport(b.pos.x, b.pos.y, b.pos.z, b.yaw, b.pitch);
        } else {
            e.setPos(b.pos.x, b.pos.y, b.pos.z);
            e.setYRot(b.yaw);
            e.setXRot(b.pitch);
            e.setYHeadRot(b.yaw);
            e.yBodyRot = b.yaw;
            if (e instanceof Mob m) {
                m.getNavigation().stop();
                breakFree(m, b); // every NPC (and any future one) saws at the gut that holds it
            }
        }
        // the lasso: a line of red spores from the caster to the bound one
        Entity caster = b.level.getEntity(b.caster);
        if (caster != null && b.level.getGameTime() % 2 == 0) {
            Vec3 from = caster.position().add(0.0, caster.getBbHeight() * 0.5, 0.0);
            Vec3 to = e.position().add(0.0, e.getBbHeight() * 0.5, 0.0);
            int n = Math.max(2, (int) (from.distanceTo(to) * 1.5));
            for (int i = 0; i <= n; i++) {
                Vec3 q = from.lerp(to, i / (double) n);
                b.level.sendParticles(ParticleTypes.CRIMSON_SPORE, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ Hot Blade

    public static boolean isHot(LivingEntity e) {
        Long until = HOT_UNTIL.get(e.getUUID());
        return until != null && until >= e.level().getGameTime();
    }

    /** Extra damage of the heated blade (0 when it is cold). */
    public static float hotBonus(LivingEntity e) {
        return isHot(e) ? HOT_BONUS : 0.0F;
    }

    private static boolean suited(LivingEntity e) {
        return TsurugiSuit.isPiloting(e) || e instanceof net.tsurugi.entity.FlyingTsurugi
                || (e instanceof net.minecraft.world.entity.npc.Villager v && VesselEvents.armed(v));
    }

    /** A strike with the hot blade connected: fire, and Tsurugi burn on whoever wears a Tsurugi. */
    public static void onHotHit(LivingEntity c, LivingEntity t) {
        if (!isHot(c) || !t.isAlive() || !(t.level() instanceof ServerLevel sl)) return;
        t.igniteForSeconds(BURN_TICKS / 20.0F);
        if (suited(t)) BURNS.put(t.getUUID(), new Burn(sl, c.getUUID(), sl.getGameTime() + BURN_TICKS));
    }

    private static final class Burn {
        final ServerLevel level;
        final UUID by;
        final long end;

        Burn(ServerLevel level, UUID by, long end) {
            this.level = level;
            this.by = by;
            this.end = end;
        }
    }

    private static boolean tickBurn(UUID id, Burn b) {
        Entity en = b.level.getEntity(id);
        if (!(en instanceof LivingEntity e) || !e.isAlive() || b.level.getGameTime() >= b.end) return false;
        if (e.isInWaterRainOrBubble()) { // water puts Tsurugi burn out like any fire
            b.level.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.7F, 1.2F);
            b.level.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
            return false;
        }
        b.level.sendParticles(ParticleTypes.FLAME, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(), 2, e.getBbWidth() * 0.3, e.getBbHeight() * 0.3, e.getBbWidth() * 0.3, 0.01);
        if ((b.end - b.level.getGameTime()) % 20 == 0) {
            Entity by = b.level.getEntity(b.by);
            if (by instanceof LivingEntity caster) trueDamage(caster, e, 1.0F, -1, 0.0F);
            else e.hurt(e.level().damageSources().magic(), 1.0F);
        }
        return true;
    }

    // ------------------------------------------------------------------ projectiles

    private static final class Shot {
        final ServerLevel level;
        final UUID caster;
        final int kind;
        final float host;
        Vec3 pos;
        Vec3 vel;
        UUID target;
        int age;
        double travelled;

        Shot(ServerLevel level, LivingEntity c, int kind, Vec3 pos, Vec3 vel, UUID target, float host) {
            this.level = level;
            this.caster = c.getUUID();
            this.kind = kind;
            this.pos = pos;
            this.vel = vel;
            this.target = target;
            this.host = host;
        }

        /** False when spent. */
        boolean tick() {
            Entity ce = level.getEntity(caster);
            if (!(ce instanceof LivingEntity c) || !c.isAlive()) return false;
            age++;
            boolean homing = kind == BONE || (kind == FINGERS && age <= FINGER_HOMING);
            if (kind == FINGERS && age > FINGER_HOMING + FINGER_STRAIGHT) return false;
            if (homing) {
                LivingEntity t = target == null ? null : level.getEntity(target) instanceof LivingEntity le && le.isAlive() ? le : null;
                if (t == null && age % 5 == 1) {
                    t = nearest(level, c, pos, 30.0);
                    target = t == null ? null : t.getUUID();
                }
                if (t != null) {
                    Vec3 want = t.position().add(0.0, t.getBbHeight() * 0.5, 0.0).subtract(pos);
                    if (want.lengthSqr() > 1.0E-4) {
                        double turn = kind == BONE ? BONE_TURN : FINGER_TURN;
                        double speed = vel.length();
                        Vec3 nv = vel.normalize().scale(1.0 - turn).add(want.normalize().scale(turn));
                        if (nv.lengthSqr() > 1.0E-6) vel = nv.normalize().scale(speed);
                    }
                }
            }
            Vec3 next = pos.add(vel);
            BlockHitResult wall = level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, c));
            boolean blocked = wall.getType() == HitResult.Type.BLOCK;
            if (blocked) next = wall.getLocation();
            travelled += pos.distanceTo(next);
            LivingEntity hit = null;
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, next).inflate(0.6))) {
                if (kind == GRENADE ? (e != c && valid(c, e)) : valid(c, e)) {
                    hit = e;
                    break;
                }
            }
            pos = next;
            fx();
            if (kind == GRENADE) {
                if (hit != null || blocked || travelled >= GRENADE_RANGE) {
                    explode(c);
                    return false;
                }
                return true;
            }
            if (hit != null) {
                float pct = kind == BONE ? BONE_PERCENT : FINGER_PERCENT;
                trueDamage(c, hit, host * pct, kind, host);
                if (kind == BONE) cage(hit);
                return false;
            }
            return !blocked && !(kind == BONE && travelled >= BONE_RANGE);
        }

        private void fx() {
            switch (kind) {
                case GRENADE -> {
                    level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 2, 0.05, 0.05, 0.05, 0.01);
                    level.sendParticles(ParticleTypes.FLAME, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
                }
                case BONE -> level.sendParticles(ParticleTypes.CLOUD, pos.x, pos.y, pos.z, 2, 0.1, 0.1, 0.1, 0.0);
                default -> level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }

        /** The ribs close round the target. */
        private void cage(LivingEntity t) {
            for (int i = 0; i < 24; i++) {
                double a = i / 24.0 * Math.PI * 2.0;
                for (int h = 0; h < 3; h++) {
                    level.sendParticles(ParticleTypes.CLOUD, t.getX() + Math.cos(a) * t.getBbWidth(), t.getY() + 0.3 + h * t.getBbHeight() * 0.35,
                            t.getZ() + Math.sin(a) * t.getBbWidth(), 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
            level.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.SKELETON_HURT, SoundSource.HOSTILE, 1.4F, 0.4F);
        }

        /** Iron shrapnel: hurts everything within the radius, the wielder included. No blocks are broken. */
        private void explode(LivingEntity c) {
            DamageSource src = level.damageSources().explosion(c, c);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos, pos).inflate(GRENADE_RADIUS))) {
                if (!e.isAlive() || e.isSpectator()) continue;
                if (e != c && !valid(c, e)) continue;
                double d = e.getBoundingBox().getCenter().distanceTo(pos);
                if (d > GRENADE_RADIUS) continue;
                float dmg = (float) (GRENADE_DAMAGE * (1.0 - d / GRENADE_RADIUS));
                if (dmg < 1.0F) continue;
                record(e, 1, GRENADE, host);
                e.hurt(src, dmg);
            }
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
            for (int i = 0; i < 60; i++) {
                Vec3 d = new Vec3(level.random.nextGaussian(), level.random.nextGaussian(), level.random.nextGaussian()).normalize();
                level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y, pos.z, 0, d.x, d.y, d.z, 1.2);
            }
            level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.PLAYERS, 3.0F, 1.0F);
        }
    }

    // ------------------------------------------------------------------ cooldowns, tick, blacksmith

    private static void sync(ServerLevel sl) {
        if (owner != sl.getServer()) { // a new world: forget everything of the old one
            owner = sl.getServer();
            CD.clear();
            GAP.clear();
            HOT_UNTIL.clear();
            BURNS.clear();
            BINDS.clear();
            LAST.clear();
            SHOTS.clear();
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

    public static void tick(ServerLevel sl) {
        tickAll(sl);
        steady(sl);
    }

    /**
     * Any damage marks a player as "hurt", which makes the server send its own (near zero) velocity to the client and
     * so throws a flying or boosting suit out of the sky. Whatever the source (burn, shots, mobs, moves, commands),
     * a flying or boosting pilot ignores the mark. Runs at the start and at the end of every level tick, so a mark set
     * between ticks (a packet, an event) is cleared before the server sends it too.
     */
    public static void steady(ServerLevel sl) {
        for (ServerPlayer sp : sl.players()) {
            if (sp.hurtMarked && TsurugiSuit.isPiloting(sp) && (SuitEvents.isFlying(sp) || SuitEvents.isBoosting(sp)) && !isBound(sp)) sp.hurtMarked = false;
        }
    }

    private static void tickAll(ServerLevel sl) {
        sync(sl);
        for (Iterator<Shot> it = SHOTS.iterator(); it.hasNext();) {
            Shot s = it.next();
            if (s.level == sl && !s.tick()) it.remove();
        }
        for (Iterator<Map.Entry<UUID, Bind>> it = BINDS.entrySet().iterator(); it.hasNext();) {
            Bind b = it.next().getValue();
            if (b.level == sl && !tickBind(b)) it.remove();
        }
        for (Iterator<Map.Entry<UUID, Burn>> it = BURNS.entrySet().iterator(); it.hasNext();) {
            Map.Entry<UUID, Burn> en = it.next();
            if (en.getValue().level == sl && !tickBurn(en.getKey(), en.getValue())) it.remove();
        }
        long now = sl.getGameTime();
        if (now % 3 == 0) {
            for (Iterator<Map.Entry<UUID, Long>> it = HOT_UNTIL.entrySet().iterator(); it.hasNext();) {
                Map.Entry<UUID, Long> en = it.next();
                if (en.getValue() < now) {
                    it.remove();
                } else if (sl.getEntity(en.getKey()) instanceof LivingEntity e) {
                    Vec3 hand = e.position().add(e.getLookAngle().scale(0.9)).add(0.0, e.getBbHeight() * 0.6, 0.0);
                    sl.sendParticles(ParticleTypes.FLAME, hand.x, hand.y, hand.z, 3, 0.15, 0.2, 0.15, 0.01);
                }
            }
        }
    }

    /** Called every few ticks by Masamune the blacksmith: maybe starts a move against his target. */
    public static void think(LivingEntity b) {
        if (!(b.level() instanceof ServerLevel sl) || !(b instanceof Mob m) || m.getTarget() == null) return;
        sync(sl);
        long now = sl.getGameTime();
        if (GAP.getOrDefault(b.getUUID(), 0L) > now) return;
        double d = b.distanceTo(m.getTarget());
        List<Integer> ok = new ArrayList<>();
        for (int mv = 0; mv < COUNT; mv++) {
            if (cooldownEnd(b, mv) > now) continue;
            boolean fits = switch (mv) {
                case GRENADE -> d < 6.0;
                case BONE -> d < 38.0;
                case FINGERS -> d < 32.0;
                case GUTS -> d < GUTS_RANGE - 1.0 && !isBound(m.getTarget());
                case HOT -> d < 24.0 && !isHot(b);
                default -> LAST.containsKey(b.getUUID());
            };
            if (fits) ok.add(mv);
        }
        if (ok.isEmpty()) return;
        if (cast(b, ok.get(b.getRandom().nextInt(ok.size())), host(b), false)) GAP.put(b.getUUID(), now + NPC_GAP);
    }
}
