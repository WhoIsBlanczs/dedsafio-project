package ar.hombrosafio.space;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.animal.WaterAnimal;
import ar.hombrosafio.compat.EntitySpawnReason;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ThalassaAnimals {
   public static final Map<ThalassaAnimals.Kind, EntityType<ThalassaAnimals.SeaBeast>> TYPES = new EnumMap(ThalassaAnimals.Kind.class);
   public static final int PER_PLAYER = 10;
   public static final int PLANET_CAP = 120;
   public static final int SPAWN_EVERY = 80;

   public static void register() {
      for (ThalassaAnimals.Kind kind : ThalassaAnimals.Kind.values()) {
         ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Spaceflight.id(kind.id));
         MobCategory category = kind == ThalassaAnimals.Kind.LANTERNFISH ? MobCategory.WATER_AMBIENT : MobCategory.WATER_CREATURE;
         EntityType<ThalassaAnimals.SeaBeast> type = (EntityType<ThalassaAnimals.SeaBeast>)Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            key,
            P.build(Builder.of(ThalassaAnimals.SeaBeast::new, category)
               .sized(kind.width, kind.height)
               .clientTrackingRange(kind == ThalassaAnimals.Kind.WHALE ? 10 : 6)
               .updateInterval(2)
               , key)
         );
         FabricDefaultAttributeRegistry.register(
            type, Mob.createMobAttributes().add(Attributes.MAX_HEALTH, kind.health).add(Attributes.MOVEMENT_SPEED, kind.speed)
         );
         TYPES.put(kind, type);
         ResourceKey<Item> eggKey = ResourceKey.create(Registries.ITEM, Spaceflight.id(kind.id + "_spawn_egg"));
         SpawnEggItem egg = (SpawnEggItem)Registry.register(BuiltInRegistries.ITEM, eggKey, new SpawnEggItem(type, 0xFFFFFF, 0xFFFFFF, new Properties()));
         ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register((ModifyEntries)out -> out.accept(egg));
      }

      ServerTickEvents.END_SERVER_TICK.register(ThalassaAnimals::populate);
   }

   private static void populate(MinecraftServer server) {
      if (server.getTickCount() % 80 == 17) {
         ServerLevel level = server.getLevel(ThalassaWorld.KEY);
         if (level != null) {
            populateOnce(level);
         }
      }
   }

   public static void populateOnce(ServerLevel level) {
      List<ServerPlayer> players = level.players().stream().filter(px -> !px.isSpectator()).toList();
      if (!players.isEmpty()) {
         int total = 0;

         for (Entity e : level.getAllEntities()) {
            if (e instanceof ThalassaAnimals.SeaBeast && e.isAlive()) {
               total++;
            }
         }

         RandomSource r = level.getRandom();

         for (ServerPlayer p : players) {
            if (total >= 120) {
               return;
            }

            if (level.getEntitiesOfClass(ThalassaAnimals.SeaBeast.class, p.getBoundingBox().inflate(48.0)).size() < 10) {
               int roll = r.nextInt(100);
               ThalassaAnimals.Kind kind = roll < 40
                  ? ThalassaAnimals.Kind.LANTERNFISH
                  : (roll < 70 ? ThalassaAnimals.Kind.JELLYFISH : (roll < 92 ? ThalassaAnimals.Kind.MANTA : ThalassaAnimals.Kind.WHALE));
               if (kind == ThalassaAnimals.Kind.WHALE
                  && !level.getEntitiesOfClass(ThalassaAnimals.SeaBeast.class, p.getBoundingBox().inflate(96.0), b -> b.kind() == ThalassaAnimals.Kind.WHALE)
                     .isEmpty()) {
                  kind = ThalassaAnimals.Kind.MANTA;
               }

               BlockPos at = spot(level, p, kind);
               if (at != null) {
                  int count = kind == ThalassaAnimals.Kind.LANTERNFISH ? 4 + r.nextInt(3) : (kind == ThalassaAnimals.Kind.JELLYFISH ? 1 + r.nextInt(3) : 1);

                  for (int i = 0; i < count && total < 120; i++) {
                     ThalassaAnimals.SeaBeast beast = (ThalassaAnimals.SeaBeast)P.create(((EntityType)TYPES.get(kind)), level, EntitySpawnReason.NATURAL);
                     if (beast == null) {
                        break;
                     }

                     P.snapTo(beast, 
                        at.getX() + 0.5 + r.nextDouble() * 2.0 - 1.0,
                        at.getY() + 0.2 + r.nextDouble(),
                        at.getZ() + 0.5 + r.nextDouble() * 2.0 - 1.0,
                        r.nextFloat() * 360.0F,
                        0.0F
                     );
                     if (level.addFreshEntity(beast)) {
                        total++;
                     }
                  }
               }
            }
         }
      }
   }

   private static BlockPos spot(ServerLevel level, ServerPlayer p, ThalassaAnimals.Kind kind) {
      RandomSource r = level.getRandom();

      for (int attempt = 0; attempt < 8; attempt++) {
         double a = r.nextDouble() * Math.PI * 2.0;
         double d = 20.0 + r.nextDouble() * 20.0;
         int x = (int)Math.floor(p.getX() + Math.cos(a) * d);
         int z = (int)Math.floor(p.getZ() + Math.sin(a) * d);
         int y = 96 - kind.shallowest - r.nextInt(Math.max(1, kind.deepest - kind.shallowest));
         BlockPos pos = new BlockPos(x, y, z);
         if (level.hasChunkAt(pos)) {
            boolean open = true;

            for (int dy = 0; dy <= (kind == ThalassaAnimals.Kind.WHALE ? 3 : 1) && open; dy++) {
               for (int dx = -(kind == ThalassaAnimals.Kind.WHALE ? 2 : 0); dx <= (kind == ThalassaAnimals.Kind.WHALE ? 2 : 0) && open; dx++) {
                  if (!level.getFluidState(pos.offset(dx, dy, 0)).is(FluidTags.WATER)) {
                     open = false;
                  }
               }
            }

            if (open) {
               return pos;
            }
         }
      }

      return null;
   }

   private ThalassaAnimals() {
   }

   public enum Kind {
      JELLYFISH("abyssal_jellyfish", 0.55F, 0.75F, 8, 0.045, 14, 30, 3),
      MANTA("luminous_manta", 1.9F, 0.45F, 18, 0.14, 6, 35, 6),
      LANTERNFISH("lanternfish", 0.5F, 0.35F, 4, 0.16, 8, 45, 8),
      WHALE("abyssal_whale", 2.6F, 2.0F, 90, 0.08, 16, 58, 24);

      public final String id;
      public final float width;
      public final float height;
      public final int health;
      public final double speed;
      public final int shallowest;
      public final int deepest;
      public final int wander;

      Kind(String id, float width, float height, int health, double speed, int shallowest, int deepest, int wander) {
         this.id = id;
         this.width = width;
         this.height = height;
         this.health = health;
         this.speed = speed;
         this.shallowest = shallowest;
         this.deepest = deepest;
         this.wander = wander;
      }
   }

   public static final class SeaBeast extends WaterAnimal {
      private Vec3 destination;
      private int rethink;
      private int pulse;
      private ThalassaAnimals.SeaBeast leader;

      public SeaBeast(EntityType<? extends ThalassaAnimals.SeaBeast> type, Level level) {
         super(type, level);
      }

      public ThalassaAnimals.Kind kind() {
         for (Entry<ThalassaAnimals.Kind, EntityType<ThalassaAnimals.SeaBeast>> e : ThalassaAnimals.TYPES.entrySet()) {
            if (e.getValue() == this.getType()) {
               return (ThalassaAnimals.Kind)e.getKey();
            }
         }

         return ThalassaAnimals.Kind.LANTERNFISH;
      }

      protected void registerGoals() {
      }

      public void tick() {
         super.tick();
         if (this.level() instanceof ServerLevel l && this.isAlive() && !this.isNoAi()) {
            ThalassaAnimals.Kind kind = this.kind();
            if (!this.isInWater()) {
               this.setNoGravity(false);
            } else {
               this.setNoGravity(true);
               if (this.destination == null || --this.rethink <= 0 || this.position().distanceToSqr(this.destination) < 1.5 || this.horizontalCollision) {
                  this.destination = this.pick(l, kind);
                  this.rethink = 60 + this.random.nextInt(100);
               }

               Vec3 aim = this.destination == null ? Vec3.ZERO : this.destination.subtract(this.position());
               double speed = kind.speed;
               if (kind == ThalassaAnimals.Kind.LANTERNFISH) {
                  if (this.leader == null || !this.leader.isAlive() || this.leader.distanceToSqr(this) > 144.0 || this.tickCount % 40 == 0) {
                     this.leader = this;

                     for (ThalassaAnimals.SeaBeast m : l.getEntitiesOfClass(
                        ThalassaAnimals.SeaBeast.class, this.getBoundingBox().inflate(10.0), b -> b != this && b.getType() == this.getType()
                     )) {
                        if (m.getId() < this.leader.getId()) {
                           this.leader = m;
                        }
                     }
                  }

                  if (this.leader != this) {
                     aim = this.leader
                        .position()
                        .add(Math.sin(this.getId()) * 1.6, Math.cos(this.getId() * 1.7) * 0.8, Math.cos(this.getId()) * 1.6)
                        .subtract(this.position());
                  }

                  Player diver = l.getNearestPlayer(this, 5.0);
                  if (diver != null && !diver.isSpectator()) {
                     aim = this.position().subtract(diver.position());
                     speed *= 2.4;
                  }
               }

               Vec3 desired = aim.lengthSqr() < 0.01 ? Vec3.ZERO : aim.normalize().scale(speed);
               if (kind == ThalassaAnimals.Kind.JELLYFISH) {
                  desired = new Vec3(desired.x * 0.6, -0.012, desired.z * 0.6);
                  if (++this.pulse >= 34) {
                     this.pulse = 0;
                     if (aim.y > -1.5) {
                        desired = desired.add(0.0, 0.16, 0.0);
                     }
                  }

                  if (this.pulse < 8) {
                     desired = desired.add(0.0, 0.07, 0.0);
                  }
               }

               if (this.getY() > 94.5) {
                  desired = desired.add(0.0, -0.05, 0.0);
               }

               this.setDeltaMovement(
                  this.getDeltaMovement()
                     .scale(kind == ThalassaAnimals.Kind.WHALE ? 0.9 : 0.8)
                     .add(desired.scale(kind == ThalassaAnimals.Kind.WHALE ? 0.1 : 0.2))
               );
               Vec3 v = this.getDeltaMovement();
               if (v.horizontalDistanceSqr() > 1.0E-4 && kind != ThalassaAnimals.Kind.JELLYFISH) {
                  float yaw = (float)(-Math.toDegrees(Math.atan2(v.x, v.z)));
                  this.setYRot(Mth.rotLerp(kind == ThalassaAnimals.Kind.WHALE ? 0.06F : 0.25F, this.getYRot(), yaw));
                  this.yBodyRot = this.getYRot();
                  this.yHeadRot = this.getYRot();
                  this.setXRot((float)(-Math.toDegrees(Math.atan2(v.y, v.horizontalDistance()))) * 0.7F);
               }
            }
         }
      }

      private Vec3 pick(ServerLevel l, ThalassaAnimals.Kind kind) {
         for (int attempt = 0; attempt < 6; attempt++) {
            Vec3 p = this.position()
               .add(
                  (this.random.nextDouble() - 0.5) * 2.0 * kind.wander,
                  (this.random.nextDouble() - 0.5) * kind.wander * 0.5,
                  (this.random.nextDouble() - 0.5) * 2.0 * kind.wander
               );
            double y = Math.clamp(p.y, 96 - kind.deepest, 96 - kind.shallowest);
            BlockPos at = BlockPos.containing(p.x, y, p.z);
            if (l.hasChunkAt(at)
               && l.getFluidState(at).is(FluidTags.WATER)
               && (kind != ThalassaAnimals.Kind.WHALE || l.getFluidState(at.below(3)).is(FluidTags.WATER))) {
               return new Vec3(p.x, y, p.z);
            }
         }

         return null;
      }

      public boolean removeWhenFarAway(double distance) {
         return true;
      }

      protected SoundEvent getAmbientSound() {
         return this.kind() == ThalassaAnimals.Kind.WHALE ? SoundEvents.DOLPHIN_AMBIENT_WATER : null;
      }

      public float getVoicePitch() {
         return this.kind() == ThalassaAnimals.Kind.WHALE ? 0.35F + this.random.nextFloat() * 0.1F : super.getVoicePitch();
      }

      protected float getSoundVolume() {
         return this.kind() == ThalassaAnimals.Kind.WHALE ? 2.5F : 1.0F;
      }

      protected SoundEvent getHurtSound(DamageSource source) {
         return this.kind() == ThalassaAnimals.Kind.WHALE ? SoundEvents.DOLPHIN_HURT : SoundEvents.SQUID_HURT;
      }

      protected SoundEvent getDeathSound() {
         return this.kind() == ThalassaAnimals.Kind.WHALE ? SoundEvents.DOLPHIN_DEATH : SoundEvents.SQUID_DEATH;
      }
   }
}
