package dev.qumara.combat;

import dev.qumara.QumaraMod;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public final class RootedManager {
   private static final Identifier MOD_SPEED = QumaraMod.id("rooted_speed");
   private static final Identifier MOD_JUMP = QumaraMod.id("rooted_jump");
   private static final Map<UUID, Long> EXPIRY = new HashMap<>();
   private static final Map<UUID, ServerPlayer> PLAYERS = new HashMap<>();

   public static void init() {
      ServerTickEvents.END_SERVER_TICK
         .register(
            (EndTick)server -> {
               if (!EXPIRY.isEmpty()) {
                  Iterator<Entry<UUID, Long>> it = EXPIRY.entrySet().iterator();

                  while (it.hasNext()) {
                     Entry<UUID, Long> e = it.next();
                     ServerPlayer p = PLAYERS.get(e.getKey());
                     if (p != null && !p.isRemoved() && p.isAlive() && p.level().getGameTime() < e.getValue()) {
                        if (p.tickCount % 4 == 0) {
                           ServerLevel w = p.level();
                           w.sendParticles(
                              new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MANGROVE_ROOTS.defaultBlockState()),
                              p.getX(),
                              p.getY() + 0.1,
                              p.getZ(),
                              4,
                              0.4,
                              0.1,
                              0.4,
                              0.02
                           );
                        }
                     } else {
                        if (p != null) {
                           release(p);
                        }

                        PLAYERS.remove(e.getKey());
                        it.remove();
                     }
                  }
               }
            }
         );
   }

   public static void root(ServerPlayer p, int ticks) {
      long until = p.level().getGameTime() + ticks;
      EXPIRY.merge(p.getUUID(), until, Math::max);
      PLAYERS.put(p.getUUID(), p);
      apply(p);
   }

   public static boolean isRooted(ServerPlayer p) {
      return EXPIRY.containsKey(p.getUUID());
   }

   private static void apply(ServerPlayer p) {
      AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
      if (speed != null && !speed.hasModifier(MOD_SPEED)) {
         speed.addTransientModifier(new AttributeModifier(MOD_SPEED, -1.0, Operation.ADD_MULTIPLIED_TOTAL));
      }

      AttributeInstance jump = p.getAttribute(Attributes.JUMP_STRENGTH);
      if (jump != null && !jump.hasModifier(MOD_JUMP)) {
         jump.addTransientModifier(new AttributeModifier(MOD_JUMP, -1.0, Operation.ADD_VALUE));
      }
   }

   public static void release(ServerPlayer p) {
      AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
      if (speed != null) {
         speed.removeModifier(MOD_SPEED);
      }

      AttributeInstance jump = p.getAttribute(Attributes.JUMP_STRENGTH);
      if (jump != null) {
         jump.removeModifier(MOD_JUMP);
      }
   }

   private RootedManager() {
   }
}
