package ar.hombrosafio.gleba;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.gleba.GlebaCombat.Profile;
import ar.hombrosafio.space.GlebaContent;
import ar.hombrosafio.space.RedPlanetWorld;
import ar.hombrosafio.space.Spaceflight;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;

public final class GlebaMobs {
   public static final double NAUTILUS_FLIGHT_SPEED = 0.48;
   public static final double NAUTILUS_SCALE = 0.52;
   public static final double NAUTILUS_LARGE_SCALE = 0.82;
   public static final double CREEPER_SCALE = 0.92;
   public static final double CREEPER_SPEED = 0.34;
   public static EntityType<BloodNautilus> NAUTILUS;
   public static EntityType<YellowCreeper> CREEPER;
   public static EntityType<GlebaHeadcrab> HEADCRAB;
   public static EntityType<GlebaHeadcrab> RED_BRAIN;
   public static EntityType<GlebaParasite> WORM;
   public static EntityType<GlebaParasite> FLYING_PARASITE;
   public static EntityType<GlebaParasite> TICK;
   public static EntityType<GlebaParasite> WATER_PARASITE;

   public static void register() {
      GlebaSounds.register();
      PayloadTypeRegistry.playS2C().register(FluidHallucinationPayload.TYPE, FluidHallucinationPayload.CODEC);
      ResourceKey<EntityType<?>> n = ResourceKey.create(Registries.ENTITY_TYPE, Spaceflight.id("blood_nautilus"));
      NAUTILUS = (EntityType<BloodNautilus>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         n,
         P.build(Builder.of(BloodNautilus::new, MobCategory.MONSTER).sized(1.7F, 1.6F).clientTrackingRange(10).updateInterval(2), n)
      );
      FabricDefaultAttributeRegistry.register(
         NAUTILUS,
         Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, Profile.NAUTILUS.health)
            .add(Attributes.ATTACK_DAMAGE, Profile.NAUTILUS.rawDamage())
            .add(Attributes.MOVEMENT_SPEED, 0.25)
            .add(Attributes.FLYING_SPEED, 0.48)
            .add(Attributes.SCALE, 0.52)
            .add(Attributes.FOLLOW_RANGE, 36.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
      );
      ResourceKey<EntityType<?>> c = ResourceKey.create(Registries.ENTITY_TYPE, Spaceflight.id("yellow_creeper"));
      CREEPER = (EntityType<YellowCreeper>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE, c, P.build(Builder.of(YellowCreeper::new, MobCategory.MONSTER).sized(0.6F, 1.7F).clientTrackingRange(10), c)
      );
      FabricDefaultAttributeRegistry.register(
         CREEPER,
         Creeper.createAttributes().add(Attributes.MAX_HEALTH, Profile.FLUID_CREEPER.health).add(Attributes.SCALE, 0.92).add(Attributes.MOVEMENT_SPEED, 0.34)
      );
      ResourceKey<EntityType<?>> h = ResourceKey.create(Registries.ENTITY_TYPE, Spaceflight.id("gleba_headcrab"));
      HEADCRAB = (EntityType<GlebaHeadcrab>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         h,
         P.build(Builder.of(GlebaHeadcrab::new, MobCategory.MONSTER).sized(1.15F, 1.05F).clientTrackingRange(10).updateInterval(2), h)
      );
      FabricDefaultAttributeRegistry.register(
         HEADCRAB,
         Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, Profile.YELLOW_BRAIN.health)
            .add(Attributes.ATTACK_DAMAGE, Profile.YELLOW_BRAIN.rawDamage())
            .add(Attributes.MOVEMENT_SPEED, 0.38)
            .add(Attributes.FOLLOW_RANGE, 24.0)
      );
      ResourceKey<EntityType<?>> red = ResourceKey.create(Registries.ENTITY_TYPE, Spaceflight.id("gleba_red_brain"));
      RED_BRAIN = (EntityType<GlebaHeadcrab>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         red,
         P.build(Builder.of(GlebaHeadcrab::new, MobCategory.MONSTER).sized(1.15F, 1.05F).clientTrackingRange(10).updateInterval(2), red)
      );
      FabricDefaultAttributeRegistry.register(
         RED_BRAIN,
         Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, Profile.RED_BRAIN.health)
            .add(Attributes.ATTACK_DAMAGE, Profile.RED_BRAIN.rawDamage())
            .add(Attributes.MOVEMENT_SPEED, 0.38)
            .add(Attributes.FOLLOW_RANGE, 24.0)
      );
      WORM = parasite("gleba_flesh_worm", 1.3F, 0.35F, Profile.WORM, 0.38);
      FLYING_PARASITE = parasite("gleba_flying_parasite", 0.65F, 0.5F, Profile.FLYER, 0.3);
      TICK = parasite("gleba_brain_tick", 0.5F, 0.35F, Profile.TICK, 0.4);
      WATER_PARASITE = parasite("gleba_water_parasite", 1.2F, 1.2F, Profile.OCTOPUS, 0.25);
      egg("blood_nautilus", NAUTILUS);
      egg("yellow_creeper", CREEPER);
      egg("gleba_headcrab", HEADCRAB);
      egg("gleba_red_brain", RED_BRAIN);
      spawns(NAUTILUS, 8);
      spawns(CREEPER, 5);
      spawns(HEADCRAB, 4);
      spawns(RED_BRAIN, 1);
      spawns(WORM, 2);
      spawns(TICK, 2);
      SpawnPlacements.register(
         WATER_PARASITE,
         SpawnPlacementTypes.IN_WATER,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (t, l, r, p, random) -> l instanceof ServerLevel level && random.nextInt(8) == 0 && waterSpawnAllowed(level, p)
      );
      BiomeModifications.addSpawn(
         BiomeSelectors.includeByKey(new ResourceKey[]{ResourceKey.create(Registries.BIOME, Spaceflight.id("red_planet"))}),
         MobCategory.MONSTER,
         WATER_PARASITE,
         1,
         1,
         1
      );
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, level) -> {
         if (entity instanceof Mob mob) {
            GlebaCombat.upgradeLegacy(mob);
         }
      });
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(connection, server) -> {
         for (GlebaHeadcrab crab : connection.player.level().getEntitiesOfClass(GlebaHeadcrab.class, connection.player.getBoundingBox().inflate(4.0))) {
            if (connection.player.getUUID().equals(crab.hostUuid())) {
               crab.waitForHost();
            }
         }
      });
   }

   public static boolean waterSpawnAllowed(ServerLevel level, BlockPos pos) {
      FluidState fluid = level.getFluidState(pos);
      return RedPlanetWorld.is(level)
         && (fluid.is(GlebaContent.WATER) || fluid.is(GlebaContent.FLOWING_WATER))
         && level.getFluidState(pos.above()).is(FluidTags.WATER)
         && !GlebaResources.protectedByTorch(level, pos);
   }

   private static <T extends Mob> void spawns(EntityType<T> type, int weight) {
      SpawnPlacements.register(
         type,
         type == NAUTILUS ? SpawnPlacementTypes.NO_RESTRICTIONS : SpawnPlacementTypes.ON_GROUND,
         Types.MOTION_BLOCKING_NO_LEAVES,
         (t, l, reason, p, random) -> l instanceof ServerLevel level
            && RedPlanetWorld.is(level)
            && p.getY() > 42
            && random.nextInt(7) == 0
            && !GlebaResources.protectedByTorch(level, p)
            && (
               type == NAUTILUS && l.getFluidState(p.below()).is(GlebaContent.WATER)
                  || l.getBlockState(p.below()).is(GlebaContent.CHALK)
                  || l.getBlockState(p.below()).is(GlebaContent.SKIN_PATCH)
                  || l.getBlockState(p.below()).is(GlebaContent.STONE)
            )
      );
      BiomeModifications.addSpawn(
         BiomeSelectors.includeByKey(new ResourceKey[]{ResourceKey.create(Registries.BIOME, Spaceflight.id("red_planet"))}),
         MobCategory.MONSTER,
         type,
         weight,
         1,
         1
      );
   }

   private static EntityType<GlebaParasite> parasite(String name, float w, float h, Profile stats, double speed) {
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Spaceflight.id(name));
      EntityType<GlebaParasite> type = (EntityType<GlebaParasite>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         key,
         P.build(Builder.of(GlebaParasite::new, MobCategory.MONSTER).sized(w, h).clientTrackingRange(8).updateInterval(2), key)
      );
      FabricDefaultAttributeRegistry.register(
         type,
         Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, stats.health)
            .add(Attributes.ATTACK_DAMAGE, stats.rawDamage())
            .add(Attributes.MOVEMENT_SPEED, speed)
            .add(Attributes.FOLLOW_RANGE, 24.0)
      );
      egg(name, type);
      return type;
   }

   private static void egg(String name, EntityType<?> type) {
      ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Spaceflight.id(name + "_spawn_egg"));
      SpawnEggItem egg = (SpawnEggItem)Registry.register(BuiltInRegistries.ITEM, key, new SpawnEggItem((EntityType<? extends net.minecraft.world.entity.Mob>)type, 0xFFFFFF, 0xFFFFFF, new Properties()));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register((ModifyEntries)out -> out.accept(egg));
   }

   private GlebaMobs() {
   }
}
