package net.tsurugi.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tsurugi.ModEntities;
import net.tsurugi.suit.ShinkaiForm;

/**
 * Shinkai's true form: a dark yellow mechanical centipede, 7 wide and 7 deep, 50 long (this head and six
 * {@link ShinkaiSegment}s that follow the path the head has taken). 700 health, fast regeneration, fast, thrashes for 10.
 * It belongs to a player (summoned by "shinkai true form true"), follows or stays, and is neutral / defensive /
 * aggressive. It never takes fall damage and smashes the blocks in its way.
 */
public class ShinkaiCentipede extends Mob {
    public static final int NEUTRAL = 0;
    public static final int DEFENSIVE = 1;
    public static final int AGGRESSIVE = 2;

    /** Head plus 6 pieces, one every 7.15 blocks: about 50 blocks from nose to tail. */
    public static final int SEGMENTS = 6;
    public static final double SPACING = 7.15;
    public static final double MAX_SPEED = 1.3; // 26 blocks a second
    public static final float DAMAGE = 10.0F;
    public static final int ATTACK_INTERVAL = 12;
    /** Follows once you are further than FAR, and stops at NEAR. */
    public static final double FOLLOW_FAR = 18.0;
    public static final double FOLLOW_NEAR = 10.0;
    public static final double AGGRO_RANGE = 64.0;

    private UUID ownerId;
    private boolean stay;
    private int stance = DEFENSIVE;
    private UUID signalId;
    private int signalMissing;
    /** Set by a middle click on nothing: no attacking at all until the next signal or stance order. */
    private boolean calm;
    private LivingEntity auto;
    private int attackCd;
    private final List<Vec3> trail = new ArrayList<>(); // newest first: where the head has been
    private final List<ShinkaiSegment> segs = new ArrayList<>();

