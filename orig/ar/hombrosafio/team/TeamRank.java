package ar.hombrosafio.team;

import java.util.Locale;

public enum TeamRank {
   MEMBER(0, "miembro", "Miembro"),
   OFFICER(1, "oficial", "Oficial"),
   CO_LEADER(2, "colider", "Colíder"),
   LEADER(3, "lider", "Líder");

   public final int priority;
   public final String id;
   public final String label;

   TeamRank(int priority, String id, String label) {
      this.priority = priority;
      this.id = id;
      this.label = label;
   }

   public boolean atLeast(TeamRank other) {
      return this.priority >= other.priority;
   }

   public static TeamRank parse(String value) {
      if (value == null) {
         return null;
      }

      String id = value.toLowerCase(Locale.ROOT).replace('í', 'i');

      for (TeamRank rank : values()) {
         if (rank.id.equals(id)) {
            return rank;
         }
      }

      return null;
   }
}
