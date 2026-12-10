package net.tsurugi.suit;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** "tsurugi help" in chat: lists the chat commands the Tsurugi understands. Needs the briefcase. */
public final class HelpCommand {
    private static final Pattern TRIGGER = Pattern.compile("^\\s*tsurugi\\s+help\\s*[.!]*\\s*$", Pattern.CASE_INSENSITIVE);
    private static final String[] LINES = {"diagnosis", "nightvision", "locate", "whitelist", "pickup", "help"};
    private static final String[] SHINKAI_LINES = {"form", "callback", "follow", "stay", "neutral", "defensive", "aggressive", "signal"};
    private static final String[] MASAMUNE_LINES = SHINKAI_LINES;
    private static final String[] BURROUGHS_LINES = SHINKAI_LINES;
    private static final Map<UUID, Boolean> PENDING = new ConcurrentHashMap<>();

    private HelpCommand() {}

    public static void chat(ServerPlayer p, String raw) {
        if (raw != null && TRIGGER.matcher(raw).matches() && TsurugiSuit.hasBriefcase(p)) PENDING.put(p.getUUID(), true);
    }

    public static void forget(UUID id) {
        PENDING.remove(id);
    }

    public static void tick(ServerPlayer p) {
        if (PENDING.remove(p.getUUID()) == null) return;
        p.sendSystemMessage(Diagnosis.prefix().append(Component.translatable("msg.tsurugi.help.title").withStyle(ChatFormatting.AQUA)));
        for (String l : LINES) {
            p.sendSystemMessage(Component.translatable("msg.tsurugi.help." + l).withStyle(ChatFormatting.GRAY));
        }
        if (Stat.ownsShinkai(p)) { // only for Shinkai users
            for (String l : SHINKAI_LINES) {
                p.sendSystemMessage(Component.translatable("msg.tsurugi.help.shinkai." + l).withStyle(ChatFormatting.YELLOW));
            }
        }
        if (Stat.ownsMasamune(p)) { // only for Masamune users
            for (String l : MASAMUNE_LINES) {
                p.sendSystemMessage(Component.translatable("msg.tsurugi.help.masamune." + l).withStyle(ChatFormatting.BLUE));
            }
        }
        if (Stat.ownsBurroughs(p)) { // only for Burroughs users
            for (String l : BURROUGHS_LINES) {
                p.sendSystemMessage(Component.translatable("msg.tsurugi.help.burroughs." + l).withStyle(ChatFormatting.WHITE));
            }
        }
    }
}
