package net.tsurugi.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.tsurugi.world.DojoData;

/**
 * A fighter of Masamune's dojo: Masamune's students and Masamune himself once they are the boss. It is a flying
 * Tsurugi (see {@link FlyingTsurugi}) that
 * <ul>
 * <li>stays inside the dojo grounds, close to the floor, unless it is going after something;</li>
 * <li>lines up a pass from above (jodan), level (chudan) or below (gedan) and then charges, steering towards where the
 * target is now for a few seconds (homing) instead of where it was;</li>
 * <li>holds the guard its height calls for: above the target it is jodan, level with it chudan, below it gedan.</li>
 * </ul>
 */
public abstract class DojoWarrior extends FlyingTsurugi {
    /** How long a charge keeps turning towards its target (3.5 seconds). */
    public static final int HOMING_TICKS = 70;
    /** How much of the way to the target's direction the velocity turns each tick while homing. */
    private static final double HOMING_TURN = 0.22;
    private static final int REPOSITION = 0;
    private static final int CHARGE = 1;

    /** The dojo this fighter belongs to: its centre as a long (0 for none). */
    private long dojoKey;
    private int mode = REPOSITION;
    private int modeTicks;
    /** Where the next pass comes from: 1 above the target (jodan), 0 level (chudan), -1 below (gedan). */
    private int lunge = 1;
    private int hitCd;

    protected DojoWarrior(EntityType<? extends DojoWarrior> type, Level level) {
        super(type, level);
    }

    public void setDojo(BlockPos centre) {
        this.dojoKey = centre.asLong();
    }

    public long dojoKey() {
        return dojoKey;
    }

    /** What a pass hits for at a standstill and at full speed. */
    protected float minHit() {
        return 10.0F;
    }

    protected float maxHit() {
        return 40.0F;
    }

    /** Extra damage on a pass (Masamune's heated blade). */
    protected float bonus() {
        return 0.0F;
    }

    /** Called when a pass connects (Masamune sets his target alight). */
    protected void onStrike(LivingEntity target) {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("DojoKey", dojoKey);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        dojoKey = tag.getLong("DojoKey");
    }

    /** Off duty it stays just above the dojo floor: the ground here is the flat floor of the grounds, not the roof. */
    @Override
    protected int surface(double x, double z) {
        return hasRestriction() ? getRestrictCenter().getY() : super.surface(x, z);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity t = getTarget();
        setAggressive(t != null && t.isAlive() && !holdsStill());
        if (t != null && isAggressive()) getLookControl().setLookAt(t, 60.0F, 60.0F); // pitch shows the stance
    }

    @Override
    protected void attack(LivingEntity t, Vec3 v) {
        Vec3 tp = t.position().add(0.0, t.getBbHeight() * 0.5, 0.0);
        Vec3 me = position().add(0.0, getBbHeight() * 0.5, 0.0);
        modeTicks++;
        if (hitCd > 0) hitCd--;
        if (mode == REPOSITION) {
            Vec3 flat = new Vec3(me.x - tp.x, 0.0, me.z - tp.z);
            if (flat.lengthSqr() < 1.0E-4) flat = new Vec3(1.0, 0.0, 0.0);
            Vec3 goal = tp.add(flat.normalize().scale(14.0));
            double gy = tp.y + lunge * 7.0;
            int floor = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(goal.x), Mth.floor(goal.z));
            goal = new Vec3(goal.x, Math.max(gy, floor + 1.5), goal.z);
            steer(goal.subtract(position()), 0.14, 1.1, 0.96);
            if (position().distanceTo(goal) < 5.0 || modeTicks > 80) {
                mode = CHARGE;
                modeTicks = 0;
            }
            return;
        }
        // the charge: for HOMING_TICKS the heading keeps turning towards where the target is right now
        Vec3 vel = getDeltaMovement();
        Vec3 to = tp.subtract(me);
        double dist = to.length();
        if (modeTicks <= HOMING_TICKS && dist > 1.0E-3) {
            Vec3 dir = to.scale(1.0 / dist);
            Vec3 cur = vel.lengthSqr() > 1.0E-4 ? vel.normalize() : dir;
            Vec3 heading = cur.add(dir.subtract(cur).scale(HOMING_TURN));
            heading = heading.lengthSqr() > 1.0E-6 ? heading.normalize() : dir;
            double speed = Math.min(MAX_SPEED, Math.max(vel.length(), 0.7) + 0.13);
            setDeltaMovement(heading.scale(speed));
        } else {
            setDeltaMovement(vel.scale(0.985)); // out of homing: it flies on in a straight line
        }
        if (dist < 2.8 && hitCd == 0) {
            float f = (float) Mth.clamp(getDeltaMovement().length() / MAX_SPEED, 0.0, 1.0);
            float dmg = minHit() + (maxHit() - minHit()) * f + bonus();
            onStrike(t);
            if (t.hurt(damageSources().mobAttack(this), dmg)) {
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.2F, 0.8F);
                if (level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.SWEEP_ATTACK, t.getX(), t.getY() + t.getBbHeight() * 0.5, t.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
            hitCd = 15;
            nextPass();
            setDeltaMovement(getDeltaMovement().scale(0.4).add(0.0, 0.5 * (lunge >= 0 ? 1 : 0), 0.0));
        } else if (modeTicks > HOMING_TICKS + 30) {
            nextPass();
        }
    }

    private void nextPass() {
        mode = REPOSITION;
        modeTicks = 0;
        lunge = random.nextInt(3) - 1;
    }

    /** Dies: students tell their dojo, so Masamune knows when the last of them is gone. */
    @Override
    public void die(DamageSource src) {
        boolean first = !dead && !isRemoved();
        super.die(src);
        if (first && dojoKey != 0L && !level().isClientSide && level() instanceof ServerLevel sl && countsAsStudent()) {
            DojoData.get(sl).kill(dojoKey);
        }
    }

    /** Only the students are counted. */
    protected boolean countsAsStudent() {
        return false;
    }
}
