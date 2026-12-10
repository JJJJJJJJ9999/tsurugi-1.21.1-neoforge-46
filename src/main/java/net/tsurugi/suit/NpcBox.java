package net.tsurugi.suit;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.tsurugi.ModItems;

/** The one slot of a villager (or blacksmith) wearing a Tsurugi vessel. Holds a schematic; saved on the NPC. */
public class NpcBox extends SimpleContainer {
    /** 0 = empty, otherwise 1 + the stat of the schematic in the slot. */
    public static final String KEY = "TsurugiSchem";
    private final Entity npc;

    public NpcBox(Entity npc) {
        super(1);
        this.npc = npc;
        int v = npc.getPersistentData().getInt(KEY);
        if (v > 0) {
            ItemStack s = new ItemStack(ModItems.SCHEMATIC.get());
            ItemData.set(s, Stat.STAT, v - 1);
            setItem(0, s);
        }
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (npc == null) return;
        ItemStack s = getItem(0);
        if (s.is(ModItems.SCHEMATIC.get())) npc.getPersistentData().putInt(KEY, 1 + ItemData.get(s, Stat.STAT));
        else npc.getPersistentData().remove(KEY);
    }

    @Override
    public boolean stillValid(Player p) {
        return npc.isAlive() && npc.distanceToSqr(p) < 64.0;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
