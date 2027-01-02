package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDamage;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Blocks;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PhantomTnt {
   static final String TAG = "hs_phantom_tnt";
   public static final float POWER = 6.0F;

   private PhantomTnt() {
   }

   public static boolean active() {
      return RouletteDifficultyChanges.phantomsTnt();
   }

   static void register() {
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, level) -> {
         if (entity instanceof Phantom phantom && active()) {
            arm(phantom);
         }
      });
      ServerLivingEntityEvents.ALLOW_DAMAGE.register((AllowDamage)(entity, source, amount) -> {
         if (active() && entity instanceof ServerPlayer && !source.is(DamageTypeTags.IS_EXPLOSION)) {
            if (source.getDirectEntity() instanceof Phantom phantom && !phantom.isRemoved()) {
               explode(phantom);
               return false;
            } else {
               return true;
            }
         } else {
            return true;
         }
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         if (entity instanceof Phantom phantom) {
            disarm(phantom);
         }
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         if (server.getTickCount() % 100 == 0) {
            sweep(server);
         }
      });
   }

   static void arm(Phantom phantom) {
      if (phantom.level() instanceof ServerLevel level && !phantom.isRemoved()) {
         for (Entity passenger : phantom.getPassengers()) {
            if (P.entityTags(passenger).contains("hs_phantom_tnt")) {
               return;
            }
         }

         BlockDisplay tnt = (BlockDisplay)ar.hombrosafio.compat.P.create(EntityType.BLOCK_DISPLAY, level, EntitySpawnReason.EVENT);
         if (tnt != null) {
            tnt.setBlockState(Blocks.TNT.defaultBlockState());
            float size = 0.55F;
            tnt.setTransformation(
               new Transformation(new Vector3f(-size / 2.0F, -0.1F, -size / 2.0F), new Quaternionf(), new Vector3f(size, size, size), new Quaternionf())
            );
            tnt.addTag("hs_phantom_tnt");
            tnt.setPos(phantom.getX(), phantom.getY() + phantom.getBbHeight(), phantom.getZ());
            level.addFreshEntity(tnt);
            P.startRiding(tnt, phantom, true, false);
         }
      }
   }

   static void disarm(Entity phantom) {
      for (Entity passenger : List.copyOf(phantom.getPassengers())) {
         if (P.entityTags(passenger).contains("hs_phantom_tnt")) {
            passenger.discard();
         }
      }
   }

   static void explode(Phantom phantom) {
      ServerLevel level = (ServerLevel)phantom.level();
      double x = phantom.getX();
      double y = phantom.getY();
      double z = phantom.getZ();
      disarm(phantom);
      phantom.discard();
      level.explode(phantom, x, y, z, 6.0F, ExplosionInteraction.MOB);
   }

   static void armAll(MinecraftServer server) {
      ArrayList<Phantom> phantoms = new ArrayList();

      for (ServerLevel level : server.getAllLevels()) {
         for (Entity e : level.getAllEntities()) {
            if (e instanceof Phantom p) {
               phantoms.add(p);
            }
         }
      }

      phantoms.forEach(PhantomTnt::arm);
   }

   static void disarmAll(MinecraftServer server) {
      ArrayList<Entity> tnt = new ArrayList();

      for (ServerLevel level : server.getAllLevels()) {
         for (Entity e : level.getAllEntities()) {
            if (e instanceof BlockDisplay && P.entityTags(e).contains("hs_phantom_tnt")) {
               tnt.add(e);
            }
         }
      }

      tnt.forEach(Entity::discard);
   }

   private static void sweep(MinecraftServer server) {
      ArrayList<Entity> loose = new ArrayList();

      for (ServerLevel level : server.getAllLevels()) {
         for (Entity e : level.getAllEntities()) {
            if (e instanceof BlockDisplay && P.entityTags(e).contains("hs_phantom_tnt") && !(e.getVehicle() instanceof Phantom)) {
               loose.add(e);
            }
         }
      }

      loose.forEach(Entity::discard);
   }
}
