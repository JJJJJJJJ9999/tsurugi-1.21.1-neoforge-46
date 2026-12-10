package net.tsurugi.entity;

import java.util.UUID;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.tsurugi.suit.MasamuneMoves;

/**
 * The intestines of Gutted Like a Fish: a coil of gut wrapped round the bound target. It has 150 health; whoever
 * is caught has to cut it to pieces to break free, there is no time limit. {@link MasamuneMoves} keeps it on the target
 * every tick, and a rope the move no longer knows about (after a restart) removes itself. The caster cannot cut it.
 */
public class GutsRope extends Mob {
    private UUID caster;

    public GutsRope(EntityType<? extends GutsRope> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.setPersistenceRequired();
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, MasamuneMoves.GUTS_HEALTH)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    public void setCaster(UUID id) {
        this.caster = id;
    }

    public UUID getCaster() {
        return caster;
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (src.is(DamageTypeTags.IS_FALL) || src.is(DamageTypes.IN_WALL) || src.is(DamageTypes.CRAMMING) || src.is(DamageTypes.DROWN)) return false;
        Entity by = src.getEntity();
        if (by != null && caster != null && by.getUUID().equals(caster)) return false; // the one who tied it cannot cut it
        return super.hurt(src, amount);
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public void push(double x, double y, double z) {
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

    /** Never saved: the move that owns it forgets it when the world closes. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource src) {
        return SoundEvents.SLIME_SQUISH;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount > 20 && !MasamuneMoves.holds(getUUID())) discard();
    }
}
