package net.tsurugi.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.tsurugi.ModItems;

/**
 * Shinkai the blacksmith: a rare village boss wearing his own (yellow) Tsurugi. Beating him drops all five of
 * Shinkai's artifacts. Right-click him to open his schematic slot like any vested villager.
 */
public class ShinkaiBlacksmith extends FlyingTsurugi {
    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.tsurugi.shinkai_blacksmith"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);

    public ShinkaiBlacksmith(EntityType<? extends ShinkaiBlacksmith> type, Level level) {
        super(type, level);
        this.xpReward = 60;
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.SHINKAI_BLADE.get()));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 16.0)
                .add(Attributes.FOLLOW_RANGE, 48.0)
                .add(Attributes.ARMOR, 24.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
        targetHostiles();
    }

    @Override
    public void startSeenByPlayer(ServerPlayer p) {
        super.startSeenByPlayer(p);
        bossBar.addPlayer(p);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer p) {
        super.stopSeenByPlayer(p);
        bossBar.removePlayer(p);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bossBar.setProgress(getHealth() / getMaxHealth());
        if (tickCount % 10 == 0) net.tsurugi.suit.Moves.think(this);
    }

    @Override
    public void die(DamageSource src) {
        boolean first = !dead && !isRemoved();
        super.die(src);
        if (first && !level().isClientSide) {
            drop(new ItemStack(ModItems.SHINKAI_HELMET.get()));
            drop(new ItemStack(ModItems.SHINKAI_CHESTPLATE.get()));
            drop(new ItemStack(ModItems.SHINKAI_LEGGINGS.get()));
            drop(new ItemStack(ModItems.SHINKAI_BOOTS.get()));
            drop(new ItemStack(ModItems.SHINKAI_KATANA.get()));
        }
    }

    /** Spawns a drop with a glowing outline, which shows through blocks so it is easy to find. */
    private void drop(ItemStack st) {
        net.minecraft.world.entity.item.ItemEntity it = spawnAtLocation(st);
        net.tsurugi.world.DropGlow.mark(it, net.minecraft.ChatFormatting.GOLD);
    }
}
