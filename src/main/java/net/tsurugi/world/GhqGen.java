package net.tsurugi.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.WorldGenLevel;
import net.tsurugi.ModEntities;
import net.tsurugi.entity.GhqMusha;
import net.tsurugi.entity.RokuharaSoldier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.tsurugi.ModItems;

/**
 * GHQ bases: modern British military compounds in the forests of the overworld.
 *
 * A real worldgen structure (tsurugi:ghq_base, see GhqStructure / GhqPiece), so /locate and the
 * Tsurugi locate command find it. 160 blocks across is about twice the size of a normal village.
 */
public final class GhqGen {
    static final int CHUNKS = 10;
    static final int SIZE = CHUNKS * 16;
    static final int CHEST_COUNT = 30;

    private GhqGen() {}

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** Builds the part of the base inside one chunk (called by the structure piece for every chunk it covers). */
    public static void generate(WorldGenLevel level, int ox, int oz, int ground, ChunkPos cp) {
        Placer p = new Placer(level, ox, oz, ground, cp.x, cp.z);
        Plan plan = Plan.make(mix(level.getSeed() ^ ((long) ox * 341873128712L) ^ ((long) oz * 132897987541L)));
        ground(p);
        layout(p, plan);
        spawns(level, ox, oz, ground, cp);
    }

    private static BlockState bs(Block b) {
        return b.defaultBlockState();
    }

    private static void ground(Placer p) {
        BlockState grass = bs(Blocks.GRASS_BLOCK);
        BlockState dirt = bs(Blocks.DIRT);
        BlockState path = bs(Blocks.GRAY_CONCRETE);
        BlockState air = bs(Blocks.AIR);
        for (int lx = 0; lx < SIZE; lx++) {
            for (int lz = 0; lz < SIZE; lz++) {
                if (!p.contains(lx, lz)) continue;
                p.fill(lx, 1, lz, lx, 26, lz, air);
                boolean road = (lx >= 77 && lx <= 82) || (lz >= 77 && lz <= 82);
                p.set(lx, 0, lz, road ? path : grass);
                p.fill(lx, -4, lz, lx, -1, lz, dirt);
                for (int y = -5; y > -40; y--) {
                    BlockState cur = p.level.getBlockState(new BlockPos(p.ox + lx, p.ground + y, p.oz + lz));
                    if (cur.isAir() || cur.canBeReplaced() || !cur.getFluidState().isEmpty()) p.set(lx, y, lz, dirt);
                    else break;
                }
            }
        }
    }

