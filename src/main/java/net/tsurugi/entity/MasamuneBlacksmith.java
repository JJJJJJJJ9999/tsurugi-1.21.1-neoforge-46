package net.tsurugi.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.tsurugi.ModItems;
import net.tsurugi.world.DojoData;

/**
 * Masamune the blacksmith, master of the dojo. He stands still, and nothing can hurt him, until all 30 of his students
 * are dead. Then he fights like they do, with Shinkai the blacksmith's health (300) and armour (48, toughness 8).
 * His odachi sets what it cuts alight.
 */
public class MasamuneBlacksmith extends DojoWarrior {
    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.tsurugi.masamune"), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    /** The students have fallen: he fights. */
    private boolean boss = true;

    public MasamuneBlacksmith(EntityType<? extends MasamuneBlacksmith> type, Level level) {
        super(type, level);
        this.xpReward = 200;
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.MASAMUNE_BLADE.get()));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 300.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 32.0)
                .add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.ARMOR, 48.0)
                .add(Attributes.ARMOR_TOUGHNESS, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
        targetHostiles();
    }

    @Override
    protected boolean elytraFlight() {
        return true;
    }

    @Override
    protected boolean fallProof() {
        return true;
    }

    @Override
    protected boolean holdsStill() {
        return !boss;
    }

    @Override
    protected float minHit() {
        return 20.0F;
    }

    @Override
    protected float maxHit() {
        return 60.0F;
    }

    @Override
    protected float bonus() {
        return net.tsurugi.suit.MasamuneMoves.hotBonus(this);
    }

    @Override
    protected void onStrike(LivingEntity target) {
        target.igniteForSeconds(6.0F);
        net.tsurugi.suit.MasamuneMoves.onHotHit(this, target);
    }

    /** Nothing but /kill touches him while his students live. */
    @Override
    public boolean isInvulnerableTo(DamageSource src) {
        return (!boss && !src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) || super.isInvulnerableTo(src);
    }

    @Override
    public boolean isPushable() {
        return boss && super.isPushable();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Boss", boss);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        boss = true; // he fights from the start, whatever an older save says
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(300.0); // saves from when he had 600 are halved too
        if (getHealth() > 300.0F) setHealth(300.0F);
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
    protected boolean relentless() {
        return true;
    }

    /** Never lets go, but always goes for whoever is closest right now (any distance, same dimension). */
    private void hunt(ServerLevel sl) {
        net.minecraft.world.entity.player.Player p = sl.getNearestPlayer(this, -1.0); // never creative or spectator
        if (p == null) return;
        if (getTarget() != p) setTarget(p);
        if (tickCount % 20 == 0 && distanceToSqr(p) > 160.0 * 160.0) { // too far to follow on foot: he turns up near them
            double a = random.nextDouble() * Math.PI * 2.0;
            double x = p.getX() + Math.cos(a) * 40.0;
            double z = p.getZ() + Math.sin(a) * 40.0;
            sl.getChunk(Mth.floor(x) >> 4, Mth.floor(z) >> 4);
            teleportTo(x, p.getY() + 8.0, z);
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    protected void customServerAiStep() {
        if (boss && level() instanceof ServerLevel sl) hunt(sl);
        super.customServerAiStep();
        if (boss) {
            bossBar.setProgress(getHealth() / getMaxHealth());
            if (tickCount % 10 == 0) net.tsurugi.suit.MasamuneMoves.think(this); // his seven tools (six moves) once he fights
        }
    }

    private void awaken(ServerLevel sl) {
        boss = true;
        bossBar.setColor(BossEvent.BossBarColor.RED);
        setHealth(getMaxHealth());
        sl.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 3.0F, 0.6F);
        for (ServerPlayer p : sl.players()) {
            if (p.distanceToSqr(this) < 150.0 * 150.0) {
                p.sendSystemMessage(Component.translatable("msg.tsurugi.masamune.fallen"));
            }
        }
    }

    /** Beating him drops his odachi (the four armour pieces are in the dojo's chests). */
    @Override
    public void die(DamageSource src) {
        boolean first = !dead && !isRemoved();
        super.die(src);
        if (first && !level().isClientSide) {
            net.minecraft.world.entity.item.ItemEntity it = spawnAtLocation(new ItemStack(ModItems.MASAMUNE_ODACHI.get()));
            net.tsurugi.world.DropGlow.mark(it, net.minecraft.ChatFormatting.AQUA); // outline, light column, no despawn
        }
    }
}
