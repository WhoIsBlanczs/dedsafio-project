package net.ruleta.mixin.hs;

import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Pone las recetas de la Ruleta dentro de las categorías que ya tiene el handbook de Hombrosafío
 * (0 selva, 1 Gleba, 2 Limbo, 3 espacio, 4 industria, 5 magia, 6 Sift, 7 otros).
 */
@Pseudo
@Mixin(targets = "ar.hombrosafio.handbook.HandbookCatalog", remap = false)
public abstract class HandbookCatalogMixin {
   private static final Map<String, int[]> SECCION = Map.of(
      "ruletafanproject:bateria", new int[]{4, 900},
      "ruletafanproject:linterna", new int[]{4, 901},
      "ruletafanproject:candado", new int[]{7, 900}
   );

   @Inject(method = "rank", at = @At("HEAD"), cancellable = true, require = 0)
   private static void ruleta$seccion(String id, CallbackInfoReturnable<int[]> cir) {
      int[] r = SECCION.get(id);
      if (r != null) {
         cir.setReturnValue(r.clone());
      }
   }
}
