package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.AbstractArrow;
import ar.hombrosafio.jurasico.DinosaurDimensions.Profile;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class JurassicEntities {
   public static final Map<String, EntityType<JurassicDinosaur>> DINOSAURS = new LinkedHashMap();
   public static EntityType<CarnivorousQueen> QUEEN;
   public static EntityType<JurassicRoot> ROOT;
   public static EntityType<QueenRegenerator> QUEEN_BULB;
   public static EntityType<QueenRegenerator> QUEEN_HEALER;
   public static EntityType<QueenHazard> QUEEN_HAZARD;
   public static EntityType<JurassicProjectile> GLOB;
   public static EntityType<JurassicProjectile> DART;

   public static void register() {
      JurassicCreepers.register();
      String[] ids = new String[]{"veloxar", "rexodon", "toxilofo", "espinotor", "titanodon", "ancient_mosquito", "plant_minion"};
      double[] hp = new double[]{28.0, 150.0, 38.0, 65.0, 180.0, 12.0, 20.0};
      double[] speed = new double[]{0.33, 0.23, 0.28, 0.2, 0.13, 0.3, 0.27};
      double[] attack = new double[]{22.0, 30.0, 22.0, 24.0, 39.0, 3.0, JurassicDinosaur.MINION_DAMAGE};

      for (int i = 0; i < ids.length; i++) {
         String id = ids[i];
         Profile profile = DinosaurDimensions.profile(id);
         ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, JurassicContent.id(id));
         EntityType<JurassicDinosaur> type = (EntityType<JurassicDinosaur>)Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            key,
            P.build(Builder.of(JurassicDinosaur::new, id.equals("titanodon") ? MobCategory.CREATURE : MobCategory.MONSTER)
               .sized(profile == null ? 1.0F : profile.width(), profile == null ? 1.5F : profile.height())
               .clientTrackingRange(12)
               , key)
         );
         DINOSAURS.put(id, type);
         if (!id.equals("plant_minion")) {
            SpawnPlacements.register(
               type,
               SpawnPlacementTypes.ON_GROUND,
               Types.MOTION_BLOCKING_NO_LEAVES,
               (t, l, reason, p, random) -> p.getY() < 180
                  && (
                     l.getBlockState(p.below()).is(JurassicContent.block("jurassic_grass_block"))
                        || l.getBlockState(p.below()).is(JurassicContent.block("ancestral_soil"))
                  )
            );
         }

         FabricDefaultAttributeRegistry.register(
            type,
            Mob.createMobAttributes()
               .add(Attributes.MAX_HEALTH, hp[i])
               .add(Attributes.MOVEMENT_SPEED, speed[i])
               .add(Attributes.ATTACK_DAMAGE, attack[i])
               .add(Attributes.FOLLOW_RANGE, 32.0)
               .add(Attributes.ARMOR, i == 3 ? 8.0 : 2.0)
               .add(Attributes.FLYING_SPEED, 0.45)
         );
         if (!id.equals("plant_minion")) {
            ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, JurassicContent.id(id + "_spawn_egg"));
            JurassicContent.ITEMS
               .put(id + "_spawn_egg", (Item)Registry.register(BuiltInRegistries.ITEM, ik, new SpawnEggItem(type, 0xFFFFFF, 0xFFFFFF, new Properties())));
         }
      }

      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, JurassicContent.id("carnivorous_queen"));
      QUEEN = (EntityType<CarnivorousQueen>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         key,
         P.build(Builder.of(CarnivorousQueen::new, MobCategory.MONSTER).sized(42.0F, 39.2F).clientTrackingRange(16).fireImmune(), key)
      );
      FabricDefaultAttributeRegistry.register(
         QUEEN,
         Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 30000.0)
            .add(Attributes.MOVEMENT_SPEED, 0.0)
            .add(Attributes.ATTACK_DAMAGE, 14.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
            .add(Attributes.ARMOR, 8.0)
      );
      QUEEN_BULB = regenerator("queen_bulb", 2.2F, 2.8F, 100.0, 0.0);
      QUEEN_HEALER = regenerator("queen_healer", 0.8F, 1.4F, 30.0, 0.3);
      ResourceKey<EntityType<?>> rk = ResourceKey.create(Registries.ENTITY_TYPE, JurassicContent.id("boss_root"));
      ROOT = (EntityType<JurassicRoot>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE, rk, P.build(Builder.of(JurassicRoot::new, MobCategory.MISC).sized(1.6F, 3.0F).clientTrackingRange(12), rk)
      );
      ResourceKey<EntityType<?>> hk = ResourceKey.create(Registries.ENTITY_TYPE, JurassicContent.id("queen_hazard"));
      QUEEN_HAZARD = (EntityType<QueenHazard>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         hk,
         P.build(Builder.of(QueenHazard::new, MobCategory.MISC).sized(0.1F, 0.1F).clientTrackingRange(10).updateInterval(1), hk)
      );
      GLOB = projectile("venom_glob");
      DART = projectile("spike_dart");

      for (String name : List.of("venom_glob", "spike_dart")) {
         ResourceKey<Item> ik = ResourceKey.create(Registries.ITEM, JurassicContent.id(name));
         JurassicContent.ITEMS.put(name, (Item)Registry.register(BuiltInRegistries.ITEM, ik, new Item(new Properties())));
      }

      ResourceKey<Item> ak = ResourceKey.create(Registries.ITEM, JurassicContent.id("venom_arrow"));
      JurassicContent.ITEMS.put("venom_arrow", (Item)Registry.register(BuiltInRegistries.ITEM, ak, new ArrowItem(new Properties()) {
         public AbstractArrow createArrow(Level l, ItemStack s, LivingEntity owner, ItemStack weapon) {
            Arrow a = new Arrow(l, owner, s.copyWithCount(1), weapon);
            a.addEffect(new MobEffectInstance(JurassicContent.POISON, 120));
            return a;
         }

         public Projectile asProjectile(Level l, Position p, ItemStack s, Direction d) {
            Arrow a = new Arrow(l, p.x(), p.y(), p.z(), s.copyWithCount(1), null);
            a.addEffect(new MobEffectInstance(JurassicContent.POISON, 120));
            a.pickup = Pickup.ALLOWED;
            return a;
         }
      }));
   }

   private static EntityType<QueenRegenerator> regenerator(String id, float width, float height, double health, double speed) {
      ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, JurassicContent.id(id));
      EntityType<QueenRegenerator> type = (EntityType<QueenRegenerator>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE, key, P.build(Builder.of(QueenRegenerator::new, MobCategory.MONSTER).sized(width, height).clientTrackingRange(12), key)
      );
      FabricDefaultAttributeRegistry.register(
         type,
         Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, health)
            .add(Attributes.MOVEMENT_SPEED, speed)
            .add(Attributes.ARMOR, 2.0)
            .add(Attributes.KNOCKBACK_RESISTANCE, speed == 0.0 ? 1.0 : 0.0)
      );
      return type;
   }

   private static EntityType<JurassicProjectile> projectile(String id) {
      ResourceKey<EntityType<?>> k = ResourceKey.create(Registries.ENTITY_TYPE, JurassicContent.id(id));
      return (EntityType<JurassicProjectile>)Registry.register(
         BuiltInRegistries.ENTITY_TYPE,
         k,
         P.build(Builder.of(JurassicProjectile::new, MobCategory.MISC).sized(0.35F, 0.35F).clientTrackingRange(8).updateInterval(2), k)
      );
   }

   public static String name(Entity e) {
      return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
   }
}
