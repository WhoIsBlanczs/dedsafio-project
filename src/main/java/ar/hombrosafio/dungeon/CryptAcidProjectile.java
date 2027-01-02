package ar.hombrosafio.dungeon;

import ar.hombrosafio.compat.P;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class CryptAcidProjectile extends Snowball {
   public CryptAcidProjectile(EntityType<? extends Snowball> type, Level level) {
      super(type, level);
      this.setItem(CryptArmaments.visual(Items.SLIME_BALL, "crypt_acid", "Resina ácida"));
   }

   protected boolean canHitEntity(Entity target) {
      return !P.entityTags(target).contains("hs_crypt_member") && super.canHitEntity(target);
   }

   protected void onHitEntity(EntityHitResult hit) {
      if (this.level() instanceof ServerLevel server
         && this.getOwner() instanceof LivingEntity owner
         && owner.isAlive()
         && hit.getEntity() instanceof LivingEntity target
         && P.hurtServer(target, server, server.damageSources().mobProjectile(this, owner), DungeonMobs.beforeDifficulty(server, 12.0F))) {
         target.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0), owner);
      }
   }

   protected void onHit(HitResult hit) {
      if (hit instanceof EntityHitResult entity) {
         this.onHitEntity(entity);
      }

      if (this.level() instanceof ServerLevel server) {
         server.playSound(null, this.blockPosition(), DungeonSounds.event("impact"), SoundSource.HOSTILE, 0.3F, 1.0F);
         this.discard();
      }
   }

   public void tick() {
      super.tick();
      if (!this.level().isClientSide() && (this.tickCount > 60 || this.getOwner() == null || !this.getOwner().isAlive())) {
         this.discard();
      }
   }
}
