package ar.hombrosafio.gulag;

public final class CocinaPapa {
   public static final int R = 35;
   public static final int LADO = 71;
   public static final int ALTO = 25;
   public static final int MESA = 6;
   public static final int REPISA = 12;
   public static final String[] PALETA = new String[]{
      "air",
      "concrete:white",
      "concrete:light_gray",
      "concrete:gray",
      "concrete:black",
      "concrete:red",
      "concrete:orange",
      "concrete:yellow",
      "concrete:lime",
      "concrete:green",
      "concrete:cyan",
      "concrete:light_blue",
      "concrete:blue",
      "concrete:purple",
      "concrete:magenta",
      "concrete:pink",
      "concrete:brown",
      "glass:light_blue",
      "glass:white",
      "glass:red",
      "wool:white",
      "wool:red",
      "wool:light_blue",
      "terracotta:white",
      "terracotta:brown",
      "terracotta:light_blue",
      "smooth_quartz",
      "iron_block",
      "gold_block",
      "smooth_stone",
      "polished_andesite",
      "polished_deepslate",
      "polished_blackstone",
      "coal_block",
      "oak_planks",
      "spruce_planks",
      "dark_oak_planks",
      "bookshelf",
      "sea_lantern",
      "ochre_froglight",
      "shroomlight",
      "packed_mud",
      "terracotta:yellow",
      "oak_stairs:north",
      "oak_stairs:south",
      "oak_stairs:east",
      "oak_stairs:west",
      "spruce_stairs:north",
      "spruce_stairs:south",
      "spruce_stairs:east",
      "spruce_stairs:west"
   };
   private final byte[] v = new byte[126025];
   private static CocinaPapa unica;

   public static synchronized CocinaPapa plano() {
      if (unica == null) {
         unica = new CocinaPapa();
         unica.hacer();
      }

      return unica;
   }

   private static byte id(String var0) {
      for (int var1 = 0; var1 < PALETA.length; var1++) {
         if (PALETA[var1].equals(var0)) {
            return (byte)var1;
         }
      }

      throw new IllegalArgumentException(var0);
   }

   public int en(int var1, int var2, int var3) {
      return var1 >= -35 && var1 <= 35 && var3 >= -35 && var3 <= 35 && var2 >= 0 && var2 < 25 ? this.v[(var2 * 71 + var3 + 35) * 71 + var1 + 35] : 0;
   }

   private void p(int var1, int var2, int var3, String var4) {
      if (var1 >= -35 && var1 <= 35 && var3 >= -35 && var3 <= 35 && var2 >= 0 && var2 < 25) {
         this.v[(var2 * 71 + var3 + 35) * 71 + var1 + 35] = id(var4);
      }
   }

   private void caja(int var1, int var2, int var3, int var4, int var5, int var6, String var7) {
      for (int var8 = var2; var8 <= var5; var8++) {
         for (int var9 = var3; var9 <= var6; var9++) {
            for (int var10 = var1; var10 <= var4; var10++) {
               this.p(var10, var8, var9, var7);
            }
         }
      }
   }

   private void disco(int var1, int var2, int var3, double var4, String var6) {
      int var7 = (int)var4 + 1;

      for (int var8 = -var7; var8 <= var7; var8++) {
         for (int var9 = -var7; var9 <= var7; var9++) {
            if (var9 * var9 + var8 * var8 <= var4 * var4) {
               this.p(var1 + var9, var2, var3 + var8, var6);
            }
         }
      }
   }

   private void aro(int var1, int var2, int var3, double var4, double var6, String var8) {
      int var9 = (int)var4 + 1;

      for (int var10 = -var9; var10 <= var9; var10++) {
         for (int var11 = -var9; var11 <= var9; var11++) {
            int var12 = var11 * var11 + var10 * var10;
            if (var12 <= var4 * var4 && var12 > var6 * var6) {
               this.p(var1 + var11, var2, var3 + var10, var8);
            }
         }
      }
   }

   private void bola(double var1, double var3, double var5, double var7, double var9, double var11, String var13) {
      for (int var14 = 0; var14 < 25; var14++) {
         for (int var15 = -35; var15 <= 35; var15++) {
            for (int var16 = -35; var16 <= 35; var16++) {
               double var17 = (var16 - var1) / var7;
               double var19 = (var14 - var3) / var9;
               double var21 = (var15 - var5) / var11;
               if (var17 * var17 + var19 * var19 + var21 * var21 <= 1.0) {
                  this.p(var16, var14, var15, var13);
               }
            }
         }
      }
   }

