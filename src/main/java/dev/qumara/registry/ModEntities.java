package dev.qumara.registry;

import dev.qumara.QumaraMod;
import dev.qumara.cinematic.QumaraCameraEntity;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.ofidia.OfidiaCameraEntity;
import dev.qumara.ofidia.OfidiaEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType.Builder;

public final class ModEntities {
   public static final EntityType<QumaraEntity> QUMARA = (EntityType<QumaraEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      QumaraMod.id("qumara"),
      Builder.of(QumaraEntity::new, MobCategory.MONSTER)
         .sized(31.6875F, 73.125F)
         .clientTrackingRange(48)
         .updateInterval(1)
         .fireImmune()
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, QumaraMod.id("qumara")))
   );
   public static final EntityType<OfidiaEntity> OFIDIA = (EntityType<OfidiaEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      QumaraMod.id("ofidia"),
      Builder.of(OfidiaEntity::new, MobCategory.MONSTER)
         .sized(34.0F, 30.0F)
         .clientTrackingRange(160)
         .updateInterval(1)
         .fireImmune()
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, QumaraMod.id("ofidia")))
   );
   public static final EntityType<OfidiaCameraEntity> OFIDIA_CAMERA = (EntityType<OfidiaCameraEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      QumaraMod.id("ofidia_camera"),
      Builder.of(OfidiaCameraEntity::new, MobCategory.MISC)
         .sized(0.2F, 0.2F)
         .clientTrackingRange(256)
         .updateInterval(1)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, QumaraMod.id("ofidia_camera")))
   );
   public static final EntityType<QumaraCameraEntity> QUMARA_CAMERA = (EntityType<QumaraCameraEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      QumaraMod.id("qumara_camera"),
      Builder.of(QumaraCameraEntity::new, MobCategory.MISC)
         .sized(0.2F, 0.2F)
         .clientTrackingRange(256)
         .updateInterval(1)
         .build(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, QumaraMod.id("qumara_camera")))
   );

   public static void init() {
      FabricDefaultAttributeRegistry.register(QUMARA, QumaraEntity.createAttributes());
      FabricDefaultAttributeRegistry.register(OFIDIA, OfidiaEntity.createAttributes());
   }

   private ModEntities() {
   }
}
