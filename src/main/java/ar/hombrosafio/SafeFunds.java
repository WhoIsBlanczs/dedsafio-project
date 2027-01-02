package ar.hombrosafio;

import java.math.BigInteger;

public record SafeFunds(long red, long green, long blue) {
   private static final BigInteger HUNDRED = BigInteger.valueOf(100L);
   private static final BigInteger TEN_THOUSAND = BigInteger.valueOf(10000L);

   public SafeFunds(long red, long green, long blue) {
      if (red >= 0L && green >= 0L && green < 100L && blue >= 0L && blue < 100L) {
         this.red = red;
         this.green = green;
         this.blue = blue;
      } else {
         throw new IllegalArgumentException("Saldo inválido");
      }
   }

   public static SafeFunds ofRaw(long red, long green, long blue) {
      if (red >= 0L && green >= 0L && blue >= 0L) {
         return fromValue(BigInteger.valueOf(red).multiply(TEN_THOUSAND).add(BigInteger.valueOf(green).multiply(HUNDRED)).add(BigInteger.valueOf(blue)));
      } else {
         throw new IllegalArgumentException("Saldo negativo");
      }
   }

   public BigInteger value() {
      return BigInteger.valueOf(this.red).multiply(TEN_THOUSAND).add(BigInteger.valueOf(this.green).multiply(HUNDRED)).add(BigInteger.valueOf(this.blue));
   }

   public SafeFunds credit(long denomination, long count) {
      if (denomination > 0L && count >= 0L) {
         return fromValue(this.value().add(BigInteger.valueOf(denomination).multiply(BigInteger.valueOf(count))));
      } else {
         throw new IllegalArgumentException("Cantidad inválida");
      }
   }

   public SafeFunds debit(long denomination, long count) {
      if (denomination > 0L && count >= 0L) {
         return fromValue(this.value().subtract(BigInteger.valueOf(denomination).multiply(BigInteger.valueOf(count))));
      } else {
         throw new IllegalArgumentException("Cantidad inválida");
      }
   }

   public int available(long denomination, int maximum) {
      if (denomination > 0L && maximum >= 0) {
         return this.value().divide(BigInteger.valueOf(denomination)).min(BigInteger.valueOf(maximum)).intValueExact();
      } else {
         throw new IllegalArgumentException("Cantidad inválida");
      }
   }

   private static SafeFunds fromValue(BigInteger value) {
      if (value.signum() < 0) {
         throw new IllegalArgumentException("Saldo insuficiente");
      }

      BigInteger[] redAndRest = value.divideAndRemainder(TEN_THOUSAND);
      BigInteger[] greenAndBlue = redAndRest[1].divideAndRemainder(HUNDRED);
      return new SafeFunds(redAndRest[0].longValueExact(), greenAndBlue[0].longValueExact(), greenAndBlue[1].longValueExact());
   }
}
