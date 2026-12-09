package net.tsurugi.world;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.tsurugi.ModStructures;

/** tsurugi:shinkai_workshop: a small cottage on fairly flat dry ground, in forests, inside its start chunk. */
public class WorkshopStructure extends Structure {
    public static final MapCodec<WorkshopStructure> CODEC = simpleCodec(WorkshopStructure::new);

    public WorkshopStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int ox = cp.getMinBlockX() + 1;
        int oz = cp.getMinBlockZ() + 1;
        int lo = Integer.MAX_VALUE;
        int hi = Integer.MIN_VALUE;
        int centre = 0;
        for (int[] pt : new int[][] {{6, 6}, {0, 0}, {12, 0}, {0, 12}, {12, 12}}) {
            int h = ctx.chunkGenerator().getBaseHeight(ox + pt[0], oz + pt[1], Heightmap.Types.WORLD_SURFACE_WG,
                    ctx.heightAccessor(), ctx.randomState());
            if (pt[0] == 6) {
                if (h <= ctx.chunkGenerator().getSeaLevel()) return Optional.empty();
                centre = h;
            }
            lo = Math.min(lo, h);
            hi = Math.max(hi, h);
        }
        if (hi - lo > 6) return Optional.empty();
        final int ground = centre - 1;
        return Optional.of(new GenerationStub(new BlockPos(ox + 6, ground, oz + 6),
                builder -> builder.addPiece(new WorkshopPiece(ox, oz, ground))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.WORKSHOP_TYPE.get();
    }
}
