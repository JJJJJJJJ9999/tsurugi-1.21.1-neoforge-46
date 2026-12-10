package net.tsurugi.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.tsurugi.ModEntities;
import net.tsurugi.ModItems;
import net.tsurugi.entity.MasamuneBlacksmith;
import net.tsurugi.entity.MasamuneStudent;

/**
 * Masamune's dojo (tsurugi:masamune_dojo): a 200 x 200 walled compound. In the middle is the dojo itself, a roofed
 * hall of about 100 x 100 on pillars with a raised dais where Masamune stands; to the east is his workshop. Chests in
 * both hold food, iron, redstone and diamonds, and the four Masamune armour pieces are spread out between them.
 * Thirty students patrol the grounds. The compound is levelled to one height first; everything is placed one chunk
 * at a time (the piece is generated chunk by chunk), so the generator only ever writes inside the chunk it is given.
 */
public final class MasamuneDojo {
    static final int SIZE = 200;
    private static final int C = 100;
    private static final int HX0 = 50;
    private static final int HX1 = 150;
    private static final int HZ0 = 50;
    private static final int HZ1 = 150;
    private static final int WX0 = 162;
    private static final int WX1 = 190;
    private static final int WZ0 = 76;
    private static final int WZ1 = 104;
    public static final int STUDENTS = 15;

    private MasamuneDojo() {}

    private static BlockState bs(Block b) {
        return b.defaultBlockState();
    }

    public static void generate(WorldGenLevel level, int ox, int oz, int ground, ChunkPos cp) {
        Placer p = new Placer(level, ox, oz, ground, cp.x, cp.z);
        levelTerrain(p, level, ox, oz, ground);
        walls(p);
        paths(p);
        hall(p);
        workshop(p);
        long seed = ((long) ox * 341873128712L) ^ ((long) oz * 132897987541L) ^ 0x4D41534DL;
        List<int[]> chests = chestSpots();
        placeChests(p, chests, seed);
        spawn(level, ox, oz, ground, cp, seed);
    }