   private static int m(int var0, int var1) {
      return Math.floorMod(var0, var1);
   }

   private void hacer() {
      for (int var1 = -35; var1 <= 35; var1++) {
         for (int var2 = -35; var2 <= 35; var2++) {
            boolean var3 = m(var1, 8) == 4 && m(var2, 8) == 4;
            this.p(var1, 0, var2, var3 ? "sea_lantern" : (m(Math.floorDiv(var1, 4) + Math.floorDiv(var2, 4), 2) == 0 ? "smooth_quartz" : "concrete:light_blue"));
            this.p(var1, 24, var2, var3 ? "sea_lantern" : "concrete:white");
            if (Math.max(Math.abs(var1), Math.abs(var2)) == 35) {
               int var4 = Math.abs(var1) == 35 ? var2 : var1;

               for (int var5 = 1; var5 < 24; var5++) {
                  this.p(
                     var1,
                     var5,
                     var2,
                     var5 == 11
                        ? "concrete:orange"
                        : (
                           var5 < 11
                              ? (m(var4 + var5 / 2 * 2, 4) < 2 ? "terracotta:white" : "concrete:white")
                              : (m(var4, 10) == 5 ? "concrete:yellow" : "terracotta:yellow")
                        )
                  );
               }
            }
         }
      }

      this.encimeras();
      this.cocina();
      this.fregadero();
      this.nevera();
      this.mesa();
      this.puentes();
      this.rampas();
      this.repisa();
      this.suelo();
      this.paredes();
   }

   private void mueble(int var1, int var2, int var3, int var4, String var5) {
      for (int var6 = var1; var6 <= var3; var6++) {
         for (int var7 = var2; var7 <= var4; var7++) {
            this.p(var6, 6, var7, m(var6, 6) == 3 && m(var7, 6) == 3 ? "ochre_froglight" : "polished_andesite");
            if (var6 == var1 && var1 > -34 || var6 == var3 && var3 < 34 || var7 == var2 && var2 > -34 || var7 == var4 && var4 < 34) {
               for (int var8 = 1; var8 < 6; var8++) {
                  this.p(var6, var8, var7, var5);
               }
            }
         }
      }
   }

   private void encimeras() {
      this.mueble(-34, -34, 34, -25, "spruce_planks");
      this.mueble(-34, -34, -25, 34, "spruce_planks");
      this.mueble(25, -34, 34, 34, "spruce_planks");
      this.mueble(-34, 27, 34, 34, "dark_oak_planks");
      this.caja(-34, 1, -34, 34, 5, -26, "air");
      this.caja(-34, 1, -34, -26, 5, 34, "air");
      this.caja(26, 1, -34, 34, 5, 34, "air");
      this.caja(-34, 1, 28, 34, 5, 34, "air");

      for (int var1 = -24; var1 <= 24; var1++) {
         for (int var2 = 0; var2 < 4; var2++) {
            int var3 = var2 != 0 && var2 != 3 ? (var2 == 1 ? -25 : 25) : var1;
            byte var4 = (byte)(var2 == 0 ? -25 : (var2 == 3 ? 27 : var1));
            int var5 = m(var1, 12);
            if (var5 >= 4 && var5 <= 7) {
               for (int var9 = 1; var9 <= 4; var9++) {
                  this.p(var3, var9, var4, "air");
               }
            } else if (var5 != 1 && var5 != 10) {
               if (var5 == 3 || var5 == 8) {
                  for (int var6 = 1; var6 < 6; var6++) {
                     this.p(var3, var6, var4, "smooth_quartz");
                  }
               }
            } else {
               this.p(var3, 3, var4, "gold_block");
            }
         }
      }

      for (byte var7 = -24; var7 <= 24; var7 += 12) {
         String var8 = m(var7, 24) == 0 ? "concrete:lime" : "concrete:magenta";
         this.caja(var7, 1, -31, var7 + 1, 3, -30, var8);
         this.caja(-31, 1, var7, -30, 3, var7 + 1, var8);
         this.caja(30, 1, var7, 31, 3, var7 + 1, var8);
      }
   }