    public ShinkaiCentipede(EntityType<? extends ShinkaiCentipede> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setPersistenceRequired();
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 700.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, DAMAGE)
                .add(Attributes.FOLLOW_RANGE, 96.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    // ---------------------------------------------------------------- state

    public UUID getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(UUID id) {
        this.ownerId = id;
    }

    public boolean isStaying() {
        return stay;
    }

    public void setStay(boolean stay) {
        this.stay = stay;
    }

    public int getStance() {
        return stance;
    }

    public void setStance(int stance) {
        this.stance = stance;
        this.calm = false;
    }

    /** The player's middle-click: attack this one, whatever it is, for the next two minutes. */
    public void signal(LivingEntity target) {
        if (target == this || target instanceof ShinkaiSegment || target.getUUID().equals(ownerId)) return;
        this.signalId = target.getUUID();
        this.signalMissing = 0;
        this.calm = false;
        this.auto = null;
    }

    /** The player's middle-click on nothing: drop the target and stop attacking until told otherwise. */
    public void stopAttacking() {
        this.signalId = null;
        this.auto = null;
        this.calm = true;
    }

    /** Puts the head here and lays the body out in a straight line behind it. */
    public void placeAt(double x, double y, double z, float yaw) {
        moveTo(x, y, z, yaw, 0.0F);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        setDeltaMovement(Vec3.ZERO);
        trail.clear();
        double bx = Math.sin(yaw * Mth.DEG_TO_RAD);
        double bz = -Math.cos(yaw * Mth.DEG_TO_RAD);
        for (int i = 0; i <= 140; i++) trail.add(new Vec3(x + bx * 0.5 * i, y, z + bz * 0.5 * i));
    }

    public List<ShinkaiSegment> getSegments() {
        return segs;
    }

    // ---------------------------------------------------------------- entity plumbing

    @Override
    public void travel(Vec3 input) {
        move(MoverType.SELF, getDeltaMovement()); // the AI sets the velocity; nothing collides (noPhysics)
    }

    @Override
    public boolean causeFallDamage(float dist, float mul, DamageSource src) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (src.is(DamageTypeTags.IS_FALL) || src.is(DamageTypes.FLY_INTO_WALL) || src.is(DamageTypes.IN_WALL)
                || src.is(DamageTypes.CRAMMING) || src.is(DamageTypes.DROWN)) {
            return false;
        }
        Entity by = src.getEntity();
        if (by != null && ownerId != null && by.getUUID().equals(ownerId)) return false; // your own Shinkai is not hurt by you
        return super.hurt(src, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public void checkDespawn() {
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        for (ShinkaiSegment s : segs) s.discard();
        segs.clear();
        ShinkaiForm.unregister(this);
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        tag.putBoolean("Stay", stay);
        tag.putInt("Stance", stance);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) ownerId = tag.getUUID("Owner");
        stay = tag.getBoolean("Stay");
        stance = tag.contains("Stance") ? tag.getInt("Stance") : DEFENSIVE;
        placeAt(getX(), getY(), getZ(), getYRot()); // the body is rebuilt behind the head after a reload
    }

    // ---------------------------------------------------------------- brain

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl) || isRemoved()) return;
        if (!ShinkaiForm.register(this)) { // the owner already has another Shinkai out
            discard();
            return;
        }
        if (tickCount % 4 == 0 && getHealth() < getMaxHealth()) heal(2.0F); // 10 health a second
        if (attackCd > 0) attackCd--;

        Player owner = ownerId == null ? null : sl.getPlayerByUUID(ownerId);
        LivingEntity target = pickTarget(sl, owner);
        setTarget(target);

        // where the head has been: the pieces follow this path
        Vec3 here = position();
        if (trail.isEmpty() || trail.get(0).distanceToSqr(here) >= 0.16) {
            trail.add(0, here);
            if (trail.size() > 900) trail.remove(trail.size() - 1);
        }
        placeSegments(sl);
        steer(sl, owner, target);
        if (target != null) attack(target);
        smash(sl);
    }

    private LivingEntity valid(Entity e, Player owner) {
        if (e instanceof LivingEntity le && le.isAlive() && le != this && !(le instanceof ShinkaiSegment)
                && !le.getUUID().equals(ownerId) && !le.isSpectator()) {
            return le;
        }
        return null;
    }

    private LivingEntity pickTarget(ServerLevel sl, Player owner) {
        long now = sl.getGameTime();
        if (signalId != null) {
            Entity found = sl.getEntity(signalId);
            LivingEntity s = valid(found, owner);
            if (s != null) { // peaceful or not, modded or not: it is attacked until it dies
                signalMissing = 0;
                return s;
            }
            // dead, or gone for good (a while out of this level): the order is over; otherwise keep waiting
            if (found != null || ++signalMissing > 400) signalId = null;
            else return null;
        }
        if (calm || stance == NEUTRAL || owner == null) return null;
        if (auto != null && (!auto.isAlive() || auto.distanceTo(this) > AGGRO_RANGE * 2)) auto = null;
        if (tickCount % 10 != 0 && auto != null) return auto;
        LivingEntity best = null;
        LivingEntity hitter = owner.getLastHurtByMob(); // defensive: whatever attacked you first
        if (hitter instanceof Mob && owner.tickCount - owner.getLastHurtByMobTimestamp() < 200) best = valid(hitter, owner);
        if (best == null && stance == AGGRESSIVE) { // aggressive: any hostile mob nearby
            double bd = Double.MAX_VALUE;
            for (Mob m : sl.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(AGGRO_RANGE))) {
                if (!(m instanceof Enemy) || valid(m, owner) == null) continue;
                double d = m.distanceToSqr(this);
                if (d < bd) {
                    bd = d;
                    best = m;
                }
            }
        }
        auto = best;
        return best;
    }

    private static int surface(Level level, double x, double z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
    }

    /** Crawls along the ground (just above it) towards its target or you; climbs after a target in the air. */
    private void steer(ServerLevel sl, Player owner, LivingEntity target) {
        Vec3 v = getDeltaMovement();
        double ground = Math.max(surface(sl, getX(), getZ()), surface(sl, getX() + v.x * 8.0, getZ() + v.z * 8.0));
        double wantY = ground + 0.5;
        double hx = 0.0;
        double hz = 0.0;
        if (stay) {
            wantY = getY();
        } else {
            Vec3 goal = null;
            double stop = 0.0;
            if (target != null) {
                goal = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
                stop = 1.5;
            } else if (owner != null && owner.distanceTo(this) > FOLLOW_FAR) {
                goal = owner.position().add(0.0, owner.getBbHeight() * 0.5, 0.0);
                stop = FOLLOW_NEAR;
            }
            if (goal != null) {
                double dx = goal.x - getX();
                double dz = goal.z - getZ();
                double hl = Math.sqrt(dx * dx + dz * dz);
                if (hl > stop) {
                    double sp = Math.min(MAX_SPEED, 0.3 + hl * 0.08);
                    hx = dx / hl * sp;
                    hz = dz / hl * sp;
                }
                wantY = Math.max(wantY, goal.y - 3.5);
            }
        }
        double vx = v.x + (hx - v.x) * 0.2;
        double vz = v.z + (hz - v.z) * 0.2;
        double vy = v.y + (Mth.clamp((wantY - getY()) * 0.15, -1.2, 1.2) - v.y) * 0.3;
        setDeltaMovement(vx, vy, vz);
        double hs = Math.sqrt(vx * vx + vz * vz);
        if (hs > 0.08) {
            float yawT = (float) (Mth.atan2(-vx, vz) * Mth.RAD_TO_DEG);
            setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(yawT - getYRot()), -12.0F, 12.0F));
            float pitchT = Mth.clamp((float) (-Mth.atan2(vy, hs) * Mth.RAD_TO_DEG), -45.0F, 45.0F);
            setXRot(getXRot() + (pitchT - getXRot()) * 0.2F);
        }
        this.yBodyRot = getYRot();
        this.yHeadRot = getYRot();
    }

    /** Thrashing: anything of this body that touches the target bites it for 10. */
    private void attack(LivingEntity target) {
        if (attackCd > 0) return;
        AABB t = target.getBoundingBox();
        boolean touching = getBoundingBox().inflate(1.5).intersects(t);
        for (int i = 0; i < segs.size() && !touching; i++) touching = segs.get(i).getBoundingBox().inflate(1.5).intersects(t);
        if (!touching) return;
        attackCd = ATTACK_INTERVAL;
        swing(InteractionHand.MAIN_HAND);
        if (target.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) {
            Vec3 d = target.position().subtract(position());
            target.knockback(1.0, -d.x, -d.z);
            target.hurtMarked = true;
        }
    }

    /** Smashes the blocks in its way (no drops) while it is moving; needs mob griefing on. */
    private void smash(ServerLevel sl) {
        Vec3 v = getDeltaMovement();
        if (v.lengthSqr() < 0.01 || !sl.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        AABB box = getBoundingBox().inflate(0.3).move(v.scale(2.0));
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ),
                Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ))) {
            BlockState s = sl.getBlockState(q);
            if (s.isAir() || !s.getFluidState().isEmpty() || s.getDestroySpeed(sl, q) < 0.0F) continue;
            sl.destroyBlock(q, false, this);
            if (++n >= 200) break;
        }
    }

    // ---------------------------------------------------------------- body

    /** The point on the head's path this far (along the path) behind the head. */
    private Vec3 pointBehind(double dist) {
        Vec3 prev = position();
        double left = dist;
        for (Vec3 p : trail) {
            double len = prev.distanceTo(p);
            if (len >= left && len > 1.0E-6) return prev.add(p.subtract(prev).scale(left / len));
            left -= len;
            prev = p;
        }
        return prev;
    }

    private void placeSegments(ServerLevel sl) {
        segs.removeIf(Entity::isRemoved);
        while (segs.size() < SEGMENTS) {
            ShinkaiSegment s = ModEntities.SHINKAI_SEGMENT.get().create(sl);
            if (s == null) break;
            s.setHead(this);
            Vec3 p = pointBehind((segs.size() + 1) * SPACING);
            s.moveTo(p.x, p.y, p.z, getYRot(), 0.0F);
            sl.addFreshEntity(s);
            segs.add(s);
        }
        Vec3 front = position();
        for (int i = 0; i < segs.size(); i++) {
            Vec3 p = pointBehind((i + 1) * SPACING);
            Vec3 d = front.subtract(p);
            double hs = Math.sqrt(d.x * d.x + d.z * d.z);
            float yaw = hs > 1.0E-4 ? (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG) : segs.get(i).getYRot();
            float pitch = (float) (-Mth.atan2(d.y, Math.max(hs, 1.0E-4)) * Mth.RAD_TO_DEG);
            segs.get(i).moveTo(p.x, p.y, p.z, yaw, pitch);
            front = p;
        }
    }
}
