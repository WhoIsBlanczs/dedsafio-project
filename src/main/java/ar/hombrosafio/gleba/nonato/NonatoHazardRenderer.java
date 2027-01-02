package ar.hombrosafio.gleba.nonato;

import ar.hombrosafio.space.Spaceflight;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.function.Consumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class NonatoHazardRenderer extends EntityRenderer<NonatoHazard, NonatoHazardRenderer.State> {
   public static final ResourceLocation VEINS = Spaceflight.id("textures/entity/nonato_fx_veins.png");
   public static final ResourceLocation FLESH = Spaceflight.id("textures/entity/nonato_fx_flesh.png");
   public static final ResourceLocation BILE = Spaceflight.id("textures/entity/nonato_fx_bile.png");
   public static final ResourceLocation GLOW = Spaceflight.id("textures/entity/nonato_fx_glow.png");
   public static final ResourceLocation SOLID = Spaceflight.id("textures/entity/nonato_fx_solid.png");
   static final int BLOOD = 16726540;
   static final int BRIGHT = 16747036;
   static final int HOT = 16771488;
   static final int BILE_DARK = 7309848;
   static final int BILE_LIT = 14084170;
   static final int PALE = 13162751;
   static final int SAFE = 5828808;
   private static final float Y = 0.09F;
   static final double TAU = Math.PI * 2;

   public NonatoHazardRenderer(Context context) {
      super(context);
      this.shadowRadius = 0.0F;
   }

   public NonatoHazardRenderer.State createRenderState() {
      return new NonatoHazardRenderer.State();
   }

   protected AABB getBoundingBoxForCulling(NonatoHazard e, float partial) {
      return e.getBoundingBox().inflate(130.0);
   }

   public void extractRenderState(NonatoHazard e, NonatoHazardRenderer.State s, float partial) {
      super.extractRenderState(e, s, partial);
      s.kind = e.kind();
      s.fuse = e.fuse();
      s.life = e.life();
      s.mask = e.mask();
      s.age = e.age(partial);
      s.a = e.a();
      s.b = e.b();
      Vec3 here = e.getPosition(partial);
      s.origin = e.origin().subtract(here);
      Entity target = e.level().getEntity(e.targetId());
      s.target = target == null ? null : target.getPosition(partial).add(0.0, target.getBbHeight() * 0.3, 0.0).subtract(here);
   }

   public void submit(NonatoHazardRenderer.State s, PoseStack p, SubmitNodeCollector n, CameraRenderState camera) {
      switch (s.kind) {
         case 0:
            ring(s, p, n);
            break;
         case 1:
            glob(s, p, n, camera);
            break;
         case 2:
            cord(s, p, n);
            break;
         case 3:
            wedges(s, p, n);
            break;
         case 4:
            scream(s, p, n, camera);
            break;
         case 5:
            shelter(s, p, n);
            break;
         case 6:
            wall(s, p, n);
            break;
         case 7:
            burst(s, p, n, camera);
            break;
         case 8:
            link(s, p, n);
      }

      super.submit(s, p, n, camera);
   }

   private static void ring(NonatoHazardRenderer.State s, PoseStack p, SubmitNodeCollector n) {
      float t = s.age - s.fuse;
      if (t < 0.0F) {
         float charge = 1.0F + t / s.fuse;
         float reach = s.a + charge * 54.0F;
         add(n, p, RenderTypes.eyes(VEINS), m -> {
            m.annulus(s.a - 1.5, s.a + 1.5, 0.0, Math.PI * 2, 72, 0.09F, fade(16747036, charge), fade(16747036, 0.0F), 1.0F, 1.0F, s.age * 0.02F);

            for (int line = 0; line < 28; line++) {
               double a = line * (Math.PI * 2) / 28.0 + Math.sin(line * 7.1) * 0.09;
               m.annulus(s.a, reach, a - 0.012, a + 0.012, 1, 0.09F, fade(16747036, charge * 0.9F), fade(16726540, 0.0F), 1.0F, 1.0F, 0.0F);
            }
         });
      } else {
         double r = s.a + s.b * t;
         float end = clamp((float)(74.0 - r) / 8.0F + 1.0F);
         float alpha = end;
         add(
            n,
            p,
            RenderTypes.entityTranslucent(VEINS),
            m -> {
               m.annulus(
                  Math.max(0.0, r - 9.0),
                  r - 1.6,
                  0.0,
                  Math.PI * 2,
                  120,
                  0.09F,
                  alpha(16726540, 0.0F),
                  alpha(16726540, 0.55F * alpha),
                  6.0F,
                  1.0F,
                  s.age * 0.03F
               );
               m.wave(r, 0.0, 1.5, 120, alpha(16747036, 0.85F * alpha), alpha(16726540, 0.0F), t * 0.2, 0.32, 12, s.age * 0.05F);
            }
         );
         add(n, p, RenderTypes.eyes(SOLID), m -> {
            m.annulus(r - 1.6, r, 0.0, Math.PI * 2, 120, 0.11F, fade(16747036, 0.15F * alpha), fade(16771488, alpha), 1.0F, 1.0F, 0.0F);
            m.annulus(r, r + 1.6, 0.0, Math.PI * 2, 120, 0.11F, fade(16771488, alpha), fade(16747036, 0.15F * alpha), 1.0F, 1.0F, 0.0F);
            m.wave(r, 0.0, 1.5, 120, fade(16771488, 0.95F * alpha), fade(16747036, 0.0F), t * 0.2, 0.32, 12, 0.0F);
         });
      }
   }

   private static void glob(NonatoHazardRenderer.State s, PoseStack p, SubmitNodeCollector n, CameraRenderState camera) {
      float radius = s.a;
      float t = clamp(s.age / s.fuse);
      if (!(s.age < s.fuse)) {
         float after = s.age - s.fuse;
         float left = clamp((s.life - s.age) / 30.0F);
         float puddle = s.b * (1.0F - (float)Math.pow(1.0F - clamp(after / 6.0F), 3.0));
         add(n, p, RenderTypes.entityTranslucent(BILE), m -> {
            m.annulus(0.0, puddle, 0.0, Math.PI * 2, 48, 0.09F, alpha(7309848, 0.9F * left), alpha(14084170, 0.8F * left), 2.0F, 1.0F, s.age * 0.012F);

            for (int bubble = 0; bubble < 12; bubble++) {
               double a = bubble * 2.399963;
               double d = (0.15 + 0.8 * (bubble * 0.618 % 1.0)) * puddle;
               float cycle = (s.age + bubble * 13) % 34.0F / 34.0F;
               float size = (float)Math.sin(cycle * Math.PI) * 0.5F * left;
               if (size > 0.04F) {
                  m.offset(Math.cos(a) * d, 0.1, Math.sin(a) * d);
                  m.sphere(size, 6, 8, alpha(14084170, 0.8F * left), s.age * 0.03F);
                  m.offset(0.0, 0.0, 0.0);
               }
            }
         });
         add(
            n,
            p,
            RenderTypes.eyes(SOLID),
            m -> m.annulus(puddle - 0.2, puddle + 0.2, 0.0, Math.PI * 2, 48, 0.11F, fade(14084170, 0.6F * left), fade(14084170, 0.6F * left), 1.0F, 1.0F, 0.0F)
         );
         if (after < 16.0F) {
            float k = after / 16.0F;
            float fall = 1.0F - k;
            add(n, p, RenderTypes.entityTranslucent(BILE), m -> {
               for (int drop = 0; drop < 26; drop++) {
                  double a = drop * 2.399963;
                  double speed = 0.45 + drop * 0.37 % 1.0 * 0.7;
                  double up = 0.7 + drop * 0.71 % 1.0 * 0.9;
                  m.offset(Math.cos(a) * after * speed, after * up - after * after * 0.06, Math.sin(a) * after * speed);
                  m.sphere(0.34F * fall + 0.08F, 6, 8, alpha(14084170, fall), 0.0F);
                  m.offset(0.0, 0.0, 0.0);
               }
            });
            add(
               n,
               p,
               RenderTypes.eyes(SOLID),
               m -> m.annulus(
                  Math.max(0.0, radius * k * 1.2 - 1.4),
                  radius * k * 1.2,
                  0.0,
                  Math.PI * 2,
                  48,
                  0.120000005F,
                  fade(16771488, 0.0F),
                  fade(16771488, fall),
                  1.0F,
                  1.0F,
                  0.0F
               )
            );
         }
      } else {
         add(
            n,
            p,
            RenderTypes.entityTranslucent(VEINS),
            m -> m.annulus(
               0.0, radius * t, 0.0, Math.PI * 2, 48, 0.09F, alpha(7309848, 0.35F + t * 0.4F), alpha(14084170, 0.55F + t * 0.3F), 3.0F, 1.0F, s.age * 0.02F
            )
         );
         add(
            n,
            p,
            RenderTypes.eyes(SOLID),
            m -> m.annulus(
               radius - 0.22, radius + 0.22, 0.0, Math.PI * 2, 48, 0.11F, fade(14084170, 0.8F + t * 0.2F), fade(14084170, 0.8F + t * 0.2F), 1.0F, 1.0F, 0.0F
            )
         );
         Vec3 from = s.origin;

         for (int trail = 0; trail < 7; trail++) {
            float at = Math.max(0.0F, t - trail * 0.022F);
            Vec3 pos = from.lerp(Vec3.ZERO, at).add(0.0, Math.sin(at * Math.PI) * 16.0, 0.0);
            float size = 1.5F - trail * 0.17F;
            float shade = 1.0F - trail * 0.13F;
            p.pushPose();
            p.translate(pos.x, pos.y, pos.z);
            add(n, p, RenderTypes.entityTranslucent(BILE), m -> m.sphere(size, 10, 12, alpha(14084170, shade), s.age * 0.03F));
            sprite(n, p, camera, GLOW, size * 2.6F, fade(14084170, 0.55F * shade));
            p.popPose();
         }
      }
   }

   private static void cord(NonatoHazardRenderer.State s, PoseStack p, SubmitNodeCollector n) {
      float radius = s.a;
      float t = clamp(s.age / s.fuse);
      boolean caught = (s.mask & 1) != 0;
      if (s.age < s.fuse) {
         add(
            n,
            p,
            RenderTypes.entityTranslucent(VEINS),
            m -> m.annulus(radius * (1.0F - t), radius, 0.0, Math.PI * 2, 40, 0.09F, alpha(16726540, 0.75F), alpha(16726540, 0.3F), 3.0F, 1.0F, s.age * 0.03F)
         );
         add(
            n,
            p,
            RenderTypes.eyes(SOLID),
            m -> m.annulus(radius - 0.2, radius + 0.2, 0.0, Math.PI * 2, 40, 0.11F, fade(16747036, 1.0F), fade(16747036, 1.0F), 1.0F, 1.0F, 0.0F)
         );
      } else {
         float after = s.age - s.fuse;
         if (caught && s.target != null) {
            Vec3 to = s.target;
            Vec3 from = s.origin;
            Vec3[] points = new Vec3[33];
            float[] sizes = new float[33];

            for (int i = 0; i <= 32; i++) {
               double f = i / 32.0;
               double sag = Math.sin(f * Math.PI) * -Math.min(5.0, Math.max(1.0, from.distanceTo(to) * 0.1));
               double whip = Math.sin(f * 16.0 - s.age * 0.5) * 0.22 * Math.sin(f * Math.PI);
               points[i] = from.lerp(to, f).add(whip, sag + whip, -whip);
               double lump = Math.pow(Math.max(0.0, Math.sin(f * 11.0 + s.age * 0.3)), 18.0);
               sizes[i] = (float)(0.34 + 0.5 * lump) * (float)Math.max(0.12, 1.15 - f * 1.05);
            }

            add(n, p, RenderTypes.entityCutout(FLESH), m -> m.tube(points, sizes, 8, -1, s.age * 0.03F));
         } else {
            float rise = (float)Math.sin(clamp(after / 18.0F) * Math.PI);
            Vec3[] points = new Vec3[13];
            float[] sizes = new float[13];

            for (int i = 0; i <= 12; i++) {
               double f = i / 12.0;
               points[i] = new Vec3(Math.sin(f * 5.0 + s.age * 0.5) * f * 1.1, f * 7.0 * rise, Math.cos(f * 4.0 + s.age * 0.4) * f * 1.1);
               sizes[i] = (float)(0.62 * (1.0 - f) + 0.05);
            }

            add(n, p, RenderTypes.entityCutout(FLESH), m -> m.tube(points, sizes, 8, -1, s.age * 0.03F));
         }
      }
   }

   private static void wedges(NonatoHazardRenderer.State s, PoseStack p, SubmitNodeCollector n) {
      float t = clamp(s.age / s.fuse);
      float inner = 16.0F;
      float outer = 74.0F;
      float blink = t > 0.75F && ((int)(s.age / 2.5F) & 1) == 0 ? 1.0F : 0.72F;

      for (int sector = 0; sector < 6; sector++) {
         if ((s.mask & 1 << sector) != 0) {
            double a0 = sector * (Math.PI * 2) / 6.0;
            double a1 = (sector + 1) * (Math.PI * 2) / 6.0;
            if (s.age < s.fuse) {
               double front = inner + (outer - inner) * t;
               add(n, p, RenderTypes.entityTranslucent(VEINS), m -> {
                  m.annulus(inner, outer, a0, a1, 20, 0.09F, alpha(16726540, 0.2F), alpha(16726540, 0.2F), 4.0F, 1.0F, 0.0F);
                  m.annulus(inner, front, a0, a1, 20, 0.1F, alpha(16726540, 0.75F * blink), alpha(16747036, 0.9F * blink), 4.0F, 1.0F, s.age * 0.015F);
               });
               add(n, p, RenderTypes.eyes(SOLID), m -> {
                  m.annulus(front - 0.5, front + 0.2, a0, a1, 20, 0.120000005F, fade(16771488, 0.0F), fade(16771488, 0.9F), 1.0F, 1.0F, 0.0F);
                  m.annulus(outer - 0.3, outer + 0.1, a0, a1, 20, 0.11F, fade(16747036, 1.0F), fade(16747036, 1.0F), 1.0F, 1.0F, 0.0F);
                  m.annulus(inner, outer, a0 - 0.008, a0 + 0.008, 1, 0.11F, fade(16747036, 1.0F), fade(16747036, 1.0F), 1.0F, 1.0F, 0.0F);
                  m.annulus(inner, outer, a1 - 0.008, a1 + 0.008, 1, 0.11F, fade(16747036, 1.0F), fade(16747036, 1.0F), 1.0F, 1.0F, 0.0F);
               });
            } else {
               float after = s.age - s.fuse;
               float left = clamp((s.life - s.age) / 14.0F);
               add(
                  n,
                  p,
                  RenderTypes.entityTranslucent(VEINS),
                  m -> m.annulus(inner, outer, a0, a1, 20, 0.09F, alpha(16726540, 0.85F * left), alpha(16747036, 0.8F * left), 4.0F, 1.0F, s.age * 0.02F)
               );
               float[] blood = new float[]{after};
               add(n, p, RenderTypes.eyes(VEINS), m -> {
                  for (int jet = 0; jet < 26; jet++) {
                     double a = a0 + (a1 - a0) * ((jet * 0.618 + 0.1) % 1.0);
                     double d = inner + (outer - inner) * Math.sqrt((jet * 0.381 + 0.05) % 1.0);
                     float delay = jet * 3 % 9;
                     float local = blood[0] - delay;
                     if (!(local <= 0.0F)) {
                        float height = (float)(Math.sin(clamp(local / 22.0F) * Math.PI) * (11 + jet * 5 % 9));
                        m.column(Math.cos(a) * d, Math.sin(a) * d, 0.42F + jet % 3 * 0.14F, height, fade(16771488, left), fade(16726540, 0.0F), s.age * 0.08F);
                     }
                  }
               });
            }
         }
      }
   }

   private static void scream(NonatoHazardRenderer.State s, PoseStack p, SubmitNodeCollector n, CameraRenderState camera) {
      if (!(s.age < s.fuse)) {
         float after = s.age - s.fuse;

         for (int shell = 0; shell < 3; shell++) {
            float local = after - shell * 4;
            if (!(local <= 0.0F)) {
               float r = local * 5.2F;
               float left = clamp(1.0F - local / 20.0F);
               if (!(left <= 0.0F)) {
                  add(n, p, RenderTypes.entityTranslucent(VEINS), m -> m.sphere(r, 18, 28, alpha(13162751, 0.34F * left), s.age * 0.02F));
                  add(n, p, RenderTypes.eyes(VEINS), m -> m.sphere(r * 1.01F, 18, 28, fade(13162751, 0.5F * left), -s.age * 0.02F));
               }
            }
         }

         sprite(n, p, camera, GLOW, 16.0F * clamp(1.0F - after / 9.0F) + 0.01F, fade(16771488, clamp(1.0F - after / 9.0F)));
      } else {
         float t = s.age / s.fuse;

         for (int ring = 0; ring < 4; ring++) {
            float phase = (s.age * 0.05F + ring * 0.25F) % 1.0F;
            float size = (1.0F - phase) * 26.0F + 1.0F;
            p.pushPose();
            p.rotate(camera.orientation);
            float width = 0.4F + (1.0F - phase) * 0.5F;
            add(n, p, RenderTypes.eyes(SOLID), m -> m.circle(size - width, size, 48, fade(13162751, 0.0F), fade(13162751, phase * t)));
            p.popPose();
         }

         sprite(n, p, camera, GLOW, 3.0F + t * t * 11.0F, fade(13162751, 0.35F + t * 0.6F));
      }
   }

   private static void shelter(NonatoHazardRenderer.State s, PoseStack p, SubmitNodeCollector n) {
      float in = clamp(s.age / 8.0F);
      float out = clamp((s.life - s.age) / 6.0F);
      float a = Math.min(in, out);
      float width = s.b;
      float length = s.a;
      float pulse = 0.7F + 0.3F * (float)Math.sin(s.age * 0.35);
      add(n, p, RenderTypes.eyes(SOLID), m -> m.strip(s.origin, length, width, 0.120000005F, fade(5828808, a * pulse), fade(5828808, a * 0.5F)));
   }

   private static void wall(NonatoHazardRenderer.State s, PoseStack p, SubmitNodeCollector n) {
      double r = NonatoHazard.wallRadius(s.age);
      float in = clamp(s.age / 12.0F);
      float out = clamp((s.life - s.age) / 14.0F);
      float a = Math.min(in, out);
      add(n, p, RenderTypes.entityCutout(FLESH), m -> m.wall(r, 0.0, 15.0F * a, 96, -1, s.age * 0.012F, s.age));
      add(n, p, RenderTypes.eyes(VEINS), m -> {
         m.wall(r - 0.7, 0.0, 15.0F * a, 96, fade(16726540, 0.55F), s.age * 0.012F, s.age);
         m.annulus(r, r + 9.0, 0.0, Math.PI * 2, 96, 0.09F, fade(16747036, 0.9F * a), fade(16726540, 0.0F), 8.0F, 1.0F, s.age * 0.02F);
      });
      add(n, p, RenderTypes.eyes(SOLID), m -> m.annulus(r - 0.5, r, 0.0, Math.PI * 2, 96, 0.11F, fade(16771488, a), fade(16771488, a), 1.0F, 1.0F, 0.0F));
   }

   private static void burst(NonatoHazardRenderer.State s, PoseStack p, SubmitNodeCollector n, CameraRenderState camera) {
      float t = clamp(s.age / s.life);
      float left = 1.0F - t;
      float scale = s.a;
      add(n, p, RenderTypes.eyes(VEINS), m -> {
         for (int jet = 0; jet < 44; jet++) {
            double a = jet * 2.399963;
            double d = 2.0 + jet * 0.618 % 1.0 * 9.0 * scale;
            float delay = jet % 12;
            float local = s.age - delay;
            if (!(local <= 0.0F)) {
               float height = (float)(Math.sin(clamp(local / 34.0F) * Math.PI) * (16 + jet * 7 % 18) * scale);
               m.column(Math.cos(a) * d, Math.sin(a) * d, 0.8F + jet % 3 * 0.3F, height, fade(16771488, left), fade(16726540, 0.0F), s.age * 0.08F);
            }
         }
      });
      float r = s.age * 1.8F * scale;
      add(
         n,
         p,
         RenderTypes.eyes(SOLID),
         m -> m.annulus(Math.max(0.0F, r - 3.0F), r, 0.0, Math.PI * 2, 96, 0.09F, fade(16771488, 0.0F), fade(16771488, left), 1.0F, 1.0F, 0.0F)
      );
   }

   private static void link(NonatoHazardRenderer.State s, PoseStack p, SubmitNodeCollector n) {
      if (s.target != null) {
         Vec3 from = s.origin;
         Vec3 to = s.target;
         Vec3[] points = new Vec3[25];
         float[] sizes = new float[25];

         for (int i = 0; i <= 24; i++) {
            double f = i / 24.0;
            points[i] = from.lerp(to, f).add(0.0, Math.sin(f * Math.PI) * -Math.min(3.0, from.distanceTo(to) * 0.08), 0.0);
            sizes[i] = 0.3F + 0.45F * (float)Math.pow(Math.max(0.0, Math.sin(f * 9.0 + s.age * 0.16)), 14.0);
         }

         add(n, p, RenderTypes.entityCutout(FLESH), m -> m.tube(points, sizes, 6, -1, s.age * 0.02F));
         add(n, p, RenderTypes.eyes(SOLID), m -> {
            m.tube(points, enlarged(sizes), 6, fade(16747036, 0.3F), 0.0F);

            for (int ix = 0; ix <= 24; ix++) {
               if (sizes[ix] > 0.45F) {
                  m.offset(points[ix].x, points[ix].y, points[ix].z);
                  m.sphere(sizes[ix] * 1.5F, 6, 8, fade(16771488, 0.9F), 0.0F);
                  m.offset(0.0, 0.0, 0.0);
               }
            }
         });
      }
   }

   static float clamp(float v) {
      return Math.clamp(v, 0.0F, 1.0F);
   }

   static int fade(int rgb, float f) {
      return alpha(rgb, f);
   }

   static int alpha(int rgb, float f) {
      return Math.round(clamp(f) * 255.0F) << 24 | rgb & 16777215;
   }

   static void add(SubmitNodeCollector n, PoseStack p, RenderType type, Consumer<NonatoHazardRenderer.Mesh> draw) {
      n.submitCustomGeometry(p, type, (pose, v) -> draw.accept(new NonatoHazardRenderer.Mesh(pose, v)));
   }

   private static float[] enlarged(float[] sizes) {
      float[] out = (float[])sizes.clone();

      for (int i = 0; i < out.length; i++) {
         out[i] *= 1.5F;
      }

      return out;
   }

   private static void sprite(SubmitNodeCollector n, PoseStack p, CameraRenderState camera, ResourceLocation texture, float size, int color) {
      if (!(size <= 0.0F)) {
         p.pushPose();
         p.rotate(camera.orientation);
         add(n, p, RenderTypes.eyes(texture), m -> m.sprite(size, color));
         p.popPose();
      }
   }

   public static final class Mesh {
      private final Pose pose;
      private final VertexConsumer v;
      private double ox;
      private double oy;
      private double oz;

      Mesh(Pose pose, VertexConsumer v) {
         this.pose = pose;
         this.v = v;
      }

      void offset(double x, double y, double z) {
         this.ox = x;
         this.oy = y;
         this.oz = z;
      }

      private void vertex(double x, double y, double z, float u, float w, int color, float nx, float ny, float nz) {
         this.v
            .addVertex(this.pose, (float)(x + this.ox), (float)(y + this.oy), (float)(z + this.oz))
            .setColor(color)
            .setUv(u, w)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(15728880)
            .setNormal(this.pose, nx, ny, nz);
      }

      private void face(double[] a, double[] b, double[] c, double[] d, int ca, int cb, int cc, int cd) {
         this.vertex(a[0], a[1], a[2], (float)a[3], (float)a[4], ca, 0.0F, 1.0F, 0.0F);
         this.vertex(b[0], b[1], b[2], (float)b[3], (float)b[4], cb, 0.0F, 1.0F, 0.0F);
         this.vertex(c[0], c[1], c[2], (float)c[3], (float)c[4], cc, 0.0F, 1.0F, 0.0F);
         this.vertex(d[0], d[1], d[2], (float)d[3], (float)d[4], cd, 0.0F, 1.0F, 0.0F);
      }

      private void both(double[] a, double[] b, double[] c, double[] d, int ca, int cb, int cc, int cd) {
         double u = Math.floor(Math.min(a[3], Math.min(b[3], Math.min(c[3], d[3]))));
         double w = Math.floor(Math.min(a[4], Math.min(b[4], Math.min(c[4], d[4]))));

         for (double[] corner : new double[][]{a, b, c, d}) {
            corner[3] -= u;
            corner[4] -= w;
         }

         this.face(a, b, c, d, ca, cb, cc, cd);
         this.face(d, c, b, a, cd, cc, cb, ca);
      }

      void annulus(double r0, double r1, double a0, double a1, int segments, float y, int inner, int outer, float repeat, float depth, float scroll) {
         if (!(r1 <= r0)) {
            for (int i = 0; i < segments; i++) {
               double p = a0 + (a1 - a0) * i / segments;
               double q = a0 + (a1 - a0) * (i + 1) / segments;
               float up = repeat * i / segments;
               float uq = repeat * (i + 1) / segments;
               this.both(
                  new double[]{Math.cos(p) * r0, y, Math.sin(p) * r0, up, scroll},
                  new double[]{Math.cos(p) * r1, y, Math.sin(p) * r1, up, scroll + depth},
                  new double[]{Math.cos(q) * r1, y, Math.sin(q) * r1, uq, scroll + depth},
                  new double[]{Math.cos(q) * r0, y, Math.sin(q) * r0, uq, scroll},
                  inner,
                  outer,
                  outer,
                  inner
               );
            }
         }
      }

      void circle(double r0, double r1, int segments, int inner, int outer) {
         if (!(r1 <= r0)) {
            for (int i = 0; i < segments; i++) {
               double p = (Math.PI * 2) * i / segments;
               double q = (Math.PI * 2) * (i + 1) / segments;
               this.both(
                  new double[]{Math.cos(p) * r0, Math.sin(p) * r0, 0.0, 0.5, 0.5},
                  new double[]{Math.cos(p) * r1, Math.sin(p) * r1, 0.0, 0.5, 0.5},
                  new double[]{Math.cos(q) * r1, Math.sin(q) * r1, 0.0, 0.5, 0.5},
                  new double[]{Math.cos(q) * r0, Math.sin(q) * r0, 0.0, 0.5, 0.5},
                  inner,
                  outer,
                  outer,
                  inner
               );
            }
         }
      }

      void wave(double r, double bottom, double top, int segments, int low, int high, double phase, double swell, int lobes, float scroll) {
         for (int i = 0; i < segments; i++) {
            double a = i * (Math.PI * 2) / segments;
            double b = (i + 1) * (Math.PI * 2) / segments;
            double ha = bottom + (top - bottom) * (1.0 + Math.sin(a * lobes + phase) * swell);
            double hb = bottom + (top - bottom) * (1.0 + Math.sin(b * lobes + phase) * swell);
            float u = 8.0F * i / segments;
            float w = 8.0F * (i + 1) / segments;
            this.both(
               new double[]{Math.cos(a) * r, bottom, Math.sin(a) * r, u, scroll},
               new double[]{Math.cos(a) * r, ha, Math.sin(a) * r, u, scroll + 0.2},
               new double[]{Math.cos(b) * r, hb, Math.sin(b) * r, w, scroll + 0.2},
               new double[]{Math.cos(b) * r, bottom, Math.sin(b) * r, w, scroll},
               low,
               high,
               high,
               low
            );
         }
      }

      void wall(double r, double bottom, double top, int segments, int color, float scroll, float time) {
         int rows = 5;

         for (int i = 0; i < segments; i++) {
            for (int row = 0; row < rows; row++) {
               double a = i * (Math.PI * 2) / segments;
               double b = (i + 1) * (Math.PI * 2) / segments;
               double y0 = bottom + (top - bottom) * row / rows;
               double y1 = bottom + (top - bottom) * (row + 1) / rows;
               double r00 = bulge(r, a, row, time);
               double r01 = bulge(r, a, row + 1, time);
               double r10 = bulge(r, b, row, time);
               double r11 = bulge(r, b, row + 1, time);
               float u0 = 16.0F * i / segments;
               float u1 = 16.0F * (i + 1) / segments;
               float v0 = row * 0.3F + scroll;
               float v1 = (row + 1) * 0.3F + scroll;
               this.both(
                  new double[]{Math.cos(a) * r00, y0, Math.sin(a) * r00, u0, v0},
                  new double[]{Math.cos(a) * r01, y1, Math.sin(a) * r01, u0, v1},
                  new double[]{Math.cos(b) * r11, y1, Math.sin(b) * r11, u1, v1},
                  new double[]{Math.cos(b) * r10, y0, Math.sin(b) * r10, u1, v0},
                  color,
                  color,
                  color,
                  color
               );
            }
         }
      }

      private static double bulge(double r, double a, int row, float time) {
         return r + Math.sin(a * 9.0 + row * 0.9 + time * 0.08) * 0.7 + Math.sin(a * 23.0 - row * 1.4 + time * 0.05) * 0.3 + row * row * 0.12;
      }

      void sphere(float r, int rows, int columns, int color, float scroll) {
         for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
               double t0 = Math.PI * y / rows;
               double t1 = Math.PI * (y + 1) / rows;
               double p0 = (Math.PI * 2) * x / columns;
               double p1 = (Math.PI * 2) * (x + 1) / columns;
               float u0 = 2.0F * x / columns;
               float u1 = 2.0F * (x + 1) / columns;
               float v0 = (float)y / rows + scroll;
               float v1 = (float)(y + 1) / rows + scroll;
               this.both(ball(r, t0, p0, u0, v0), ball(r, t1, p0, u0, v1), ball(r, t1, p1, u1, v1), ball(r, t0, p1, u1, v0), color, color, color, color);
            }
         }
      }

      private static double[] ball(float r, double t, double p, float u, float w) {
         return new double[]{Math.sin(t) * Math.cos(p) * r, Math.cos(t) * r, Math.sin(t) * Math.sin(p) * r, u, w};
      }

      void tube(Vec3[] points, float[] sizes, int sides, int color, float scroll) {
         Vec3 side = new Vec3(0.0, 1.0, 0.01);

         for (int i = 0; i < points.length - 1; i++) {
            Vec3 dir = points[i + 1].subtract(points[i]);
            if (!(dir.lengthSqr() < 1.0E-6)) {
               dir = dir.normalize();
               Vec3 a = dir.cross(side);
               if (a.lengthSqr() < 1.0E-5) {
                  a = dir.cross(new Vec3(1.0, 0.0, 0.0));
               }

               a = a.normalize();
               Vec3 b = dir.cross(a).normalize();
               Vec3 next = i + 2 < points.length ? points[i + 2].subtract(points[i + 1]) : dir;
               if (next.lengthSqr() < 1.0E-6) {
                  next = dir;
               }

               next = next.normalize();
               Vec3 c = next.cross(side);
               if (c.lengthSqr() < 1.0E-5) {
                  c = next.cross(new Vec3(1.0, 0.0, 0.0));
               }

               c = c.normalize();
               Vec3 d = next.cross(c).normalize();

               for (int s = 0; s < sides; s++) {
                  double p = (Math.PI * 2) * s / sides;
                  double q = (Math.PI * 2) * (s + 1) / sides;
                  float u0 = (float)s / sides;
                  float u1 = (float)(s + 1) / sides;
                  float v0 = i * 0.18F + scroll;
                  float v1 = (i + 1) * 0.18F + scroll;
                  this.both(
                     ring(points[i], a, b, sizes[i], p, u0, v0),
                     ring(points[i + 1], c, d, sizes[i + 1], p, u0, v1),
                     ring(points[i + 1], c, d, sizes[i + 1], q, u1, v1),
                     ring(points[i], a, b, sizes[i], q, u1, v0),
                     color,
                     color,
                     color,
                     color
                  );
               }
            }
         }
      }

      private static double[] ring(Vec3 c, Vec3 a, Vec3 b, float r, double t, float u, float w) {
         Vec3 o = c.add(a.scale(Math.cos(t) * r)).add(b.scale(Math.sin(t) * r));
         return new double[]{o.x, o.y, o.z, u, w};
      }

      void column(double x, double z, float width, float height, int low, int high, float scroll) {
         if (!(height <= 0.05F)) {
            for (int side = 0; side < 2; side++) {
               double dx = side == 0 ? width : 0.0;
               double dz = side == 0 ? 0.0 : width;
               this.both(
                  new double[]{x - dx, 0.0, z - dz, 0.0, scroll},
                  new double[]{x - dx * 0.15, height, z - dz * 0.15, 0.0, scroll + 0.6},
                  new double[]{x + dx * 0.15, height, z + dz * 0.15, 0.3, scroll + 0.6},
                  new double[]{x + dx, 0.0, z + dz, 0.3, scroll},
                  low,
                  high,
                  high,
                  low
               );
            }
         }
      }

      void strip(Vec3 dir, float length, float width, float y, int near, int far) {
         double angle = Math.atan2(dir.z, dir.x);
         double cx = Math.cos(angle);
         double cz = Math.sin(angle);
         double nx = -cz * width;
         double nz = cx * width;
         this.both(
            new double[]{nx, y, nz, 0.0, 0.0},
            new double[]{cx * length + nx, y, cz * length + nz, 0.0, 1.0},
            new double[]{cx * length - nx, y, cz * length - nz, 1.0, 1.0},
            new double[]{-nx, y, -nz, 1.0, 0.0},
            near,
            far,
            far,
            near
         );
      }

      void sprite(float size, int color) {
         double s = size / 2.0F;
         this.both(
            new double[]{-s, -s, 0.0, 0.0, 1.0},
            new double[]{-s, s, 0.0, 0.0, 0.0},
            new double[]{s, s, 0.0, 1.0, 0.0},
            new double[]{s, -s, 0.0, 1.0, 1.0},
            color,
            color,
            color,
            color
         );
      }
   }

   public static final class State extends EntityRenderState {
      int kind;
      int fuse;
      int life;
      int mask;
      float age;
      float a;
      float b;
      Vec3 origin = Vec3.ZERO;
      Vec3 target;
   }
}
