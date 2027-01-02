package ar.hombrosafio;

import ar.hombrosafio.RouletteFx.Mesh;
import ar.hombrosafio.RouletteFx.Profile;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import ar.hombrosafio.compat.cliente.RenderPipelines;
import net.minecraft.resources.ResourceLocation;

final class RouletteBrillo {
   static final RouletteBrillo.Flapper NEEDLE = new RouletteBrillo.Flapper();
   private static final Mesh MESH = new Mesh();
   static final float BLEED = 7.5F;
   static final float START = 6.0F;
   static final float STOP = 185.0F;
   static final float SETTLE = 193.0F;
   static final float FLASH = 201.0F;
   static final float FLOOD = 217.5F;
   static final float FLIP = 1.75F;
   static final float EXIT = 257.0F;
   private static final double OVERSHOOT = 0.055;
   private static final Profile PROFILE = new Profile(6.0F, 185.0F, u -> (1.0 - Math.exp(-u * 179.0 / 3.5)) * Math.pow(1.0 - u, 0.85));
   private static final float R_SECTOR = 212.0F;
   private static final float R_RIM = 241.5F;
   private static final float R_LIGHTS = 226.5F;
   private static final int LIGHTS = 32;
   private static final int SPARKLES = 18;
   static final int[] PALETTE = new int[]{15208506, 15276004, 10164451, 3808740, 1638368, 2621207, 15988238, 16095760};
   private static final int[] DRAW_ORDER = new int[]{1, 2, 3, 4, 5, 6, 7, 0};

   static double angle(RoulettePayload state, float t) {
      if (t <= 6.0F) {
         return 0.0;
      }

      double off = (RouletteFx.rnd(state.sequence(), 0, 91) - 0.5) * 0.3;
      double f = 75.398224F - state.chosen().ordinal() * Math.PI / 4.0 + off;
      return t < 185.0F ? (f + 0.055) * PROFILE.at(t) : f + 0.055 * (1.0F - RouletteFx.smooth((t - 185.0F) / 8.0F));
   }

