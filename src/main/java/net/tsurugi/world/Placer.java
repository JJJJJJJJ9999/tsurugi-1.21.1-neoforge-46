package net.tsurugi.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Places blocks of one base, clipped to a single chunk, in coordinates local to the base's south-west corner. */
final class Placer {
    final WorldGenLevel level;
    /** World position of local (0, 0) and the ground level (local y 0). */
    final int ox;
    final int oz;
    final int ground;
    private final int minX;
    private final int minZ;
    private final int maxX;
    private final int maxZ;
    private final BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

    Placer(WorldGenLevel level, int ox, int oz, int ground, int chunkX, int chunkZ) {
        this.level = level;
        this.ox = ox;
        this.oz = oz;
        this.ground = ground;
        this.minX = chunkX * 16;
        this.minZ = chunkZ * 16;
        this.maxX = minX + 15;
        this.maxZ = minZ + 15;
    }

    /** The part of this chunk, in local coordinates. */
    int lxMin() { return minX - ox; }

    int lxMax() { return maxX - ox; }

    int lzMin() { return minZ - oz; }

    int lzMax() { return maxZ - oz; }

    boolean contains(int lx, int lz) {
        int x = ox + lx;
        int z = oz + lz;
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    void set(int lx, int ly, int lz, BlockState st) {
        if (!contains(lx, lz)) return;
        level.setBlock(mp.set(ox + lx, ground + ly, oz + lz), st, 2);
    }

    void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState st) {
        int xa = Math.max(Math.min(x1, x2), minX - ox);
        int xb = Math.min(Math.max(x1, x2), maxX - ox);
        int za = Math.max(Math.min(z1, z2), minZ - oz);
        int zb = Math.min(Math.max(z1, z2), maxZ - oz);
        int ya = Math.min(y1, y2);
        int yb = Math.max(y1, y2);
        for (int x = xa; x <= xb; x++) {
            for (int z = za; z <= zb; z++) {
                for (int y = ya; y <= yb; y++) {
                    level.setBlock(mp.set(ox + x, ground + y, oz + z), st, 2);
                }
            }
        }
    }

    void air(int x1, int y1, int z1, int x2, int y2, int z2) {
        fill(x1, y1, z1, x2, y2, z2, Blocks.AIR.defaultBlockState());
    }

    /** Walls (height h) on a rectangle, a floor, a roof, hollow inside. */
    void room(int x1, int z1, int x2, int z2, int h, BlockState wall, BlockState floor, BlockState roof) {
        fill(x1, 0, z1, x2, 0, z2, floor);
        fill(x1, 1, z1, x2, h, z2, wall);
        air(x1 + 1, 1, z1 + 1, x2 - 1, h, z2 - 1);
        fill(x1, h + 1, z1, x2, h + 1, z2, roof);
        // a roof rim one block out
        fill(x1 - 1, h + 1, z1 - 1, x2 + 1, h + 1, z1 - 1, roof);
        fill(x1 - 1, h + 1, z2 + 1, x2 + 1, h + 1, z2 + 1, roof);
        fill(x1 - 1, h + 1, z1, x1 - 1, h + 1, z2, roof);
        fill(x2 + 1, h + 1, z1, x2 + 1, h + 1, z2, roof);
    }

    /** Glass panes in the walls, every fourth block, at heights 2 and 3. */
    void windows(int x1, int z1, int x2, int z2) {
        BlockState pane = Blocks.GLASS_PANE.defaultBlockState();
        for (int x = x1 + 2; x < x2 - 1; x += 4) {
            for (int y = 2; y <= 3; y++) {
                set(x, y, z1, pane);
                set(x, y, z2, pane);
            }
        }
        for (int z = z1 + 3; z < z2 - 1; z += 4) {
            for (int y = 2; y <= 3; y++) {
                set(x1, y, z, pane);
                set(x2, y, z, pane);
            }
        }
    }

    /** A doorway in a wall, 3 high, from (x1, z1) to (x2, z2). */
    void door(int x1, int z1, int x2, int z2) {
        air(x1, 1, z1, x2, 3, z2);
        fill(x1, 0, z1, x2, 0, z2, Blocks.SPRUCE_PLANKS.defaultBlockState());
    }

    void lanternHanging(int lx, int ly, int lz) {
        set(lx, ly, lz, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
    }

    void bed(int lx, int lz, Direction head) {
        BlockState foot = Blocks.RED_BED.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BedBlock.FACING, head)
                .setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT);
        set(lx, 1, lz, foot);
        set(lx + head.getStepX(), 1, lz + head.getStepZ(),
                foot.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
    }
}
