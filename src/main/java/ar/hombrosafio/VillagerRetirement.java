package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.npc.AbstractVillager;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.SeasonConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarting;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;

public final class VillagerRetirement {
   private static final Set<Entity> PENDING = Collections.newSetFromMap(new IdentityHashMap());

   private VillagerRetirement() {
   }

   public static boolean isDisabled(Entity entity) {
      return Feature.ALDEANOS_RETIRADOS.on() && (entity.getType() == EntityType.VILLAGER || entity.getType() == EntityType.WANDERING_TRADER);
   }

   private static void retireLoaded(MinecraftServer server) {
      for (ServerLevel level : server.getAllLevels()) {
         for (Entity entity : level.getAllEntities()) {
            if (isDisabled(entity) && !entity.isRemoved()) {
               PENDING.add(entity);
            }
         }
      }
   }

   public static void register() {
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, level) -> {
         if (isDisabled(entity)) {
            if (entity instanceof AbstractVillager merchant) {
               merchant.setTradingPlayer(null);
            }

            if (entity instanceof Mob mob) {
               mob.setNoAi(true);
            }

            entity.setInvisible(true);
            P.setPermanentlyInvulnerable(entity, true);
            PENDING.add(entity);
         }
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         ArrayList<Entity> retired = new ArrayList(PENDING);
         PENDING.clear();

         for (Entity entity : retired) {
            if (!entity.isRemoved()) {
               entity.discard();
            }
         }
      });
      ServerLifecycleEvents.SERVER_STARTING.register((ServerStarting)server -> PENDING.clear());
      SeasonConfig.onChange(Feature.ALDEANOS_RETIRADOS, (server, on) -> {
         if (on) {
            retireLoaded(server);
         }
      });
      ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)server -> PENDING.clear());
      UseEntityCallback.EVENT.register((UseEntityCallback)(player, level, hand, entity, hit) -> {
         if (isDisabled(entity)) {
            return InteractionResult.FAIL;
         }

         if (entity.getType() == EntityType.ZOMBIE_VILLAGER && player.getItemInHand(hand).is(Items.GOLDEN_APPLE)) {
            if (!level.isClientSide()) {
               P.sendOverlayMessage(player, Component.translatable("message.hombrosafio.villagers_disabled"));
            }

            return InteractionResult.FAIL;
         } else {
            return InteractionResult.PASS;
         }
      });
   }
}
