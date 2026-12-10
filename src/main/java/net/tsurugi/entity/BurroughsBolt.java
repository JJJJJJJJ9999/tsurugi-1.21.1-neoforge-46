package net.tsurugi.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;

/**
 * The Burroughs crossbow's bolt: a long steel bolt, 75 damage on impact. For its first 3 seconds it steers itself
 * towards the target it was loosed at; after that it flies straight until it hits something or runs out of range.
 */
public class BurroughsBolt extends Projectile {
    public static final float DAMAGE = 75.0F;
    public static final double SPEED = 3.2;
    public static final int HOMING_TICKS = 60;
    public static final int LIFE = 120;

    private UUID targetId;

    public BurroughsBolt(EntityType<? extends BurroughsBolt> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public void setHomingTarget(LivingEntity t) {
        this.targetId = t == null ? null : t.getUUID();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected boolean canHitEntity(Entity e) {
        return super.canHitEntity(e) && e instanceof LivingEntity && !(e instanceof BurroughsRifles);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 v = getDeltaMovement();
        if (!level().isClientSide && level() instanceof ServerLevel sl) {
            if (tickCount > LIFE) {
                discard();
                return;
            }
            if (tickCount <= HOMING_TICKS && targetId != null && sl.getEntity(targetId) instanceof LivingEntity t && t.isAlive()) {
                Vec3 want = t.getBoundingBox().getCenter().subtract(position()).normalize();
                v = v.normalize().scale(0.7).add(want.scale(0.3)).normalize().scale(SPEED);
                setDeltaMovement(v);
            }
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                Vec3 at = hit.getLocation();
                if (hit instanceof EntityHitResult er && er.getEntity() instanceof LivingEntity target) {
                    target.invulnerableTime = 0;
                    target.hurt(sl.damageSources().thrown(this, getOwner()), DAMAGE);
                }
                sl.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 12, 0.15, 0.15, 0.15, 0.3);
                discard();
                return;
            }
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY(), getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        }
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        double h = Math.sqrt(v.x * v.x + v.z * v.z);
        if (v.lengthSqr() > 1.0E-4) {
            setYRot((float) (Mth.atan2(v.x, v.z) * Mth.RAD_TO_DEG));
            setXRot((float) (Mth.atan2(v.y, h) * Mth.RAD_TO_DEG));
        }
        if (tickCount == 1) {
            this.yRotO = getYRot();
            this.xRotO = getXRot();
        }
    }
}
