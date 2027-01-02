package ar.hombrosafio.gleba.nonato;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class NonatoPlacenta extends PathfinderMob implements GeoEntity {
   public static final int FEED_INTERVAL = 60;
   public static final float HEAL_FRACTION = 0.004F;
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private UUID owner;

   public NonatoPlacenta(EntityType<? extends NonatoPlacenta> type, Level level) {
      super(type, level);
      this.setPersistenceRequired();
      this.setNoAi(false);
      this.xpReward = 8;
   }

   public void bind(NonatoBoss boss) {
      this.owner = boss.getUUID();
      this.addTag(boss.ownerTag());
      this.addTag("nonato_mob");
   }

   public void tick() {
      super.tick();
      this.setDeltaMovement(Vec3.ZERO);
      if (this.level() instanceof ServerLevel l && this.owner != null && this.tickCount % 60 == 0) {
         if (l.getEntity(this.owner) instanceof NonatoBoss boss && boss.isAlive()) {
            boss.heal(boss.getMaxHealth() * 0.004F);
            l.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 2.4, this.getZ(), 3, 0.5, 0.2, 0.5, 0.0);
         } else {
            this.discard();
         }
      }
   }

   public void move(MoverType type, Vec3 motion) {
   }

   public void push(double x, double y, double z) {
   }

   public boolean isPushable() {
      return false;
   }

   public boolean removeWhenFarAway(double distance) {
      return false;
   }

   protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag output$) {
      ValueOutput output = new ValueOutput(output$, this.registryAccess());
      super.addAdditionalSaveData(output$);
      if (this.owner != null) {
         output.putString("NonatoOwner", this.owner.toString());
      }
   }

   protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag input$) {
      ValueInput input = new ValueInput(input$, this.registryAccess());
      super.readAdditionalSaveData(input$);
      String id = input.getStringOr("NonatoOwner", "");
      if (!id.isEmpty()) {
         this.owner = UUID.fromString(id);
      }
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(new AnimationController("body", 4, event -> event.setAndContinue(RawAnimation.begin().thenLoop("animation.nonato_placenta.idle"))));
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
