package net.tsurugi.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** One 7 x 7 x 7 piece of Shinkai's body. Placed by the head every tick; damage done to it is done to the head. */
public class ShinkaiSegment extends Mob {
    private ShinkaiCentipede head;

    public ShinkaiSegment(EntityType<? extends ShinkaiSegment> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setNoAi(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0);
    }

    public void setHead(ShinkaiCentipede head) {
        this.head = head;
    }

    public ShinkaiCentipede getHead() {
        return head;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && (head == null || head.isRemoved())) discard();
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        return head != null && !head.isRemoved() && head.hurt(src, amount);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    /** The pieces are rebuilt by the head, never saved. */
    @Override
    public boolean shouldBeSaved() {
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
    public void setDeltaMovement(Vec3 v) {
        super.setDeltaMovement(Vec3.ZERO);
    }
}
