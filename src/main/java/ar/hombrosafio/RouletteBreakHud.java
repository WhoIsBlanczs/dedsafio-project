package ar.hombrosafio;

import ar.hombrosafio.RouletteBreak.Payload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public final class RouletteBreakHud {
   static final float[][] SHARDS = new float[][]{
      {-3.1F, -48.0F},
      {36.9F, -38.1F},
      {73.1F, 0.3F},
      {40.3F, 41.2F},
      {-0.0F, 89.5F},
      {-44.2F, 46.8F},
      {-47.0F, -0.1F},
      {-42.5F, -43.1F},
      {-24.7F, -153.7F},
      {35.0F, -147.5F},
      {83.4F, -132.1F},
      {128.1F, -90.0F},
      {163.7F, -31.3F},
      {165.3F, 33.5F},
      {134.2F, 86.0F},
      {91.0F, 130.2F},
      {36.4F, 175.0F},
      {-31.3F, 173.1F},
      {-85.8F, 138.9F},
      {-131.4F, 94.3F},
      {-150.7F, 31.6F},
      {-151.5F, -28.3F},
      {-133.3F, -91.2F},
      {-87.4F, -133.5F}
   };
   static final float[][] RIM = new float[][]{{138.3F, -176.8F}, {210.0F, -16.4F}, {167.8F, 149.5F}, {-62.2F, 179.0F}, {-223.0F, 34.2F}, {-102.8F, -154.9F}};
   private static final double W0 = RouletteColor.RED.angle(60.5F, 218) - RouletteColor.RED.angle(59.5F, 218);
   private static final double KW = 7.4074074E-4F;
   private static final float GRAVITY = 3.4F;
   static final int[] CRACKS = new int[]{105, 126, 139};
   private static Payload state = new Payload(0L, -1);
   private static long originNanos;
   private static double lastElapsed;
   private static SoundInstance sound;

   private RouletteBreakHud() {
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(Payload.TYPE, (payload, context) -> context.client().execute(() -> receive(payload, context.client())));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         state = new Payload(0L, -1);
         stopSound(client);
      });
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette_break"), (g, delta) -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && state.active()) {
            lastElapsed = Math.max(lastElapsed, elapsed());
            render(g, (float)lastElapsed);
         }
      });
   }

   public static boolean active() {
      return state.active();
   }

   static double elapsed() {
      return state.active() ? Math.max(lastElapsed, (System.nanoTime() - originNanos) / 5.0E7) : 0.0;
   }

   private static void receive(Payload payload, Minecraft mc) {
      long now = System.nanoTime();
      if (!payload.active()) {
         if (state.active() && elapsed() < 180.0) {
            stopSound(mc);
         }

         state = payload;
      } else {
         if (state.active() && payload.sequence() == state.sequence()) {
            originNanos = Math.min(originNanos, now - payload.elapsed() * 50000000L);
         } else {
            originNanos = now - payload.elapsed() * 50000000L;
            lastElapsed = payload.elapsed();
            stopSound(mc);
            if (payload.elapsed() < 10) {
               sound = new SimpleSoundInstance(
                  ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette.break"),
                  SoundSource.PLAYERS,
                  1.0F,
                  1.0F,
                  RandomSource.create(),
                  false,
                  0,
                  Attenuation.NONE,
                  0.0,
                  0.0,
                  0.0,
                  true
               );
               mc.getSoundManager().play(sound);
            }
         }

         state = payload;
      }
   }

   private static void stopSound(Minecraft mc) {
      if (sound != null) {
         mc.getSoundManager().stop(sound);
         sound = null;
      }
   }

   static double angle(float t) {
      if (t <= 60.0F) {
         return RouletteColor.RED.angle(t, 218);
      }

      double tau = t - 60.0F;
      return RouletteColor.RED.angle(60.0F, 218) + W0 * (tau + 7.4074074E-4F * tau * tau * tau / 3.0);
   }

   static double speed(float t) {
      double tau = Math.max(0.0F, t - 60.0F);
      return W0 * (1.0 + 7.4074074E-4F * tau * tau);
   }

   private static ResourceLocation asset(String name) {
      return ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/gui/roulette/" + name + ".png");
   }

   private static void texture(GuiGraphicsExtractor g, String name, int x, int y, int w, int h, float alpha) {
      if (!(alpha <= 0.0F)) {
         g.blit(RenderPipelines.GUI_TEXTURED, asset(name), x, y, 0.0F, 0.0F, w, h, w, h, (int)(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | 16777215);
      }
   }

   private static float smooth(float t) {
      t = Math.clamp(t, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private static float rnd(int piece, int salt) {
      long h = piece * -7046029254386353131L + salt * -4417276706812531889L;
      h ^= h >>> 31;
      h *= -4658895280553007687L;
      h ^= h >>> 29;
      return (float)(h >>> 40) / 1.6777216E7F;
   }

   static void render(GuiGraphicsExtractor g, float t) {
      if (!(t >= 185.0F)) {
         float entry = Math.clamp(t / 28.0F, 0.0F, 1.0F);
         float back = entry - 1.0F;
         float entered = 1.0F + 2.70158F * back * back * back + 1.70158F * back * back;
         float fade = smooth(t / 8.0F);
         float size = Math.min(g.guiHeight() * 0.64F, g.guiWidth() * 0.55F) * entered;
         float strain = smooth((t - 90.0F) / 60.0F);
         float shake = t < 150.0F ? strain * 7.0F : Math.max(0.0F, 1.0F - (t - 150.0F) / 8.0F) * 7.0F;
         float jx = shake * (float)(Math.sin(t * 2.7) * 0.6 + Math.sin(t * 5.3 + 1.0) * 0.4);
         float jy = shake * (float)(Math.sin(t * 3.1 + 2.0) * 0.6 + Math.sin(t * 6.1) * 0.4);
         float cx = g.guiWidth() / 2.0F + 2.0F * (float)Math.sin(t * 0.037) * smooth(entry) + jx;
         float cy = g.guiHeight() / 2.0F + 65.0F * (1.0F - smooth(entry)) + 3.0F * (float)Math.sin(t * 0.043) * smooth(entry) + jy;
         float roll = -0.24F * (1.0F - smooth(entry)) + 0.012F * (float)Math.sin(t * 0.027) + strain * 0.05F * (float)Math.sin(t * 4.1);
         g.pose().pushMatrix();
         g.pose().translate(cx, cy);
         g.pose().rotate(roll);
         g.pose().scale(size / 512.0F, size / 512.0F);
         if (t < 150.0F) {
            whole(g, t, fade, strain);
         } else {
            pieces(g, t - 150.0F, fade);
         }

         g.pose().popMatrix();
         if (t >= 150.0F && t < 160.0F) {
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int)(150.0F * (1.0F - (t - 150.0F) / 10.0F)) << 24 | 16777215);
         }
      }
   }

   private static void whole(GuiGraphicsExtractor g, float t, float fade, float strain) {
      double angle = angle(t);
      double speed = speed(t);
      float blur = (float)Math.clamp(speed / 0.34 * 5.0, 0.0, 5.0);
      int low = (int)blur;
      g.pose().pushMatrix();
      g.pose().rotate((float)angle);
      texture(g, low == 0 ? "wheel" : "wheel_blur_" + low, -256, -256, 512, 512, fade);
      if (low < 5 && blur > low) {
         texture(g, "wheel_blur_" + (low + 1), -256, -256, 512, 512, (blur - low) * fade);
      }

      texture(g, "glitter_a", -256, -256, 512, 512, (0.4F + 0.3F * (float)Math.sin(t * 0.13)) * fade);
      texture(g, "glitter_b", -256, -256, 512, 512, (0.35F + 0.3F * (float)Math.sin(t * 0.11 + 2.0)) * fade);
      g.pose().popMatrix();
      int stage = -1;

      for (int i = 0; i < CRACKS.length; i++) {
         if (t >= CRACKS[i]) {
            stage = i;
         }
      }

      if (stage >= 0) {
         g.pose().pushMatrix();
         g.pose().rotate((float)angle);
         texture(g, "break/cracks_" + stage, -256, -256, 512, 512, fade * Math.min(1.0F, (t - CRACKS[stage]) / 1.5F + 0.4F));
         g.pose().popMatrix();
      }

      g.pose().pushMatrix();
      g.pose().rotate(0.06F * (float)Math.sin(t * 0.019) + strain * 0.04F * (float)Math.sin(t * 3.7));
      texture(g, "rim", -256, -256, 512, 512, fade);
      float sparks = Math.min(1.0F, 0.5F + 0.3F * (float)Math.sin(t * 0.09) + strain * (0.5F + 0.5F * (float)Math.sin(t * 2.3)));
      texture(g, "rim_glitter", -256, -256, 512, 512, sparks * fade);
      g.pose().popMatrix();
      texture(g, "hub", -256, -256, 512, 512, fade);
      g.pose().pushMatrix();
      g.pose().rotate(0.15F * (float)Math.sin(t * 0.024));
      texture(g, "shine", -256, -256, 512, 512, fade * (1.0F + strain * 0.6F));
      g.pose().popMatrix();
      float rattle = -((float)Math.abs(Math.sin(t * (1.2 + speed * 2.2)))) * (0.12F + 0.2F * strain);
      int picked = Math.floorMod((int)Math.round(-angle / (Math.PI / 4)), 8);
      g.pose().pushMatrix();
      g.pose().translate(0.0F, -238.0F);
      g.pose().rotate(rattle);
      texture(g, "pointer_" + RouletteColor.values()[picked].command, -40, -31, 80, 108, fade);
      g.pose().popMatrix();
   }

   private static void pieces(GuiGraphicsExtractor g, float tau, float fade) {
      float at = 150.0F;
      double turn = angle(at);
      float omega = (float)speed(at);
      float cos = (float)Math.cos(turn);
      float sin = (float)Math.sin(turn);
      float gone = fade * (1.0F - smooth((tau - 10.0F) / 22.0F));
      if (!(gone <= 0.0F)) {
         for (int i = 0; i < SHARDS.length; i++) {
            piece(
               g,
               "break/shard_" + i,
               SHARDS[i][0],
               SHARDS[i][1],
               cos,
               sin,
               (float)turn,
               tau,
               12.0F + 12.0F * rnd(i, 1),
               12.0F + 10.0F * rnd(i, 2) + omega * 1.5F,
               (rnd(i, 3) - 0.5F) * 1.4F,
               gone
            );
         }

         for (int i = 0; i < RIM.length; i++) {
            piece(
               g,
               "break/rim_" + i,
               RIM[i][0],
               RIM[i][1],
               cos,
               sin,
               (float)turn,
               tau,
               18.0F + 10.0F * rnd(i + 40, 1),
               8.0F + 6.0F * rnd(i + 40, 2),
               (rnd(i + 40, 3) - 0.5F) * 0.8F,
               gone
            );
         }

         g.pose().pushMatrix();
         g.pose().translate((rnd(90, 1) - 0.5F) * 6.0F * tau, -14.0F * tau + 1.7F * tau * tau);
         g.pose().rotate(0.6F * tau);
         texture(g, "hub", -256, -256, 512, 512, gone);
         g.pose().popMatrix();
         g.pose().pushMatrix();
         g.pose().translate((rnd(91, 1) - 0.5F) * 14.0F * tau, -238.0F - 26.0F * tau + 1.7F * tau * tau);
         g.pose().rotate(0.9F * tau);
         texture(g, "pointer_neutral", -40, -31, 80, 108, gone);
         g.pose().popMatrix();
         float burst = 1.0F - Math.clamp(tau / 7.0F, 0.0F, 1.0F);
         if (burst > 0.0F) {
            g.pose().pushMatrix();
            float s = 1.0F + tau * 0.12F;
            g.pose().scale(s, s);
            g.pose().rotate((float)turn + 0.05F * tau);
            texture(g, "glitter_a", -256, -256, 512, 512, burst * fade);
            texture(g, "rim_glitter", -256, -256, 512, 512, burst * fade);
            g.pose().popMatrix();
         }
      }
   }

   private static void piece(
      GuiGraphicsExtractor g, String name, float x, float y, float cos, float sin, float turn, float tau, float outward, float along, float spin, float alpha
   ) {
      float px = x * cos - y * sin;
      float py = x * sin + y * cos;
      float len = Math.max(1.0F, (float)Math.hypot(px, py));
      float rx = px / len;
      float ry = py / len;
      float tx = -ry;
      float ty = rx;
      float vx = rx * outward + tx * along;
      float vy = ry * outward + ty * along;
      g.pose().pushMatrix();
      g.pose().translate(px + vx * tau, py + vy * tau + 1.7F * tau * tau);
      g.pose().rotate(turn + spin * tau);
      g.pose().translate(-x, -y);
      texture(g, name, -256, -256, 512, 512, alpha);
      g.pose().popMatrix();
   }
}