   static void render(GuiGraphicsExtractor g, RoulettePayload state, float t) {
      if (!(t >= 278.0F)) {
         RouletteColor color = state.chosen();
         int chosen = PALETTE[color.ordinal()];
         float w = g.guiWidth();
         float h = g.guiHeight();
         double angle = angle(state, t);
         double omega = Math.abs(angle(state, t + 0.25F) - angle(state, t - 0.25F)) / 0.5;
         int picked = Math.floorMod((int)Math.round(-angle / (Math.PI / 4)), 8);
         float s = scale(t) * life(t);
         float whiteUnder = t < 7.5F ? 1.0F : 0.0F;
         float whiteOver = whiteOver(t);
         float lineA = 1.0F - RouletteFx.smooth((t - 8.5F) / 4.0F);
         float pointerIn = RouletteFx.smooth((t - 5.0F) / 1.5F);
         float pointerDrop = -70.0F * (1.0F - RouletteFx.outBack((t - 5.0F) / 5.0F, 1.6F));
         float pointerWhite = Math.max(1.0F - RouletteFx.smooth((t - 9.0F) / 3.5F), whiteOver);
         float lightsA = RouletteFx.smooth((t - 11.0F) / 6.0F);
         float haloA = 0.42F * RouletteFx.smooth((t - 9.0F) / 6.0F);
         boolean orb = t >= 268.0F;
         g.pose().pushMatrix();
         float sc = Math.min(h * 0.535F, w * 0.5F) / 483.0F;
         g.pose().translate(w / 2.0F, h / 2.0F);
         g.pose().scale(sc, sc);
         float bloom = bloom(t);
         if (bloom > 0.0F) {
            int tint = !orb && !(t >= 257.0F) ? 16777215 : RouletteFx.mix(16777215, chosen, 0.25F);
            float d = 652.05F * Math.max(s, 0.3F);
            RouletteFx.glow(g, 0.0F, 0.0F, d, RouletteFx.argb(bloom, tint));
            RouletteFx.sprite(g, "fx/glow", 128, 128, 0.0F, 0.0F, d * 0.82F, d * 0.82F, 0.0F, RouletteFx.argb(0.55F * bloom, tint), false);
         }

         if (t < 1.6F) {
            float r = 16.0F * RouletteFx.outCubic(t / 1.2F);
            RouletteFx.glow(g, 0.0F, 0.0F, r * 7.0F, RouletteFx.white(0.9F));
            RouletteFx.sprite(g, "brillo/disc", 512, 512, 0.0F, 0.0F, r * 2.1F, r * 2.1F, 0.0F, RouletteFx.white(1.0F), false);
            g.pose().popMatrix();
         } else if (orb) {
            float fade = 1.0F - RouletteFx.smooth((t - 273.5F) / 3.5F);
            float d = 483.0F * s;
            RouletteFx.glow(g, 0.0F, 0.0F, d * 2.4F, RouletteFx.argb(0.9F * fade, RouletteFx.mix(16777215, chosen, 0.2F)));
            RouletteFx.sprite(
               g,
               "brillo/disc",
               512,
               512,
               0.0F,
               0.0F,
               d * 1.02F,
               d * 1.02F,
               0.0F,
               RouletteFx.argb(fade, RouletteFx.mix(16777215, chosen, 0.12F * (1.0F - RouletteFx.smooth((t - 270.0F) / 3.0F)))),
               false
            );
            RouletteFx.glow(g, 0.0F, 0.0F, d * 0.9F, RouletteFx.white(0.8F * fade));
            g.pose().popMatrix();
         } else {
            g.pose().scale(s, s);
            if (haloA > 0.0F) {
               RouletteFx.sprite(
                  g,
                  "brillo/halo",
                  512,
                  512,
                  0.0F,
                  0.0F,
                  600.0F,
                  600.0F,
                  0.0F,
                  RouletteFx.argb(
                     haloA * (1.0F + 0.6F * flashGlow(t)),
                     t >= 217.5F ? RouletteFx.mix(16773312, chosen, 0.45F * RouletteFx.smooth((t - 217.5F) / 12.0F)) : 16773312
                  ),
                  true
               );
            }

            g.pose().pushMatrix();
            g.pose().rotate((float)angle);
            double smear = Math.min(0.4, omega * 0.5);
            int n = smear < 0.015 ? 1 : Math.min(16, (int)Math.ceil(smear / 0.025) + 1);

            for (int i = 0; i < n; i++) {
               float back = n == 1 ? 0.0F : (float)(smear * i / (n - 1));
               RouletteFx.sprite(g, "brillo/wheel", 512, 512, 0.0F, 0.0F, 512.0F, 512.0F, -back, RouletteFx.white(1.0F / (i + 1)), false);
            }

            flood(g, state, t);
            sparkles(g, state, t, (float)(1.0 - Math.clamp(omega / 0.22, 0.0, 1.0)));
            if (t < 15.6F) {
               entryWhite(g, t);
            }

            g.pose().popMatrix();
            RouletteFx.sprite(g, "brillo/rim", 512, 512, 0.0F, 0.0F, 512.0F, 512.0F, 0.0F, RouletteFx.white(1.0F), false);
            float rimWhite = t < 7.5F ? 0.0F : 1.0F - RouletteFx.smooth((t - 8.0F) / 4.0F);
            if (rimWhite > 0.0F) {
               annulus(g, 211.0F, 241.9F, RouletteFx.white(rimWhite));
            }

            if (whiteUnder > 0.0F) {
               RouletteFx.sprite(g, "brillo/disc", 512, 512, 0.0F, 0.0F, 512.0F, 512.0F, 0.0F, RouletteFx.white(whiteUnder), false);
            }

            if (lineA > 0.0F) {
               g.pose().pushMatrix();
               g.pose().rotate((float)angle);
               outlines(g, t, lineA);
               g.pose().popMatrix();
            }

            lights(g, t, lightsA, chosen);
            RouletteFx.sprite(g, "brillo/hub", 256, 256, 0.0F, 0.0F, 80.0F, 80.0F, 0.0F, RouletteFx.white(1.0F), false);
            double pos = angle / (Math.PI / 4) + 0.5;
            double frac = pos - Math.floor(pos);
            float bend = NEEDLE.update(t, pos, omega);
            if (pointerIn > 0.0F) {
               g.pose().pushMatrix();
               g.pose().translate(0.0F, -231.0F + pointerDrop);
               g.pose().rotate(bend);
               float gold = pointerIn * Math.min(1.0F, (1.0F - pointerWhite) * 3.0F);
               if (gold > 0.0F) {
                  g.blit(
                     RenderPipelines.GUI_TEXTURED,
                     RouletteFx.tex("brillo/pointer_" + RouletteColor.values()[picked].command),
                     -40,
                     -36,
                     0.0F,
                     0.0F,
                     80,
                     112,
                     80,
                     112,
                     RouletteFx.white(gold)
                  );
                  int other = frac > 0.5 ? Math.floorMod(picked - 1, 8) : Math.floorMod(picked + 1, 8);
                  float mixA = 0.5F * RouletteFx.smooth((float)(frac > 0.5 ? (frac - 0.82) / 0.18 : (0.18 - frac) / 0.18));
                  if (mixA > 0.0F) {
                     g.blit(
                        RenderPipelines.GUI_TEXTURED,
                        RouletteFx.tex("brillo/pointer_" + RouletteColor.values()[other].command),
                        -40,
                        -36,
                        0.0F,
                        0.0F,
                        80,
                        112,
                        80,
                        112,
                        RouletteFx.white(gold * mixA)
                     );
                  }
               }

               if (pointerWhite > 0.0F) {
                  g.blit(
                     RenderPipelines.GUI_TEXTURED,
                     RouletteFx.tex("brillo/pointer_white"),
                     -40,
                     -36,
                     0.0F,
                     0.0F,
                     80,
                     112,
                     80,
                     112,
                     RouletteFx.argb(pointerWhite * pointerIn, t >= 257.0F ? RouletteFx.mix(16777215, chosen, 0.15F) : 16777215)
                  );
               }

               g.pose().popMatrix();
            }

            if (whiteOver > 0.0F) {
               RouletteFx.sprite(
                  g,
                  "brillo/disc",
                  512,
                  512,
                  0.0F,
                  0.0F,
                  512.0F,
                  512.0F,
                  0.0F,
                  RouletteFx.argb(whiteOver, t >= 257.0F ? RouletteFx.mix(16777215, chosen, 0.18F) : 16777215),
                  false
               );
            }

            float fg = flashGlow(t);
            if (fg > 0.0F) {
               RouletteFx.glow(g, 0.0F, 0.0F, 640.0F, RouletteFx.white(0.55F * fg));
            }

            g.pose().popMatrix();
         }
      }
   }

