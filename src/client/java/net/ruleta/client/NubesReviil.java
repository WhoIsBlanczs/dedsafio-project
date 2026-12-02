package net.ruleta.client;

import net.minecraft.resources.Identifier;

import net.ruleta.client.reviil.CieloReviil;

public final class NubesReviil {
   private static boolean ocultas;

   private NubesReviil() {
   }

   public static void poner(boolean ocultar) {
      ocultas = ocultar;
   }

   public static boolean ocultas() {
      return ocultas || CieloReviil.visible();
   }
}
