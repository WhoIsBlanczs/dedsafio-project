package ar.hombrosafio.coliseo;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.coliseo.MapacheCutscene.Payload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import ar.hombrosafio.compat.cliente.HudElementRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import ar.hombrosafio.compat.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class MapacheCutsceneClient {
   private static final float[][] KEYS = new float[][]{
      {0.0F, 35.0F, 12.0F, 3.0F, 0.6F},
      {30.0F, 10.0F, 9.0F, 2.2F, 0.6F},
      {60.0F, -15.0F, 10.0F, 3.4F, 0.66F},
      {70.0F, -20.0F, 10.0F, 3.6F, 0.68F},
      {76.0F, -25.0F, 11.0F, 1.4F, 0.64F},
      {110.0F, -45.0F, 8.5F, 0.4F, 0.75F}
   };
   private static final int BARS_IN = 10;
   private static final float FRAME = 1.3636364F;
   private static boolean active;
   private static int tick;
   private static int duration;
   private static int bossId;
   private static float baseYaw;
   private static float lastYaw;
   private static Marker camera;
   private static Entity previousCamera;
   private static CameraType previousType;
   private static boolean previousHidden;
   private static net.minecraft.client.player.Input savedInput;

   private MapacheCutsceneClient() {
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(Payload.TYPE, (payload, context) -> context.client().execute(() -> {
         if (payload.ticks() <= 0) {
            end(context.client());
         } else {
            start(context.client(), payload);
         }
      }));
      ClientTickEvents.END_CLIENT_TICK.register(MapacheCutsceneClient::tick);
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         active = false;
         camera = null;
         savedInput = null;
      });
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("hombrosafio", "mapache_cutscene"), (g, delta) -> drawBars(g));
   }

   public static boolean active() {
      return active;
   }

   private static void start(Minecraft mc, Payload payload) {
      if (mc.level != null && mc.player != null) {
         Entity boss = mc.level.getEntity(payload.entity());
         if (boss != null) {
            if (active) {
               end(mc);
            }

            camera = (Marker)P.create(EntityType.MARKER, mc.level, EntitySpawnReason.LOAD);
            if (camera != null) {
               active = true;
               tick = 0;
               duration = payload.ticks();
               bossId = payload.entity();
               baseYaw = payload.yaw();
               place(mc, boss, 0, true);
               previousCamera = mc.getCameraEntity();
               previousType = mc.options.getCameraType();
               mc.options.setCameraType(CameraType.FIRST_PERSON);
               previousHidden = mc.options.hideGui;
               if (!previousHidden) {
                  mc.options.hideGui = !net.minecraft.client.Minecraft.getInstance().options.hideGui;
               }

               savedInput = mc.player.input;
               mc.player.input = new net.minecraft.client.player.Input();
               mc.setCameraEntity(camera);
            }
         }
      }
   }

   private static void end(Minecraft mc) {
      if (active) {
         active = false;
         if (mc.player != null) {
            mc.setCameraEntity((Entity)(previousCamera != null && previousCamera.isAlive() ? previousCamera : mc.player));
            if (savedInput != null) {
               mc.player.input = savedInput;
            }
         }

         if (previousType != null) {
            mc.options.setCameraType(previousType);
         }

         if (mc.options.hideGui != previousHidden) {
            mc.options.hideGui = !net.minecraft.client.Minecraft.getInstance().options.hideGui;
         }

         camera = null;
         savedInput = null;
         previousCamera = null;
      }
   }

   private static void tick(Minecraft mc) {
      if (active) {
         if (mc.level != null && mc.player != null) {
            Entity boss = mc.level.getEntity(bossId);
            if (++tick < duration && boss != null) {
               if (mc.player.input.getClass() != net.minecraft.client.player.Input.class) {
                  mc.player.input = new net.minecraft.client.player.Input();
               }

               place(mc, boss, tick, false);
            } else {
               end(mc);
            }
         } else {
            active = false;
         }
      }
   }

   private static void place(Minecraft mc, Entity boss, int t, boolean first) {
      int i = 0;

      while (i < KEYS.length - 2 && t > KEYS[i + 1][0]) {
         i++;
      }

      float[] a = KEYS[i];
      float[] b = KEYS[i + 1];
      float s = Math.clamp((t - a[0]) / (b[0] - a[0]), 0.0F, 1.0F);
      s = s * s * (3.0F - 2.0F * s);
      float angle = lerp(a[1], b[1], s);
      float dist = lerp(a[2], b[2], s) * 1.3636364F;
      float height = lerp(a[3], b[3], s) * 1.3636364F;
      float look = lerp(a[4], b[4], s);
      double yaw = Math.toRadians(baseYaw + angle);
      Vec3 front = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
      Vec3 target = boss.position().add(0.0, boss.getBbHeight() * look, 0.0);
      Vec3 want = boss.position().add(front.scale(dist)).add(0.0, height + boss.getBbHeight() * 0.25, 0.0);
      if (t >= 70 && t < 84) {
         float k = (84 - t) / 14.0F * 0.3F;
         want = want.add(k * Math.sin(t * 2.3), k * Math.sin(t * 3.1 + 1.0), k * Math.sin(t * 1.7 + 2.0));
      }

      BlockHitResult hit = mc.level.clip(new ClipContext(target, want, Block.VISUAL, Fluid.NONE, boss));
      if (hit.getType() != Type.MISS) {
         want = hit.getLocation().add(target.subtract(hit.getLocation()).normalize().scale(0.4));
      }

      Vec3 d = target.subtract(want);
      float camYaw = (float)Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0F;
      float camPitch = (float)(-Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
      if (!first) {
         camYaw = lastYaw + ((camYaw - lastYaw) % 360.0F + 540.0F) % 360.0F - 180.0F;
      }

      lastYaw = camYaw;
      if (first) {
         camera.setPos(want);
         camera.setYRot(camYaw);
         camera.setXRot(camPitch);
         camera.setOldPosAndRot();
      } else {
         camera.setOldPosAndRot();
         camera.setPos(want);
         camera.setYRot(camYaw);
         camera.setXRot(camPitch);
      }
   }

   private static float lerp(float a, float b, float s) {
      return a + (b - a) * s;
   }

   public static void drawBars(GuiGraphicsExtractor g) {
      if (active) {
         float in = Math.min(1.0F, tick / 10.0F);
         float out = Math.min(1.0F, (duration - tick) / 10.0F);
         float k = Math.min(in, out);
         k = k * k * (3.0F - 2.0F * k);
         int h = (int)(g.guiHeight() * 0.11F * k);
         if (h > 0) {
            g.fill(0, 0, g.guiWidth(), h, -16777216);
            g.fill(0, g.guiHeight() - h, g.guiWidth(), g.guiHeight(), -16777216);
         }
      }
   }
}