   static float scale(float t) {
      if (t < 1.2F) {
         return 0.1F;
      } else if (t < 3.2F) {
         return 0.12F + 1.13F * RouletteFx.outExpo((t - 1.2F) / 2.0F);
      } else if (t < 12.0F) {
         return 1.25F - 0.25F * RouletteFx.inOutCubic((t - 3.2F) / 8.8F);
      } else if (t < 257.0F) {
         return 1.0F;
      } else if (t < 260.5F) {
         return 1.0F - 0.4F * RouletteFx.inOutCubic((t - 257.0F) / 3.5F);
      } else if (t < 263.5F) {
         return 0.6F;
      } else if (t < 266.5F) {
         return 0.6F + 0.6F * RouletteFx.outCubic((t - 263.5F) / 3.0F);
      } else if (t < 269.5F) {
         return 1.2F - 0.05F * RouletteFx.smooth((t - 266.5F) / 3.0F);
      } else {
         return t < 273.5F ? 1.15F - 0.75F * RouletteFx.inCubic((t - 269.5F) / 4.0F) : 0.4F - 0.3F * RouletteFx.smooth((t - 273.5F) / 3.5F);
      }
   }

   static float life(float t) {
      float v = 1.0F;
      if (t > 12.0F && t < 36.0F) {
         v += (float)(-0.01 * Math.exp(-(t - 15.6) / 8.0) * Math.sin(Math.PI * (t - 15.6) / 4.0)) * RouletteFx.smooth((t - 12.0F) / 1.6F);
      }

      v += kick(t - 204.0F, 0.048F, 0.18F, 0.63F);

      for (int j = 1; j < 8; j++) {
         v += kick(t - (217.5F + (j - 1) * 1.75F), j % 2 == 1 ? 0.045F : -0.03F, 0.3F, 1.1F);
      }

      float end = 230.0F;
      v += kick(t - end, 0.068F, 0.2F, 0.7F);
      return v + 0.018F * RouletteFx.smooth((t - end) / 6.0F) * (1.0F - RouletteFx.smooth((t - 257.0F) / 3.0F));
   }