   private void cocina() {
      this.caja(-15, 6, -34, 15, 6, -25, "polished_blackstone");
      this.caja(-15, 5, -25, 15, 5, -25, "iron_block");

      for (byte var1 = -13; var1 <= 13; var1 += 5) {
         this.p(var1, 5, -25, "concrete:red");
      }

      for (int[] var4 : new int[][]{{-9, -30}, {2, -30}, {11, -30}}) {
         this.disco(var4[0], 6, var4[1], 4.3, "concrete:black");
         this.aro(var4[0], 6, var4[1], 3.4, 2.3, "shroomlight");
         this.disco(var4[0], 6, var4[1], 1.2, "shroomlight");
      }

      this.disco(-9, 6, -30, 4.6, "polished_deepslate");
      this.aro(-9, 7, -30, 4.9, 4.1, "polished_deepslate");
      this.disco(-9, 6, -30, 2.9, "concrete:white");
      this.p(-7, 6, -27, "concrete:white");
      this.disco(-9, 7, -30, 1.1, "concrete:yellow");
      this.caja(-10, 7, -26, -8, 7, -25, "air");
      this.disco(11, 6, -30, 3.6, "concrete:orange");

      for (int var6 = 7; var6 <= 9; var6++) {
         this.aro(11, var6, -30, 3.9, 3.0, "iron_block");
      }

      this.caja(10, 7, -27, 12, 9, -26, "air");
      this.p(10, 7, -31, "concrete:lime");
      this.p(12, 7, -30, "concrete:red");

      for (int var7 = 15; var7 < 24; var7++) {
         int var9 = Math.max(0, 19 - var7);
         this.caja(-7 - var9, var7, -34, 7 + var9, var7, -29 + var9 / 2, var7 == 15 ? "concrete:gray" : "iron_block");
      }

      for (byte var8 = -9; var8 <= 9; var8 += 6) {
         this.p(var8, 15, -31, "ochre_froglight");
      }
   }

   private void fregadero() {
      this.caja(-34, 1, -10, -26, 2, 4, "smooth_quartz");
      this.caja(-34, 3, -10, -26, 5, 4, "smooth_quartz");
      this.caja(-33, 4, -9, -27, 6, 3, "air");
      this.caja(-33, 3, -9, -27, 3, 3, "concrete:light_blue");
      this.caja(-31, 3, -4, -29, 3, -2, "sea_lantern");
      this.p(-30, 3, -3, "iron_block");

      for (int var1 = 0; var1 < 2; var1++) {
         this.caja(-33, 4, -9 + var1, -27, 5 - var1, -9 + var1, "iron_block");
         this.caja(-33, 4, 3 - var1, -27, 5 - var1, 3 - var1, "iron_block");
      }

      this.bola(-32.0, 4.0, -1.0, 1.6, 1.4, 1.6, "wool:white");
      this.p(-28, 4, -5, "wool:white");
      this.caja(-34, 7, -4, -33, 13, -2, "iron_block");
      this.caja(-34, 13, -4, -29, 14, -2, "iron_block");
      this.caja(-30, 11, -4, -29, 12, -2, "iron_block");
      this.caja(-34, 9, -6, -33, 10, -5, "concrete:red");
      this.caja(-34, 9, -1, -33, 10, 0, "concrete:blue");
      String[] var10 = new String[]{"concrete:white", "concrete:light_blue", "concrete:pink"};

      for (int var2 = 0; var2 < 3; var2++) {
         int var3 = 11 + var2 * 4;

         for (int var4 = 7; var4 <= 12; var4++) {
            for (int var5 = -34; var5 <= -29; var5++) {
               double var6 = var5 + 31.5;
               double var8 = var4 - 9.5;
               if (var6 * var6 + var8 * var8 <= 9.5) {
                  this.p(var5, var4, var3, var10[var2]);
               }
            }
         }
      }
   }

