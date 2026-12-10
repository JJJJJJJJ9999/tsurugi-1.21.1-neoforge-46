package net.tsurugi.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.tsurugi.ModStructures;

/** The whole base as one piece: it builds the part inside each chunk it is asked to decorate. */
public class GhqPiece extends StructurePiece {
    private final int ox;
    private final int oz;
    private final int ground;

    public GhqPiece(int ox, int oz, int ground) {
        super(ModStructures.GHQ_PIECE.get(), 0, new BoundingBox(ox, ground - 48, oz,
                ox + GhqGen.SIZE - 1, ground + 30, oz + GhqGen.SIZE - 1));
        this.ox = ox;
        this.oz = oz;
        this.ground = ground;
    }

    public GhqPiece(CompoundTag tag) {
        super(ModStructures.GHQ_PIECE.get(), tag);
        this.ox = tag.getInt("Ox");
        this.oz = tag.getInt("Oz");
        this.ground = tag.getInt("Ground");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("Ox", ox);
        tag.putInt("Oz", oz);
        tag.putInt("Ground", ground);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager sm, ChunkGenerator gen, RandomSource random,
                            BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        GhqGen.generate(level, ox, oz, ground, chunkPos);
    }
}