    /** Levels the compound: hills are cut down and hollows filled to one height, with grass on top. */
    private static void levelTerrain(Placer p, WorldGenLevel level, int ox, int oz, int ground) {
        int x0 = Math.max(0, p.lxMin());
        int x1 = Math.min(SIZE - 1, p.lxMax());
        int z0 = Math.max(0, p.lzMin());
        int z1 = Math.min(SIZE - 1, p.lzMax());
        BlockState dirt = bs(Blocks.DIRT);
        BlockState grass = bs(Blocks.GRASS_BLOCK);
        for (int lx = x0; lx <= x1; lx++) {
            for (int lz = z0; lz <= z1; lz++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, ox + lx, oz + lz) - 1; // the highest block here
                if (top > ground) {
                    p.air(lx, 1, lz, lx, top - ground + 1, lz); // hills, trees and plants
                } else if (top < ground - 3) {
                    p.fill(lx, top - ground, lz, lx, -4, lz, dirt); // hollows
                }
                p.fill(lx, -3, lz, lx, -1, lz, dirt);
                p.set(lx, 0, lz, grass);
            }
        }
    }

    /** The outer walls (9 high, 2 thick) with a gate in the south, and a tower on every corner. */
    private static void walls(Placer p) {
        BlockState brick = bs(Blocks.STONE_BRICKS);
        BlockState base = bs(Blocks.COBBLESTONE);
        int e = SIZE - 1;
        p.fill(0, 1, 0, e, 9, 1, brick);
        p.fill(0, 1, e - 1, e, 9, e, brick);
        p.fill(0, 1, 0, 1, 9, e, brick);
        p.fill(e - 1, 1, 0, e, 9, e, brick);
        p.fill(0, 1, 0, e, 2, 1, base);
        p.fill(0, 1, e - 1, e, 2, e, base);
        p.fill(0, 1, 0, 1, 2, e, base);
        p.fill(e - 1, 1, 0, e, 2, e, base);
        // the walls' top: lanterns every 16 blocks
        for (int i = 8; i < SIZE; i += 16) {
            p.set(i, 10, 0, bs(Blocks.LANTERN));
            p.set(i, 10, e, bs(Blocks.LANTERN));
            p.set(0, 10, i, bs(Blocks.LANTERN));
            p.set(e, 10, i, bs(Blocks.LANTERN));
        }
        // the gate: a wide opening with two log pillars and a beam over it
        p.air(95, 1, e - 1, 104, 9, e);
        p.fill(95, 0, e - 1, 104, 0, e, bs(Blocks.GRAVEL));
        BlockState log = bs(Blocks.DARK_OAK_LOG);
        for (int x : new int[] {93, 106}) p.fill(x, 1, e - 1, x + 1, 11, e, log);
        p.fill(91, 10, e - 1, 108, 11, e, bs(Blocks.DARK_OAK_PLANKS));
        p.fill(90, 12, e - 1, 109, 12, e, bs(Blocks.DARK_OAK_SLAB));
        p.lanternHanging(99, 9, e);
        p.lanternHanging(100, 9, e);
        // the towers
        for (int[] t : new int[][] {{0, 0}, {e - 7, 0}, {0, e - 7}, {e - 7, e - 7}}) {
            p.fill(t[0], 1, t[1], t[0] + 7, 14, t[1] + 7, brick);
            p.fill(t[0], 1, t[1], t[0] + 7, 2, t[1] + 7, base);
            for (int i = 0; i <= 7; i += 2) {
                for (int[] side : new int[][] {{i, 0}, {i, 7}, {0, i}, {7, i}}) {
                    p.set(t[0] + side[0], 15, t[1] + side[1], brick);
                }
            }
            p.set(t[0] + 3, 15, t[1] + 3, bs(Blocks.LANTERN));
        }
    }

    /** Gravel paths: gate to the hall, hall to the workshop, with lantern posts beside them. */
    private static void paths(Placer p) {
        BlockState gravel = bs(Blocks.GRAVEL);
        p.fill(98, 0, HZ1 + 1, 101, 0, SIZE - 2, gravel);
        p.fill(HX1 + 1, 0, 89, WX0 - 1, 0, 91, gravel);
        for (int z = HZ1 + 6; z < SIZE - 6; z += 12) {
            for (int x : new int[] {96, 103}) {
                p.fill(x, 1, z, x, 2, z, bs(Blocks.DARK_OAK_FENCE));
                p.set(x, 3, z, bs(Blocks.LANTERN));
            }
        }
    }

    /** The dojo: a plank floor, a sparring ring and Masamune's dais, pillars, a roof, and a shoji wall at the back. */
    private static void hall(Placer p) {
        BlockState planks = bs(Blocks.SPRUCE_PLANKS);
        BlockState dark = bs(Blocks.DARK_OAK_PLANKS);
        BlockState log = bs(Blocks.DARK_OAK_LOG);
        p.fill(HX0, 0, HZ0, HX1, 0, HZ1, planks);
        for (int x = HX0; x <= HX1; x += 10) p.fill(x, 0, HZ0, x, 0, HZ1, dark);
        p.fill(HX0, 0, HZ0, HX1, 0, HZ0, bs(Blocks.STONE_BRICKS));
        p.fill(HX0, 0, HZ1, HX1, 0, HZ1, bs(Blocks.STONE_BRICKS));
        p.fill(HX0, 0, HZ0, HX0, 0, HZ1, bs(Blocks.STONE_BRICKS));
        p.fill(HX1, 0, HZ0, HX1, 0, HZ1, bs(Blocks.STONE_BRICKS));
        // the sparring ring and the dais
        p.fill(C - 16, 0, C - 16, C + 16, 0, C + 16, dark);
        p.fill(C - 15, 0, C - 15, C + 15, 0, C + 15, bs(Blocks.SMOOTH_SANDSTONE));
        p.fill(C - 3, 1, C - 3, C + 3, 1, C + 3, bs(Blocks.STONE_BRICKS));
        p.fill(C - 2, 1, C - 2, C + 2, 1, C + 2, bs(Blocks.RED_CARPET));
        p.air(C - 2, 2, C - 2, C + 2, 12, C + 2);
        // clear the space under the roof
        p.air(HX0 + 1, 1, HZ0 + 1, HX1 - 1, 12, HZ1 - 1);
        // the back wall, with white glass between the pillars
        p.fill(HX0, 1, HZ0, HX1, 11, HZ0 + 1, planks);
        for (int x = HX0 + 2; x < HX1 - 6; x += 10) p.fill(x, 4, HZ0, x + 6, 8, HZ0, bs(Blocks.WHITE_STAINED_GLASS));
        // pillars round the edge (2 x 2) and a sparse grid inside, never in the sparring ring
        for (int x = HX0; x <= HX1; x += 10) {
            int xa = Math.min(x, HX1 - 1);
            p.fill(xa, 1, HZ0, xa + 1, 12, HZ0 + 1, log);
            p.fill(xa, 1, HZ1 - 1, xa + 1, 12, HZ1, log);
        }
        for (int z = HZ0 + 10; z < HZ1; z += 10) {
            int za = Math.min(z, HZ1 - 1);
            p.fill(HX0, 1, za, HX0 + 1, 12, za + 1, log);
            p.fill(HX1 - 1, 1, za, HX1, 12, za + 1, log);
        }
        for (int x = 70; x <= 130; x += 20) {
            for (int z = 70; z <= 130; z += 20) {
                if (Math.abs(x - C) <= 20 && Math.abs(z - C) <= 20) continue;
                p.fill(x, 1, z, x, 12, z, log);
            }
        }
        // the roof, with a raised rim, and lanterns hanging under it
        p.fill(HX0 - 3, 13, HZ0 - 3, HX1 + 3, 13, HZ1 + 3, dark);
        p.fill(HX0 - 3, 14, HZ0 - 3, HX1 + 3, 14, HZ0 - 3, dark);
        p.fill(HX0 - 3, 14, HZ1 + 3, HX1 + 3, 14, HZ1 + 3, dark);
        p.fill(HX0 - 3, 14, HZ0 - 3, HX0 - 3, 14, HZ1 + 3, dark);
        p.fill(HX1 + 3, 14, HZ0 - 3, HX1 + 3, 14, HZ1 + 3, dark);
        for (int x = HX0 + 5; x < HX1; x += 10) {
            for (int z = HZ0 + 5; z < HZ1; z += 10) p.lanternHanging(x, 12, z);
        }
    }

    /** The workshop: a stone and spruce hall east of the dojo with a forge, anvils, tables and its own chests. */
    private static void workshop(Placer p) {
        p.room(WX0, WZ0, WX1, WZ1, 6, bs(Blocks.SPRUCE_PLANKS), bs(Blocks.STONE_BRICKS), bs(Blocks.DARK_OAK_PLANKS));
        for (int[] c : new int[][] {{WX0, WZ0}, {WX1, WZ0}, {WX0, WZ1}, {WX1, WZ1}}) p.fill(c[0], 1, c[1], c[0], 6, c[1], bs(Blocks.DARK_OAK_LOG));
        BlockState glass = bs(Blocks.GLASS);
        for (int x = WX0 + 4; x < WX1 - 2; x += 6) {
            for (int y = 3; y <= 4; y++) {
                p.set(x, y, WZ0, glass);
                p.set(x, y, WZ1, glass);
            }
        }
        for (int z = WZ0 + 4; z < WZ1 - 2; z += 6) {
            for (int y = 3; y <= 4; y++) p.set(WX1, y, z, glass);
        }
        p.door(WX0, 89, WX0, 91); // the entrance, on the dojo side
        // the forge along the east wall
        for (int z = 82; z <= 98; z += 2) {
            Block b = (z / 2) % 2 == 0 ? Blocks.FURNACE : Blocks.BLAST_FURNACE;
            p.set(WX1 - 1, 1, z, bs(b).setValue(AbstractFurnaceBlock.FACING, Direction.WEST));
        }
        p.set(WX1 - 3, 1, 88, bs(Blocks.LAVA_CAULDRON));
        p.set(WX1 - 3, 1, 92, bs(Blocks.WATER_CAULDRON).setValue(LayeredCauldronBlock.LEVEL, 3));
        // anvils, smithing tables, grindstones and crafting tables on the floor
        for (int x : new int[] {172, 175, 178}) p.set(x, 1, 90, bs(Blocks.ANVIL).setValue(AnvilBlock.FACING, Direction.NORTH));
        for (int x : new int[] {168, 169, 170}) p.set(x, 1, 100, bs(Blocks.SMITHING_TABLE));
        for (int x : new int[] {173, 174}) p.set(x, 1, 100, bs(Blocks.GRINDSTONE));
        for (int x : new int[] {177, 178}) p.set(x, 1, 100, bs(Blocks.CRAFTING_TABLE));
        for (int z : new int[] {80, 84, 96, 100}) p.set(WX0 + 2, 1, z, bs(Blocks.BARREL));
        for (int[] l : new int[][] {{170, 84}, {180, 84}, {170, 96}, {180, 96}, {176, 90}}) p.lanternHanging(l[0], 6, l[1]);
    }

    /** Where the chests are: six along the dojo's back wall, four in the workshop. Local x, y, z. */
    private static List<int[]> chestSpots() {
        List<int[]> spots = new ArrayList<>();
        for (int x : new int[] {58, 72, 86, 114, 128, 142}) spots.add(new int[] {x, 1, HZ0 + 2});
        for (int x : new int[] {166, 169, 183, 186}) spots.add(new int[] {x, 1, WZ0 + 1});
        return spots;
    }

    /** Every chest: 16 to 32 iron, redstone, 1 to 2 diamonds and food; the four armour pieces go into four different ones. */
    private static void placeChests(Placer p, List<int[]> spots, long seed) {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < spots.size(); i++) order.add(i);
        Collections.shuffle(order, new Random(seed));
        Item[] armour = {ModItems.MASAMUNE_HELMET.get(), ModItems.MASAMUNE_CHESTPLATE.get(), ModItems.MASAMUNE_LEGGINGS.get(), ModItems.MASAMUNE_BOOTS.get()};
        Item[] foods = {Items.BREAD, Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN, Items.BAKED_POTATO,
                Items.COOKED_MUTTON, Items.COOKED_SALMON, Items.COOKED_COD, Items.PUMPKIN_PIE, Items.GOLDEN_CARROT, Items.APPLE};
        for (int i = 0; i < spots.size(); i++) {
            int[] s = spots.get(i);
            if (!p.contains(s[0], s[2])) continue;
            Random r = new Random(seed * 31L + i);
            List<ItemStack> items = new ArrayList<>();
            items.add(new ItemStack(Items.IRON_INGOT, 16 + r.nextInt(17)));
            items.add(new ItemStack(Items.REDSTONE, 8 + r.nextInt(17)));
            items.add(new ItemStack(Items.DIAMOND, 1 + r.nextInt(2)));
            for (int f = 0; f < 3 + r.nextInt(3); f++) items.add(new ItemStack(foods[r.nextInt(foods.length)], 4 + r.nextInt(9)));
            for (int a = 0; a < armour.length; a++) {
                if (order.get(a) == i) items.add(new ItemStack(armour[a]));
            }
            BlockPos pos = new BlockPos(p.ox + s[0], p.ground + s[1], p.oz + s[2]);
            p.level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 2);
            BlockEntity be = p.level.getBlockEntity(pos);
            if (be instanceof ChestBlockEntity cbe) {
                List<Integer> slots = new ArrayList<>();
                for (int k = 0; k < 27; k++) slots.add(k);
                Collections.shuffle(slots, r);
                for (int k = 0; k < items.size() && k < 27; k++) cbe.setItem(slots.get(k), items.get(k));
            }
        }
    }

    /** Masamune on his dais and the 15 students, each in the chunk that holds its spot. */
    private static void spawn(WorldGenLevel level, int ox, int oz, int ground, ChunkPos cp, long seed) {
        ServerLevel sl = level.getLevel();
        BlockPos centre = new BlockPos(ox + C, ground + 1, oz + C);
        if (inChunk(centre.getX(), centre.getZ(), cp)) {
            MasamuneBlacksmith m = ModEntities.MASAMUNE.get().create(sl);
            if (m != null) {
                m.moveTo(centre.getX() + 0.5, ground + 2, centre.getZ() + 0.5, 0.0F, 0.0F);
                m.setDojo(centre);
                m.restrictTo(centre, 100);
                m.setPersistenceRequired();
                level.addFreshEntityWithPassengers(m);
            }
        }
        Random r = new Random(seed ^ 0x57D3L);
        for (int i = 0; i < STUDENTS; i++) {
            int lx;
            int lz;
            do { // spots that are never inside a pillar, a wall, a tower or the workshop
                lx = 12 + r.nextInt(176);
                lz = 12 + r.nextInt(176);
                lx = lx - lx % 10 + 5;
                lz = lz - lz % 10 + 5;
            } while ((lx >= WX0 - 2 && lx <= WX1 + 2 && lz >= WZ0 - 2 && lz <= WZ1 + 2) || (Math.abs(lx - C) <= 4 && Math.abs(lz - C) <= 4));
            float yaw = r.nextFloat() * 360.0F;
            int x = ox + lx;
            int z = oz + lz;
            if (!inChunk(x, z, cp)) continue;
            MasamuneStudent s = ModEntities.MASAMUNE_STUDENT.get().create(sl);
            if (s == null) continue;
            s.moveTo(x + 0.5, ground + 3, z + 0.5, yaw, 0.0F);
            s.setDojo(centre);
            s.restrictTo(centre, 100);
            s.setPersistenceRequired();
            level.addFreshEntityWithPassengers(s);
        }
    }

    private static boolean inChunk(int x, int z, ChunkPos cp) {
        return (x >> 4) == cp.x && (z >> 4) == cp.z;
    }
}
