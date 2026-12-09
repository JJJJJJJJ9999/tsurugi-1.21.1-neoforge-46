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
public class RokuharaPiece extends StructurePiece {
    private final int ox;
    private final int oz;
    private final int ground;

    public RokuharaPiece(int ox, int oz, int ground) {
        super(ModStructures.PIECE.get(), 0, new BoundingBox(ox, ground - 48, oz,
                ox + RokuharaGen.SIZE - 1, ground + 30, oz + RokuharaGen.SIZE - 1));
        this.ox = ox;
        this.oz = oz;
        this.ground = ground;
    }

    public RokuharaPiece(CompoundTag tag) {
        super(ModStructures.PIECE.get(), tag);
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
        RokuharaGen.generate(level, ox, oz, ground, chunkPos);
    }
}