   private void nevera() {
      this.caja(25, 1, -24, 34, 20, -9, "iron_block");
      this.caja(26, 1, -23, 34, 19, -10, "air");
      this.caja(26, 0, -23, 33, 0, -10, "smooth_quartz");
      this.caja(26, 6, -23, 34, 6, -10, "concrete:white");
      this.caja(26, 13, -23, 34, 13, -10, "glass:light_blue");

      for (byte var1 = -21; var1 <= -12; var1 += 3) {
         this.p(33, 6, var1, "sea_lantern");
         this.p(33, 0, var1, "sea_lantern");
         this.p(33, 19, var1, "sea_lantern");
      }

      this.caja(25, 1, -22, 25, 5, -11, "air");
      this.caja(25, 7, -22, 25, 18, -11, "air");
      this.caja(28, 7, -24, 31, 10, -24, "air");
      this.caja(28, 7, -9, 31, 10, -9, "air");
      this.caja(28, 1, -24, 31, 4, -24, "air");
      this.caja(28, 1, -9, 31, 4, -9, "air");
      this.caja(18, 1, -24, 24, 20, -24, "iron_block");
      this.caja(18, 9, -23, 18, 13, -23, "gold_block");
      this.caja(20, 1, -24, 22, 4, -24, "air");
      this.caja(32, 7, -22, 34, 11, -20, "concrete:white");
      this.caja(32, 9, -22, 34, 9, -20, "concrete:blue");
      this.caja(33, 12, -21, 33, 12, -21, "concrete:red");

      for (int var2 = 0; var2 < 4; var2++) {
         this.caja(31 + var2, 7, -14, 34, 7 + var2, -12, "concrete:yellow");
      }

      this.p(32, 8, -12, "air");
      this.p(34, 9, -12, "air");
      this.bola(33.0, 2.4, -17.0, 1.9, 1.9, 1.9, "concrete:red");
      this.p(33, 4, -17, "concrete:green");
      this.bola(32.5, 15.0, -16.0, 2.0, 1.6, 2.6, "concrete:lime");
   }

   private void mesa() {
      for (int var1 = -11; var1 <= 11; var1++) {
         for (int var2 = -8; var2 <= 8; var2++) {
            boolean var3 = Math.abs(var1) == 11 || Math.abs(var2) == 8;
            this.p(
               var1,
               6,
               var2,
               Math.abs(var2) <= 5 && !var3 ? (m(Math.floorDiv(var1, 2) + Math.floorDiv(var2, 2), 2) == 0 ? "wool:red" : "wool:white") : "oak_planks"
            );
            if (var3) {
               this.p(var1, 5, var2, "spruce_planks");
            }
         }
      }

      for (int var4 : new int[]{-10, 9}) {
         for (int var8 : new int[]{-7, 6}) {
            this.caja(var4, 1, var8, var4 + 1, 5, var8 + 1, "oak_planks");
         }
      }

      for (byte var10 = -8; var10 <= 8; var10 += 8) {
         for (byte var14 = -4; var14 <= 4; var14 += 8) {
            this.p(var10, 6, var14, "ochre_froglight");
         }
      }

      this.disco(6, 6, 2, 3.8, "concrete:white");
      this.aro(6, 6, 2, 3.8, 2.9, "concrete:light_blue");
      this.bola(5.2, 8.3, 2.0, 2.7, 2.3, 2.2, "packed_mud");
      this.bola(7.4, 8.1, 2.0, 2.3, 2.0, 1.8, "packed_mud");
      this.caja(5, 10, 1, 7, 10, 2, "concrete:yellow");
      this.p(7, 9, 3, "concrete:yellow");
      this.p(5, 9, 0, "concrete:yellow");
      this.p(6, 9, 3, "concrete:yellow");
      this.p(6, 8, 4, "concrete:yellow");

      for (int var11 = 7; var11 <= 11; var11++) {
         this.aro(-7, var11, -5, 2.3, 1.2, "glass:light_blue");
      }

      for (int var12 = 7; var12 <= 9; var12++) {
         this.disco(-7, var12, -5, 1.2, "concrete:orange");
      }

      this.caja(-3, 7, 4, -2, 9, 5, "concrete:light_gray");
      this.caja(-3, 10, 4, -2, 10, 5, "iron_block");
      this.caja(0, 19, 0, 0, 23, 0, "concrete:black");
      this.disco(0, 18, 0, 2.3, "concrete:red");
      this.disco(0, 17, 0, 3.6, "concrete:red");
      this.disco(0, 16, 0, 4.6, "concrete:red");
      this.disco(0, 16, 0, 3.4, "ochre_froglight");
   }

