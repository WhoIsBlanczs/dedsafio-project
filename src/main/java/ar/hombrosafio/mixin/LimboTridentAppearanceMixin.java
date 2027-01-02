package ar.hombrosafio.mixin;

import ar.hombrosafio.limbo.LimboContent;
import ar.hombrosafio.limbo.LimboTridentAppearance;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThrownTrident.class)
public abstract class LimboTridentAppearanceMixin implements LimboTridentAppearance {
   @Unique
   private static final EntityDataAccessor<Boolean> HS_LIMBO_TRIDENT = SynchedEntityData.defineId(ThrownTrident.class, EntityDataSerializers.BOOLEAN);

   @Inject(method = "defineSynchedData", at = @At("TAIL"))
   private void hs$appearanceData(Builder builder, CallbackInfo ci) {
      builder.define(HS_LIMBO_TRIDENT, false);
   }

   @Inject(method = "tick", at = @At("HEAD"))
   private void hs$appearance(CallbackInfo ci) {
      ThrownTrident trident = (ThrownTrident)(Object)this;
      if (!trident.level().isClientSide()) {
         boolean limbo = trident.getPickupItemStackOrigin().is((Item)LimboContent.ITEMS.get("limbo_trident"));
         if ((Boolean)trident.getEntityData().get(HS_LIMBO_TRIDENT) != limbo) {
            trident.getEntityData().set(HS_LIMBO_TRIDENT, limbo);
         }
      }
   }

   public boolean hs$limboTrident() {
      return (Boolean)((ThrownTrident)(Object)this).getEntityData().get(HS_LIMBO_TRIDENT);
   }
}
