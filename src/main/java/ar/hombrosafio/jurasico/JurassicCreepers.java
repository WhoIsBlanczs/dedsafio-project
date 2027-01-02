package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class JurassicCreepers {
   public static final int SPAWN_ROLL_BOUND = 20;
   public static EntityType<JurassicCreeper> TYPE;
   public static Item SPAWN_EGG;

   public static boolean isFreshSpawn(EntitySpawnReason reason) {
      return reason != EntitySpawnReason.LOAD && reason != EntitySpawnReason.DIMENSION_TRAVEL;
   }

   public static void register() {
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, JurassicContent.id("jurassic_creeper"));
      TYPE = (EntityType<JurassicCreeper>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         key,
         P.build(Builder.of(JurassicCreeper::new, MobCategory.MONSTER).sized(0.6F, 1.7F).eyeHeight(1.45F).clientTrackingRange(10), key)
      );
      FabricDefaultAttributeRegistry.register(TYPE, JurassicCreeper.createAttributes());
      SpawnPlacements.register(TYPE, SpawnPlacementTypes.ON_GROUND, Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);
      ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, JurassicContent.id("jurassic_creeper_spawn_egg"));
      SPAWN_EGG = (Item)Registry.register(BuiltInRegistries.ITEM, eggKey, new SpawnEggItem(TYPE, 0xFFFFFF, 0xFFFFFF, new Properties()));
      JurassicContent.ITEMS.put("jurassic_creeper_spawn_egg", SPAWN_EGG);
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register((ModifyEntries)out -> out.accept(SPAWN_EGG));
      VineTrapManager.register();
   }
}
