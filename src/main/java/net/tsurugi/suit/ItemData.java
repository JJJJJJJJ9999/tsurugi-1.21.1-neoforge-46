package net.tsurugi.suit;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Small ints stored on an item stack. */
public final class ItemData {
    private ItemData() {}

    public static int get(ItemStack s, String key) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? 0 : d.copyTag().getInt(key);
    }

    public static void set(ItemStack s, String key, int v) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putInt(key, v));
    }
}