   private static float kick(float tau, float a, float lambda, float omega) {
      return !(tau <= 0.0F) && !(tau > 40.0F) ? a * (float)(Math.exp(-lambda * tau) * Math.sin(omega * tau)) : 0.0F;
   }

   private static float whiteOver(float t) {
      if (t >= 200.2F && t < 212.0F) {
         if (t < 201.0F) {
            return RouletteFx.smooth((t - 200.2F) / 0.8F);
         } else {
            return t < 202.6F ? 1.0F : 1.0F - RouletteFx.smooth((t - 202.6F) / 8.4F);
         }
      } else if (t >= 259.5F) {
         return t < 263.5F ? 0.55F * RouletteFx.smooth((t - 259.5F) / 4.0F) : 0.55F + 0.42F * RouletteFx.smooth((t - 263.5F) / 3.0F);
      } else {
         return 0.0F;
      }
   }

   private static float flashGlow(float t) {
      if (t < 200.2F || t > 215.0F) {
         return 0.0F;
      } else {
         return t < 201.0F ? RouletteFx.smooth((t - 200.2F) / 0.8F) : (float)Math.exp(-(t - 201.0F) / 4.5);
      }
   }

   private static float bloom(float t) {
      if (t < 12.0F) {
         return 0.95F * (1.0F - RouletteFx.smooth((t - 6.0F) / 5.0F));
      } else {
         return t >= 262.0F ? 0.85F * RouletteFx.smooth((t - 262.0F) / 4.0F) : 0.0F;
      }
   }

   private static void flood(GuiGraphicsExtractor g, RoulettePayload state, float t) {
      if (!(t < 215.75F)) {
         int k = state.chosen().ordinal();
         ResourceLocation solid = RouletteFx.tex("brillo/solid_" + state.chosen().command);
         int chosen = PALETTE[state.chosen().ordinal()];

         for (int j = 0; j < 8; j++) {
            int sector = (k + j) % 8;
            float start = 217.5F + (j - 1) * 1.75F;
            float a = j == 0 ? 1.0F : RouletteFx.smooth((t - start) / 2.2F);
            if (a > 0.0F) {
               MESH.clear();
               wedge(sector, 0.0F, 214.0F, RouletteFx.white(a), true);
               MESH.submit(g, solid, false);
            }

            float pop = (t - start) / 6.0F;
            if (pop > 0.0F && pop < 1.0F) {
               float p = (float)Math.sin(pop * Math.PI) * (1.0F - pop * 0.4F);
               RouletteFx.sprite(
                  g,
                  "fx/sector",
                  512,
                  512,
                  0.0F,
                  0.0F,
                  512.0F,
                  512.0F,
                  sector * (float) Math.PI / 4.0F,
                  RouletteFx.argb(0.42F * p, RouletteFx.mix(chosen, 16777215, 0.3F)),
                  true
               );
            }
         }
      }
   }

