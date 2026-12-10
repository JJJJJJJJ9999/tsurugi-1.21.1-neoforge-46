package net.tsurugi;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.tsurugi.world.DojoPiece;
import net.tsurugi.world.GhqPiece;
import net.tsurugi.world.GhqStructure;
import net.tsurugi.world.DojoStructure;
import net.tsurugi.world.RokuharaPiece;
import net.tsurugi.world.RokuharaStructure;
import net.tsurugi.world.WorkshopPiece;
import net.tsurugi.world.WorkshopStructure;

public final class ModStructures {
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, TsurugiMod.MOD_ID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, TsurugiMod.MOD_ID);

    public static final DeferredHolder<StructureType<?>, StructureType<RokuharaStructure>> BASE_TYPE =
            TYPES.register("rokuhara_base", () -> () -> RokuharaStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE =
            PIECES.register("rokuhara_piece", () -> (StructurePieceType) (ctx, tag) -> new RokuharaPiece(tag));


    public static final DeferredHolder<StructureType<?>, StructureType<WorkshopStructure>> WORKSHOP_TYPE =
            TYPES.register("shinkai_workshop", () -> () -> WorkshopStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> WORKSHOP_PIECE =
            PIECES.register("workshop_piece", () -> (StructurePieceType) (ctx, tag) -> new WorkshopPiece(tag));

    public static final DeferredHolder<StructureType<?>, StructureType<DojoStructure>> DOJO_TYPE =
            TYPES.register("masamune_dojo", () -> () -> DojoStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> DOJO_PIECE =
            PIECES.register("dojo_piece", () -> (StructurePieceType) (ctx, tag) -> new DojoPiece(tag));

    public static final DeferredHolder<StructureType<?>, StructureType<GhqStructure>> GHQ_TYPE =
            TYPES.register("ghq_base", () -> () -> GhqStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> GHQ_PIECE =
            PIECES.register("ghq_piece", () -> (StructurePieceType) (ctx, tag) -> new GhqPiece(tag));

    private ModStructures() {}
}
