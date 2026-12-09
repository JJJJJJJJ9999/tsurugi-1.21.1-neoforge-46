package net.tsurugi.world;

import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Hooks for the Rokuhara bases and Shinkai the blacksmith. */
public class WorldEvents {
    @SubscribeEvent
    public void onLevelTick(LevelTickEvent.Post e) {
        if (e.getLevel() instanceof ServerLevel sl) {
            Bullets.tick(sl);
            net.tsurugi.suit.Moves.tick(sl);
        }
    }
}
