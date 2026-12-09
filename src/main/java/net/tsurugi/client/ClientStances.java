package net.tsurugi.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.Entity;

/** The stances of the other players, as told by the server (your own comes straight from {@link Stance}). */
public final class ClientStances {
    private static final Map<Integer, Integer> STANCES = new HashMap<>();

    private ClientStances() {}

    public static void set(int entityId, int stance) {
        if ((stance & 15) == 0) STANCES.remove(entityId);
        else STANCES.put(entityId, stance);
    }

    /** The stance (0..3). */
    public static int get(Entity e) {
        if (e == net.minecraft.client.Minecraft.getInstance().player) return Stance.current;
        return STANCES.getOrDefault(e.getId(), 0) & 15;
    }

    /** Chudan hold state: 0 nothing, 1 thrust (left click), 2 side stance (right click). */
    public static int mode(Entity e) {
        if (e == net.minecraft.client.Minecraft.getInstance().player) return Stance.mode;
        return (STANCES.getOrDefault(e.getId(), 0) >> 4) & 3;
    }

    public static void clear() {
        STANCES.clear();
    }
}
