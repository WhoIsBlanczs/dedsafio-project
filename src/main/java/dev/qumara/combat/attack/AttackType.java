package dev.qumara.combat.attack;

import java.util.function.Supplier;

public enum AttackType {
   SLAM(SlamAttack::new, 60) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return !(n < 3.2) && !(n > 9.5) ? (n < 7.0 ? 6 : 4) : 0;
      }
   },
   SWEEP(SweepAttack::new, 80) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return !(n < 2.2) && !(n > 7.2) ? 5 + phase : 0;
      }
   },
   TONGUE(TongueAttack::new, 100) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return !(n < 3.5) && !(n > 9.5) ? 5 : 0;
      }
   },
   ROOTS(RootsAttack::new, 160) {
      @Override
      public int weight(double d, int players, int phase) {
         return 3 + Math.min(players - 1, 2) + (d / 7.8F > 12.0 ? 1 : 0);
      }
   },
   GARDEN(GardenAttack::new, 520) {
      @Override
      public int weight(double d, int players, int phase) {
         return d / 7.8F > 9.0 ? 5 : 2 + Math.min(players - 1, 2);
      }
   },
   VINE(VineAttack::new, 120) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return n > 12.0 ? 6 : (n > 6.0 ? 4 : 2);
      }
   },
   SLAM_BOTH(SlamBothAttack::new, 220) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return !(n < 3.0) && !(n > 9.0) ? 3 + phase : 0;
      }
   },
   ROOT_WAVE(RootWaveAttack::new, 200) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return !(n < 3.0) && !(n > 14.0) ? 4 : 0;
      }
   },
   CYCLONE(CycloneAttack::new, 360) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return (phase >= 1 || players >= 6) && !(n > 8.0) ? 5 + phase : 0;
      }
   },
   BARRIDO(BarridoAttack::new, 300) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return !(n > 6.2) ? 6 + phase + Math.min(players - 1, 2) : 0;
      }
   },
   DEVOUR(DevourAttack::new, 420) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return !(n < 2.0) && !(n > 14.0) ? 3 + (n > 9.0 ? 2 : 0) : 0;
      }
   },
   THORN_RAIN(ThornRainAttack::new, 300) {
      @Override
      public int weight(double d, int players, int phase) {
         return 3 + Math.min(players - 1, 2) + phase;
      }
   },
   TONGUE_FAN(TongueFanAttack::new, 260) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return phase >= 1 && !(n < 4.0) && !(n > 9.5) ? 5 : 0;
      }
   },
   ROAR(RoarAttack::new, 400) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return n < 9.0 ? 3 : 1;
      }
   },
   GRIP_THROW(() -> new GripAttack(false), 340) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return !(n < 1.8) && !(n > 6.2) ? 5 + phase : 0;
      }
   },
   GRIP_SLAM(() -> new GripAttack(true), 420) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return phase >= 1 && !(n < 1.8) && !(n > 6.2) ? 6 + phase : 0;
      }
   },
   POISON_SPIT(PoisonSpitAttack::new, 220) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return !(n < 2.5) && !(n > 12.0) ? 5 + phase : 0;
      }
   },
   POISON_CLOUD(PoisonCloudAttack::new, 500) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return n < 9.0 ? 3 + phase : 1;
      }
   },
   POISON_BREATH(PoisonBreathAttack::new, 380) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return !(n < 1.5) && !(n > 9.0) ? 4 + phase : 0;
      }
   },
   DRAG(DragAttack::new, 330) {
      @Override
      public int weight(double d, int players, int phase) {
         double n = d / 7.8F;
         return !(n < 1.4) && !(n > 7.5) ? 6 + phase : 0;
      }
   },
   VENOM_RAIN(VenomRainAttack::new, 400) {
      @Override
      public int weight(double d, int players, int phase) {
         return 3 + Math.min(players - 1, 2) + phase;
      }
   };

   private final Supplier<BossAttack> factory;
   public final int cooldownTicks;

   private AttackType(Supplier<BossAttack> f, int cd) {
      this.factory = f;
      this.cooldownTicks = cd;
   }

   public BossAttack create() {
      return this.factory.get();
   }

   public abstract int weight(double var1, int var3, int var4);

   public boolean area() {
      return this == ROOTS
         || this == GARDEN
         || this == THORN_RAIN
         || this == CYCLONE
         || this == BARRIDO
         || this == ROAR
         || this == ROOT_WAVE
         || this == POISON_CLOUD
         || this == VENOM_RAIN;
   }
}
