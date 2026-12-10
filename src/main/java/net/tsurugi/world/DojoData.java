package net.tsurugi.world;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * How many of a Masamune dojo's 30 students are still alive, per dojo (keyed by the dojo's centre). Kept in the level's
 * saved data so it is right even when the students die far from Masamune, in chunks where he is not loaded. A dojo
 * that has never been touched counts as 30.
 */
public class DojoData extends SavedData {
    public static final int STUDENTS = 15;
    private final Map<Long, Integer> left = new ConcurrentHashMap<>();

    public DojoData() {}

    public static DojoData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(DojoData::new, DojoData::load, null), "tsurugi_dojos");
    }

    public static DojoData load(CompoundTag tag, HolderLookup.Provider provider) {
        DojoData d = new DojoData();
        for (String k : tag.getAllKeys()) d.left.put(Long.parseLong(k), tag.getInt(k));
        return d;
    }

    public synchronized int remaining(long key) {
        Integer n = left.get(key);
        if (n == null) {
            left.put(key, STUDENTS);
            setDirty();
            return STUDENTS;
        }
        return n;
    }

    /** One student of this dojo died. */
    public synchronized void kill(long key) {
        left.put(key, Math.max(0, remaining(key) - 1));
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        for (Map.Entry<Long, Integer> e : left.entrySet()) tag.putInt(Long.toString(e.getKey()), e.getValue());
        return tag;
    }
}
