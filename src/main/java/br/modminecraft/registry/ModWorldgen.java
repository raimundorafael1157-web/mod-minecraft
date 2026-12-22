package br.modminecraft.registry;

import br.modminecraft.ModMinecraft;
import br.modminecraft.world.BuildingPiece;
import br.modminecraft.world.GroundPiece;
import br.modminecraft.world.LandmarkPlacement;
import br.modminecraft.world.SiteStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Peças do gerador da Terra. */
public final class ModWorldgen {
    private static final DeferredRegister<StructureType<?>> STRUCTURES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, ModMinecraft.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, ModMinecraft.MOD_ID);
    private static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, ModMinecraft.MOD_ID);

    public static final RegistryObject<StructureType<SiteStructure>> SITE = STRUCTURES.register("site", () -> () -> SiteStructure.CODEC);
    public static final RegistryObject<StructurePieceType> GROUND_PIECE = PIECES.register("ground", () -> GroundPiece::new);
    public static final RegistryObject<StructurePieceType> BUILDING_PIECE = PIECES.register("building", () -> BuildingPiece::new);
    public static final RegistryObject<StructurePlacementType<LandmarkPlacement>> LANDMARK =
            PLACEMENTS.register("landmark", () -> () -> LandmarkPlacement.CODEC);

    private ModWorldgen() {}

    public static void register(IEventBus modBus) {
        STRUCTURES.register(modBus);
        PIECES.register(modBus);
        PLACEMENTS.register(modBus);
    }
}