    private static void layout(Placer p, Plan plan) {
        BlockState bricks = bs(Blocks.BRICKS);
        BlockState mossy = bs(Blocks.LIGHT_GRAY_CONCRETE);
        BlockState cobble = bs(Blocks.COBBLESTONE);
        BlockState planks = bs(Blocks.SMOOTH_STONE);
        BlockState slab = bs(Blocks.SMOOTH_STONE_SLAB);
        BlockState dark = bs(Blocks.GRAY_CONCRETE);
        BlockState concrete = bs(Blocks.LIGHT_GRAY_CONCRETE);
        BlockState white = bs(Blocks.WHITE_CONCRETE);
        BlockState bars = bs(Blocks.IRON_BARS);
        BlockState red = bs(Blocks.RED_CONCRETE);
        int[] chest = {0};

        // ---- perimeter wall (5 high, 2 thick) with a 16-wide gate in the middle of every side
        p.fill(4, 1, 4, 155, 2, 5, dark);
        p.fill(4, 1, 154, 155, 2, 155, dark);
        p.fill(4, 1, 4, 5, 2, 155, dark);
        p.fill(154, 1, 4, 155, 2, 155, dark);
        p.fill(4, 3, 4, 155, 6, 4, bars);
        p.fill(4, 3, 155, 155, 6, 155, bars);
        p.fill(4, 3, 4, 4, 6, 155, bars);
        p.fill(155, 3, 4, 155, 6, 155, bars);
        p.air(72, 1, 4, 87, 7, 5);
        p.air(72, 1, 154, 87, 7, 155);
        p.air(4, 1, 72, 5, 7, 87);
        p.air(154, 1, 72, 155, 7, 87);
        // gate posts
        for (int[] gp : new int[][] {{71, 4}, {88, 4}, {71, 154}, {88, 154}, {4, 71}, {4, 88}, {154, 71}, {154, 88}}) {
            p.fill(gp[0], 1, gp[1], gp[0] + 1, 9, gp[1] + 1, dark);
            p.set(gp[0], 10, gp[1], bs(Blocks.SEA_LANTERN));
        }

        // ---- four corner watchtowers
        int[][] towers = {{6, 6}, {145, 6}, {6, 145}, {145, 145}};
        for (int[] t : towers) tower(p, t[0], t[1], bricks, mossy, planks);

        // ---- headquarters (centre)
        p.room(68, 68, 92, 92, 8, bricks, planks, dark);
        p.windows(68, 68, 92, 92);
        p.door(78, 68, 81, 68);
        p.door(78, 92, 81, 92);
        p.door(68, 78, 68, 81);
        p.door(92, 78, 92, 81);
        for (int x = 72; x <= 88; x += 8) {
            for (int z = 72; z <= 88; z += 8) p.lanternHanging(x, 8, z);
        }
        // war table, banners and the marker that says the base is finished
        p.fill(76, 1, 76, 84, 1, 84, bs(Blocks.BLUE_CARPET));
        p.set(80, 0, 80, bs(Blocks.LODESTONE));
        p.fill(78, 1, 78, 82, 1, 82, bs(Blocks.SMOOTH_STONE_SLAB));
        p.set(80, 2, 80, bs(Blocks.LANTERN));
        for (int x : new int[] {71, 73, 75, 85, 87, 89}) chest(p, plan, chest, x, 1, 70, Direction.SOUTH);
        chest(p, plan, chest, 75, 1, 90, Direction.NORTH);
        chest(p, plan, chest, 85, 1, 90, Direction.NORTH);

        // ---- barracks: 3 chests, beds along the back wall
        barracks(p, plan, chest, 22, 24, 46, 34, true);
        barracks(p, plan, chest, 113, 24, 137, 34, true);
        barracks(p, plan, chest, 22, 125, 46, 135, false);
        barracks(p, plan, chest, 113, 125, 137, 135, false);

        // ---- mess hall (west) and storehouse (east)
        p.room(22, 46, 48, 64, 5, bricks, planks, dark);
        p.windows(22, 46, 48, 64);
        p.door(48, 54, 48, 56);
        for (int x = 26; x <= 44; x += 6) {
            p.lanternHanging(x, 5, 52);
            p.lanternHanging(x, 5, 58);
        }
        p.fill(26, 1, 52, 44, 1, 52, bs(Blocks.SMOOTH_STONE_SLAB));
        p.fill(26, 1, 58, 44, 1, 58, bs(Blocks.SMOOTH_STONE_SLAB));
        p.set(24, 1, 63, bs(Blocks.SMOKER));
        p.set(25, 1, 63, bs(Blocks.CAULDRON));
        for (int z : new int[] {48, 51, 59, 62}) chest(p, plan, chest, 23, 1, z, Direction.EAST);
        p.room(111, 46, 137, 64, 5, bricks, planks, dark);
        p.windows(111, 46, 137, 64);
        p.door(111, 54, 111, 56);
        for (int x = 115; x <= 133; x += 6) {
            p.lanternHanging(x, 5, 52);
            p.lanternHanging(x, 5, 58);
        }
        for (int x = 115; x <= 133; x += 3) {
            p.set(x, 1, 62, bs(Blocks.BARREL));
            p.set(x, 1, 48, bs(Blocks.HAY_BLOCK));
        }
        for (int z : new int[] {48, 51, 59, 62}) chest(p, plan, chest, 136, 1, z, Direction.WEST);

        // ---- depots
        p.room(52, 8, 72, 20, 5, bricks, planks, dark);
        p.door(61, 20, 63, 20);
        p.lanternHanging(62, 5, 14);
        chest(p, plan, chest, 62, 1, 10, Direction.SOUTH);
        p.set(55, 1, 10, bs(Blocks.BARREL));
        p.set(69, 1, 10, bs(Blocks.BARREL));
        p.room(88, 140, 108, 152, 5, bricks, planks, dark);
        p.door(97, 140, 99, 140);
        p.lanternHanging(98, 5, 146);
        chest(p, plan, chest, 98, 1, 150, Direction.NORTH);
        p.set(91, 1, 150, bs(Blocks.BARREL));
        p.set(105, 1, 150, bs(Blocks.BARREL));

        // ---- landing pads for the Tsurugi
        for (int[] pad : new int[][] {{52, 100}, {100, 52}, {30, 80 - 5}, {120, 80 - 5}}) {
            p.fill(pad[0], 0, pad[1], pad[0] + 10, 0, pad[1] + 10, concrete);
            p.fill(pad[0] + 3, 0, pad[1] + 2, pad[0] + 3, 0, pad[1] + 8, white);
            p.fill(pad[0] + 7, 0, pad[1] + 2, pad[0] + 7, 0, pad[1] + 8, white);
            p.fill(pad[0] + 3, 0, pad[1] + 5, pad[0] + 7, 0, pad[1] + 5, white);
        }

        // ---- a Union flag on a tall pole beside headquarters
        p.fill(97, 1, 97, 97, 20, 97, bs(Blocks.IRON_BARS));
        p.set(97, 21, 97, bs(Blocks.SEA_LANTERN));
        flag(p, 98, 11, 97);

        // ---- red telephone boxes
        for (int[] pb : new int[][] {{74, 58}, {85, 58}, {74, 102}, {85, 102}}) {
            BlockState redc = bs(Blocks.RED_CONCRETE);
            p.set(pb[0], 1, pb[1], redc);
            p.set(pb[0], 2, pb[1], bs(Blocks.GLASS));
            p.set(pb[0], 3, pb[1], redc);
        }

        // ---- sandbag emplacements either side of every gate
        for (int[] sb : new int[][] {{66, 10}, {92, 10}, {66, 148}, {92, 148}, {10, 66}, {10, 92}, {148, 66}, {148, 92}}) {
            p.fill(sb[0], 1, sb[1], sb[0] + 1, 2, sb[1] + 1, bs(Blocks.SMOOTH_SANDSTONE));
        }

        // ---- lamp posts along the roads
        for (int i = 10; i < 150; i += 12) {
            if (i > 66 && i < 94) continue;
            for (int[] lp : new int[][] {{76, i}, {83, i}, {i, 76}, {i, 83}}) {
                p.fill(lp[0], 1, lp[1], lp[0], 3, lp[1], bs(Blocks.ANDESITE_WALL));
                p.set(lp[0], 4, lp[1], bs(Blocks.SEA_LANTERN));
            }
        }
    }


