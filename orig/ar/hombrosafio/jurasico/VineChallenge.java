package ar.hombrosafio.jurasico;

import java.util.UUID;

public final class VineChallenge {
   public static final int REQUIRED_PRESSES = 24;
   private final UUID id = UUID.randomUUID();
   private final int letter;
   private int presses;
   private int lastSequence;
   private long lastPressTick = Long.MIN_VALUE;

   public VineChallenge(int letter) {
      if (letter >= 65 && letter <= 90) {
         this.letter = letter;
      } else {
         throw new IllegalArgumentException("Expected A-Z");
      }
   }

   public boolean press(UUID session, int submittedLetter, int sequence, long tick) {
      if (this.id.equals(session) && submittedLetter == this.letter && sequence > this.lastSequence && !this.complete()) {
         this.lastSequence = sequence;
         if (tick <= this.lastPressTick) {
            return false;
         }

         this.lastPressTick = tick;
         this.presses++;
         return true;
      } else {
         return false;
      }
   }

   public UUID id() {
      return this.id;
   }

   public int letter() {
      return this.letter;
   }

   public int presses() {
      return this.presses;
   }

   public boolean complete() {
      return this.presses >= 24;
   }
}