   private void puentes() {
      this.caja(-10, 6, -26, -8, 6, -9, "polished_deepslate");
      this.caja(-9, 6, -24, -9, 6, -10, "concrete:gray");
      this.caja(-10, 6, -12, -8, 6, -12, "concrete:red");
      this.caja(12, 6, 2, 24, 6, 4, "iron_block");

      for (int var1 = 18; var1 <= 24; var1++) {
         this.p(var1, 6, 2, "iron_block");
         this.p(var1, 6, 6, "iron_block");
         this.p(var1, 6, 0, "iron_block");
      }

      this.caja(17, 6, 0, 18, 6, 6, "iron_block");
      this.caja(-24, 6, -3, -12, 6, -1, "iron_block");
      this.caja(-15, 6, -3, -12, 6, -1, "dark_oak_planks");
      this.p(-13, 6, -2, "gold_block");
      this.caja(-6, 6, 9, -4, 6, 26, "oak_planks");
      this.disco(-5, 6, 22, 3.4, "spruce_planks");
      this.disco(-5, 6, 22, 2.2, "oak_planks");
   }

   private void rampas() {
      for (int var1 = 1; var1 <= 6; var1++) {
         this.rampa(14, var1, -18 - var1, 4, true, "spruce_stairs:north", "dark_oak_planks");
         this.rampa(-22, var1, -18 - var1, 4, true, "spruce_stairs:north", "dark_oak_planks");
         this.rampa(16, var1, 20 + var1, 4, true, "spruce_stairs:south", "dark_oak_planks");
         this.rampa(-20, var1, 20 + var1, 4, true, "spruce_stairs:south", "dark_oak_planks");
         this.rampa(-18 - var1, var1, 8, 4, false, "oak_stairs:west", "oak_planks");
         this.rampa(18 + var1, var1, 11, 4, false, "oak_stairs:east", "oak_planks");
         this.rampa(2, var1, 15 - var1, 4, true, "oak_stairs:north", "oak_planks");
         this.rampa(4, var1, -15 + var1, 4, true, "oak_stairs:south", "oak_planks");
      }
   }

   private void rampa(int var1, int var2, int var3, int var4, boolean var5, String var6, String var7) {
      for (int var8 = 0; var8 < var4; var8++) {
         int var9 = var5 ? var1 + var8 : var1;
         int var10 = var5 ? var3 : var3 + var8;

         for (int var11 = 1; var11 < var2; var11++) {
            this.p(var9, var11, var10, var7);
         }

         this.p(var9, var2, var10, var6);
      }
   }

   private void repisa() {
      this.caja(-23, 12, 31, 23, 12, 34, "dark_oak_planks");

      for (byte var1 = -20; var1 <= 20; var1 += 8) {
         this.p(var1, 12, 33, "ochre_froglight");
      }

      String[] var8 = new String[]{"concrete:red", "concrete:blue", "concrete:green", "concrete:purple", "concrete:orange"};

      for (byte var2 = -1; var2 <= 1; var2 += 2) {
         for (int var3 = 1; var3 <= 5; var3++) {
            for (int var4 = 0; var4 < 2; var4++) {
               int var5 = var2 * (34 - var3 * 2 - var4 + 1);

               for (int var6 = 30; var6 <= 34; var6++) {
                  for (int var7 = 1; var7 <= var3; var7++) {
                     this.p(var5, 6 + var7, var6, var6 == 30 && var7 < var3 ? "concrete:white" : var8[(var7 + (var2 > 0 ? 2 : 0)) % 5]);
                  }
               }
            }
         }
      }

      String[] var9 = new String[]{"concrete:lime", "concrete:orange", "concrete:red", "concrete:yellow"};

      for (int var10 = 0; var10 < 4; var10++) {
         int var12 = -15 + var10 * 10;
         this.caja(var12, 13, 33, var12 + 1, 15, 34, var9[var10]);
         this.caja(var12, 16, 33, var12 + 1, 16, 34, "concrete:brown");
      }

      for (byte var11 = -12; var11 <= 10; var11 += 11) {
         this.caja(var11, 7, 33, var11 + 3, 9, 34, m(var11, 2) == 0 ? "wool:light_blue" : "wool:red");
      }
   }