   private static void sparkles(GuiGraphicsExtractor g, RoulettePayload state, float t, float calm) {
      if (!(calm <= 0.0F) && !(t < 14.0F)) {
         float hold = t >= 217.5F ? 1.4F : 1.0F;

         for (int i = 0; i < 18; i++) {
            float r = 60.0F + 140.0F * RouletteFx.rnd(17L, i, 1);
            float a = (float)(RouletteFx.rnd(17L, i, 2) * Math.PI * 2.0);
            float rate = 0.1F + 0.08F * RouletteFx.rnd(17L, i, 3);
            float phase = RouletteFx.rnd(17L, i, 4) * 6.3F;
            float tw = (float)Math.pow(Math.max(0.0, Math.sin(t * rate + phase)), 8.0) * calm * hold;
            if (!(tw < 0.02F)) {
               float x = (float)(r * Math.sin(a));
               float y = (float)(-r * Math.cos(a));
               float size = 9.0F + 7.0F * RouletteFx.rnd(17L, i, 5);
               RouletteFx.glow(g, x, y, size * 2.6F, RouletteFx.white(0.32F * tw));
               RouletteFx.sprite(g, "fx/spark", 11, 11, x, y, size * tw, size * tw, t * 0.05F, RouletteFx.white(Math.min(1.0F, tw * 1.2F)), true);
            }
         }
      }
   }

   private static void entryWhite(GuiGraphicsExtractor g, float t) {
      MESH.clear();

      for (int j = 0; j < 8; j++) {
         float a = t < 7.5F ? 1.0F : 1.0F - RouletteFx.smooth((t - (7.5F + j * 0.45F)) / 4.5F);
         if (a > 0.0F) {
            wedge(DRAW_ORDER[j], 0.0F, 214.0F, RouletteFx.white(a), false);
         }
      }

      MESH.submit(g, null, false);
   }

   private static void outlines(GuiGraphicsExtractor g, float t, float alpha) {
      MESH.clear();
      float half = 1.8F;

      for (int j = 0; j < 8; j++) {
         float a = RouletteFx.smooth((t - (2.2F + j * 0.85F)) / 0.7F) * alpha;
         if (!(a <= 0.0F)) {
            int c = RouletteFx.argb(a * 0.95F, 6973560);
            int sector = DRAW_ORDER[j];
            double a0 = (sector - 0.5) * Math.PI / 4.0;
            double a1 = (sector + 0.5) * Math.PI / 4.0;
            radial(a1, 27.0F, 212.0F, half, c);
            if (j == 0) {
               radial(a0, 27.0F, 212.0F, half, c);
            }

            for (int i = 0; i < 8; i++) {
               double b0 = a0 + (a1 - a0) * i / 8.0;
               double b1 = a0 + (a1 - a0) * (i + 1) / 8.0;
               quadPolar(b0, b1, 212.0F - half, 212.0F + half, c);
            }
         }
      }

      MESH.submit(g, null, false);
   }

   private static void lights(GuiGraphicsExtractor g, float t, float alpha, int chosen) {
      if (!(alpha <= 0.0F)) {
         for (int i = 0; i < 32; i++) {
            double a = (i + 0.5) * 2.0 * Math.PI / 32.0;
            float x = (float)(226.5 * Math.sin(a));
            float y = (float)(-226.5 * Math.cos(a));
            int tint = 16770976;
            float b;
            if (t < 185.0F) {
               b = 0.55F + 0.45F * (float)Math.pow(0.5 + 0.5 * Math.cos(i * 2 * Math.PI / 8.0 - t * 0.3), 3.0);
            } else if (t < 201.0F) {
               b = 0.75F;
            } else if (t < 217.5F) {
               b = 0.75F + 0.25F * (float)Math.exp(-(t - 201.0F) / 5.0F);
            } else {
               b = 0.55F + 0.45F * (float)Math.cos(Math.PI * (t - 217.5F) / 6.0 + Math.PI * (i % 2));
               tint = RouletteFx.mix(16770976, RouletteFx.mix(chosen, 16777215, 0.35F), RouletteFx.smooth((t - 217.5F) / 10.0F));
            }

            b *= alpha;
            RouletteFx.sprite(g, "fx/glow", 128, 128, x, y, 32.0F, 14.0F, (float)a, RouletteFx.argb(0.6F * b, tint), true);
            RouletteFx.sprite(g, "fx/glow", 128, 128, x, y, 17.0F, 6.0F, (float)a, RouletteFx.argb(0.95F * b, RouletteFx.mix(tint, 16777215, 0.6F)), false);
         }
      }
   }

