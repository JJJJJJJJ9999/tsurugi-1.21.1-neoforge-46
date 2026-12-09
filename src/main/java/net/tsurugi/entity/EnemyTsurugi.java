package net.tsurugi.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.tsurugi.ModItems;

/**
 * A Rokuhara Musha: a flying Tsurugi (see {@link FlyingTsurugi}) in red, holding a Type 00 blade in its off hand.
 */
public class EnemyTsurugi extends FlyingTsurugi {
    public EnemyTsurugi(EntityType<? extends EnemyTsurugi> type, Level level) {
        super(type, level);
        this.xpReward = 30;
        this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(ModItems.BLADE.get()));
        this.setDropChance(EquipmentSlot.OFFHAND, 0.0F);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.ARMOR, 20.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    /** The base is 160 x 160: past that they are teleported back. */
    @Override
    protected double leashRadius() {
        return 110.0;
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
        targetHostiles();
    }
}
