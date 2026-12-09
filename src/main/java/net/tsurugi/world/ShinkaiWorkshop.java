package net.tsurugi.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.tsurugi.ModEntities;
import net.tsurugi.entity.ShinkaiBlacksmith;

/**
 * Shinkai's workshop (tsurugi:shinkai_workshop): a small cottage in forests with his storage, a crafting table, an
 * anvil and a furnace, and Shinkai the blacksmith himself, placed once with it. It fits inside one chunk.
 */
public final class ShinkaiWorkshop {
    static final int SIZE = 13;

    private ShinkaiWorkshop() {}

    private static BlockState bs(net.minecraft.world.level.block.Block b) {
        return b.defaultBlockState();
    }

    public static void generate(WorldGenLevel level, int ox, int oz, int ground, ChunkPos cp) {
        Placer p = new Placer(level, ox, oz, ground, cp.x, cp.z);
        // foundation, a grass yard and clear air above (trees in the way are cut)
        p.fill(0, -5, 0, SIZE - 1, -1, SIZE - 1, bs(Blocks.DIRT));
        p.fill(0, 0, 0, SIZE - 1, 0, SIZE - 1, bs(Blocks.GRASS_BLOCK));
        p.air(0, 1, 0, SIZE - 1, 9, SIZE - 1);
        // the cottage: 9 x 7, oak log corners, spruce walls, dark oak roof
        BlockState planks = bs(Blocks.SPRUCE_PLANKS);
        p.room(2, 3, 10, 9, 4, planks, bs(Blocks.OAK_PLANKS), bs(Blocks.DARK_OAK_PLANKS));
        for (int[] c : new int[][] {{2, 3}, {10, 3}, {2, 9}, {10, 9}}) p.fill(c[0], 1, c[1], c[0], 4, c[1], bs(Blocks.OAK_LOG));
        BlockState glass = bs(Blocks.GLASS); // glass blocks, not panes
        for (int x = 4; x < 9; x += 4) {
            for (int y = 2; y <= 3; y++) {
                p.set(x, y, 3, glass);
                p.set(x, y, 9, glass);
            }
        }
        for (int y = 2; y <= 3; y++) {
            p.set(2, y, 6, glass);
            p.set(10, y, 6, glass);
        }
        // the entrance (south wall): a real oak door, closed
        p.door(6, 9, 6, 9);
        p.set(6, 3, 9, planks);
        BlockState door = bs(Blocks.OAK_DOOR).setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.SOUTH);
        p.set(6, 1, 9, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        p.set(6, 2, 9, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        // a cobblestone path from the door
        p.fill(6, 0, 10, 6, 0, SIZE - 1, bs(Blocks.COBBLESTONE));
        // inside
        p.lanternHanging(6, 4, 6);
        p.set(4, 1, 8, bs(Blocks.CRAFTING_TABLE));
        p.set(8, 1, 8, bs(Blocks.ANVIL).setValue(net.minecraft.world.level.block.AnvilBlock.FACING, Direction.NORTH));
        p.set(9, 1, 8, bs(Blocks.FURNACE).setValue(net.minecraft.world.level.block.FurnaceBlock.FACING, Direction.NORTH));
        p.set(3, 1, 7, bs(Blocks.SMITHING_TABLE));
        p.set(3, 1, 8, bs(Blocks.BARREL));
        RandomSource r = level.getRandom();
        List<List<ItemStack>> loot = storage(r);
        chest(p, 4, 1, 4, Direction.SOUTH, loot.get(0), r);
        chest(p, 8, 1, 4, Direction.SOUTH, loot.get(1), r);
        // Shinkai
        int bx = ox + 6;
        int bz = oz + 6;
        if ((bx >> 4) == cp.x && (bz >> 4) == cp.z) {
            ServerLevel sl = level.getLevel();
            ShinkaiBlacksmith b = ModEntities.BLACKSMITH.get().create(sl);
            if (b != null) {
                b.moveTo(bx + 0.5, ground + 1, bz + 0.5, r.nextFloat() * 360.0F, 0.0F);
                b.restrictTo(new BlockPos(bx, ground + 1, bz), 40);
                b.setPersistenceRequired();
                level.addFreshEntityWithPassengers(b);
            }
        }
    }

    private static void chest(Placer p, int lx, int ly, int lz, Direction face, List<ItemStack> items, RandomSource r) {
        if (!p.contains(lx, lz)) return;
        BlockPos pos = new BlockPos(p.ox + lx, p.ground + ly, p.oz + lz);
        p.level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, face), 2);
        BlockEntity be = p.level.getBlockEntity(pos);
        if (be instanceof ChestBlockEntity cbe) {
            List<Integer> slots = new ArrayList<>();
            for (int i = 0; i < 27; i++) slots.add(i);
            Collections.shuffle(slots, new java.util.Random(r.nextLong()));
            for (int i = 0; i < items.size() && i < 27; i++) cbe.setItem(slots.get(i), items.get(i).copy());
        }
    }

    /** His storage (two chests together): at most 1 diamond and at most 8 iron, plus food and redstone. */
    private static List<List<ItemStack>> storage(RandomSource r) {
        List<List<ItemStack>> out = new ArrayList<>();
        out.add(new ArrayList<>());
        out.add(new ArrayList<>());
        int iron = 2 + r.nextInt(7); // 2 to 8
        int first = r.nextInt(iron + 1);
        if (first > 0) out.get(0).add(new ItemStack(Items.IRON_INGOT, first));
        if (iron - first > 0) out.get(1).add(new ItemStack(Items.IRON_INGOT, iron - first));
        if (r.nextInt(3) != 0) out.get(r.nextInt(2)).add(new ItemStack(Items.DIAMOND, 1)); // 0 or 1
        out.get(r.nextInt(2)).add(new ItemStack(Items.REDSTONE, 4 + r.nextInt(13)));
        out.get(r.nextInt(2)).add(new ItemStack(Items.REDSTONE, 2 + r.nextInt(7)));
        Item[] foods = {Items.BREAD, Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN, Items.BAKED_POTATO,
                Items.CARROT, Items.APPLE, Items.COOKED_MUTTON, Items.COOKED_SALMON, Items.PUMPKIN_PIE, Items.COOKIE};
        for (int i = 0; i < 7; i++) out.get(r.nextInt(2)).add(new ItemStack(foods[r.nextInt(foods.length)], 3 + r.nextInt(10)));
        return out;
    }
}