   private static void wedge(int sector, float r0, float r1, int color, boolean textured) {
      double a0 = (sector - 0.5) * Math.PI / 4.0;
      double a1 = (sector + 0.5) * Math.PI / 4.0;
      int segs = 10;

      for (int i = 0; i < segs; i++) {
         double b0 = a0 + (a1 - a0) * i / segs;
         double b1 = a0 + (a1 - a0) * (i + 1) / segs;
         quadPolar(b0, b1, r0, r1, color);
      }
   }

   private static void quadPolar(double b0, double b1, float r0, float r1, int c) {
      float x0 = (float)(r0 * Math.sin(b0));
      float y0 = (float)(-r0 * Math.cos(b0));
      float x1 = (float)(r0 * Math.sin(b1));
      float y1 = (float)(-r0 * Math.cos(b1));
      float x2 = (float)(r1 * Math.sin(b1));
      float y2 = (float)(-r1 * Math.cos(b1));
      float x3 = (float)(r1 * Math.sin(b0));
      float y3 = (float)(-r1 * Math.cos(b0));
      MESH.quad(x0, y0, u(x0), u(y0), c, x1, y1, u(x1), u(y1), c, x2, y2, u(x2), u(y2), c, x3, y3, u(x3), u(y3), c);
   }

   private static float u(float units) {
      return (units + 256.0F) / 512.0F;
   }

   private static void radial(double a, float r0, float r1, float half, int c) {
      float sx = (float)Math.sin(a);
      float sy = (float)(-Math.cos(a));
      float px = -sy * half;
      float py = sx * half;
      MESH.quad(
         sx * r0 - px,
         sy * r0 - py,
         0.0F,
         0.0F,
         c,
         sx * r0 + px,
         sy * r0 + py,
         0.0F,
         0.0F,
         c,
         sx * r1 + px,
         sy * r1 + py,
         0.0F,
         0.0F,
         c,
         sx * r1 - px,
         sy * r1 - py,
         0.0F,
         0.0F,
         c
      );
   }

   private static void annulus(GuiGraphicsExtractor g, float r0, float r1, int c) {
      MESH.clear();

      for (int i = 0; i < 96; i++) {
         quadPolar(i * 2 * Math.PI / 96.0, (i + 1) * 2 * Math.PI / 96.0, r0, r1, c);
      }

      MESH.submit(g, null, false);
   }

   private RouletteBrillo() {
   }

   static final class Flapper {
      private float angle;
      private float velocity;
      private float lastT = -1.0F;
      private double lastPos;

      void reset() {
         this.angle = this.velocity = 0.0F;
         this.lastT = -1.0F;
      }

      float update(float t, double pos, double omega) {
         if (!(this.lastT < 0.0F) && !(t < this.lastT) && !(t - this.lastT > 10.0F)) {
            float elapsed = t - this.lastT;
            double from = this.lastPos;
            this.lastT = t;
            this.lastPos = pos;
            int steps = Math.max(1, (int)Math.ceil(elapsed / 0.1F));
            float dt = elapsed / steps / 20.0F;

            for (int i = 1; i <= steps; i++) {
               double p = from + (pos - from) * i / steps;
               double prev = from + (pos - from) * (i - 1) / steps;
               if (Math.floor(p) != Math.floor(prev)) {
                  this.velocity = this.velocity - (float)Math.min(12.0, 16.0 * omega);
               }

               double toNext = 1.0 - (p - Math.floor(p));
               float hold = toNext < 0.3 ? -0.32F * (float)(1.0 - toNext / 0.3) : 0.0F;
               float acc = -700.0F * this.angle - 10.0F * this.velocity;
               if (this.angle > hold) {
                  acc -= 2500.0F * (this.angle - hold);
               }

               this.velocity += acc * dt;
               this.angle = this.angle + this.velocity * dt;
               if (this.angle < -0.45F) {
                  this.angle = -0.45F;
                  this.velocity = Math.max(0.0F, this.velocity) * 0.3F;
               }
            }

            return this.angle;
         } else {
            this.lastT = t;
            this.lastPos = pos;
            this.angle = this.velocity = 0.0F;
            return 0.0F;
         }
      }
   }
}