    /** A 15 x 9 Union flag standing in the x-y plane at local (x, y, z): blue field, white and red diagonals, red cross. */
    private static void flag(Placer p, int x, int y, int z) {
        BlockState blue = bs(Blocks.BLUE_WOOL);
        BlockState white = bs(Blocks.WHITE_WOOL);
        BlockState red = bs(Blocks.RED_WOOL);
        for (int fx = 0; fx < 15; fx++) {
            for (int fy = 0; fy < 9; fy++) {
                int dy = fy - 4;
                int dx = fx - 7;
                BlockState b = blue;
                int diag = Math.round(dx * 4.0F / 7.0F);
                if (dy == diag || dy == -diag) b = white;
                if (Math.abs(dx) <= 1 || Math.abs(dy) <= 1) b = white;
                if (dx == 0 || dy == 0) b = red;
                p.set(x + fx, y + fy, z, b);
            }
        }
    }

    private static void tower(Placer p, int x, int z, BlockState bricks, BlockState mossy, BlockState planks) {
        p.fill(x, 0, z, x + 8, 0, z + 8, bricks);
        p.fill(x, 1, z, x + 8, 15, z + 8, mossy);
        p.air(x + 1, 1, z + 1, x + 7, 15, z + 7);
        p.fill(x, 16, z, x + 8, 16, z + 8, planks);
        p.air(x + 1, 16, z + 1, x + 1, 16, z + 1); // hatch above the ladder
        // parapet
        p.fill(x, 17, z, x + 8, 17, z, bs(Blocks.ANDESITE_WALL));
        p.fill(x, 17, z + 8, x + 8, 17, z + 8, bs(Blocks.ANDESITE_WALL));
        p.fill(x, 17, z, x, 17, z + 8, bs(Blocks.ANDESITE_WALL));
        p.fill(x + 8, 17, z, x + 8, 17, z + 8, bs(Blocks.ANDESITE_WALL));
        // ladder up the inside of the north wall
        BlockState ladder = bs(Blocks.LADDER).setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.SOUTH);
        p.fill(x + 1, 1, z + 1, x + 1, 16, z + 1, ladder);
        // door on the side facing the base, windows
        int dx = x < 80 ? x + 8 : x;
        p.door(dx, z + 4, dx, z + 5);
        for (int y = 5; y <= 12; y += 7) {
            p.set(x + 4, y, z, bs(Blocks.GLASS_PANE));
            p.set(x + 4, y, z + 8, bs(Blocks.GLASS_PANE));
            p.set(x, y, z + 4, bs(Blocks.GLASS_PANE));
            p.set(x + 8, y, z + 4, bs(Blocks.GLASS_PANE));
        }
        p.set(x + 4, 8, z + 4, bs(Blocks.LANTERN));
        p.set(x + 4, 17, z + 4, bs(Blocks.LANTERN));
    }

    private static void barracks(Placer p, Plan plan, int[] chest, int x1, int z1, int x2, int z2, boolean doorSouth) {
        p.room(x1, z1, x2, z2, 4, bs(Blocks.BRICKS), bs(Blocks.SMOOTH_STONE), bs(Blocks.GRAY_CONCRETE));
        p.windows(x1, z1, x2, z2);
        int mid = (x1 + x2) / 2;
        if (doorSouth) p.door(mid - 1, z2, mid + 1, z2);
        else p.door(mid - 1, z1, mid + 1, z1);
        for (int x = x1 + 4; x <= x2 - 4; x += 6) p.lanternHanging(x, 4, (z1 + z2) / 2);
        // beds along the wall away from the door
        for (int x = x1 + 3; x <= x2 - 3; x += 4) {
            if (doorSouth) p.bed(x, z1 + 3, Direction.NORTH);
            else p.bed(x, z2 - 3, Direction.SOUTH);
        }
        int cz = doorSouth ? z2 - 1 : z1 + 1;
        Direction face = doorSouth ? Direction.NORTH : Direction.SOUTH;
        chest(p, plan, chest, x1 + 2, 1, cz, face);
        chest(p, plan, chest, x2 - 2, 1, cz, face);
        chest(p, plan, chest, x1 + 1, 1, (z1 + z2) / 2, Direction.EAST);
    }

    /** One of the 30 chests. Its index is its place in the layout order, so the loot plan can be fixed per base. */
    private static void chest(Placer p, Plan plan, int[] counter, int lx, int ly, int lz, Direction face) {
        int index = counter[0]++;
        if (!p.contains(lx, lz)) return;
        BlockPos pos = new BlockPos(p.ox + lx, p.ground + ly, p.oz + lz);
        p.level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, face), 2);
        BlockEntity be = p.level.getBlockEntity(pos);
        if (be instanceof net.minecraft.world.level.block.entity.ChestBlockEntity cbe && index < plan.chests.size()) {
            List<ItemStack> items = plan.chests.get(index);
            for (int i = 0; i < items.size() && i < 27; i++) cbe.setItem(plan.slots.get(index).get(i), items.get(i).copy());
        }
    }

    // ---------------------------------------------------------------- loot

    /** What goes in each of the 30 chests: 30 iron and at most 5 diamonds in the whole base, the five artifacts. */
    static final class Plan {
        final List<List<ItemStack>> chests = new ArrayList<>();
        final List<List<Integer>> slots = new ArrayList<>();

        static Plan make(long hash) {
            Random r = new Random(hash ^ 0x5DEECE66DL);
            Plan plan = new Plan();
            int n = CHEST_COUNT;
            int[] iron = new int[n];
            int[] diamond = new int[n];
            int[] gold = new int[n];
            int[] redstone = new int[n];
            int[] coal = new int[n];
            for (int i = 0; i < n; i++) iron[i] = 1;
            for (int i = 0; i < 10; i++) gold[r.nextInt(n)]++;
            for (int i = 0; i < 14; i++) redstone[r.nextInt(n)] += 2 + r.nextInt(5);
            for (int i = 0; i < 16; i++) coal[r.nextInt(n)] += 1 + r.nextInt(3);
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < n; i++) order.add(i);
            Collections.shuffle(order, r);
            for (int i = 0; i < 5; i++) diamond[order.get(i)] = 1;
            Item[] art = {ModItems.BURROUGHS_CHESTPLATE.get(), ModItems.BURROUGHS_LEGGINGS.get(), ModItems.BURROUGHS_BOOTS.get(),
                    ModItems.BURROUGHS_HELMET.get(), ModItems.BURROUGHS_WRISTBLADE.get()};
            Item[] foods = {Items.BREAD, Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN, Items.BAKED_POTATO,
                    Items.CARROT, Items.APPLE, Items.COOKED_MUTTON, Items.COOKED_COD, Items.COOKED_SALMON, Items.PUMPKIN_PIE,
                    Items.COOKIE, Items.MELON_SLICE, Items.DRIED_KELP, Items.POTATO};
            for (int c = 0; c < n; c++) {
                List<ItemStack> list = new ArrayList<>();
                int foodKinds = 4 + r.nextInt(4);
                for (int k = 0; k < foodKinds; k++) list.add(new ItemStack(foods[r.nextInt(foods.length)], 4 + r.nextInt(13)));
                if (iron[c] > 0) list.add(new ItemStack(Items.IRON_INGOT, iron[c]));
                if (diamond[c] > 0) list.add(new ItemStack(Items.DIAMOND, diamond[c]));
                if (gold[c] > 0) list.add(new ItemStack(Items.GOLD_INGOT, gold[c]));
                if (redstone[c] > 0) list.add(new ItemStack(Items.REDSTONE, redstone[c]));
                if (coal[c] > 0) list.add(new ItemStack(Items.COAL, coal[c]));
                plan.chests.add(list);
            }
            for (int a = 0; a < art.length; a++) plan.chests.get(order.get(5 + a)).add(new ItemStack(art[a]));
            for (int c = 0; c < n; c++) {
                List<Integer> sl = new ArrayList<>();
                for (int i = 0; i < 27; i++) sl.add(i);
                Collections.shuffle(sl, r);
                plan.slots.add(sl);
            }
            return plan;
        }
    }

    // ---------------------------------------------------------------- inhabitants

    /** Soldiers and GHQ Musha spawn with the chunk they stand in. */
    private static void spawns(WorldGenLevel level, int ox, int oz, int g, ChunkPos cp) {
        ServerLevel sl = level.getLevel();
        // each chunk of each base gets its garrison once, ever: this record outlives the entities
        if (!GhqData.get(sl).claim(ox + "," + oz + "," + cp.x + "," + cp.z)) return;
        BlockPos home = new BlockPos(ox + SIZE / 2, g + 1, oz + SIZE / 2);
        for (int[] sp : soldierSpots()) {
            if (((ox + sp[0]) >> 4) != cp.x || ((oz + sp[1]) >> 4) != cp.z) continue;
            RokuharaSoldier e = ModEntities.SOLDIER.get().create(sl);
            if (e == null) continue;
            e.moveTo(ox + sp[0] + 0.5, g + sp[2], oz + sp[1] + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
            e.restrictTo(home, 68);
            e.setPersistenceRequired();
            level.addFreshEntityWithPassengers(e);
        }
        for (int i = 0; i < 15; i++) {
            double a = i * Math.PI * 2.0 / 15.0;
            int lx = 80 + (int) Math.round(Math.cos(a) * 50);
            int lz = 80 + (int) Math.round(Math.sin(a) * 50);
            if (((ox + lx) >> 4) != cp.x || ((oz + lz) >> 4) != cp.z) continue;
            GhqMusha e = ModEntities.GHQ_MUSHA.get().create(sl);
            if (e == null) continue;
            e.moveTo(ox + lx + 0.5, g + 12 + (i % 4) * 4, oz + lz + 0.5, (float) Math.toDegrees(a), 0.0F);
            e.restrictTo(home, 76);
            e.setPersistenceRequired();
            level.addFreshEntityWithPassengers(e);
        }
    }

    /** 30 soldier posts: {local x, local z, height above ground}. */
    private static List<int[]> soldierSpots() {
        List<int[]> l = new ArrayList<>();
        for (int[] t : new int[][] {{6, 6}, {145, 6}, {6, 145}, {145, 145}}) l.add(new int[] {t[0] + 4, t[1] + 4, 17});
        for (int x : new int[] {74, 85}) {
            l.add(new int[] {x, 8, 1});
            l.add(new int[] {x, 151, 1});
        }
        for (int z : new int[] {74, 85}) {
            l.add(new int[] {8, z, 1});
            l.add(new int[] {151, z, 1});
        }
        int[][] barr = {{22, 24, 46, 34}, {113, 24, 137, 34}, {22, 125, 46, 135}, {113, 125, 137, 135}};
        for (int[] b : barr) {
            int mx = (b[0] + b[2]) / 2;
            int mz = (b[1] + b[3]) / 2;
            l.add(new int[] {mx - 6, mz, 1});
            l.add(new int[] {mx, mz, 1});
            l.add(new int[] {mx + 6, mz, 1});
        }
        l.add(new int[] {60, 70, 1});
        l.add(new int[] {100, 70, 1});
        l.add(new int[] {60, 90, 1});
        l.add(new int[] {100, 90, 1});
        l.add(new int[] {80, 60, 1});
        l.add(new int[] {80, 100, 1});
        return l;
    }
}
