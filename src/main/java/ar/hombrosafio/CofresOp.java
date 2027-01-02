package ar.hombrosafio;

import net.minecraft.server.level.ServerPlayer;

public final class CofresOp {
   private CofresOp() {
   }

   public static boolean abre(boolean var0, ServerPlayer var1) {
      return var0 || SpawnProtection.isOp(var1);
   }
}
