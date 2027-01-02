package ar.hombrosafio.limbo.client;

public final class AlmaViva {
   private static final int CUADROS = 32;
   private static final int CADA = 75;

   private AlmaViva() {
   }

   public static String cuadro() {
      return "full_" + System.currentTimeMillis() / 75L % 32L;
   }
}
