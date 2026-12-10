package net.tsurugi.entity;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.tsurugi.suit.BurroughsForm;
import net.tsurugi.world.Bullets;

/**
 * William Burroughs' true form: a rack of rifles floating behind the player. It never moves to a target; it only turns
 * to aim and shoots whatever the player signals (middle click), or, set to aggressive, any hostile mob in range.
 * It keeps a spot behind its owner unless told to stay.
 */
public class BurroughsRifles extends Mob {
    public static final int NEUTRAL = 0;
    public static final int DEFENSIVE = 1;
    public static final int AGGRESSIVE = 2;
    public static final int RIFLES = 6;
    public static final float DAMAGE = 8.0F;
    public static final int FIRE_INTERVAL = 4;
    public static final double RANGE = 60.0;
    /** Spacing between neighbouring rifles in the rack (blocks). */
    public static final double SPREAD = 1.1;
    private static final EntityDataAccessor<Boolean> CASE_DOWN = SynchedEntityData.defineId(BurroughsRifles.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> CASE_X = SynchedEntityData.defineId(BurroughsRifles.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CASE_Y = SynchedEntityData.defineId(BurroughsRifles.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CASE_Z = SynchedEntityData.defineId(BurroughsRifles.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CASE_YAW = SynchedEntityData.defineId(BurroughsRifles.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> OWNER_ENTITY = SynchedEntityData.defineId(BurroughsRifles.class, EntityDataSerializers.INT);

    private UUID ownerId;
    private boolean stay;
    private int stance = DEFENSIVE;
    private UUID signalId;
    private int signalMissing;
    private boolean calm;
    private LivingEntity auto;
    private int cd;
    private int next;

    public BurroughsRifles(EntityType<? extends BurroughsRifles> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.noPhysics = true; // they pass through blocks, so there is no wall to be stuck in
        this.setPersistenceRequired();
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.ARMOR, 20.0)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    /** The owner's entity id, for the client (threads, the case on the player's back); -1 when unknown. */
    public int getOwnerEntityId() { return entityData.get(OWNER_ENTITY); }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(4.0);
    }

    /** While staying, the cello case stands on the floor where it was set down and the threads run to it. */
    public boolean isCaseDown() { return entityData.get(CASE_DOWN); }
    public float getCaseX() { return entityData.get(CASE_X); }
    public float getCaseY() { return entityData.get(CASE_Y); }
    public float getCaseZ() { return entityData.get(CASE_Z); }
    public float getCaseYaw() { return entityData.get(CASE_YAW); }

    private void setCaseDown(Player owner) {
        BlockPos.MutableBlockPos bp = new BlockPos.MutableBlockPos();
        double floor = owner != null ? owner.getY() : getY() - 2.0;
        int top = Mth.floor(getY());
        for (int d = 0; d < 80; d++) {
            bp.set(Mth.floor(getX()), top - d, Mth.floor(getZ()));
            if (!level().getBlockState(bp).getCollisionShape(level(), bp).isEmpty()) {
                floor = bp.getY() + 1.0;
                break;
            }
        }
        entityData.set(CASE_X, (float) getX());
        entityData.set(CASE_Y, (float) floor);
        entityData.set(CASE_Z, (float) getZ());
        entityData.set(CASE_YAW, owner != null ? owner.getYRot() : getYRot());
        entityData.set(CASE_DOWN, true);
    }

    public UUID getOwnerId() { return ownerId; }
    public void setOwnerId(UUID id) { this.ownerId = id; }
    public boolean isStaying() { return stay; }
    public void setStay(boolean s) { this.stay = s; }
    public int getStance() { return stance; }
    public void setStance(int s) { this.stance = s; this.calm = false; }

    public void signal(LivingEntity target) {
        if (target == this || target.getUUID().equals(ownerId)) return;
        this.signalId = target.getUUID();
        this.signalMissing = 0;
        this.calm = false;
        this.auto = null;
    }

    public void stopAttacking() {
        this.signalId = null;
        this.auto = null;
        this.calm = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER_ENTITY, -1);
        builder.define(CASE_DOWN, false);
        builder.define(CASE_X, 0.0F);
        builder.define(CASE_Y, 0.0F);
        builder.define(CASE_Z, 0.0F);
        builder.define(CASE_YAW, 0.0F);
    }

    @Override
    public boolean causeFallDamage(float dist, float mul, DamageSource src) { return false; }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean removeWhenFarAway(double dist) { return false; }

    @Override
    public void checkDespawn() {}

    /** They can be killed, but never by walls, falls or their own owner. */
    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (src.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || src.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) return false;
        Entity by = src.getEntity();
        if (by != null && ownerId != null && by.getUUID().equals(ownerId)) return false;
        return super.hurt(src, amount);
    }

    @Override
    public boolean isInWall() {
        return false;
    }



    @Override
    public void remove(Entity.RemovalReason reason) {
        BurroughsForm.unregister(this);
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
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl) || isRemoved()) return;
        if (!BurroughsForm.register(this)) {
            discard();
            return;
        }
        setNoGravity(true);
        this.noPhysics = true;
        setDeltaMovement(Vec3.ZERO);
        if (tickCount % 10 == 0 && getHealth() < getMaxHealth()) heal(4.0F);
        if (cd > 0) cd--;

        Player owner = ownerId == null ? null : sl.getPlayerByUUID(ownerId);
        if (stay && !isCaseDown()) setCaseDown(owner);
        else if (!stay && isCaseDown()) entityData.set(CASE_DOWN, false);
        int oid = owner == null ? -1 : owner.getId();
        if (getOwnerEntityId() != oid) entityData.set(OWNER_ENTITY, oid);
        LivingEntity target = pickTarget(sl, owner);
        setTarget(target);
        hover(owner);
        aim(owner, target);
        if (target != null) shoot(sl, target);
    }

