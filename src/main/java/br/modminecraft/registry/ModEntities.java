package br.modminecraft.registry;

import br.modminecraft.ModMinecraft;
import br.modminecraft.entity.MasterEntity;
import br.modminecraft.entity.RivalEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ModMinecraft.MOD_ID);

    /** Nunca é salvo no mundo: só existe enquanto o duelo existe. */
    public static final RegistryObject<EntityType<RivalEntity>> RIVAL = ENTITIES.register("training_rival",
            () -> EntityType.Builder.of(RivalEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F).clientTrackingRange(10).updateInterval(1)
                    .noSave().noSummon().fireImmune().build("training_rival"));

    public static final RegistryObject<EntityType<MasterEntity>> IRAM = ENTITIES.register("iram", () -> master("iram"));
    public static final RegistryObject<EntityType<MasterEntity>> SURI = ENTITIES.register("suri", () -> master("suri"));

    private static EntityType<MasterEntity> master(String id) {
        return EntityType.Builder.of(MasterEntity::new, MobCategory.MISC).sized(0.6F, 1.8F).clientTrackingRange(10).build(id);
    }

    private ModEntities() {}

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(RIVAL.get(), RivalEntity.createAttributes().build());
        event.put(IRAM.get(), MasterEntity.createAttributes().build());
        event.put(SURI.get(), MasterEntity.createAttributes().build());
    }
}
