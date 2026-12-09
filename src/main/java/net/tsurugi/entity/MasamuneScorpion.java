package net.tsurugi.entity;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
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
import net.tsurugi.suit.MasamuneForm;

/**
 * Masamune's true form: a black armoured scorpion with a long curved tail, walking on the ground. 400 health, armour 30.
 * It belongs to a player (summoned by "masamune true form true"), follows or stays, and is neutral / defensive /
 * aggressive; middle-clicking something sends it after that. Its tail stings for 25. It takes no fall damage.
 */
public class MasamuneScorpion extends Mob {
    public static final int NEUTRAL = 0;
    public static final int DEFENSIVE = 1;
    public static final int AGGRESSIVE = 2;

    public static final float DAMAGE = 25.0F;
    public static final int ATTACK_INTERVAL = 20;
    /** The tail's reach beyond the body (blocks). */
    public static final double STING_REACH = 3.0;
    public static final double FOLLOW_FAR = 14.0;
    public static final double FOLLOW_NEAR = 6.0;
    public static final double AGGRO_RANGE = 40.0;

    private UUID ownerId;
    private boolean stay;
    private int stance = DEFENSIVE;
    private UUID signalId;
    private int signalMissing;
    /** Set by a middle click on nothing: no attacking at all until the next signal or stance order. */
    private boolean calm;
    private LivingEntity auto;
    private int attackCd;

    public MasamuneScorpion(EntityType<? extends MasamuneScorpion> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 400.0)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.ATTACK_DAMAGE, DAMAGE)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.ARMOR, 30.0)
                .add(Attributes.STEP_HEIGHT, 1.6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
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

    /** The player's middle-click: attack this one, whatever it is, until it dies. */
    public void signal(LivingEntity target) {
        if (target == this || target.getUUID().equals(ownerId)) return;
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

    // ---------------------------------------------------------------- entity plumbing

    @Override
    public boolean causeFallDamage(float dist, float mul, DamageSource src) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (src.is(DamageTypeTags.IS_FALL) || src.is(DamageTypes.IN_WALL) || src.is(DamageTypes.CRAMMING)) return false;
        Entity by = src.getEntity();
        if (by != null && ownerId != null && by.getUUID().equals(ownerId)) return false; // your own Masamune is not hurt by you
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
        MasamuneForm.unregister(this);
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

    // ---------------------------------------------------------------- brain

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl) || isRemoved()) return;
        if (!MasamuneForm.register(this)) { // the owner already has another Masamune out
            discard();
            return;
        }
        if (tickCount % 10 == 0 && getHealth() < getMaxHealth()) heal(2.0F); // 4 health a second
        if (attackCd > 0) attackCd--;

        Player owner = ownerId == null ? null : sl.getPlayerByUUID(ownerId);
        LivingEntity target = pickTarget(sl, owner);
        setTarget(target);
        steer(owner, target);
        if (target != null) sting(target);
    }

    private LivingEntity valid(Entity e) {
        if (e instanceof LivingEntity le && le.isAlive() && le != this && !le.getUUID().equals(ownerId) && !le.isSpectator()
                && !(le instanceof MasamuneScorpion s && ownerId != null && ownerId.equals(s.ownerId))) {
            return le;
        }
        return null;
    }

    private LivingEntity pickTarget(ServerLevel sl, Player owner) {
        if (signalId != null) {
            Entity found = sl.getEntity(signalId);
            LivingEntity s = valid(found);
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
        if (hitter instanceof Mob && owner.tickCount - owner.getLastHurtByMobTimestamp() < 200) best = valid(hitter);
        if (best == null && stance == AGGRESSIVE) { // aggressive: any hostile mob nearby
            double bd = Double.MAX_VALUE;
            for (Mob m : sl.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(AGGRO_RANGE))) {
                if (!(m instanceof Enemy) || valid(m) == null) continue;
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

    /** Walks (and climbs up to a block and a half) towards its target or you; stands still when told to stay. */
    private void steer(Player owner, LivingEntity target) {
        if (stay && target == null) {
            getNavigation().stop();
            return;
        }
        Vec3 goal = null;
        double stop = 0.0;
        if (target != null) {
            goal = target.position();
            stop = 2.0;
        } else if (owner != null && owner.level() == level() && owner.distanceTo(this) > FOLLOW_FAR) {
            goal = owner.position();
            stop = FOLLOW_NEAR;
        }
        if (goal == null || distanceToSqr(goal) <= stop * stop) {
            if (goal == null) getNavigation().stop();
            return;
        }
        double speed = target != null ? 1.5 : 1.2;
        if (tickCount % 10 == 0 || getNavigation().isDone()) {
            if (!getNavigation().moveTo(goal.x, goal.y, goal.z, speed)) { // no path: walk straight at it
                getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, speed);
            }
        }
        getLookControl().setLookAt(goal.x, goal.y + 1.0, goal.z, 30.0F, 30.0F);
    }

    /** The tail lashes forward over its head: anything within reach of the body takes the sting. */
    private void sting(LivingEntity target) {
        if (attackCd > 0) return;
        if (getBoundingBox().inflate(STING_REACH).intersects(target.getBoundingBox())) {
            attackCd = ATTACK_INTERVAL;
            swing(InteractionHand.MAIN_HAND);
            if (target.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                Vec3 d = target.position().subtract(position());
                target.knockback(0.8, -d.x, -d.z);
                target.hurtMarked = true;
            }
        }
    }
}
