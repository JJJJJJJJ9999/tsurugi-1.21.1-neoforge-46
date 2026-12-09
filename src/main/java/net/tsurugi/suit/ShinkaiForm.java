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
import net.minecraft.world.level.levelgen.Heightmap;
import net.tsurugi.ModEntities;
import net.tsurugi.entity.ShinkaiCentipede;

/**
 * Shinkai's true form as a chat-controlled companion. For players whose briefcase is Shinkai's:
 * "shinkai true form true|false", "shinkai callback|follow|stay", "shinkai neutral|defensive|aggressive".
 * Putting the Tsurugi on sends him away again. The middle-click signal comes in through {@link #signal}.
 */
public final class ShinkaiForm {
    private enum Action { SUMMON, DESUMMON, CALLBACK, FOLLOW, STAY, NEUTRAL, DEFENSIVE, AGGRESSIVE }

    private static final Pattern FORM = Pattern.compile(
            "^\\s*shinkai\\s+true\\s+form\\s+(true|false)\\s*[.!]*\\s*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern WORD = Pattern.compile(
            "^\\s*shinkai\\s+(callback|follow|stay|neutral|defensive|aggressive)\\s*[.!]*\\s*$", Pattern.CASE_INSENSITIVE);

    private static final Map<UUID, Action> PENDING = new ConcurrentHashMap<>();
    /** Each owner's Shinkai while it is loaded. */
    private static final Map<UUID, ShinkaiCentipede> LIVE = new ConcurrentHashMap<>();

    private ShinkaiForm() {}

    public static void chat(ServerPlayer p, String raw) {
        if (raw == null || !Stat.ownsShinkai(p)) return;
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

    /** False when the owner already has another live Shinkai (the caller removes itself then). */
    public static boolean register(ShinkaiCentipede c) {
        UUID owner = c.getOwnerId();
        if (owner == null) return true;
        ShinkaiCentipede old = LIVE.get(owner);
        if (old != null && old != c && !old.isRemoved() && old.isAlive()) return false;
        LIVE.put(owner, c);
        return true;
    }

    public static void unregister(ShinkaiCentipede c) {
        if (c.getOwnerId() != null) LIVE.remove(c.getOwnerId(), c);
    }

    private static ShinkaiCentipede find(ServerPlayer p) {
        ShinkaiCentipede c = LIVE.get(p.getUUID());
        return c != null && !c.isRemoved() && c.isAlive() ? c : null; // a dying Shinkai can be called again
    }

    private static void say(ServerPlayer p, String key, ChatFormatting color) {
        p.sendSystemMessage(Diagnosis.prefix().append(Component.translatable(key).withStyle(color)));
    }

    /** Every tick, from the suit tick. */
    public static void tick(ServerPlayer p) {
        ShinkaiCentipede c = find(p);
        if (c != null && TsurugiSuit.isPiloting(p)) { // he goes back into the armour
            c.discard();
            say(p, "msg.tsurugi.shinkai.armoured", ChatFormatting.YELLOW);
            PENDING.remove(p.getUUID());
            return;
        }
        Action a = PENDING.remove(p.getUUID());
        if (a == null) return;
        switch (a) {
            case SUMMON -> {
                if (TsurugiSuit.isPiloting(p)) say(p, "msg.tsurugi.shinkai.wearing", ChatFormatting.YELLOW);
                else if (c != null) say(p, "msg.tsurugi.shinkai.already", ChatFormatting.YELLOW);
                else {
                    summon(p, ShinkaiCentipede.DEFENSIVE, false);
                    say(p, "msg.tsurugi.shinkai.summoned", ChatFormatting.GOLD);
                }
            }
            case DESUMMON -> {
                if (c == null) say(p, "msg.tsurugi.shinkai.none", ChatFormatting.YELLOW);
                else {
                    c.discard();
                    say(p, "msg.tsurugi.shinkai.gone", ChatFormatting.GOLD);
                }
            }
            default -> {
                if (c == null) {
                    say(p, "msg.tsurugi.shinkai.none", ChatFormatting.YELLOW);
                    return;
                }
                switch (a) {
                    case CALLBACK -> {
                        callback(p, c);
                        say(p, "msg.tsurugi.shinkai.callback", ChatFormatting.GOLD);
                    }
                    case FOLLOW -> {
                        c.setStay(false);
                        say(p, "msg.tsurugi.shinkai.follow", ChatFormatting.GOLD);
                    }
                    case STAY -> {
                        c.setStay(true);
                        say(p, "msg.tsurugi.shinkai.stay", ChatFormatting.GOLD);
                    }
                    case NEUTRAL -> {
                        c.setStance(ShinkaiCentipede.NEUTRAL);
                        say(p, "msg.tsurugi.shinkai.neutral", ChatFormatting.GOLD);
                    }
                    case DEFENSIVE -> {
                        c.setStance(ShinkaiCentipede.DEFENSIVE);
                        say(p, "msg.tsurugi.shinkai.defensive", ChatFormatting.GOLD);
                    }
                    default -> {
                        c.setStance(ShinkaiCentipede.AGGRESSIVE);
                        say(p, "msg.tsurugi.shinkai.aggressive", ChatFormatting.GOLD);
                    }
                }
            }
        }
    }

    /** A new Shinkai ahead of the player, facing the way the player faces. */
    private static ShinkaiCentipede summon(ServerPlayer p, int stance, boolean stay) {
        ServerLevel sl = p.serverLevel();
        ShinkaiCentipede c = ModEntities.SHINKAI.get().create(sl);
        if (c == null) return null;
        c.setOwnerId(p.getUUID());
        c.setStance(stance);
        c.setStay(stay);
        place(c, p);
        sl.addFreshEntity(c);
        LIVE.put(p.getUUID(), c);
        return c;
    }

    private static void place(ShinkaiCentipede c, ServerPlayer p) {
        double yaw = p.getYRot() * Mth.DEG_TO_RAD;
        double x = p.getX() - Math.sin(yaw) * 14.0;
        double z = p.getZ() + Math.cos(yaw) * 14.0;
        int ground = p.serverLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        c.placeAt(x, Math.max(ground, p.getY() - 2.0) + 0.5, z, p.getYRot());
    }

    /** Teleports him to the player; from another dimension he is made again here, keeping his orders. */
    private static void callback(ServerPlayer p, ShinkaiCentipede c) {
        if (c.level() == p.level()) {
            place(c, p);
        } else {
            int stance = c.getStance();
            boolean stay = c.isStaying();
            c.discard();
            summon(p, stance, stay);
        }
    }

    /** The middle-click: tells Shinkai to attack this entity. */
    public static void signal(ServerPlayer p, int entityId) {
        ShinkaiCentipede c = find(p);
        if (c == null || c.level() != p.level()) return;
        if (entityId < 0) { // middle click on nothing
            c.stopAttacking();
            say(p, "msg.tsurugi.shinkai.stopped", ChatFormatting.YELLOW);
            return;
        }
        Entity e = p.level().getEntity(entityId);
        if (e instanceof LivingEntity le && le.isAlive() && le.distanceTo(p) < 300.0) {
            c.signal(le);
            p.displayClientMessage(Component.translatable("msg.tsurugi.shinkai.signal", le.getDisplayName()), true);
        }
    }

}
