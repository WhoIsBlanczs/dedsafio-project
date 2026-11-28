package net.ruleta.mixin.hs;

import java.util.Set;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** El /handbook de Hombrosafío solo junta recetas de sus espacios de nombres; aquí se suman las de la Ruleta. */
@Pseudo
@Mixin(targets = "ar.hombrosafio.handbook.HandbookNetwork", remap = false)
public abstract class HandbookNetworkMixin {
   private static final Set<String> RULETA = Set.of("ruletafanproject", "nuclearcreeper", "supernova", "ruleta_puerta", "ruletadedsafio");

   @Redirect(method = "buildCatalog", at = @At(value = "INVOKE", target = "Ljava/util/Set;contains(Ljava/lang/Object;)Z"), require = 0)
   private static boolean ruleta$espaciosDeNombres(Set<?> conjunto, Object valor) {
      return conjunto.contains(valor) || valor instanceof String s && RULETA.contains(s);
   }
}
