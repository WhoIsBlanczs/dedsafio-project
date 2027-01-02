package ar.hombrosafio.gleba;

import ar.hombrosafio.compat.EntitySpawnReason;
import ar.hombrosafio.space.RedPlanetWorld;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;

public final class YellowCreeper extends Creeper {
   public YellowCreeper(EntityType<? extends Creeper> type, Level level) {
      super(type, level);
      this.refreshDimensions();
   }

   public boolean checkSpawnRules(LevelAccessor level, net.minecraft.world.entity.MobSpawnType reason) {
      return RedPlanetWorld.is(this.level()) || super.checkSpawnRules(level, reason);
   }

   protected PathNavigation createNavigation(Level l) {
      return new WallClimberNavigation(this, l);
   }

   public boolean onClimbable() {
      return this.horizontalCollision || super.onClimbable();
   }
}
