package ar.hombrosafio;

public final class RitualTimeline {
   public static final int DURATION = 320;

   private RitualTimeline() {
   }

   public static RitualTimeline.Phase phase(int elapsed) {
      if (elapsed < 80) {
         return RitualTimeline.Phase.KINDLING;
      } else if (elapsed < 180) {
         return RitualTimeline.Phase.ASCENT;
      } else if (elapsed < 280) {
         return RitualTimeline.Phase.DESCENT;
      } else {
         return elapsed < 320 ? RitualTimeline.Phase.RETURN : RitualTimeline.Phase.COMPLETE;
      }
   }

   public static double smooth(double t) {
      t = Math.clamp(t, 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   public static double soulHeight(int elapsed) {
      if (elapsed < 80) {
         return 2.0;
      } else if (elapsed < 180) {
         return 2.0 + 9.0 * smooth((elapsed - 80) / 100.0);
      } else {
         return elapsed < 280 ? 11.0 - 10.5 * smooth((elapsed - 180) / 100.0) : 0.5;
      }
   }

   public static double soulTravel(int elapsed) {
      return elapsed < 180 ? 0.0 : smooth((elapsed - 180) / 100.0);
   }

   public enum Phase {
      KINDLING("EL CÍRCULO DESPIERTA"),
      ASCENT("EL ALMA RESPONDE"),
      DESCENT("EL ALMA REGRESA"),
      RETURN("RENACER"),
      COMPLETE("RITUAL COMPLETADO");

      public final String title;

      Phase(String title) {
         this.title = title;
      }
   }
}
