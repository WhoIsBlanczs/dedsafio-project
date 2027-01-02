package ar.hombrosafio.limbo.leviatan;

import net.minecraft.network.syncher.SynchedEntityData.Builder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class LeviatanPart extends Entity {
   public static final float BONUS = 1.0F;
   public static final float SIZE = 5.0F;
   private LeviatanBoss boss;
   private int life;

   public LeviatanPart(EntityType<? extends LeviatanPart> type, Level level) {
      super(type, level);
      this.setNoGravity(true);
      this.noPhysics = true;
   }

   public LeviatanPart bind(LeviatanBoss boss, int life) {
      this.boss = boss;
      this.life = life;
      this.addTag(boss.ownerTag());
      return this;
   }

   public void tick() {
      super.tick();
      if (this.level() instanceof ServerLevel && (this.boss == null || !this.boss.isAlive() || --this.life <= 0)) {
         this.discard();
      }
   }

   public boolean isPickable() {
      return true;
   }

   public boolean hurt(DamageSource source, float amount) {
      if (!(this.level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
      return this.boss != null && this.boss.isAlive() && this.boss.hurtFromPart(level, source, amount * 1.0F);
   }

   public boolean shouldBeSaved() {
      return false;
   }

   protected void defineSynchedData(Builder builder) {
   }

   protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
   }

   protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
   }
}
