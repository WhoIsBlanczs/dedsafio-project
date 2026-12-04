package dev.qumara.cinematic;

import dev.qumara.entity.QumaraEntity;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;

public final class QumaraCinematic {
   public static final int DURATION_TICKS = 400;
   public static final int TITLE_TICK = 350;
   public static final int BAR_TICK = 400;
   public static final int RISE_TICK = 24;
   public static final int ROAR_TICK = 300;
   public static final int ROAR_PULSE_TWO_TICK = 316;
   public static final int ROAR_PULSE_THREE_TICK = 332;
   public static final int ROAR_PULSE_FOUR_TICK = 348;
   public static final int ROAR_PULSE_FIVE_TICK = 364;
   public static final int ROAR_PULSE_SIX_TICK = 380;
   public static final int ROAR_PULSE_SEVEN_TICK = 396;
   public static final int ROAR_END_TICK = 400;
   private static final int REFERENCE_FPS = 60;
   private static final double RENDER_FRAMES_PER_TICK = 3.0;
   private static final double PARTICIPATION_RADIUS = 72.0;
   private static final int OPENING_END_FRAME = 18;
   private static final int PLAYER_RETURN_FRAME = 1200;
   private static final QumaraCinematic.Shot[] SHOTS = new QumaraCinematic.Shot[]{
      new QumaraCinematic.Shot(
         0,
         18,
         new QumaraCinematic.Framing(46.0, 0.0, 8.0),
         new QumaraCinematic.Framing(46.0, 0.0, 8.0),
         new QumaraCinematic.Framing(0.0, 0.0, 13.0),
         new QumaraCinematic.Framing(0.0, 0.0, 13.0)
      ),
      new QumaraCinematic.Shot(
         18,
         60,
         new QumaraCinematic.Framing(43.0, -5.0, 8.0),
         new QumaraCinematic.Framing(39.0, -5.0, 8.0),
         new QumaraCinematic.Framing(0.0, 0.0, 13.0),
         new QumaraCinematic.Framing(0.0, 0.0, 13.0)
      ),
      new QumaraCinematic.Shot(
         60,
         120,
         new QumaraCinematic.Framing(35.0, 10.0, 5.0),
         new QumaraCinematic.Framing(31.0, 12.0, 7.0),
         new QumaraCinematic.Framing(0.0, 0.0, 13.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0)
      ),
      new QumaraCinematic.Shot(
         120,
         210,
         new QumaraCinematic.Framing(25.0, 18.0, 3.0),
         new QumaraCinematic.Framing(23.0, 15.0, 5.0),
         new QumaraCinematic.Framing(2.0, 3.0, 12.0),
         new QumaraCinematic.Framing(4.0, 5.0, 15.0)
      ),
      new QumaraCinematic.Shot(
         210,
         246,
         new QumaraCinematic.Framing(41.0, -16.0, 9.0),
         new QumaraCinematic.Framing(38.0, -13.0, 11.0),
         new QumaraCinematic.Framing(0.0, 0.0, 13.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0)
      ),
      new QumaraCinematic.Shot(
         246,
         270,
         new QumaraCinematic.Framing(30.0, 19.0, 2.0),
         new QumaraCinematic.Framing(26.0, 16.0, 3.0),
         new QumaraCinematic.Framing(5.0, 8.0, 13.0),
         new QumaraCinematic.Framing(7.0, 9.0, 19.0)
      ),
      new QumaraCinematic.Shot(
         270,
         327,
         new QumaraCinematic.Framing(31.0, 4.0, 10.0),
         new QumaraCinematic.Framing(26.0, 0.0, 13.0),
         new QumaraCinematic.Framing(0.0, 0.0, 14.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0)
      ),
      new QumaraCinematic.Shot(
         327,
         360,
         new QumaraCinematic.Framing(42.0, 18.0, 1.8),
         new QumaraCinematic.Framing(40.0, 18.0, 1.8),
         new QumaraCinematic.Framing(0.0, 0.0, 2.0),
         new QumaraCinematic.Framing(0.0, 0.0, 3.0)
      ),
      new QumaraCinematic.Shot(
         360,
         372,
         new QumaraCinematic.Framing(40.0, 18.0, 1.8),
         new QumaraCinematic.Framing(40.0, 18.0, 1.8),
         new QumaraCinematic.Framing(0.0, 0.0, 3.0),
         new QumaraCinematic.Framing(0.0, 0.0, 3.0)
      ),
      new QumaraCinematic.Shot(
         372,
         420,
         new QumaraCinematic.Framing(25.0, 18.0, 4.0),
         new QumaraCinematic.Framing(23.0, 15.0, 6.0),
         new QumaraCinematic.Framing(7.0, 9.0, 22.0),
         new QumaraCinematic.Framing(8.0, 10.0, 22.0)
      ),
      new QumaraCinematic.Shot(
         420,
         450,
         new QumaraCinematic.Framing(34.0, 18.0, 4.0),
         new QumaraCinematic.Framing(32.0, 15.0, 6.0),
         new QumaraCinematic.Framing(2.0, 3.0, 12.0),
         new QumaraCinematic.Framing(4.0, 6.0, 16.0)
      ),
      new QumaraCinematic.Shot(
         450,
         510,
         new QumaraCinematic.Framing(25.0, 18.0, 4.0),
         new QumaraCinematic.Framing(23.0, 13.0, 6.0),
         new QumaraCinematic.Framing(4.0, 5.0, 16.0),
         new QumaraCinematic.Framing(7.0, 9.0, 22.0)
      ),
      new QumaraCinematic.Shot(
         510,
         570,
         new QumaraCinematic.Framing(44.0, 20.0, 8.0),
         new QumaraCinematic.Framing(43.0, 20.0, 8.0),
         new QumaraCinematic.Framing(0.0, 0.0, 13.0),
         new QumaraCinematic.Framing(0.0, 0.0, 13.0)
      ),
      new QumaraCinematic.Shot(
         570,
         624,
         new QumaraCinematic.Framing(39.0, -18.0, 10.0),
         new QumaraCinematic.Framing(36.0, -12.0, 12.0),
         new QumaraCinematic.Framing(0.0, 0.0, 13.0),
         new QumaraCinematic.Framing(0.0, 0.0, 14.0)
      ),
      new QumaraCinematic.Shot(
         624,
         672,
         new QumaraCinematic.Framing(30.0, -14.0, 4.0),
         new QumaraCinematic.Framing(27.0, -12.0, 4.0),
         new QumaraCinematic.Framing(3.0, 4.0, 12.0),
         new QumaraCinematic.Framing(5.0, 6.0, 12.0)
      ),
      new QumaraCinematic.Shot(
         672,
         726,
         new QumaraCinematic.Framing(38.0, 17.0, 8.0),
         new QumaraCinematic.Framing(35.0, 15.0, 9.0),
         new QumaraCinematic.Framing(0.0, 0.0, 12.0),
         new QumaraCinematic.Framing(2.0, 3.0, 14.0)
      ),
      new QumaraCinematic.Shot(
         726,
         780,
         new QumaraCinematic.Framing(35.0, -18.0, 13.0),
         new QumaraCinematic.Framing(32.0, -14.0, 12.0),
         new QumaraCinematic.Framing(0.0, 0.0, 12.0),
         new QumaraCinematic.Framing(3.0, 3.0, 12.0)
      ),
      new QumaraCinematic.Shot(
         780,
         834,
         new QumaraCinematic.Framing(31.0, 8.0, 4.0),
         new QumaraCinematic.Framing(28.0, 3.0, 7.0),
         new QumaraCinematic.Framing(0.0, 0.0, 12.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0)
      ),
      new QumaraCinematic.Shot(
         834,
         846,
         new QumaraCinematic.Framing(23.0, -8.0, 14.0),
         new QumaraCinematic.Framing(22.0, -5.0, 15.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0),
         new QumaraCinematic.Framing(0.0, 0.0, 16.0)
      ),
      new QumaraCinematic.Shot(
         846,
         870,
         new QumaraCinematic.Framing(24.0, 0.0, 14.0),
         new QumaraCinematic.Framing(22.0, 0.0, 15.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0)
      ),
      new QumaraCinematic.Shot(
         870,
         888,
         new QumaraCinematic.Framing(28.0, -9.0, 11.0),
         new QumaraCinematic.Framing(25.0, -7.0, 13.0),
         new QumaraCinematic.Framing(0.0, 0.0, 14.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0)
      ),
      new QumaraCinematic.Shot(
         888,
         912,
         new QumaraCinematic.Framing(42.0, 13.0, 9.0),
         new QumaraCinematic.Framing(38.0, 10.0, 11.0),
         new QumaraCinematic.Framing(0.0, 0.0, 13.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0)
      ),
      new QumaraCinematic.Shot(
         912,
         924,
         new QumaraCinematic.Framing(23.0, -4.0, 15.0),
         new QumaraCinematic.Framing(21.0, -3.0, 16.0),
         new QumaraCinematic.Framing(0.0, 0.0, 16.0),
         new QumaraCinematic.Framing(0.0, 0.0, 16.0)
      ),
      new QumaraCinematic.Shot(
         924,
         933,
         new QumaraCinematic.Framing(20.0, 0.0, 15.0),
         new QumaraCinematic.Framing(20.0, 0.0, 15.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0)
      ),
      new QumaraCinematic.Shot(
         933,
         945,
         new QumaraCinematic.Framing(23.0, 12.0, 12.0),
         new QumaraCinematic.Framing(21.0, 10.0, 14.0),
         new QumaraCinematic.Framing(0.0, 0.0, 14.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0)
      ),
      new QumaraCinematic.Shot(
         945,
         960,
         new QumaraCinematic.Framing(44.0, -2.0, 8.0),
         new QumaraCinematic.Framing(42.0, 0.0, 9.0),
         new QumaraCinematic.Framing(0.0, 0.0, 13.0),
         new QumaraCinematic.Framing(0.0, 0.0, 14.0)
      ),
      new QumaraCinematic.Shot(
         960,
         975,
         new QumaraCinematic.Framing(22.0, -13.0, 14.0),
         new QumaraCinematic.Framing(21.0, -10.0, 15.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0),
         new QumaraCinematic.Framing(0.0, 0.0, 15.0)
      ),
      new QumaraCinematic.Shot(
         975,
         990,
         new QumaraCinematic.Framing(40.0, 18.0, 7.0),
         new QumaraCinematic.Framing(37.0, 16.0, 9.0),
         new QumaraCinematic.Framing(0.0, 0.0, 13.0),
         new QumaraCinematic.Framing(0.0, 0.0, 14.0)
      ),
      new QumaraCinematic.Shot(
         990,
         1020,
         new QumaraCinematic.Framing(37.0, -17.0, 3.0),
         new QumaraCinematic.Framing(33.0, -14.0, 4.0),
         new QumaraCinematic.Framing(0.0, 0.0, 10.0),
         new QumaraCinematic.Framing(0.0, 0.0, 12.0)
      ),
      new QumaraCinematic.Shot(
         1020,
         1060,
         new QumaraCinematic.Framing(24.0, 16.0, 7.0),
         new QumaraCinematic.Framing(22.0, 12.0, 6.0),
         new QumaraCinematic.Framing(4.0, 4.0, 10.0),
         new QumaraCinematic.Framing(6.0, 5.0, 7.0)
      ),
      new QumaraCinematic.Shot(
         1060,
         1083,
         new QumaraCinematic.Framing(35.0, -18.0, 12.0),
         new QumaraCinematic.Framing(31.0, -12.0, 9.0),
         new QumaraCinematic.Framing(0.0, 0.0, 14.0),
         new QumaraCinematic.Framing(0.0, 0.0, 12.0)
      ),
      new QumaraCinematic.Shot(
         1083,
         1113,
         new QumaraCinematic.Framing(26.0, 6.0, 5.0),
         new QumaraCinematic.Framing(24.0, 2.0, 4.0),
         new QumaraCinematic.Framing(0.0, 0.0, 9.0),
         new QumaraCinematic.Framing(0.0, 0.0, 8.0)
      ),
      new QumaraCinematic.Shot(
         1113,
         1125,
         new QumaraCinematic.Framing(22.0, 8.0, 3.0),
         new QumaraCinematic.Framing(22.0, 8.0, 3.0),
         new QumaraCinematic.Framing(4.0, 5.0, 1.0),
         new QumaraCinematic.Framing(4.0, 5.0, 1.0)
      ),
      new QumaraCinematic.Shot(
         1125,
         1158,
         new QumaraCinematic.Framing(44.0, 0.0, 8.0),
         new QumaraCinematic.Framing(41.0, -3.0, 9.0),
         new QumaraCinematic.Framing(0.0, 0.0, 13.0),
         new QumaraCinematic.Framing(0.0, 0.0, 14.0)
      ),
      new QumaraCinematic.Shot(
         1158,
         1167,
         new QumaraCinematic.Framing(24.0, 15.0, 5.0),
         new QumaraCinematic.Framing(23.0, 13.0, 6.0),
         new QumaraCinematic.Framing(5.0, 5.0, 12.0),
         new QumaraCinematic.Framing(6.0, 6.0, 12.0)
      ),
      new QumaraCinematic.Shot(
         1167,
         1191,
         new QumaraCinematic.Framing(31.0, -10.0, 9.0),
         new QumaraCinematic.Framing(28.0, -8.0, 10.0),
         new QumaraCinematic.Framing(0.0, 0.0, 12.0),
         new QumaraCinematic.Framing(0.0, 0.0, 14.0)
      ),
      new QumaraCinematic.Shot(
         1191,
         1200,
         new QumaraCinematic.Framing(25.0, 5.0, 8.0),
         new QumaraCinematic.Framing(22.0, 3.0, 9.0),
         new QumaraCinematic.Framing(0.0, 0.0, 10.0),
         new QumaraCinematic.Framing(0.0, 0.0, 12.0)
      )
   };
   private static final Map<UUID, QumaraCinematic.Saved> ACTIVE = new HashMap<>();
   private static boolean loaded;

