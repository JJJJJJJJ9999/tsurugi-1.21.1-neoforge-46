package net.tsurugi.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Rokuhara Tsurugi. It patrols the air above its base and fights like a player in a Tsurugi: it climbs above its
 * target, dives down onto it (the faster the dive the harder the hit) and swings back up for another pass.
 * Wears the same default (red) Tsurugi as the player.
 */
public abstract class FlyingTsurugi extends Monster {
    /** Blocks per tick, the same top speed as a player (50 blocks per second). */
    public static final double MAX_SPEED = net.tsurugi.suit.Stat.BASE_SPEED;
    public static final float BASE_DAMAGE = 10.0F;
    public static final float MAX_DAMAGE = 40.0F;
    private static final int CLIMB = 0;
    private static final int DIVE = 1;

    private int phase = CLIMB;
    private int phaseTicks;
    private int hitCooldown;
    private int slowTicks;
    private Vec3 patrolPoint;
    private int patrolTicks;

    protected FlyingTsurugi(EntityType<? extends FlyingTsurugi> type, Level level) {
        super(type, level);
        this.xpReward = 30;
        this.setNoGravity(true);
        this.setPersistenceRequired();
    }

    /** A base's garrison is placed once, with the base; peaceful mode does not clear it. */
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    /** Anything hostile (the Enemy interface, so modded monsters too) except the base garrisons and Shinkai. */
    public static boolean isFoe(LivingEntity e) {
        return e instanceof net.minecraft.world.entity.monster.Enemy && !(e instanceof FlyingTsurugi) && !(e instanceof RokuharaSoldier);
    }

    /** True while this one stands where it is and does nothing. */
    protected boolean holdsStill() {
        return false;
    }

    /** Hostile mobs are targets too, not just players. */
    protected void targetHostiles() {
        targetSelector.addGoal(3, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(this,
                net.minecraft.world.entity.Mob.class, 10, false, false, FlyingTsurugi::isFoe));
    }

    /** Caught in a vacuum: top speed drops to 60% for a moment. */
    public void slow(int ticks) {
        slowTicks = Math.max(slowTicks, ticks);
    }

    /** Never despawns, whatever the difficulty or distance. */
    @Override
    public void checkDespawn() {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hasRestriction()) {
            tag.putLong("TsHome", getRestrictCenter().asLong());
            tag.putInt("TsRadius", (int) getRestrictRadius());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("TsHome")) restrictTo(BlockPos.of(tag.getLong("TsHome")), Math.max(20, tag.getInt("TsRadius")));
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    /** Most Tsurugi fliers shrug off falls; Masamune does not. */
    /** True for a hunter that never gives up: it keeps its target at any distance and speeds up to catch it. */
    protected boolean relentless() {
        return false;
    }

    private double lastChaseDist;
    private int chaseHold;

    /**
     * The same chase assist players have: while the quarry is getting away (the gap is not closing) the top speed is
     * its own top speed plus 15% (a Tsurugi pilot's real maximum, otherwise its measured speed), if that beats ours.
     */
    private void outrun(LivingEntity t) {
        double d = distanceTo(t);
        boolean away = d > 6.0 && d >= lastChaseDist - 0.01;
        lastChaseDist = d;
        if (away) chaseHold = 10;
        else if (chaseHold > 0) chaseHold--;
        if (chaseHold == 0) return;
        double theirs = 0.0;
        if (t instanceof net.minecraft.server.level.ServerPlayer sp) {
            theirs = net.tsurugi.suit.Stances.speed(sp);
            if (net.tsurugi.suit.TsurugiSuit.isPiloting(sp)) theirs = Math.max(theirs, net.tsurugi.suit.Stat.maxSpeed(sp));
        } else {
            theirs = t.getDeltaMovement().length();
        }
        double cap = Math.max(MAX_SPEED, theirs * 1.15);
        Vec3 v = getDeltaMovement();
        double len = v.length();
        if (cap > MAX_SPEED && len >= MAX_SPEED * 0.9) setDeltaMovement(v.scale(cap / len));
    }

    protected boolean fallProof() {
        return true;
    }

    @Override
    public boolean causeFallDamage(float dist, float mult, DamageSource src) {
        return fallProof() ? false : super.causeFallDamage(dist, mult, src);
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if ((fallProof() && src.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) || src.is(net.minecraft.world.damagesource.DamageTypes.FLY_INTO_WALL)) return false;
        return super.hurt(src, amount);
    }

    /** Flies: velocity is set by the AI below and applied as it is, with no gravity or friction. */
    @Override
    public void travel(Vec3 input) {
        move(MoverType.SELF, getDeltaMovement());
    }

    /** Beyond this many blocks from its base it is teleported back, chasing or not (0: never). */
    protected double leashRadius() {
        return 0.0;
    }

