package com.nahuel.hombroafio.entity;

import ar.hombrosafio.compat.P;
import com.nahuel.hombroafio.HombroafioMod;
import com.nahuel.hombroafio.entity.custom.ClockworkGolemEntity;
import com.nahuel.hombroafio.entity.custom.DappledCreeperEntity;
import com.nahuel.hombroafio.entity.custom.DappledSkeletonEntity;
import com.nahuel.hombroafio.entity.custom.DappledSpiderEntity;
import com.nahuel.hombroafio.entity.custom.DappledTreantEntity;
import com.nahuel.hombroafio.entity.custom.DappledZombieEntity;
import com.nahuel.hombroafio.entity.custom.SulfurCreeperEntity;
import com.nahuel.hombroafio.entity.custom.SulfurGolemEntity;
import com.nahuel.hombroafio.entity.custom.SulfurSkeletonEntity;
import com.nahuel.hombroafio.entity.custom.SulfurSpiderEntity;
import com.nahuel.hombroafio.entity.custom.SulfurZombieEntity;
import com.nahuel.hombroafio.entity.custom.VoidStalkerEntity;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.level.biome.Biomes;

public class ModEntities {
   public static final ResourceKey<EntityType<?>> VOID_STALKER_KEY = ResourceKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombroafio", "void_stalker")
   );
   public static final EntityType<VoidStalkerEntity> VOID_STALKER = (EntityType<VoidStalkerEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE, VOID_STALKER_KEY, P.build(Builder.of(VoidStalkerEntity::new, MobCategory.MONSTER).sized(0.9F, 2.8F), VOID_STALKER_KEY)
   );
   public static final ResourceKey<EntityType<?>> SULFUR_CREEPER_KEY = ResourceKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombroafio", "sulfur_creeper")
   );
   public static final EntityType<SulfurCreeperEntity> SULFUR_CREEPER = (EntityType<SulfurCreeperEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE, SULFUR_CREEPER_KEY, P.build(Builder.of(SulfurCreeperEntity::new, MobCategory.MONSTER).sized(0.7F, 1.8F), SULFUR_CREEPER_KEY)
   );
   public static final ResourceKey<EntityType<?>> CLOCKWORK_GOLEM_KEY = ResourceKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombroafio", "clockwork_golem")
   );
   public static final EntityType<ClockworkGolemEntity> CLOCKWORK_GOLEM = (EntityType<ClockworkGolemEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      CLOCKWORK_GOLEM_KEY,
      P.build(Builder.of(ClockworkGolemEntity::new, MobCategory.MONSTER).sized(1.6F, 3.1F), CLOCKWORK_GOLEM_KEY)
   );
   public static final ResourceKey<EntityType<?>> SULFUR_ZOMBIE_KEY = ResourceKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombroafio", "sulfur_zombie")
   );
   public static final EntityType<SulfurZombieEntity> SULFUR_ZOMBIE = (EntityType<SulfurZombieEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE, SULFUR_ZOMBIE_KEY, P.build(Builder.of(SulfurZombieEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F), SULFUR_ZOMBIE_KEY)
   );
   public static final ResourceKey<EntityType<?>> SULFUR_SKELETON_KEY = ResourceKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombroafio", "sulfur_skeleton")
   );
   public static final EntityType<SulfurSkeletonEntity> SULFUR_SKELETON = (EntityType<SulfurSkeletonEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      SULFUR_SKELETON_KEY,
      P.build(Builder.of(SulfurSkeletonEntity::new, MobCategory.MONSTER).sized(0.6F, 1.99F), SULFUR_SKELETON_KEY)
   );
   public static final ResourceKey<EntityType<?>> SULFUR_SPIDER_KEY = ResourceKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombroafio", "sulfur_spider")
   );
   public static final EntityType<SulfurSpiderEntity> SULFUR_SPIDER = (EntityType<SulfurSpiderEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE, SULFUR_SPIDER_KEY, P.build(Builder.of(SulfurSpiderEntity::new, MobCategory.MONSTER).sized(1.4F, 0.9F), SULFUR_SPIDER_KEY)
   );
   public static final ResourceKey<EntityType<?>> SULFUR_GOLEM_KEY = ResourceKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombroafio", "sulfur_golem")
   );
   public static final EntityType<SulfurGolemEntity> SULFUR_GOLEM = (EntityType<SulfurGolemEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE, SULFUR_GOLEM_KEY, P.build(Builder.of(SulfurGolemEntity::new, MobCategory.MONSTER).sized(1.4F, 2.7F), SULFUR_GOLEM_KEY)
   );
   public static final ResourceKey<EntityType<?>> DAPPLED_CREEPER_KEY = ResourceKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombroafio", "dappled_creeper")
   );
   public static final EntityType<DappledCreeperEntity> DAPPLED_CREEPER = (EntityType<DappledCreeperEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      DAPPLED_CREEPER_KEY,
      P.build(Builder.of(DappledCreeperEntity::new, MobCategory.MONSTER).sized(0.7F, 1.8F), DAPPLED_CREEPER_KEY)
   );
   public static final ResourceKey<EntityType<?>> DAPPLED_ZOMBIE_KEY = ResourceKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombroafio", "dappled_zombie")
   );
   public static final EntityType<DappledZombieEntity> DAPPLED_ZOMBIE = (EntityType<DappledZombieEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE, DAPPLED_ZOMBIE_KEY, P.build(Builder.of(DappledZombieEntity::new, MobCategory.MONSTER).sized(0.6F, 1.95F), DAPPLED_ZOMBIE_KEY)
   );
   public static final ResourceKey<EntityType<?>> DAPPLED_SKELETON_KEY = ResourceKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombroafio", "dappled_skeleton")
   );
   public static final EntityType<DappledSkeletonEntity> DAPPLED_SKELETON = (EntityType<DappledSkeletonEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE,
      DAPPLED_SKELETON_KEY,
      P.build(Builder.of(DappledSkeletonEntity::new, MobCategory.MONSTER).sized(0.6F, 1.99F), DAPPLED_SKELETON_KEY)
   );
   public static final ResourceKey<EntityType<?>> DAPPLED_SPIDER_KEY = ResourceKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombroafio", "dappled_spider")
   );
   public static final EntityType<DappledSpiderEntity> DAPPLED_SPIDER = (EntityType<DappledSpiderEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE, DAPPLED_SPIDER_KEY, P.build(Builder.of(DappledSpiderEntity::new, MobCategory.MONSTER).sized(1.4F, 0.9F), DAPPLED_SPIDER_KEY)
   );
   public static final ResourceKey<EntityType<?>> DAPPLED_TREANT_KEY = ResourceKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("hombroafio", "dappled_treant")
   );
   public static final EntityType<DappledTreantEntity> DAPPLED_TREANT = (EntityType<DappledTreantEntity>)Registry.register(
      BuiltInRegistries.ENTITY_TYPE, DAPPLED_TREANT_KEY, P.build(Builder.of(DappledTreantEntity::new, MobCategory.MONSTER).sized(1.6F, 3.2F), DAPPLED_TREANT_KEY)
   );

   public static void registerModEntities() {
      HombroafioMod.LOGGER.info("Registrando entidades de Micosafío...");
      FabricDefaultAttributeRegistry.register(VOID_STALKER, VoidStalkerEntity.setAttributes());
      FabricDefaultAttributeRegistry.register(SULFUR_CREEPER, SulfurCreeperEntity.setAttributes());
      FabricDefaultAttributeRegistry.register(CLOCKWORK_GOLEM, ClockworkGolemEntity.setAttributes());
      FabricDefaultAttributeRegistry.register(SULFUR_ZOMBIE, SulfurZombieEntity.setAttributes());
      FabricDefaultAttributeRegistry.register(SULFUR_SKELETON, SulfurSkeletonEntity.setAttributes());
      FabricDefaultAttributeRegistry.register(SULFUR_SPIDER, SulfurSpiderEntity.setAttributes());
      FabricDefaultAttributeRegistry.register(SULFUR_GOLEM, SulfurGolemEntity.setAttributes());
      FabricDefaultAttributeRegistry.register(DAPPLED_CREEPER, DappledCreeperEntity.createAttributes());
      FabricDefaultAttributeRegistry.register(DAPPLED_ZOMBIE, DappledZombieEntity.createAttributes());
      FabricDefaultAttributeRegistry.register(DAPPLED_SKELETON, DappledSkeletonEntity.createAttributes());
      FabricDefaultAttributeRegistry.register(DAPPLED_SPIDER, DappledSpiderEntity.createAttributes());
      FabricDefaultAttributeRegistry.register(DAPPLED_TREANT, DappledTreantEntity.createAttributes());
      registerSpawns();
   }

   private static void registerSpawns() {
      Predicate<BiomeSelectionContext> dappledBiomeSelector = BiomeSelectors.includeByKey(net.minecraft.world.level.biome.Biomes.BIRCH_FOREST, net.minecraft.world.level.biome.Biomes.OLD_GROWTH_BIRCH_FOREST);
      BiomeModifications.addSpawn(dappledBiomeSelector, MobCategory.MONSTER, DAPPLED_TREANT, 10, 1, 2);
      BiomeModifications.addSpawn(dappledBiomeSelector, MobCategory.MONSTER, DAPPLED_CREEPER, 50, 1, 2);
      BiomeModifications.addSpawn(dappledBiomeSelector, MobCategory.MONSTER, DAPPLED_ZOMBIE, 60, 2, 4);
      BiomeModifications.addSpawn(dappledBiomeSelector, MobCategory.MONSTER, DAPPLED_SKELETON, 50, 1, 3);
      BiomeModifications.addSpawn(dappledBiomeSelector, MobCategory.MONSTER, DAPPLED_SPIDER, 50, 1, 3);
   }
}
