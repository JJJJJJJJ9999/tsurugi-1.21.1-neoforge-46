package net.tsurugi.world;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Which chunks of which GHQ bases have already had their garrison placed, so it can never be placed twice. */
public class GhqData extends SavedData {
    private final Set<String> done = new HashSet<>();

    public GhqData() {}

    public static GhqData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(GhqData::new, GhqData::load, null), "tsurugi_ghq");
    }

    /** True the first time this key is claimed, false ever after. */
    public synchronized boolean claim(String key) {
        if (!done.add(key)) return false;
        setDirty();
        return true;
    }

    public static GhqData load(CompoundTag tag, net.minecraft.core.HolderLookup.Provider provider) {
        GhqData d = new GhqData();
        for (var t : tag.getList("Done", 8)) d.done.add(t.getAsString());
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, net.minecraft.core.HolderLookup.Provider provider) {
        ListTag l = new ListTag();
        for (String s : done) l.add(StringTag.valueOf(s));
        tag.put("Done", l);
        return tag;
    }
}
