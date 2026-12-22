package br.modminecraft.world;

import br.modminecraft.registry.ModWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/** Uma peça .nbt colocada em uma posição; a rotação é em torno do centro da peça. */
public final class BuildingPiece extends TemplateStructurePiece {
    BuildingPiece(StructureTemplateManager templates, ResourceLocation template, BlockPos corner, Rotation rotation) {
        super(ModWorldgen.BUILDING_PIECE.get(), 0, templates, template, template.toString(),
                settings(templates, template, rotation), corner);
    }

    public BuildingPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModWorldgen.BUILDING_PIECE.get(), tag, context.structureTemplateManager(),
                template -> settings(context.structureTemplateManager(), template, Rotation.valueOf(tag.getString("rotation"))));
    }

    private static StructurePlaceSettings settings(StructureTemplateManager templates, ResourceLocation template, Rotation rotation) {
        Vec3i size = templates.getOrCreate(template).getSize();
        return new StructurePlaceSettings().setRotation(rotation).setRotationPivot(new BlockPos(size.getX() / 2, 0, size.getZ() / 2));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("rotation", placeSettings.getRotation().name());
    }

    @Override
    protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level, RandomSource random, BoundingBox box) {}
}
