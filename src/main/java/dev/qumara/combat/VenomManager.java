package dev.qumara.combat;

import dev.qumara.entity.QumaraEntity;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;

public final class VenomManager {
   public static final int MAX_LEVEL = 3;
   public static final float DAMAGE_PER_LEVEL = 1.5F;
   private static final Map<UUID, VenomManager.Venom> ACTIVE = new HashMap<>();

   public static void init() {
      ServerTickEvents.END_SERVER_TICK
         .register(
            (EndTick)server -> {
               if (!ACTIVE.isEmpty()) {
                  Iterator<Entry<UUID, VenomManager.Venom>> it = ACTIVE.entrySet().iterator();

                  while (it.hasNext()) {
                     VenomManager.Venom v = it.next().getValue();
                     ServerPlayer p = v.player.get();
                     QumaraEntity b = v.boss.get();
                     if (p != null
                        && !p.isRemoved()
                        && p.isAlive()
                        && b != null
                        && !b.isRemoved()
                        && b.isAlive()
                        && p.level().getGameTime() < v.until
                        && p.hasEffect(MobEffects.POISON)) {
                        if (p.tickCount % 4 == 0) {
                           p.level()
                              .sendParticles(ParticleTypes.ITEM_SLIME, p.getX(), p.getY() + 1.0, p.getZ(), 2, 0.3, 0.5, 0.3, 0.02);
                        }

                        if (p.tickCount % 20 == 0) {
                           b.hurtPlayer(p, 1.5F * v.level);
                        }
                     } else {
                        it.remove();
                     }
                  }
               }
            }
         );
   }

   public static void apply(QumaraEntity boss, ServerPlayer p, int ticks, int addLevel) {
      long now = p.level().getGameTime();
      VenomManager.Venom v = ACTIVE.computeIfAbsent(p.getUUID(), k -> new VenomManager.Venom());
      if (v.until <= now) {
         v.level = 0;
      }

      v.level = Math.min(3, v.level + addLevel);
      v.until = Math.max(v.until, now + ticks);
      v.boss = new WeakReference<>(boss);
      v.player = new WeakReference<>(p);
      p.addEffect(new MobEffectInstance(MobEffects.POISON, (int)(v.until - now), 0));
   }

   public static int level(ServerPlayer p) {
      VenomManager.Venom v = ACTIVE.get(p.getUUID());
      return v == null ? 0 : v.level;
   }

   private VenomManager() {
   }

   private static final class Venom {
      long until;
      int level;
      WeakReference<QumaraEntity> boss;
      WeakReference<ServerPlayer> player;
   }
}
