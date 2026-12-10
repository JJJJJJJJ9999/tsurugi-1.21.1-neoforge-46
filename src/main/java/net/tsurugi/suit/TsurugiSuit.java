package net.tsurugi.suit;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.tsurugi.ModItems;
import net.tsurugi.item.TsurugiArmorItem;
import net.tsurugi.item.TsurugiBladeItem;

/**
 * Shared suit state + helpers. "Piloting" == the suit is engaged. The Tsurugi armour is not worn in the real
 * armour slots: it is a separate layer on top of whatever armour the player wears, shown in Tsurugi Storage, and
 * its defense stacks with the real armour's.
 *
 * Server side the engaged flag lives in {@link TsurugiOptions}. Other clients cannot see that, so the server also
 * puts a zero-value "marker" modifier on the movement speed attribute (attributes are synced to everyone who
 * can see the player), and clients read piloting off that marker.
 */
public final class TsurugiSuit {
    /** Suit output is cut when the hunger bar is at or below this (never starves you). */
    public static final int POWER_FLOOR = 4;
    /** Visual size of a piloted player (render only). */
    public static final float MODEL_SCALE = 1.2F;
    /** +50% walk/sprint speed. */
    public static final double SPEED_BONUS = 0.5;
    /** Extra upward jump velocity: vanilla 0.42 -> about a 5.6 block apex, enough to clear 5 blocks. */
    public static final double JUMP_BONUS = 0.55;
    /** 0.6 vanilla + 1.4 = 2 blocks of step height. */
    public static final double STEP_BONUS = 1.4;
    /** Tsurugi defense, stacked on top of the real armour (the four old pieces: 4 + 9 + 7 + 4 points). */
    public static final double ARMOR_BONUS = 24.0;
    public static final double TOUGHNESS_BONUS = 4.0;
    public static final double KNOCKBACK_BONUS = 0.2;
    private static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_speed");
    private static final ResourceLocation JUMP_ID = ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_jump");
    private static final ResourceLocation STEP_ID = ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_step");
    private static final ResourceLocation SCALE_ID = ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_scale");
    private static final ResourceLocation MARK_ID = ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_marker");
    private static final ResourceLocation ARMOR_ID = ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_armor");
    private static final ResourceLocation TOUGH_ID = ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_toughness");
    private static final ResourceLocation MASAMUNE_ID = ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_masamune");
    private static final ResourceLocation BURROUGHS_ID = ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_burroughs");
    private static final ResourceLocation SHINKAI_ID = ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_shinkai");
    private static final ResourceLocation[] STAT_IDS = {null,
            ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_stat_1"),
            ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_stat_2"),
            ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_stat_3")};
    private static final ResourceLocation HEALTH_ID = ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_health");
    private static final ResourceLocation KB_ID = ResourceLocation.fromNamespaceAndPath("tsurugi", "suit_knockback");
    /** Exhaustion per tick just for wearing the suit (4.0 exhaustion = 1 hunger point). */
    public static final float PASSIVE_DRAIN_PER_TICK = 0.002F;
    public static final float GLIDE_DRAIN_PER_SECOND = 0.3F;
    public static final float BOOST_DRAIN_PER_TICK = 0.04F;

    private TsurugiSuit() {}

    /**
     * Server side, every tick: speed, jump, step height and body size as transient attribute modifiers
     * (the attribute system syncs them to the client, and SCALE also resizes the hitbox, camera and model).
     */
    public static void applyAttributes(Player p) {
        boolean piloting = isPiloting(p);
        boolean boosted = piloting && hasPower(p);
        setModifier(p.getAttribute(Attributes.MOVEMENT_SPEED), SPEED_ID, SPEED_BONUS,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, boosted);
        setModifier(p.getAttribute(Attributes.JUMP_STRENGTH), JUMP_ID, JUMP_BONUS,
                AttributeModifier.Operation.ADD_VALUE, boosted);
        setModifier(p.getAttribute(Attributes.STEP_HEIGHT), STEP_ID, STEP_BONUS,
                AttributeModifier.Operation.ADD_VALUE, boosted);
        setModifier(p.getAttribute(Attributes.SCALE), SCALE_ID, MODEL_SCALE - 1.0,
                AttributeModifier.Operation.ADD_VALUE, piloting);
        // marker other clients read "piloting" from, and the Tsurugi defense stacked on the real armour
        setModifier(p.getAttribute(Attributes.MOVEMENT_SPEED), MARK_ID, 0.0,
                AttributeModifier.Operation.ADD_VALUE, piloting);
        int kind = piloting ? Stat.kind(p) : 0;
        setModifier(p.getAttribute(Attributes.MOVEMENT_SPEED), SHINKAI_ID, 0.0,
                AttributeModifier.Operation.ADD_VALUE, piloting && Stat.shinkaiOf(kind));
        setModifier(p.getAttribute(Attributes.MOVEMENT_SPEED), MASAMUNE_ID, 0.0,
                AttributeModifier.Operation.ADD_VALUE, piloting && Stat.masamuneOf(kind));
        setModifier(p.getAttribute(Attributes.MOVEMENT_SPEED), BURROUGHS_ID, 0.0,
                AttributeModifier.Operation.ADD_VALUE, piloting && Stat.burroughsOf(kind));
        for (int i = 1; i <= 3; i++) {
            setModifier(p.getAttribute(Attributes.MOVEMENT_SPEED), STAT_IDS[i], 0.0,
                    AttributeModifier.Operation.ADD_VALUE, piloting && Stat.statOf(kind) == i);
        }
        setModifier(p.getAttribute(Attributes.ARMOR), ARMOR_ID, Stat.armor(Stat.statOf(kind), Stat.variantOf(kind)),
                AttributeModifier.Operation.ADD_VALUE, piloting);
        setModifier(p.getAttribute(Attributes.ARMOR_TOUGHNESS), TOUGH_ID, TOUGHNESS_BONUS,
                AttributeModifier.Operation.ADD_VALUE, piloting);
        setModifier(p.getAttribute(Attributes.KNOCKBACK_RESISTANCE), KB_ID, KNOCKBACK_BONUS,
                AttributeModifier.Operation.ADD_VALUE, piloting);
        // carrying any Tsurugi briefcase (Type 88, Shinkai, Masamune, any other) makes the base max health 1.5x
        setModifier(p.getAttribute(Attributes.MAX_HEALTH), HEALTH_ID, 0.5,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE, hasBriefcase(p));
    }

    private static void setModifier(AttributeInstance inst, ResourceLocation id, double amount,
                                    AttributeModifier.Operation op, boolean want) {
        if (inst == null) return;
        AttributeModifier cur = inst.getModifier(id);
        if (cur != null && want && cur.amount() != amount) {
            inst.removeModifier(id);
            cur = null;
        }
        boolean has = cur != null;
        if (want && !has) {
            inst.addTransientModifier(new AttributeModifier(id, amount, op));
        } else if (!want && has) {
            inst.removeModifier(id);
        }
    }

    public static boolean isArmorPiece(ItemStack s) {
        return s.getItem() instanceof TsurugiArmorItem;
    }

    public static boolean isSuitPiece(ItemStack s) {
        return isArmorPiece(s) || s.getItem() instanceof TsurugiBladeItem || s.getItem() instanceof net.tsurugi.item.BurroughsCrossbowItem;
    }

    /** Is the Tsurugi engaged? Authoritative on the server, read off the synced marker everywhere else. */
    public static boolean isPiloting(LivingEntity e) {
        if (!(e instanceof Player p)) return false;
        if (p instanceof ServerPlayer sp) return TsurugiOptions.get(sp, TsurugiOptions.ENGAGED);
        AttributeInstance inst = p.getAttribute(Attributes.MOVEMENT_SPEED);
        return inst != null && inst.getModifier(MARK_ID) != null;
    }

    /** The stat (1 speed, 2 strength, 3 defense, 0 none) read off the synced markers; used on clients. */
    public static int syncedStat(Player p) {
        AttributeInstance inst = p.getAttribute(Attributes.MOVEMENT_SPEED);
        if (inst == null) return 0;
        for (int i = 1; i <= 3; i++) if (inst.getModifier(STAT_IDS[i]) != null) return i;
        return 0;
    }

    /** Is the suit the yellow shinkai one? Server: off the briefcase; clients: off the synced marker. */
    public static boolean isShinkai(LivingEntity e) {
        if (!(e instanceof Player p) || !isPiloting(p)) return false;
        if (p instanceof ServerPlayer) return Stat.shinkaiOf(Stat.kind(p));
        AttributeInstance inst = p.getAttribute(Attributes.MOVEMENT_SPEED);
        return inst != null && inst.getModifier(SHINKAI_ID) != null;
    }

    /** Is the suit the dark blue Masamune one? Server: off the briefcase; clients: off the synced marker. */
    public static boolean isMasamune(LivingEntity e) {
        if (!(e instanceof Player p) || !isPiloting(p)) return false;
        if (p instanceof ServerPlayer) return Stat.masamuneOf(Stat.kind(p));
        AttributeInstance inst = p.getAttribute(Attributes.MOVEMENT_SPEED);
        return inst != null && inst.getModifier(MASAMUNE_ID) != null;
    }

    /** Is the suit William Burroughs's silver one? Server: off the briefcase; clients: off the synced marker. */
    public static boolean isBurroughs(LivingEntity e) {
        if (!(e instanceof Player p) || !isPiloting(p)) return false;
        if (p instanceof ServerPlayer) return Stat.burroughsOf(Stat.kind(p));
        AttributeInstance inst = p.getAttribute(Attributes.MOVEMENT_SPEED);
        return inst != null && inst.getModifier(BURROUGHS_ID) != null;
    }

    /** 0 Type 88, 1 Shinkai, 2 Masamune, 3 Burroughs: picks the armour colours, the blade and the defense. */
    public static int variant(LivingEntity e) {
        return isBurroughs(e) ? 3 : isMasamune(e) ? 2 : isShinkai(e) ? 1 : 0;
    }

    /**
     * Shinogi are the supernatural abilities of a Tsurugi (the move wheel). Shinkai's Tsurugi (five moves) and Masamune's (six) have them;
     * other Tsurugi except the default Type 88 are meant to get theirs, so the checks all go through here.
     */
    public static boolean hasShinogi(LivingEntity e) {
        return isShinkai(e) || isMasamune(e) || isBurroughs(e);
    }

    public static boolean hasPower(LivingEntity e) {
        return e instanceof Player p
                && (p.getAbilities().instabuild || p.getFoodData().getFoodLevel() > POWER_FLOOR);
    }

    /** Drain hunger (server side). Vanilla ignores this in creative. */
    public static void drain(Player p, float exhaustion) {
        if (!p.level().isClientSide) {
            p.causeFoodExhaustion(exhaustion);
        }
    }

    /** The Tsurugi briefcase, or the violin case that holds William Burroughs's Tsurugi. */
    public static boolean isCase(ItemStack s) {
        return s.is(ModItems.BRIEFCASE.get()) || s.is(ModItems.VIOLIN_CASE.get());
    }

    public static boolean hasBriefcase(Player p) {
        Inventory inv = p.getInventory();
        for (ItemStack s : inv.items) {
            if (isCase(s)) return true;
        }
        for (ItemStack s : inv.offhand) {
            if (isCase(s)) return true;
        }
        return false;
    }

    public static void toggle(ServerPlayer p) {
        if (isPiloting(p)) {
            disengage(p, false);
        } else {
            engage(p);
        }
    }

    public static void engage(ServerPlayer p) {
        if (isPiloting(p)) return;
        TsurugiOptions.set(p, TsurugiOptions.ENGAGED, true);
        purge(p); // no stray suit items; the armour itself is not an item you carry
        giveBlade(p);
        p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
        p.displayClientMessage(Component.translatable("msg.tsurugi.boarded"), true);
    }

    public static void disengage(ServerPlayer p, boolean lostCore) {
        boolean wasPiloting = isPiloting(p);
        TsurugiOptions.set(p, TsurugiOptions.ENGAGED, false);
        purge(p);
        SuitEvents.clearBoost(p);
        SuitEvents.stopGlide(p);
        NightVision.release(p);
        if (wasPiloting) {
            p.level().playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1.0F, 1.2F);
            p.displayClientMessage(Component.translatable(
                    lostCore ? "msg.tsurugi.no_core" : "msg.tsurugi.disengaged"), true);
        }
    }

