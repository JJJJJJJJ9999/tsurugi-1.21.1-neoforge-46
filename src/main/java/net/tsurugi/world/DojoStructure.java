package net.tsurugi.world;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.tsurugi.ModStructures;

/**
 * tsurugi:masamune_dojo: a 200 x 200 compound on dry, reasonably level land. It is centred on its start chunk, so the
 * whole of it stays within the 8 chunks of the start that structure references reach.
 */
public class DojoStructure extends Structure {
    public static final MapCodec<DojoStructure> CODEC = simpleCodec(DojoStructure::new);

    public DojoStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int ox = cp.getMinBlockX() + 8 - 100;
        int oz = cp.getMinBlockZ() + 8 - 100;
        int lo = Integer.MAX_VALUE;
        int hi = Integer.MIN_VALUE;
        int sum = 0;
        int sea = ctx.chunkGenerator().getSeaLevel();
        for (int sx = 0; sx < 3; sx++) {
            for (int sz = 0; sz < 3; sz++) {
                int h = ctx.chunkGenerator().getBaseHeight(ox + 10 + sx * 90, oz + 10 + sz * 90, Heightmap.Types.WORLD_SURFACE_WG,
                        ctx.heightAccessor(), ctx.randomState());
                if (h <= sea) return Optional.empty(); // no water
                lo = Math.min(lo, h);
                hi = Math.max(hi, h);
                sum += h;
            }
        }
        if (hi - lo > 16) return Optional.empty();
        final int ground = sum / 9 - 1;
        return Optional.of(new GenerationStub(new BlockPos(ox + 100, ground, oz + 100),
                builder -> builder.addPiece(new DojoPiece(ox, oz, ground))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.DOJO_TYPE.get();
    }
}
