package net.tsurugi.suit;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.tsurugi.ModEntities;
import net.tsurugi.entity.BurroughsRifles;

/**
 * Burroughs' true form as a chat-controlled companion, like {@link ShinkaiForm}. For players whose briefcase is Burroughs':
 * "burroughs true form true|false", "burroughs callback|follow|stay", "burroughs neutral|defensive|aggressive".
 * Putting the Tsurugi on sends him away again. The middle-click signal comes in through {@link #signal}.
 */
public final class BurroughsForm {
    private enum Action { SUMMON, DESUMMON, CALLBACK, FOLLOW, STAY, NEUTRAL, DEFENSIVE, AGGRESSIVE }

    private static final Pattern FORM = Pattern.compile(
            "^\\s*burroughs\\s+true\\s+form\\s+(true|false)\\s*[.!]*\\s*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern WORD = Pattern.compile(
            "^\\s*burroughs\\s+(callback|follow|stay|neutral|defensive|aggressive)\\s*[.!]*\\s*$", Pattern.CASE_INSENSITIVE);

    private static final Map<UUID, Action> PENDING = new ConcurrentHashMap<>();
    /** Each owner's Burroughs while it is loaded. */
    private static final Map<UUID, BurroughsRifles> LIVE = new ConcurrentHashMap<>();

    private BurroughsForm() {}

    public static void chat(ServerPlayer p, String raw) {
        if (raw == null || !Stat.ownsBurroughs(p)) return;
        Matcher m = FORM.matcher(raw);
        if (m.matches()) {
            PENDING.put(p.getUUID(), m.group(1).equalsIgnoreCase("true") ? Action.SUMMON : Action.DESUMMON);
            return;
        }
        m = WORD.matcher(raw);
        if (m.matches()) PENDING.put(p.getUUID(), Action.valueOf(m.group(1).toUpperCase()));
    }

    public static void forget(UUID id) {
        PENDING.remove(id);
    }

    /** False when the owner already has another live Burroughs (the caller removes itself then). */
    public static boolean register(BurroughsRifles c) {
        UUID owner = c.getOwnerId();
        if (owner == null) return true;
        BurroughsRifles old = LIVE.get(owner);
        if (old != null && old != c && !old.isRemoved() && old.isAlive()) return false;
        LIVE.put(owner, c);
        return true;
    }

    public static void unregister(BurroughsRifles c) {
        if (c.getOwnerId() != null) LIVE.remove(c.getOwnerId(), c);
    }

    private static BurroughsRifles find(ServerPlayer p) {
        BurroughsRifles c = LIVE.get(p.getUUID());
        return c != null && !c.isRemoved() && c.isAlive() ? c : null; // a dying Burroughs can be called again
    }

    private static void say(ServerPlayer p, String key, ChatFormatting color) {
        p.sendSystemMessage(Diagnosis.prefix().append(Component.translatable(key).withStyle(color)));
    }

    /** Every tick, from the suit tick. */
    public static void tick(ServerPlayer p) {
        BurroughsRifles c = find(p);
        if (c != null && TsurugiSuit.isPiloting(p)) { // he goes back into the armour
            c.discard();
            say(p, "msg.tsurugi.burroughs.form.armoured", ChatFormatting.YELLOW);
            PENDING.remove(p.getUUID());
            return;
        }
        Action a = PENDING.remove(p.getUUID());
        if (a == null) return;
        switch (a) {
            case SUMMON -> {
                if (TsurugiSuit.isPiloting(p)) say(p, "msg.tsurugi.burroughs.form.wearing", ChatFormatting.YELLOW);
                else if (c != null) say(p, "msg.tsurugi.burroughs.form.already", ChatFormatting.YELLOW);
                else {
                    summon(p, BurroughsRifles.DEFENSIVE, false);
                    say(p, "msg.tsurugi.burroughs.form.summoned", ChatFormatting.BLUE);
                }
            }
            case DESUMMON -> {
                if (c == null) say(p, "msg.tsurugi.burroughs.form.none", ChatFormatting.YELLOW);
                else {
                    c.discard();
                    say(p, "msg.tsurugi.burroughs.form.gone", ChatFormatting.BLUE);
                }
            }
            default -> {
                if (c == null) {
                    say(p, "msg.tsurugi.burroughs.form.none", ChatFormatting.YELLOW);
                    return;
                }
                switch (a) {
                    case CALLBACK -> {
                        callback(p, c);
                        say(p, "msg.tsurugi.burroughs.form.callback", ChatFormatting.BLUE);
                    }
                    case FOLLOW -> {
                        c.setStay(false);
                        say(p, "msg.tsurugi.burroughs.form.follow", ChatFormatting.BLUE);
                    }
                    case STAY -> {
                        c.setStay(true);
                        say(p, "msg.tsurugi.burroughs.form.stay", ChatFormatting.BLUE);
                    }
                    case NEUTRAL -> {
                        c.setStance(BurroughsRifles.NEUTRAL);
                        say(p, "msg.tsurugi.burroughs.form.neutral", ChatFormatting.BLUE);
                    }
                    case DEFENSIVE -> {
                        c.setStance(BurroughsRifles.DEFENSIVE);
                        say(p, "msg.tsurugi.burroughs.form.defensive", ChatFormatting.BLUE);
                    }
                    default -> {
                        c.setStance(BurroughsRifles.AGGRESSIVE);
                        say(p, "msg.tsurugi.burroughs.form.aggressive", ChatFormatting.BLUE);
                    }
                }
            }
        }
    }

    /** A new Burroughs ahead of the player, facing the way the player faces. */
    private static BurroughsRifles summon(ServerPlayer p, int stance, boolean stay) {
        ServerLevel sl = p.serverLevel();
        BurroughsRifles c = ModEntities.BURROUGHS_RIFLES.get().create(sl);
        if (c == null) return null;
        c.setOwnerId(p.getUUID());
        c.setStance(stance);
        c.setStay(stay);
        place(c, p);
        sl.addFreshEntity(c);
        LIVE.put(p.getUUID(), c);
        return c;
    }

    private static void place(BurroughsRifles c, ServerPlayer p) {
        double yaw = p.getYRot() * Mth.DEG_TO_RAD;
        double x = p.getX() + Math.sin(yaw) * 1.6;
        double z = p.getZ() - Math.cos(yaw) * 1.6;
        c.moveTo(x, p.getY() + 1.9, z, p.getYRot(), 0.0F);
        c.setDeltaMovement(0.0, 0.0, 0.0);
    }

    /** Teleports him to the player; from another dimension he is made again here, keeping his orders. */
    private static void callback(ServerPlayer p, BurroughsRifles c) {
        if (c.level() == p.level()) {
            place(c, p);
        } else {
            int stance = c.getStance();
            boolean stay = c.isStaying();
            c.discard();
            summon(p, stance, stay);
        }
    }

    /** The middle-click: tells Burroughs to attack this entity. */
    public static void signal(ServerPlayer p, int entityId) {
        BurroughsRifles c = find(p);
        if (c == null || c.level() != p.level()) return;
        if (entityId < 0) { // middle click on nothing
            c.stopAttacking();
            say(p, "msg.tsurugi.burroughs.form.stopped", ChatFormatting.YELLOW);
            return;
        }
        Entity e = p.level().getEntity(entityId);
        if (e instanceof LivingEntity le && le.isAlive() && le.distanceTo(p) < 300.0) {
            c.signal(le);
            p.displayClientMessage(Component.translatable("msg.tsurugi.burroughs.form.signal", le.getDisplayName()), true);
        }
    }
}
