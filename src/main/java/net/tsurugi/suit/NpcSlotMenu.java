package net.tsurugi.suit;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.tsurugi.ModItems;
import net.tsurugi.ModMenus;

/** One slot (for a schematic) plus the player's inventory, laid out like a hopper. */
public class NpcSlotMenu extends AbstractContainerMenu {
    private final Container box;

    public NpcSlotMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(1));
    }

    public NpcSlotMenu(int id, Inventory inv, Container box) {
        super(ModMenus.NPC_SLOT.get(), id);
        this.box = box;
        box.startOpen(inv.player);
        addSlot(new Slot(box, 0, 80, 20) {
            @Override
            public boolean mayPlace(ItemStack s) {
                return s.is(ModItems.SCHEMATIC.get());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, r * 18 + 51));
        }
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 109));
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        ItemStack out = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack st = slot.getItem();
            out = st.copy();
            if (index == 0) {
                if (!moveItemStackTo(st, 1, slots.size(), true)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(st, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
            if (st.isEmpty()) slot.set(ItemStack.EMPTY);
            else slot.setChanged();
        }
        return out;
    }

    @Override
    public boolean stillValid(Player p) {
        return box.stillValid(p);
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        box.stopOpen(p);
    }
}