    /** How high above the base's centre block it comes back. */
    protected double leashLift() {
        return 12.0;
    }

    private void returnHome() {
        if (!hasRestriction()) return;
        BlockPos h = getRestrictCenter();
        double dx = getX() - h.getX();
        double dz = getZ() - h.getZ();
        if (dx * dx + dz * dz <= leashRadius() * leashRadius()) return;
        double a = random.nextDouble() * Math.PI * 2.0;
        double r = random.nextDouble() * getRestrictRadius() * 0.5;
        double x = h.getX() + 0.5 + Math.cos(a) * r;
        double z = h.getZ() + 0.5 + Math.sin(a) * r;
        BlockPos to = BlockPos.containing(x, h.getY() + leashLift(), z);
        // the base may not be loaded: load its chunk first, so nobody is lost outside the world's reach
        if (level() instanceof net.minecraft.server.level.ServerLevel sl) sl.getChunk(to.getX() >> 4, to.getZ() >> 4);
        setTarget(null);
        teleportTo(x, to.getY(), z);
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (holdsStill()) { // e.g. Masamune before his students have fallen
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (!hasRestriction()) restrictTo(blockPosition(), 40); // no base: stay around where it was placed
        if (leashRadius() > 0 && tickCount % 10 == 0) returnHome();
        if (hitCooldown > 0) hitCooldown--;
        LivingEntity t = getTarget();
        if (t != null && !relentless() && hasRestriction() && blockPosition().distSqr(getRestrictCenter()) > 150.0 * 150.0) {
            setTarget(null); // lost them: back to the base
            t = null;
        }
        Vec3 v = getDeltaMovement();
        if (t == null || !t.isAlive() || (!relentless() && distanceToSqr(t) > 90.0 * 90.0)) {
            if (t != null) setTarget(null);
            patrol(v);
        } else {
            chasing = true;
            attack(t, v);
            chasing = false;
            if (relentless()) outrun(t);
            breakAhead();
        }
        if (slowTicks > 0) {
            slowTicks--;
            Vec3 d = getDeltaMovement();
            double cap = MAX_SPEED * 0.6;
            if (d.length() > cap) setDeltaMovement(d.scale(cap / d.length()));
        }
        Vec3 nv = getDeltaMovement();
        if (nv.horizontalDistanceSqr() > 0.0004) {
            float yaw = (float) (Mth.atan2(nv.z, nv.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
        }
        if (nv.lengthSqr() > 0.6 && level() instanceof ServerLevel sl && tickCount % 2 == 0) {
            sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.9, getZ(), 1, 0.2, 0.2, 0.2, 0.01);
        }
    }

    /** While chasing, smashes through whatever is in the way (unbreakable blocks excepted; needs mob griefing on). */
    private void breakAhead() {
        if (tickCount % 2 != 0 || !level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING)) return;
        Vec3 d = getDeltaMovement();
        if (d.lengthSqr() < 0.01) return;
        net.minecraft.world.phys.AABB box = getBoundingBox().move(d.scale(1.5)).inflate(0.3);
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ),
                Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ))) {
            net.minecraft.world.level.block.state.BlockState s = level().getBlockState(q);
            if (s.isAir() || s.getDestroySpeed(level(), q) < 0.0F || s.getDestroySpeed(level(), q) > 50.0F) continue;
            level().destroyBlock(q, false, this);
            if (++n >= 40) break;
        }
    }

    /** True for a flier whose chase flight follows the vanilla elytra's physics (gravity, lift, lagging turns). */
    protected boolean elytraFlight() {
        return false;
    }

    /** Most it can swing its nose per tick while gliding, in degrees. */
    protected double glideTurn() {
        return 8.0;
    }

    private Vec3 look;
    private boolean chasing;

    private static Vec3 turnToward(Vec3 from, Vec3 to, double max) {
        double dot = Math.max(-1.0, Math.min(1.0, from.dot(to)));
        if (Math.acos(dot) <= max) return to;
        Vec3 perp = to.subtract(from.scale(dot));
        if (perp.lengthSqr() < 1.0E-8) return from;
        return from.scale(Math.cos(max)).add(perp.normalize().scale(Math.sin(max))).normalize();
    }

    /** One tick of the vanilla elytra's flight physics for a body pointing along look. */
    private static Vec3 glide(Vec3 v, Vec3 look) {
        double hLook = Math.sqrt(look.x * look.x + look.z * look.z);
        double hVel = Math.sqrt(v.x * v.x + v.z * v.z);
        double f2 = hLook * hLook;
        double vx = v.x, vz = v.z;
        double vy = v.y + 0.08 * (-1.0 + f2 * 0.75);
        if (vy < 0.0 && hLook > 0.0) {
            double d = vy * -0.1 * f2;
            vx += look.x * d / hLook;
            vy += d;
            vz += look.z * d / hLook;
        }
        if (look.y > 0.0 && hLook > 0.0) { // pulling up trades speed for height
            double d = hVel * look.y * 0.04;
            vx += -look.x * d / hLook;
            vy += d * 3.2;
            vz += -look.z * d / hLook;
        }
        if (hLook > 0.0) {
            vx += (look.x / hLook * hVel - vx) * 0.1;
            vz += (look.z / hLook * hVel - vz) * 0.1;
        }
        return new Vec3(vx * 0.99, vy * 0.98, vz * 0.99);
    }

    protected void steer(Vec3 dir, double accel, double max, double drag) {
        if (chasing && elytraFlight() && dir.lengthSqr() > 1.0E-6) {
            Vec3 cur = getDeltaMovement();
            if (look == null) look = cur.lengthSqr() > 0.01 ? cur.normalize() : dir.normalize();
            look = turnToward(look, dir.normalize(), Math.toRadians(glideTurn()));
            Vec3 g = glide(cur, look).add(look.scale(accel)); // the suit's engines push along the nose
            double l = g.length();
            if (l > max) g = g.scale(max / l);
            setDeltaMovement(g);
            return;
        }
        Vec3 v = getDeltaMovement().scale(drag).add(dir.normalize().scale(accel));
        double len = v.length();
        if (len > max) v = v.scale(max / len);
        setDeltaMovement(v);
    }

    /** Height of the ground (or treetops) under a column. */
    protected int surface(double x, double z) {
        return level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
    }

    /** Off duty it hovers just above the ground; it only climbs while it is chasing something. */
    protected void patrol(Vec3 v) {
        BlockPos home = getRestrictCenter();
        int radius = (int) Math.max(20, getRestrictRadius() - 10);
        if (patrolPoint == null || patrolTicks-- <= 0 || position().distanceToSqr(patrolPoint) < 25.0) {
            double ang = random.nextDouble() * Math.PI * 2.0;
            double r = random.nextDouble() * radius;
            double px = home.getX() + Math.cos(ang) * r;
            double pz = home.getZ() + Math.sin(ang) * r;
            patrolPoint = new Vec3(px, surface(px, pz) + 2 + random.nextInt(3), pz);
            patrolTicks = 200;
        }
        steer(patrolPoint.subtract(position()), 0.04, 0.45, 0.96);
        int ground = surface(getX(), getZ());
        Vec3 d = getDeltaMovement();
        if (getY() > ground + 6.0) {
            d = d.add(0.0, -0.1, 0.0); // settle back down after a chase
        } else if (getY() < ground + 1.5) {
            d = d.add(0.0, 0.08, 0.0);
        }
        if (horizontalCollision) d = d.add(0.0, 0.25, 0.0); // hop over walls and trees
        setDeltaMovement(d);
    }

    protected void attack(LivingEntity t, Vec3 v) {
        Vec3 tp = t.position().add(0.0, t.getBbHeight() * 0.5, 0.0);
        phaseTicks++;
        if (phase == CLIMB) {
            // get above and back off, building height for the next dive
            Vec3 away = position().subtract(tp);
            Vec3 flat = new Vec3(away.x, 0.0, away.z);
            if (flat.lengthSqr() < 1.0E-4) flat = new Vec3(1.0, 0.0, 0.0);
            Vec3 goal = tp.add(flat.normalize().scale(10.0)).add(0.0, 22.0, 0.0);
            steer(goal.subtract(position()), 0.12, 1.0, 0.97);
            if ((getY() > tp.y + 14.0 && position().distanceTo(goal) < 14.0) || phaseTicks > 90) {
                phase = DIVE;
                phaseTicks = 0;
            }
        } else {
            Vec3 dir = tp.subtract(position());
            steer(dir, 0.11, MAX_SPEED, 0.99);
            double speed = getDeltaMovement().length();
            if (dir.length() < 2.4 && hitCooldown == 0) {
                float f = (float) Mth.clamp(speed / MAX_SPEED, 0.0, 1.0);
                float dmg = BASE_DAMAGE + (MAX_DAMAGE - BASE_DAMAGE) * f;
                if (t.hurt(damageSources().mobAttack(this), dmg)) {
                    level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.2F, 0.8F);
                    if (level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.SWEEP_ATTACK, t.getX(), t.getY() + t.getBbHeight() * 0.5, t.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                    }
                }
                hitCooldown = 20;
                phase = CLIMB;
                phaseTicks = 0;
                setDeltaMovement(getDeltaMovement().scale(0.4).add(0.0, 0.7, 0.0));
            } else if (phaseTicks > 70 || dir.length() < 1.0) {
                phase = CLIMB;
                phaseTicks = 0;
            }
        }
    }
}
