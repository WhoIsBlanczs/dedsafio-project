package dev.qumara.ofidia;

public enum OfidiaState {
   INTRO,
   IDLE,
   ROAR,
   LUNGE,
   GRAB,
   MOUTH,
   ABYSS_HUG,
   SPIRAL,
   PROJECTILE,
   STORM,
   FURY,
   DEAD;

   public static OfidiaState of(int value) {
      OfidiaState[] states = values();
      return states[Math.max(0, Math.min(states.length - 1, value))];
   }
}
