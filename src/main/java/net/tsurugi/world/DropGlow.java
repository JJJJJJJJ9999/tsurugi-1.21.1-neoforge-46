package net.tsurugi.world;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/**
 * Makes the blacksmiths' drops easy to find: a coloured glowing outline (drawn through blocks), a pale light column
 * rising from the item that is sent to players up to 160 blocks away, and no despawn timer.
 */
public final class DropGlow {
    private static final List<ItemEntity> DROPS = new ArrayList<>();

    private DropGlow() {}

    public static void mark(ItemEntity it, ChatFormatting colour) {
        if (it == null || !(it.level() instanceof ServerLevel sl)) return;
        it.setGlowingTag(true);
        it.setUnlimitedLifetime();
        Scoreboard sb = sl.getServer().getScoreboard();
        String name = "tsurugi_drop_" + colour.getName();
        PlayerTeam team = sb.getPlayerTeam(name);
        if (team == null) {
            team = sb.addPlayerTeam(name);
            team.setColor(colour);
        }
        sb.addPlayerToTeam(it.getScoreboardName(), team);
        DROPS.add(it);
    }

    public static void tick(ServerLevel sl) {
        for (Iterator<ItemEntity> i = DROPS.iterator(); i.hasNext();) {
            ItemEntity it = i.next();
            if (it.isRemoved()) {
                i.remove();
                continue;
            }
            if (it.level() != sl || it.tickCount % 4 != 0) continue;
            for (ServerPlayer sp : sl.players()) {
                if (sp.distanceToSqr(it) > 160.0 * 160.0) continue;
                for (double h = 0.4; h <= 9.0; h += 0.8) {
                    sl.sendParticles(sp, ParticleTypes.END_ROD, true, it.getX(), it.getY() + h, it.getZ(), 1, 0.04, 0.0, 0.04, 0.0);
                }
            }
        }
    }
}