   private void suelo() {
      this.caja(-20, 1, 14, -12, 5, 19, "concrete:white");
      this.caja(-20, 1, 15, -12, 4, 18, "air");
      this.caja(-18, 5, 14, -15, 5, 19, "concrete:blue");
      this.caja(-18, 3, 14, -15, 3, 14, "concrete:blue");
      this.caja(-18, 3, 19, -15, 3, 19, "concrete:blue");
      this.disco(-9, 0, 17, 2.6, "concrete:white");
      this.p(-11, 0, 15, "concrete:white");

      for (int var1 = 1; var1 <= 7; var1++) {
         this.disco(-17, var1, -10, 2.7, var1 != 1 && var1 != 7 ? (var1 == 4 ? "concrete:white" : "concrete:red") : "iron_block");
      }

      this.bola(16.0, 2.6, -8.0, 2.7, 2.3, 2.7, "concrete:red");
      this.p(16, 5, -8, "concrete:green");
      this.p(17, 5, -8, "concrete:green");
      this.p(15, 5, -8, "concrete:green");
      this.bola(10.0, 1.9, 19.0, 2.6, 1.7, 1.8, "concrete:yellow");

      for (int var5 = 0; var5 < 6; var5++) {
         this.caja(-3 + var5, 1, -20, 3, 1 + var5 / 2, -17, "concrete:yellow");
      }

      this.p(3, 2, -19, "concrete:orange");
      this.p(1, 1, -17, "concrete:orange");
      this.p(3, 2, -17, "concrete:orange");
      this.caja(17, 1, -15, 18, 2, -14, "smooth_quartz");
      this.p(19, 1, -15, "smooth_quartz");
      this.caja(-19, 1, 3, -18, 2, 4, "smooth_quartz");

      for (int[] var4 : new int[][]{{12, 12}, {14, 15}, {-13, 9}, {-15, 24}, {19, 0}, {21, 17}, {-22, -14}, {9, -20}, {0, 20}, {-3, 23}}) {
         this.p(var4[0], 1, var4[1], "concrete:lime");
      }
   }

   private void paredes() {
      for (int var1 = -24; var1 <= 24; var1++) {
         for (int var2 = 13; var2 <= 22; var2++) {
            if (Math.abs(Math.abs(var1) - 14) <= 8) {
               int var3 = Math.abs(var1) - 14;
               boolean var4 = Math.abs(var3) == 8 || var2 == 13 || var2 == 22 || var3 == 0;
               this.p(
                  -35,
                  var2,
                  var1,
                  var4
                     ? "smooth_quartz"
                     : (var2 <= 15 ? "concrete:lime" : (m(var1 * 7 + var2 * 3, 11) < 2 && var2 > 18 ? "concrete:white" : "concrete:light_blue"))
               );
            }
         }
      }

      for (int var5 = -2; var5 <= 2; var5++) {
         for (int var10 = 0; var10 < 5; var10++) {
            if (var5 * var5 + (var10 - 2) * (var10 - 2) <= 5) {
               this.p(-35, 17 + var10 - 1, 18 + var5, "ochre_froglight");
            }
         }
      }

      for (int var6 = -7; var6 <= 7; var6++) {
         for (int var11 = -6; var11 <= 6; var11++) {
            int var12 = var6 * var6 + var11 * var11;
            if (var12 <= 38) {
               this.p(35, 17 + var11, 12 + var6, var12 > 27 ? "concrete:black" : "concrete:white");
            }
         }
      }

      for (int var7 = 0; var7 <= 4; var7++) {
         this.p(35, 17 + var7, 12, "concrete:black");
      }

      for (int var8 = 0; var8 <= 3; var8++) {
         this.p(35, 17, 12 + var8, "concrete:red");
      }

      this.caja(29, 7, 20, 33, 11, 25, "concrete:red");
      this.caja(29, 7, 20, 33, 7, 25, "iron_block");
      this.caja(30, 11, 21, 30, 13, 24, "terracotta:brown");
      this.caja(32, 11, 21, 32, 13, 24, "terracotta:brown");
      this.p(29, 9, 20, "gold_block");
      this.caja(30, 7, -4, 34, 7, 0, "concrete:black");
      this.caja(33, 8, -4, 34, 13, 0, "concrete:black");
      this.caja(30, 13, -4, 34, 14, 0, "concrete:black");
      this.disco(31, 8, -2, 1.2, "concrete:brown");
      this.disco(31, 9, -2, 1.2, "concrete:brown");
      this.p(34, 11, -2, "concrete:red");
      this.caja(20, 6, -32, 24, 6, -27, "oak_planks");
      this.disco(22, 7, -30, 1.3, "concrete:orange");

      for (int var9 = 0; var9 < 3; var9++) {
         this.caja(-22 + var9 * 3, 7, -34, -21 + var9 * 3, 9 + var9, -33, new String[]{"concrete:cyan", "concrete:yellow", "concrete:pink"}[var9]);
      }
   }
}