   public static void init() {
      load();
      ServerPlayConnectionEvents.JOIN.register((Join)(handler, sender, server) -> restore(handler.player));
      ServerPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, server) -> restore(handler.player));
      ServerLifecycleEvents.SERVER_STOPPING.register(QumaraCinematic::restoreOnlinePlayers);
   }

   public static void start(ServerLevel world, QumaraCameraEntity camera, QumaraEntity boss) {
      String newBossId = boss.getStringUUID();

      for (ServerPlayer player : world.players()) {
         QumaraCinematic.Saved previous = ACTIVE.get(player.getUUID());
         if (previous != null && !previous.boss.equals(newBossId)) {
            restore(player);
         }
      }

      ServerPlayer openingPlayer = null;
      double closest = 46656.0;

      for (ServerPlayer playerx : world.players()) {
         if (playerx.isAlive()) {
            double distance = playerx.distanceToSqr(boss);
            if (distance <= closest) {
               closest = distance;
               openingPlayer = playerx;
            }
         }
      }

      if (openingPlayer != null) {
         camera.setOpeningPlayer(
            openingPlayer.getX(),
            openingPlayer.getY(),
            openingPlayer.getZ(),
            openingPlayer.getYRot(),
            openingPlayer.getXRot()
         );
      }

      for (ServerPlayer playerxx : world.players()) {
         if (playerxx.isAlive() && !(playerxx.distanceToSqr(boss) > 46656.0)) {
            QumaraCinematic.Saved saved = new QumaraCinematic.Saved(
               world.dimension().identifier().toString(),
               boss.getStringUUID(),
               playerxx.gameMode.getGameModeForPlayer(),
               playerxx.getX(),
               playerxx.getY(),
               playerxx.getZ(),
               playerxx.getYRot(),
               playerxx.getXRot(),
               playerxx.isInvulnerable()
            );
            ACTIVE.put(playerxx.getUUID(), saved);
            playerxx.setPermanentlyInvulnerable(true);
            if (!playerxx.isSpectator()) {
               playerxx.setGameMode(GameType.SPECTATOR);
            }

            playerxx.connection.send(new ClientboundSetCameraPacket(camera));
         }
      }

      persist();
   }

   public static void end(ServerLevel world, Entity boss) {
      String dimension = world.dimension().identifier().toString();

      for (UUID id : new ArrayList<>(ACTIVE.keySet())) {
         QumaraCinematic.Saved saved = ACTIVE.get(id);
         if (saved != null && saved.world.equals(dimension) && saved.boss.equals(boss.getStringUUID())) {
            ServerPlayer player = world.getServer().getPlayerList().getPlayer(id);
            if (player != null) {
               restore(player);
            }
         }
      }
   }

   public static boolean isParticipant(ServerPlayer player, Entity boss) {
      QumaraCinematic.Saved saved = ACTIVE.get(player.getUUID());
      return saved != null && saved.boss.equals(boss.getStringUUID());
   }

   public static void updateCamera(QumaraCameraEntity camera, QumaraEntity boss, int tick) {
      QumaraCinematic.CameraPose pose = sampleCamera(camera, boss.position(), boss.getYRot(), (double)tick);
      camera.setPos(pose.x(), pose.y(), pose.z());
      camera.setYRot(pose.yaw());
      camera.setXRot(pose.pitch());
   }

   public static QumaraCinematic.CameraPose sampleCamera(QumaraCameraEntity camera, QumaraEntity boss, double elapsedTicks, float tickDelta) {
      return sampleCamera(camera, boss.getPosition(tickDelta), boss.getViewYRot(tickDelta), elapsedTicks);
   }

   private static QumaraCinematic.CameraPose sampleCamera(QumaraCameraEntity camera, Vec3 origin, float bodyYaw, double elapsedTicks) {
      Vec3 forward = new Vec3(
         -Mth.sin(bodyYaw * (float) (Math.PI / 180.0)), 0.0, Mth.cos(bodyYaw * (float) (Math.PI / 180.0))
      );
      Vec3 right = new Vec3(-forward.z, 0.0, forward.x);
      double frame = Mth.clamp(elapsedTicks * 3.0, 0.0, 1200.0);
      QumaraCinematic.CameraPose route = sampleRoute(origin, forward, right, frame, elapsedTicks);
      if (camera.hasOpeningPlayer() && frame < 18.0) {
         return openingPose(camera.getOpeningPlayerPosition(), camera.getOpeningPlayerYaw());
      } else {
         return camera.hasOpeningPlayer() && frame >= 1200.0 ? playerPose(camera) : route;
      }
   }

   private static QumaraCinematic.CameraPose sampleRoute(Vec3 origin, Vec3 forward, Vec3 right, double frame, double elapsedTicks) {
      QumaraCinematic.Shot shot = SHOTS[SHOTS.length - 1];

      for (QumaraCinematic.Shot candidate : SHOTS) {
         if (frame < candidate.endFrame()) {
            shot = candidate;
            break;
         }
      }

      double u = Mth.clamp((frame - shot.startFrame()) / (shot.endFrame() - shot.startFrame()), 0.0, 1.0);
      QumaraCinematic.Framing cameraFrame = interpolateShot(shot.cameraStart(), shot.cameraEnd(), u);
      QumaraCinematic.Framing focusFrame = interpolateShot(shot.focusStart(), shot.focusEnd(), u);
      Vec3 offset = local(forward, right, cameraFrame.forward(), cameraFrame.right(), cameraFrame.height());
      Vec3 focus = local(forward, right, focusFrame.forward(), focusFrame.right(), focusFrame.height());
      double actionHit = cameraHit(elapsedTicks, 88.0)
         + cameraHit(elapsedTicks, 124.0)
         + cameraHit(elapsedTicks, 136.0)
         + cameraHit(elapsedTicks, 196.0)
         + cameraHit(elapsedTicks, 210.0)
         + cameraHit(elapsedTicks, 214.0)
         + cameraHit(elapsedTicks, 371.0)
         + cameraHit(elapsedTicks, 387.0)
         + cameraHit(elapsedTicks, 397.0);
      if (actionHit > 0.005) {
         offset = offset.add(forward.scale(-2.6 * actionHit))
            .add(right.scale(Math.sin(elapsedTicks * 4.2) * 0.72 * actionHit))
            .add(0.0, 0.52 * actionHit, 0.0);
      }

      offset = offset.add(cameraBeatMove(forward, right, elapsedTicks));
      double intensity = screamImpulse(elapsedTicks);
      if (intensity > 0.0) {
         offset = offset.add(right.scale(Math.sin(elapsedTicks * 9.4) * intensity * 1.35))
            .add(0.0, Math.cos(elapsedTicks * 11.2) * intensity * 0.72, 0.0)
            .add(forward.scale(Math.sin(elapsedTicks * 7.2) * intensity * 0.62));
      }

      QumaraCinematic.CameraPose aimed = lookAt(origin.add(offset), origin.add(focus));
      double hitKick = Mth.clamp(actionHit, 0.0, 1.0);
      return new QumaraCinematic.CameraPose(
         aimed.x(),
         aimed.y(),
         aimed.z(),
         aimed.yaw() + (float)(Math.sin(elapsedTicks * 9.4) * intensity * 4.8) + (float)(Math.sin(elapsedTicks * 16.0) * hitKick * 3.8),
         aimed.pitch() + (float)(Math.cos(elapsedTicks * 11.2) * intensity * 2.4) + (float)(Math.cos(elapsedTicks * 14.0) * hitKick * 2.2 - hitKick * 0.9)
      );
   }

   private static Vec3 cameraBeatMove(Vec3 forward, Vec3 right, double tick) {
      double reveal = smoothWindow(tick, 18.0, 72.0);
      double grab = smoothWindow(tick, 82.0, 124.0);
      double drag = smoothWindow(tick, 214.0, 286.0);
      double roar = smoothWindow(tick, 300.0, 400.0);
      double slam = smoothWindow(tick, 330.0, 371.0);
      double recoil = smoothWindow(tick, 371.0, 400.0);
      Vec3 move = right.scale(Math.sin(Math.PI * reveal) * 2.6).add(0.0, Math.sin(Math.PI * reveal) * 1.0, 0.0);
      move = move.add(right.scale(Math.sin(Math.PI * grab) * 3.2)).add(forward.scale(-Math.sin(Math.PI * grab) * 1.2));
      move = move.add(right.scale(Math.sin(drag * Math.PI * 2.0) * 3.0))
         .add(forward.scale(-Math.sin(Math.PI * drag) * 1.3))
         .add(0.0, Math.sin(Math.PI * drag) * 0.55, 0.0);
      move = move.add(right.scale(Math.sin((tick - 300.0) * Math.PI / 9.0) * Math.sin(Math.PI * roar) * 2.0))
         .add(0.0, Math.sin(Math.PI * roar) * 0.65, 0.0);
      return move.add(0.0, -Math.sin(Math.PI * slam) * 0.85, 0.0).add(forward.scale(Math.sin(Math.PI * recoil) * 1.15));
   }

   private static double smoothWindow(double tick, double start, double end) {
      double t = Mth.clamp((tick - start) / (end - start), 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   private static QumaraCinematic.CameraPose openingPose(Vec3 player, float playerYaw) {
      Vec3 facing = new Vec3(
         -Mth.sin(playerYaw * (float) (Math.PI / 180.0)), 0.0, Mth.cos(playerYaw * (float) (Math.PI / 180.0))
      );
      Vec3 camera = player.add(facing.scale(7.0)).add(0.0, 2.1, 0.0);
      return lookAt(camera, player.add(0.0, 1.0, 0.0));
   }

   private static QumaraCinematic.CameraPose playerPose(QumaraCameraEntity camera) {
      Vec3 player = camera.getOpeningPlayerPosition();
      return new QumaraCinematic.CameraPose(
         player.x, player.y + 1.62, player.z, camera.getOpeningPlayerYaw(), camera.getOpeningPlayerPitch()
      );
   }

   private static QumaraCinematic.CameraPose lookAt(Vec3 position, Vec3 target) {
      Vec3 look = target.subtract(position);
      float yaw = (float)(Math.atan2(look.z, look.x) * 180.0F / (float)Math.PI) - 90.0F;
      float pitch = (float)(-(Math.atan2(look.y, Math.hypot(look.x, look.z)) * 180.0F / (float)Math.PI));
      return new QumaraCinematic.CameraPose(position.x, position.y, position.z, yaw, Mth.clamp(pitch, -89.0F, 89.0F));
   }

   private static QumaraCinematic.Framing interpolateSmooth(
      QumaraCinematic.Framing before,
      QumaraCinematic.Framing start,
      QumaraCinematic.Framing end,
      QumaraCinematic.Framing after,
      double t,
      double duration,
      double previousDuration,
      double nextDuration
   ) {
      double t2 = t * t;
      double t3 = t2 * t;
      double h00 = 2.0 * t3 - 3.0 * t2 + 1.0;
      double h10 = t3 - 2.0 * t2 + t;
      double h01 = -2.0 * t3 + 3.0 * t2;
      double h11 = t3 - t2;
      double m0 = duration / Math.max(1.0, previousDuration + duration);
      double m1 = duration / Math.max(1.0, duration + nextDuration);
      return new QumaraCinematic.Framing(
         h00 * start.forward() + h10 * (end.forward() - before.forward()) * m0 + h01 * end.forward() + h11 * (after.forward() - start.forward()) * m1,
         h00 * start.right() + h10 * (end.right() - before.right()) * m0 + h01 * end.right() + h11 * (after.right() - start.right()) * m1,
         h00 * start.height() + h10 * (end.height() - before.height()) * m0 + h01 * end.height() + h11 * (after.height() - start.height()) * m1
      );
   }

   private static QumaraCinematic.Framing interpolateShot(QumaraCinematic.Framing start, QumaraCinematic.Framing end, double t) {
      double eased = t * t * (3.0 - 2.0 * t);
      return new QumaraCinematic.Framing(
         start.forward() + (end.forward() - start.forward()) * eased,
         start.right() + (end.right() - start.right()) * eased,
         start.height() + (end.height() - start.height()) * eased
      );
   }

   private static Vec3 local(Vec3 forward, Vec3 right, double f, double r, double y) {
      return forward.scale(f * 3.0).add(right.scale(r * 3.0)).add(0.0, y * 3.0, 0.0);
   }

   private static double screamImpulse(double tick) {
      if (!(tick < 300.0) && !(tick > 400.0)) {
         double fadeIn = Mth.clamp((tick - 300.0) / 1.5, 0.0, 1.0);
         double fadeOut = Mth.clamp((400.0 - tick) / 7.0, 0.0, 1.0);
         double bursts = 0.58 + 0.42 * Math.abs(Math.sin((tick - 300.0) * Math.PI / 8.0));
         return Math.min(1.0, fadeIn * fadeOut * bursts);
      } else {
         return 0.0;
      }
   }

   private static double cameraHit(double tick, double eventTick) {
      return tick < eventTick ? 0.0 : Math.exp(-(tick - eventTick) / 2.2);
   }

   public static void restore(ServerPlayer player) {
      QumaraCinematic.Saved saved = ACTIVE.remove(player.getUUID());
      if (saved != null) {
         try {
            player.connection.send(new ClientboundSetCameraPacket(player));
            player.setPermanentlyInvulnerable(saved.invulnerable);
            player.setGameMode(saved.mode);
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, Identifier.parse(saved.world));
            ServerLevel destination = player.level().getServer().getLevel(key);
            if (destination != null) {
               dev.qumara.compat.Compat.teleport(player, destination, saved.x, saved.y, saved.z, saved.yaw, saved.pitch);
            } else {
               player.setYRot(saved.yaw);
               player.setXRot(saved.pitch);
               player.teleportTo(saved.x, saved.y, saved.z);
            }
         } finally {
            persist();
         }
      }
   }

   private static void restoreOnlinePlayers(MinecraftServer server) {
      for (UUID id : new ArrayList<>(ACTIVE.keySet())) {
         ServerPlayer player = server.getPlayerList().getPlayer(id);
         if (player != null) {
            restore(player);
         }
      }
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("qumara_camera_restore.properties");
   }

   private static void load() {
      if (!loaded) {
         loaded = true;
         Path file = file();
         if (Files.exists(file)) {
            Properties properties = new Properties();

            try (InputStream input = Files.newInputStream(file)) {
               properties.load(input);

               for (String key : properties.stringPropertyNames()) {
                  try {
                     ACTIVE.put(UUID.fromString(key), QumaraCinematic.Saved.decode(properties.getProperty(key)));
                  } catch (RuntimeException var7) {
                  }
               }
            } catch (IOException var9) {
            }
         }
      }
   }

   private static void persist() {
      Properties properties = new Properties();
      ACTIVE.forEach((id, saved) -> properties.setProperty(id.toString(), saved.encode()));

      try {
         Files.createDirectories(file().getParent());

         try (OutputStream output = Files.newOutputStream(file())) {
            properties.store(output, "Restores players if a Qumara cinematic is interrupted");
         }
      } catch (IOException var6) {
      }
   }

   private QumaraCinematic() {
   }

   public record CameraPose(double x, double y, double z, float yaw, float pitch) {
   }

   private record Framing(double forward, double right, double height) {
   }

   private record Saved(String world, String boss, GameType mode, double x, double y, double z, float yaw, float pitch, boolean invulnerable) {
      String encode() {
         return this.world
            + "|"
            + this.boss
            + "|"
            + this.mode.name()
            + "|"
            + this.x
            + "|"
            + this.y
            + "|"
            + this.z
            + "|"
            + this.yaw
            + "|"
            + this.pitch
            + "|"
            + this.invulnerable;
      }

      static QumaraCinematic.Saved decode(String encoded) {
         String[] value = encoded.split("\\|", -1);
         return new QumaraCinematic.Saved(
            value[0],
            value[1],
            GameType.valueOf(value[2]),
            Double.parseDouble(value[3]),
            Double.parseDouble(value[4]),
            Double.parseDouble(value[5]),
            Float.parseFloat(value[6]),
            Float.parseFloat(value[7]),
            Boolean.parseBoolean(value[8])
         );
      }
   }

   private record Shot(
      int startFrame,
      int endFrame,
      QumaraCinematic.Framing cameraStart,
      QumaraCinematic.Framing cameraEnd,
      QumaraCinematic.Framing focusStart,
      QumaraCinematic.Framing focusEnd
   ) {
   }
}
