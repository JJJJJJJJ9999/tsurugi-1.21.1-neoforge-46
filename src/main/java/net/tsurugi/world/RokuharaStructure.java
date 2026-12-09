package net.tsurugi.world;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.tsurugi.ModStructures;

/** tsurugi:rokuhara_base. The start chunk is the middle of the base; flat dry ground only. */
public class RokuharaStructure extends Structure {
    public static final MapCodec<RokuharaStructure> CODEC = simpleCodec(RokuharaStructure::new);

    public RokuharaStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int ox = cp.getMinBlockX() - RokuharaGen.SIZE / 2;
        int oz = cp.getMinBlockZ() - RokuharaGen.SIZE / 2;
        int[][] pts = {{80, 80}, {4, 4}, {155, 4}, {4, 155}, {155, 155}, {80, 4}, {80, 155}, {4, 80}, {155, 80}};
        int lo = Integer.MAX_VALUE;
        int hi = Integer.MIN_VALUE;
        int centre = 0;
        for (int[] pt : pts) {
            int h = ctx.chunkGenerator().getBaseHeight(ox + pt[0], oz + pt[1], Heightmap.Types.WORLD_SURFACE_WG,
                    ctx.heightAccessor(), ctx.randomState());
            // only the middle has to be dry; edges in water or on slopes are filled in when the base is built
            if (pt[0] == 80 && pt[1] == 80) {
                if (h <= ctx.chunkGenerator().getSeaLevel()) return Optional.empty();
                centre = h;
            }
            lo = Math.min(lo, h);
            hi = Math.max(hi, h);
        }
        if (hi - lo > 24) return Optional.empty();
        final int ground = centre - 1;
        return Optional.of(new GenerationStub(new BlockPos(ox + 80, ground, oz + 80),
                builder -> builder.addPiece(new RokuharaPiece(ox, oz, ground))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.BASE_TYPE.get();
    }
}