    /** Remove every suit piece from the player's inventory / armor / offhand. */
    public static void purge(Player p) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            if (isSuitPiece(inv.items.get(i))) inv.items.set(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < inv.armor.size(); i++) {
            if (isSuitPiece(inv.armor.get(i))) inv.armor.set(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < inv.offhand.size(); i++) {
            if (isSuitPiece(inv.offhand.get(i))) inv.offhand.set(i, ItemStack.EMPTY);
        }
    }

    /** Remove stray Tsurugi armour items (they only ever exist as the display in Tsurugi Storage). Keeps the blade. */
    public static void purgeArmorPieces(Player p) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            if (isArmorPiece(inv.items.get(i))) inv.items.set(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < inv.armor.size(); i++) {
            if (isArmorPiece(inv.armor.get(i))) inv.armor.set(i, ItemStack.EMPTY);
        }
        for (int i = 0; i < inv.offhand.size(); i++) {
            if (isArmorPiece(inv.offhand.get(i))) inv.offhand.set(i, ItemStack.EMPTY);
        }
    }

    private static void giveOrDrop(ServerPlayer p, ItemStack s) {
        if (!p.getInventory().add(s)) {
            p.drop(s, false);
        }
    }

    /** Put the blade in a hotbar slot (never the one holding the core) and select it. */
    private static void giveBlade(ServerPlayer p) {
        Inventory inv = p.getInventory();
        int target = -1;
        for (int i = 0; i < 9 && target < 0; i++) {
            int slot = (inv.selected + i) % 9;
            if (inv.getItem(slot).isEmpty()) target = slot;
        }
        if (target < 0) {
            target = inv.selected;
            if (isCase(inv.getItem(target))) target = (target + 1) % 9;
        }
        ItemStack displaced = inv.getItem(target);
        inv.setItem(target, new ItemStack(switch (Stat.variantOf(Stat.kind(p))) {
            case 3 -> ModItems.BURROUGHS_BLADE.get();
            case 2 -> ModItems.MASAMUNE_BLADE.get();
            case 1 -> ModItems.SHINKAI_BLADE.get();
            default -> ModItems.BLADE.get();
        }));
        if (!displaced.isEmpty()) {
            giveOrDrop(p, displaced);
        }
        inv.selected = target;
        p.connection.send(new ClientboundSetCarriedItemPacket(target));
        if (Stat.variantOf(Stat.kind(p)) == 3) giveCrossbow(p);
    }

    /** William Burroughs's arm: the crossbow goes in the off hand (the shield slot) when it is free, else into the inventory. */
    private static void giveCrossbow(ServerPlayer p) {
        Inventory inv = p.getInventory();
        ItemStack bow = new ItemStack(ModItems.BURROUGHS_CROSSBOW.get());
        if (inv.offhand.get(0).isEmpty()) inv.offhand.set(0, bow);
        else giveOrDrop(p, bow);
    }
}
