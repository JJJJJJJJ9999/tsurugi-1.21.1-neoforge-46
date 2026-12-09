package net.tsurugi.suit;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** "run pickup true/false": whether the suit picks up anything at all (blocks and non-blocks) while it is on. */
public final class PickupToggle {
    private static final Pattern TRIGGER = Pattern.compile(
            "^\\s*run\\s+pickup\\s+(true|false)\\s*[.!]*\\s*$", Pattern.CASE_INSENSITIVE);
    private static final String KEY = "TsurugiNoPickup";
    private static final Map<UUID, Boolean> PENDING = new ConcurrentHashMap<>();

    private PickupToggle() {}

    public static void chat(ServerPlayer p, String raw) {
        Matcher m = TRIGGER.matcher(raw == null ? "" : raw);
        if (!m.matches() || !TsurugiSuit.hasBriefcase(p)) return;
        PENDING.put(p.getUUID(), m.group(1).equalsIgnoreCase("true"));
    }

    public static void forget(UUID id) {
        PENDING.remove(id);
    }

    /** True while the suit is on and pickup was switched off. */
    public static boolean disabled(Player p) {
        return p.getPersistentData().getBoolean(KEY) && TsurugiSuit.isPiloting(p);
    }

    public static void copyOnClone(Player original, Player fresh) {
        if (original.getPersistentData().getBoolean(KEY)) fresh.getPersistentData().putBoolean(KEY, true);
    }

    public static void tick(ServerPlayer p) {
        Boolean on = PENDING.remove(p.getUUID());
        if (on == null) return;
        if (on) p.getPersistentData().remove(KEY);
        else p.getPersistentData().putBoolean(KEY, true);
        p.sendSystemMessage(Diagnosis.prefix().append(Component.translatable(
                on ? "msg.tsurugi.pickup.on" : "msg.tsurugi.pickup.off").withStyle(on ? ChatFormatting.GREEN : ChatFormatting.YELLOW)));
    }
}