    private LivingEntity valid(Entity e) {
        if (e instanceof LivingEntity le && le.isAlive() && le != this && !le.getUUID().equals(ownerId) && !le.isSpectator()
                && !(le instanceof BurroughsRifles)) {
            return le;
        }
        return null;
    }

    private boolean inSight(LivingEntity le) {
        return hasLineOfSight(le) && le.distanceTo(this) <= RANGE;
    }

    private LivingEntity pickTarget(ServerLevel sl, Player owner) {
        if (signalId != null) {
            Entity found = sl.getEntity(signalId);
            LivingEntity s = valid(found);
            if (s != null) {
                signalMissing = 0;
                return s;
            }
            if (found != null || ++signalMissing > 400) signalId = null;
            else return null;
        }
        if (calm || stance == NEUTRAL || owner == null) return null;
        if (auto != null && (!auto.isAlive() || auto.distanceTo(this) > RANGE)) auto = null;
        if (tickCount % 10 != 0 && auto != null) return auto;
        LivingEntity best = null;
        LivingEntity hitter = owner.getLastHurtByMob();
        if (hitter instanceof Mob && owner.tickCount - owner.getLastHurtByMobTimestamp() < 200) best = valid(hitter);
        if (best == null && stance == AGGRESSIVE) {
            double bd = Double.MAX_VALUE;
            for (Mob m : sl.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(RANGE))) {
                if (!(m instanceof Enemy) || valid(m) == null || !inSight(m)) continue;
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

    /** Floats about two blocks behind the owner and a little above; stays put when told to stay. */
    private void hover(Player owner) {
        if (stay || owner == null || owner.level() != level()) return;
        double yaw = owner.getYRot() * Mth.DEG_TO_RAD;
        Vec3 want = new Vec3(owner.getX() + Math.sin(yaw) * 1.6, owner.getY() + 1.9, owner.getZ() - Math.cos(yaw) * 1.6);
        Vec3 d = want.subtract(position());
        if (d.length() > 24.0) {
            moveTo(want.x, want.y, want.z, getYRot(), getXRot());
            return;
        }
        Vec3 step = d.scale(0.3);
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
    }

    private void aim(Player owner, LivingEntity target) {
        float yaw;
        float pitch = 0.0F;
        if (target != null) {
            Vec3 d = target.getBoundingBox().getCenter().subtract(getEyePosition());
            yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
            pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        } else if (owner != null) {
            yaw = owner.getYRot();
        } else {
            yaw = getYRot();
        }
        float ny = Mth.rotLerp(0.35F, getYRot(), yaw);
        float np = Mth.lerp(0.35F, getXRot(), pitch);
        setYRot(ny);
        setXRot(np);
        this.yBodyRot = ny;
        this.yHeadRot = ny;
    }

    /** Muzzle of rifle i, in world space (the rack fans out sideways, level with its centre). */
    public Vec3 muzzle(int i) {
        double side = (i - (RIFLES - 1) / 2.0) * SPREAD;
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        float pitch = getXRot() * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Mth.sin(yaw) * Mth.cos(pitch), -Mth.sin(pitch), Mth.cos(yaw) * Mth.cos(pitch));
        Vec3 right = new Vec3(-Mth.cos(yaw), 0.0, -Mth.sin(yaw));
        return position().add(0.0, 0.5, 0.0).add(right.scale(side)).add(fwd.scale(0.95));
    }

    private void shoot(ServerLevel sl, LivingEntity target) {
        if (cd > 0) return;
        float dy = Mth.abs(Mth.wrapDegrees(getYRot() - (float) (Mth.atan2(target.getZ() - getZ(), target.getX() - getX()) * Mth.RAD_TO_DEG + -90.0)));
        if (dy > 25.0F || !inSight(target)) return; // still turning, or no clear shot
        cd = FIRE_INTERVAL;
        int i = next++ % RIFLES;
        Vec3 from = muzzle(i);
        Vec3 to = target.getBoundingBox().getCenter();
        Bullets.fire(sl, this, from, to.subtract(from), DAMAGE);
        sl.playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.5F, 1.6F);
    }
}
