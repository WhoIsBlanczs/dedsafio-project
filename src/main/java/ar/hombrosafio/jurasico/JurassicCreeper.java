package ar.hombrosafio.jurasico;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.phys.Vec3;

public final class JurassicCreeper extends Creeper implements GeoEntity {
   public static final float EXPLOSION_POWER = 6.0F;
   public static final double TRAP_RADIUS = 3.0;
   private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.jurassic_creeper.idle");
   private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.jurassic_creeper.walk");
   private static final RawAnimation SWELL = RawAnimation.begin().thenPlayAndHold("animation.jurassic_creeper.swell");
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

   public JurassicCreeper(EntityType<? extends Creeper> type, Level level) {
      super(type, level);
   }

   public static Builder createAttributes() {
      double vanilla = Creeper.createAttributes().build().getValue(Attributes.MOVEMENT_SPEED);
      return Creeper.createAttributes().add(Attributes.MOVEMENT_SPEED, vanilla * 1.2);
   }

   public void jurassicExplosion(ServerLevel level) {
      Vec3 center = this.position();
      List<ServerPlayer> targets = level.players()
         .stream()
         .filter(p -> !p.isCreative() && !p.isSpectator() && p.isAlive() && p.distanceToSqr(center) <= 9.0)
         .toList();
      level.explode(this, this.getX(), this.getY(), this.getZ(), 6.0F, ExplosionInteraction.MOB);

      for (ServerPlayer player : targets) {
         if (player.isAlive() && !player.isSpectator()) {
            VineTrapManager.trap(player);
         }
      }
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(
         new AnimationController(
            "movement",
            0,
            state -> !(this.getSwelling(0.0F) > 0.0F) && this.getSwellDir() <= 0 && !this.isIgnited()
               ? state.setAndContinue(state.isMoving() ? WALK : IDLE)
               : state.setAndContinue(SWELL)
         )
      );
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
