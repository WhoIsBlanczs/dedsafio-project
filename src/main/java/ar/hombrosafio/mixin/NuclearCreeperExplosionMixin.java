package ar.hombrosafio.mixin;

import ar.hombrosafio.crystal.CrystalEvent;
import ar.hombrosafio.crystal.CrystalMobs.Geode;
import ar.hombrosafio.jurasico.JurassicCreeper;
import ar.hombrosafio.nuclear.NuclearCreeper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level.ExplosionInteraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Creeper.class)
public abstract class NuclearCreeperExplosionMixin {
   @Redirect(
      method = "explodeCreeper",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;explode(Lnet/minecraft/world/entity/Entity;DDDFLnet/minecraft/world/level/Level$ExplosionInteraction;)Lnet/minecraft/world/level/Explosion;"
      )
   )
   private net.minecraft.world.level.Explosion hs$nuclearBlast(net.minecraft.world.level.Level mundo, Entity source, double x, double y, double z, float power, ExplosionInteraction interaction) {
      if (!(mundo instanceof ServerLevel level)) {
         return null;
      }

      if (source instanceof JurassicCreeper jurassic) {
         jurassic.jurassicExplosion(level);
      } else if (source instanceof NuclearCreeper nuclear) {
         nuclear.nuclearExplosion(level);
      } else if (source instanceof Geode) {
         CrystalEvent.geodeBlast(level, source, x, y, z, power);
      } else {
         return level.explode(source, x, y, z, power, interaction);
      }

      return null;
   }
}
