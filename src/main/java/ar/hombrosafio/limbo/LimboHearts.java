package ar.hombrosafio.limbo;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.HeartItems;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.RouletteRevilMoment;
import ar.hombrosafio.RouletteRevilMoments;
import ar.hombrosafio.Hombrosafio.PlayerState;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.gulag.Gulag;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public final class LimboHearts {
   public static final ResourceLocation DEBT = Limbo.id("limbo_health_debt");
   private static boolean pendingSave;
   public static final float DEADLY_WATER = 6.0F;

   public static void register() {
      ServerTickEvents.END_SERVER_TICK
         .register(
            (EndTick)s -> {
               for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                  if (AuthManager.getInstance().isAuthenticated(p) && !Gulag.temporaryInventory(p)) {
                     PlayerState state = Hombrosafio.instance().getPlayerState(p);
                     if (state != null) {
                        AttributeInstance attr = p.getAttribute(Attributes.MAX_HEALTH);
                        if (state.limboHealthDebt > 0.0) {
                           double existing = attr.getModifier(DEBT) == null ? 0.0 : -attr.getModifier(DEBT).amount();
                           double limit = Math.max(0.0, p.getMaxHealth() + existing - 1.0);
                           double value = Math.min(state.limboHealthDebt, limit);
                           attr.addOrReplacePermanentModifier(new AttributeModifier(DEBT, -value, Operation.ADD_VALUE));
                           if (p.getHealth() > p.getMaxHealth()) {
                              p.setHealth(p.getMaxHealth());
                           }
                        }

                        if (s.getTickCount() % 20 == 0
                           && Limbo.is(p.level())
                           && LimboAccess.allowed(p)
                           && !p.isCreative()
                           && !p.isSpectator()
                           && p.isInWater()
                           && (
                              p.level().getFluidState(p.blockPosition()).getType() instanceof LimboWater
                                 || p.level().getFluidState(p.blockPosition().above()).getType() instanceof LimboWater
                           )) {
                           water(p);
                        }
                     }
                  }
               }

               if (pendingSave) {
                  Hombrosafio.instance().persist();
                  pendingSave = false;
               }
            }
         );
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(e, source) -> {
         if (e instanceof ServerPlayer p) {
            restore(p);
         }
      });
   }

   public static void water(ServerPlayer p) {
      if (RouletteRevilMoments.isActive(RouletteRevilMoment.LIMBO_WATER)) {
         Reference<DamageType> type = p.registryAccess()
            .lookupOrThrow(Registries.DAMAGE_TYPE)
            .getOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, Limbo.id("revil_limbo_water")));
         P.hurtServer(p, p.level(), new DamageSource(type), 6.0F);
      } else {
         drain(p);
      }
   }

   public static void drain(ServerPlayer p) {
      PlayerState state = Hombrosafio.instance().getPlayerState(p);
      if (state != null) {
         double delta = Math.min(2.0F, Math.max(0.0F, p.getMaxHealth() - 1.0F));
         if (!(delta <= 0.0)) {
            DamageSource source = p.damageSources().magic();
            float amount = Math.min(2.0F, Math.max(0.0F, p.getHealth() - 1.0F));
            boolean hurt = amount > 0.0F && P.hurtServer(p, p.level(), source, amount);
            if (!hurt) {
               p.level().broadcastDamageEvent(p, source);
               p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 0.6F, 1.0F);
            }

            state.limboHealthDebt += delta;
            AttributeInstance attr = p.getAttribute(Attributes.MAX_HEALTH);
            AttributeModifier previous = attr.getModifier(DEBT);
            double debt = (previous == null ? 0.0 : -previous.amount()) + delta;
            attr.addOrReplacePermanentModifier(new AttributeModifier(DEBT, -debt, Operation.ADD_VALUE));
            p.setHealth(Math.min(p.getHealth(), p.getMaxHealth()));
            pendingSave = true;
         }
      }
   }

   public static void blackDrain(ServerPlayer p) {
      PlayerState state = Hombrosafio.instance().getPlayerState(p);
      if (state != null) {
         pendingSave = true;
         AttributeInstance attr = p.getAttribute(Attributes.MAX_HEALTH);
         AttributeModifier bonus = attr.getModifier(HeartItems.HEALTH_BONUS);
         if (bonus != null && bonus.amount() > 0.0) {
            attr.removeModifier(DEBT);
            double amount = Math.max(0.0, bonus.amount() - 2.0);
            attr.removeModifier(HeartItems.HEALTH_BONUS);
            if (amount > 0.0) {
               attr.addOrReplacePermanentModifier(new AttributeModifier(HeartItems.HEALTH_BONUS, amount, Operation.ADD_VALUE));
            }

            state.limboHealthDebt = Math.min(state.limboHealthDebt, Math.max(0.0F, p.getMaxHealth() - 1.0F));
            if (state.limboHealthDebt > 0.0) {
               attr.addOrReplacePermanentModifier(new AttributeModifier(DEBT, -state.limboHealthDebt, Operation.ADD_VALUE));
            }

            p.setHealth(Math.min(p.getHealth(), p.getMaxHealth()));
         } else {
            drain(p);
         }
      }
   }

   public static void restorePartly(ServerPlayer p, double health) {
      PlayerState state = Hombrosafio.instance().getPlayerState(p);
      if (state != null) {
         state.limboHealthDebt = Math.max(0.0, state.limboHealthDebt - health);
         AttributeInstance attr = p.getAttribute(Attributes.MAX_HEALTH);
         if (state.limboHealthDebt <= 0.0) {
            attr.removeModifier(DEBT);
         } else {
            attr.addOrReplacePermanentModifier(new AttributeModifier(DEBT, -state.limboHealthDebt, Operation.ADD_VALUE));
         }

         Hombrosafio.instance().persist();
      }
   }

   public static void restore(ServerPlayer p) {
      PlayerState state = Hombrosafio.instance().getPlayerState(p);
      if (state != null) {
         state.limboHealthDebt = 0.0;
      }

      p.getAttribute(Attributes.MAX_HEALTH).removeModifier(DEBT);
      Hombrosafio.instance().persist();
   }

   public static void totem(ServerPlayer p) {
      restore(p);
   }
}
