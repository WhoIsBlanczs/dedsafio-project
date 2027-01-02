package ar.hombrosafio.space;

import ar.hombrosafio.config.Settings;
import ar.hombrosafio.gulag.GulagHud;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class SpaceClient {
   private static int ticks;
   private static int lastId = -1;
   private static int boardedId = -1;
   private static int missingTicks;
   private static boolean lastHeld;
   private static float beforePitch;
   private static float lastShipYaw;
   private static int lastPhase = -1;
   private static final List<ShipEngineSound> ENGINES = new ArrayList();

   private static void engines(Minecraft mc) {
      if (mc.level.getGameTime() % 10L == 0L) {
         ENGINES.removeIf(e -> e.isStopped() || !mc.getSoundManager().isActive(e));

         for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof Spaceship ship && ship.flying() && ENGINES.stream().noneMatch(e -> e.follows(ship))) {
               ShipEngineSound sound = new ShipEngineSound(ship);
               ENGINES.add(sound);
               mc.getSoundManager().play(sound);
            }
         }
      }
   }

   public static void register() {
      EntityRendererRegistry.register(Spaceflight.SHIP, ShipRenderer::new);
      CubeClient.register();
      HudElementRegistry.addLast(Spaceflight.id("oxygen"), (g, t) -> oxygenBar(g));
      ClientTickEvents.END_CLIENT_TICK
         .register(
            (EndTick)mc -> {
               if (mc.player != null && mc.level != null) {
                  engines(mc);
                  Spaceship ship = mc.player.getVehicle() instanceof Spaceship s ? s : null;
                  SpaceTravelScreen.altitude(mc.player.getY());
                  SpaceTravelScreen.track(ship);
                  suitJets(mc);
                  if (ship == null) {
                     if (boardedId != -1 && lastPhase != 15) {
                        mc.player.setXRot(beforePitch);
                        boardedId = -1;
                        lastPhase = -1;
                     } else if (boardedId != -1 && ++missingTicks > 40) {
                        boardedId = -1;
                        lastPhase = -1;
                        missingTicks = 0;
                     }
                  } else if (boardedId != -1 && boardedId != ship.getId() && missingTicks > 0 && missingTicks <= 40) {
                     boardedId = ship.getId();
                     lastShipYaw = ship.getYRot();
                     missingTicks = 0;
                  } else if (boardedId != ship.getId()) {
                     missingTicks = 0;
                     beforePitch = mc.player.getXRot();
                     boardedId = ship.getId();
                     lastShipYaw = ship.getYRot();
                     float front = ship.getYRot() + (ship.phase() == 15 && GulagHud.longRace() ? 0 : 180);
                     mc.player.setYRot(front);
                     mc.player.yRotO = front;
                     mc.player.setXRot(0.0F);
                     mc.player.xRotO = 0.0F;
                     mc.player.setYHeadRot(front);
                     mc.player.yHeadRotO = front;
                     mc.player.setYBodyRot(front);
                     mc.player.yBodyRotO = front;
                  } else {
                     missingTicks = 0;
                     if (true && ship.phase() == 15) {
                        if (lastPhase != 15) {
                           float pitch = Mth.clamp(mc.player.getXRot() + ship.tilt(1.0F), -90.0F, 90.0F);
                           mc.player.setXRot(pitch);
                           mc.player.xRotO = pitch;
                        }

                        lastShipYaw = ship.getYRot();
                     } else {
                        if ((ship.phase() == 3 || ship.phase() == 13) && lastPhase != ship.phase() && lastPhase != -1) {
                           mc.player.setYRot(ship.getYRot());
                           mc.player.yRotO = ship.getYRot();
                           mc.player.setYHeadRot(ship.getYRot());
                           mc.player.yHeadRotO = ship.getYRot();
                           mc.player.setXRot(-90.0F);
                           mc.player.xRotO = -90.0F;
                        }

                        if (lastPhase == 15) {
                           float pitch = Mth.clamp(mc.player.getXRot() - ship.tilt(1.0F), -90.0F, 90.0F);
                           mc.player.setXRot(pitch);
                           mc.player.xRotO = pitch;
                        }

                        float turn = Mth.wrapDegrees(ship.getYRot() - lastShipYaw);
                        mc.player.setYRot(mc.player.getYRot() + turn);
                        mc.player.setYHeadRot(mc.player.getYHeadRot() + turn);
                        lastShipYaw = ship.getYRot();
                     }
                  }

                  if (ship != null) {
                     lastPhase = ship.phase();
                  }

                  if (ship != null && ship.getFirstPassenger() == mc.player) {
                     boolean held = mc.gui.screen() == null && mc.isWindowActive() && (InputConstants.isKeyDown(224) || InputConstants.isKeyDown(228));
                     boolean free = ship.phase() == 15;
                     boolean focused = mc.gui.screen() == null && mc.isWindowActive();
                     int thrust = free && focused ? (mc.options.keyUp.isDown() ? 1 : (mc.options.keyDown.isDown() ? -1 : 0)) : 0;
                     boolean boost = free && focused && mc.options.keyJump.isDown();
                     if (ClientPlayNetworking.canSend(ShipControlPayload.TYPE) && (free || ship.getId() != lastId || held != lastHeld || ++ticks % 10 == 0)) {
                        ClientPlayNetworking.send(new ShipControlPayload(ship.getId(), held, thrust, boost, mc.player.getYRot(), mc.player.getXRot()));
                     }

                     lastId = ship.getId();
                     lastHeld = held;
                  } else {
                     lastId = -1;
                     lastHeld = false;
                  }

                  for (Entity e : mc.level.entitiesForRendering()) {
                     if (e instanceof Spaceship s && mc.player.distanceToSqr(s) < 4096.0) {
                        int phase = s.phase();
                        if ((phase == 3 || phase == 6 || phase == 2 || phase == 1) && s.tickCount % (phase == 1 ? 6 : 3) == 0) {
                           mc.level
                              .addParticle(
                                 ParticleTypes.CAMPFIRE_COSY_SMOKE,
                                 s.getX() + (s.getRandom().nextDouble() - 0.5) * 2.4,
                                 s.getY() + 0.1,
                                 s.getZ() + (s.getRandom().nextDouble() - 0.5) * 2.4,
                                 0.0,
                                 0.02,
                                 0.0
                              );
                        }

                        boolean pushing = phase == 3
                           || phase == 13
                           || phase == 7
                           || phase == 9
                           || phase == 6
                           || phase == 14
                           || phase == 15 && s.getDeltaMovement().length() > 0.08;
                        if (pushing) {
                           Vec3 tail = s.position().add(s.cabinOffset(new Vec3(0.0, -0.3, 0.0), 1.0F));
                           Vec3 back = s.noseDirection().scale(-0.25);
                           if (s.boosting()) {
                              for (int i = 0; i < 4; i++) {
                                 mc.level
                                    .addParticle(
                                       i % 2 == 0 ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME,
                                       tail.x + (s.getRandom().nextDouble() - 0.5) * 0.8,
                                       tail.y + (s.getRandom().nextDouble() - 0.5) * 0.8,
                                       tail.z + (s.getRandom().nextDouble() - 0.5) * 0.8,
                                       back.x * 3.0,
                                       back.y * 3.0,
                                       back.z * 3.0
                                    );
                              }
                           }

                           for (int i = 0; i < 2; i++) {
                              mc.level
                                 .addParticle(
                                    ParticleTypes.SOUL_FIRE_FLAME,
                                    tail.x + (s.getRandom().nextDouble() - 0.5) * 0.6,
                                    tail.y + (s.getRandom().nextDouble() - 0.5) * 0.6,
                                    tail.z + (s.getRandom().nextDouble() - 0.5) * 0.6,
                                    back.x,
                                    back.y,
                                    back.z
                                 );
                           }
                        }
                     }
                  }
               } else {
                  lastId = -1;
                  boardedId = -1;
                  lastHeld = false;
                  ENGINES.clear();
               }
            }
         );
      HudElementRegistry.addLast(Spaceflight.id("flight_hud"), (g, d) -> hud(g));
      HudElementRegistry.addLast(Spaceflight.id("suit_hud"), (g, d) -> suitHud(g));
      HudElementRegistry.addLast(Spaceflight.id("helmet_hud"), (g, d) -> HelmetHud.draw(g, d.getGameTimeDeltaPartialTick(false)));
   }

   private static void hud(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.gui.hud.isHidden() && mc.player.getVehicle() instanceof Spaceship s) {
         g.pose().pushMatrix();
         g.pose().scale(0.8F, 0.8F);
         int var21 = (int)(g.guiWidth() / 0.8F);
         int h = (int)(g.guiHeight() / 0.8F);
         int cyan = -6033935;
         Font font = mc.font;
         int center = var21 / 2;
         g.centeredText(font, "ALTITUD  " + Math.round(s.getY()) + " m", center, 17, cyan);
         g.centeredText(font, String.format(Locale.ROOT, "%.1f m/s", new Object[]{s.getDeltaMovement().length() * 20.0}), center, 29, cyan);
         g.fill(center - 65, 43, center + 65, 44, -1719940143);
         int marker = center - 65 + (int)(130.0 * Math.clamp(s.getY() / 780.0, 0.0, 1.0));
         g.fill(marker - 1, 40, marker + 1, 47, cyan);
         byte fx = 9;
         int fy = h - 116;
         byte barWidth = 110;
         g.text(font, "COMBUSTIBLE  " + s.fuel() + "%", fx, fy, cyan, true);
         g.fill(fx, fy + 13, fx + barWidth + 2, fy + 23, -1722181727);
         g.fill(fx + 1, fy + 14, fx + barWidth + 1, fy + 22, -586144210);
         int filled = Math.round(barWidth * s.fuel() / 100.0F);
         if (filled > 0) {
            g.fill(fx + 1, fy + 14, fx + 1 + filled, fy + 22, s.fuel() <= 10 ? -30118 : -10626578);
            g.fill(fx + 1, fy + 14, fx + 1 + filled, fy + 16, -6033935);
         }

         if (s.phase() == 15 && s.getFirstPassenger() == mc.player) {
            int n = s.nitro();
            int ny = fy + 30;
            int orange = -24512;
            float part = n > 0 ? n / 80.0F : (n < 0 ? 1.0F - -n / 160.0F : 1.0F);
            g.text(
               font,
               n > 0 ? "NITRO  " + (n + 19) / 20 + " s" : (n < 0 ? "NITRO  RECARGANDO" : "NITRO  LISTO · ESPACIO"),
               fx,
               ny,
               n == 0 ? orange : (n > 0 ? -11930 : -6641747),
               true
            );
            g.fill(fx, ny + 12, fx + barWidth + 2, ny + 18, -1717538758);
            g.fill(fx + 1, ny + 13, fx + 1 + Math.round(barWidth * part), ny + 17, n < 0 ? -7706038 : orange);
         }

         int progress = 0;
         String title;
         String detail;
         switch (s.phase()) {
            case 1:
               title = "ENCENDIENDO MOTORES · " + s.progress() * 100 / 100 + "%";
               detail = "Mantené CTRL · soltá para cancelar";
               progress = 130 * s.progress() / 100;
               break;
            case 2:
               title = "SECUENCIA DE DESPEGUE  " + (s.progress() + 19) / 20;
               detail = "Motores listos";
               progress = 130;
               break;
            case 3:
               title = s.getY() < 300.0 ? "DESPEGUE" : (s.getY() < 440.0 ? "TRÁNSITO ATMOSFÉRICO" : "SALIDA DE ATMÓSFERA");
               detail = "Ascenso automático";
               progress = (int)(130.0 * Math.clamp((s.getY() - s.home().getY()) / (780.0 - s.home().getY()), 0.0, 1.0));
               break;
            case 4:
               title = "ORIENTANDO LA NAVE";
               detail = Planet.at(mc.level, s.getX()).away() ? "Rumbo al planeta de origen" : "Rumbo a Gleba";
               progress = 130 * s.progress() / 60;
               break;
            case 5:
               title = "DESCENSO POR GRAVEDAD";
               detail = "Propulsores en espera · frenado automático";
               break;
            case 6:
               title = "ATERRIZAJE ASISTIDO";
               detail = "Propulsores de frenado activos";
               break;
            case 7:
            case 9:
               title = s.phase() == 7 ? "SALTO ESPACIAL" : "SALTO DE REGRESO";
               detail = "Tránsito en curso";
               progress = 130 * s.progress() / 200;
               break;
            case 8:
               title = Planet.of(mc.level).label.toUpperCase() + " · ATERRIZAJE COMPLETO";
               detail = "CTRL 2 segundos para regresar · SHIFT para bajar";
               progress = 130 * Math.min(40, s.progress()) / 40;
               break;
            case 10:
               title = "APROXIMACIÓN";
               detail = "Avance normal · preparando aceleración";
               progress = 130 * s.progress() / 40;
               break;
            case 11:
               title = "ESTABILIZACIÓN";
               detail = "Enderezando la nave antes del descenso";
               progress = 130 * s.progress() / 60;
               break;
            case 12:
               title = "DESCENSO A " + Planet.at(mc.level, s.getX()).label.toUpperCase();
               detail = "Aproximación al terreno";
               break;
            case 13:
               title = "DESPEGUE DE REGRESO";
               detail = "Ascenso hacia la órbita";
               break;
            case 14:
               title = "ATERRIZAJE ASISTIDO";
               detail = "Propulsores de frenado activos";
               break;
            case 15:
               Planet here = Planet.at(mc.level, s.getX());
               boolean red = here.away();
               int aim = s.aim();
               boolean pilot = s.getFirstPassenger() == mc.player;
               title = red ? "ÓRBITA DE " + here.label.toUpperCase() : (s.inSpace() ? "ESPACIO" : "ÓRBITA");
               if (GulagHud.longRace()) {
                  title = "CARRERA";
                  detail = "W acelerar · S frenar · ESPACIO nitro · pasá por los aros";
               } else if (!pilot) {
                  detail = "El piloto elige el destino";
               } else if (aim == 1) {
                  detail = (red ? "Planeta de origen" : "Gleba") + " en la mira · mantené CTRL para saltar";
               } else if (aim == 3) {
                  detail = "Thalassa en la mira · mantené CTRL para saltar";
               } else if (aim == 2) {
                  detail = (red ? here.label : "Casa") + " abajo · mantené CTRL para aterrizar";
               } else if (s.dockable() && pilot) {
                  detail = "W acelerar · S frenar · ESPACIO nitro · SHIFT salir de la nave";
               } else {
                  detail = "W acelerar · S frenar · ESPACIO nitro · apuntá a un planeta";
               }

               progress = 130 * Math.min(40, s.progress()) / 40;
               break;
            default:
               title = s.fueled() ? "LISTA PARA DESPEGAR" : "COMBUSTIBLE INSUFICIENTE · MÍNIMO " + Spaceship.tripFuel() + "%";
               detail = s.getFirstPassenger() == mc.player ? "Mantené CTRL para encender motores" : "Asiento de acompañante";
         }

         if (s.phase() == 15 && !GulagHud.longRace()) {
            orbitMarkers(g, mc, s, var21, h);
         }

         g.centeredText(font, title, center, h - 91, cyan);
         g.fill(center - 65, h - 78, center + 65, h - 75, -2008586900);
         if (progress > 0) {
            g.fill(center - 65, h - 78, center - 65 + progress, h - 75, cyan);
         }

         g.centeredText(font, detail, center, h - 69, -3023392);
         if (s.canSkip() && s.getFirstPassenger() == mc.player) {
            g.centeredText(
               font,
               s.skipHold() > 0 ? "OMITIENDO VIAJE  " + Math.min(100, s.skipHold() * 100 / 40) + "%" : "CTRL 2 s · omitir viaje (-20% combustible)",
               center,
               h - 51,
               cyan
            );
            if (s.skipHold() > 0) {
               g.fill(center - 45, h - 39, center + 45, h - 37, -2008586900);
               g.fill(center - 45, h - 39, center - 45 + 90 * Math.min(40, s.skipHold()) / 40, h - 37, cyan);
            }
         }

         if (s.flying() && !GulagHud.longRace()) {
            int x = var21 - 150;
            int y = 67;
            g.text(font, "RUTA DE VUELO", x, y, cyan, true);
            String[] phases = new String[]{
               "Despegue", "Tránsito atmosférico", "Salida de atmósfera", "Órbita libre", "Salto espacial", "Descenso", "Aterrizaje"
            };
            int active = s.phase() == 5 || s.phase() == 12
               ? 5
               : (
                  s.phase() == 6 || s.phase() == 14 || s.phase() == 8
                     ? 6
                     : (
                        s.phase() == 7 || s.phase() == 9 || s.phase() == 11
                           ? 4
                           : (s.phase() != 15 && s.phase() != 4 && s.phase() != 10 ? (s.getY() < 300.0 ? 0 : (s.getY() < 440.0 ? 1 : 2)) : 3)
                     )
               );

            for (int i = 0; i < phases.length; i++) {
               g.text(font, (i < active ? "✓ " : (i == active ? "› " : "· ")) + phases[i], x, y + 14 + i * 12, i <= active ? cyan : -9075314, true);
            }
         }

         g.pose().popMatrix();
      }
   }

   private static void orbitMarkers(GuiGraphicsExtractor g, Minecraft mc, Spaceship s, int w, int h) {
      int cyan = -6033935;
      int gold = -11930;
      int cx = w / 2;
      int cy = h / 2;
      Font font = mc.font;
      Vec3 nose = s.noseDirection();
      double[] r = project(mc, nose, w, h);
      if (r != null) {
         int rx = (int)Math.round(r[0]);
         int ry = (int)Math.round(r[1]);
         g.fill(rx - 6, ry, rx - 2, ry + 1, cyan);
         g.fill(rx + 2, ry, rx + 6, ry + 1, cyan);
         g.fill(rx, ry - 6, rx + 1, ry - 2, cyan);
         g.fill(rx, ry + 2, rx + 1, ry + 6, cyan);
      }

      Planet here = Planet.at(mc.level, s.getX());
      boolean away = here.away();
      planetMarker(g, mc, s, FlightVisuals.DESTINATION, away ? "PLANETA DE ORIGEN" : "GLEBA", s.aim() == 1, w, h);
      if (!away) {
         planetMarker(g, mc, s, FlightVisuals.THALASSA, "THALASSA", s.aim() == 3, w, h);
      }

      if (s.aim() == 2) {
         g.centeredText(font, "▼ " + (away ? "ATERRIZAR EN " + here.label.toUpperCase() : "ATERRIZAR EN CASA") + " ▼", cx, cy + 40, gold);
      }

      if (!away) {
         BlockPos home = s.home();
         double fromPad = Math.hypot(s.getX() - (home.getX() + 0.5), s.getZ() - (home.getZ() + 0.5));
         double limit = Settings.NAVE_RADIO.get();
         g.text(font, "PLATAFORMA  " + Math.round(fromPad) + " m", 9, h - 140, fromPad > limit * 0.85 ? gold : cyan, true);
      }
   }

   public static double[] project(Minecraft mc, Vec3 d, int w, int h) {
      Camera camera = mc.gameRenderer.mainCamera();
      Vec3 forward = Vec3.directionFromRotation(camera.xRot(), camera.yRot());
      double ahead = d.dot(forward);
      if (ahead <= 0.05 * d.length()) {
         return null;
      }

      Vec3 right = forward.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
      Vec3 up = right.cross(forward);
      double focal = h / 2.0 / Math.tan(Math.toRadians(camera.getFov() / 2.0));
      return new double[]{w / 2.0 + focal * d.dot(right) / ahead, h / 2.0 - focal * d.dot(up) / ahead};
   }

   static double screenAngle(Minecraft mc, Vec3 d) {
      Camera camera = mc.gameRenderer.mainCamera();
      Vec3 forward = Vec3.directionFromRotation(camera.xRot(), camera.yRot());
      Vec3 right = forward.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
      Vec3 up = right.cross(forward);
      return Math.atan2(-d.dot(up), d.dot(right));
   }

   private static void planetMarker(GuiGraphicsExtractor g, Minecraft mc, Spaceship s, Vec3 d, String name, boolean aimed, int w, int h) {
      int cyan = -6033935;
      int gold = -11930;
      int cx = w / 2;
      int cy = h / 2;
      int margin = 24;
      Font font = mc.font;
      double[] at = project(mc, d, w, h);
      int mx = at == null ? Integer.MIN_VALUE : (int)Math.round(at[0]);
      int my = at == null ? Integer.MIN_VALUE : (int)Math.round(at[1]);
      if (at != null && mx > margin && mx < w - margin && my > margin && my < h - margin) {
         int color = aimed ? gold : cyan;
         g.fill(mx - 9, my - 9, mx + 9, my - 8, color);
         g.fill(mx - 9, my + 8, mx + 9, my + 9, color);
         g.fill(mx - 9, my - 9, mx - 8, my + 9, color);
         g.fill(mx + 8, my - 9, mx + 9, my + 9, color);
         g.centeredText(font, name, mx, my - 21, color);
      } else {
         double angle = screenAngle(mc, d);
         int ex = cx + (int)(Math.cos(angle) * (w / 2 - margin));
         int ey = cy + (int)(Math.sin(angle) * (h / 2 - margin));
         ex = Math.clamp(ex, margin + 40, w - margin - 40);
         ey = Math.clamp(ey, 62, h - 130);
         String arrow = Math.abs(Math.cos(angle)) > Math.abs(Math.sin(angle)) ? (Math.cos(angle) > 0.0 ? "▶" : "◀") : (Math.sin(angle) > 0.0 ? "▼" : "▲");
         g.centeredText(font, arrow + " " + name, ex, ey - 4, cyan);
      }
   }

   private static void suitHud(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.gui.hud.isHidden() && SpaceSuit.floating(mc.player) && !HelmetHud.active(mc)) {
         int cyan = -6033935;
         int gold = -11930;
         int center = g.guiWidth() / 2;
         Font font = mc.font;
         LocalPlayer p = mc.player;
         boolean suit = SpaceSuit.fullSuit(p);
         double speed = new Vec3(p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo).length() * 20.0;
         g.centeredText(
            font,
            (suit ? "TRAJE ESPACIAL" : "SIN TRAJE · TE MOVÉS DESPACIO") + "  ·  " + String.format(Locale.ROOT, "%.1f m/s", new Object[]{speed}),
            center,
            8,
            suit ? cyan : gold
         );
         g.centeredText(font, "ALTITUD  " + Math.round(p.getY()) + " m", center, 20, cyan);
         g.centeredText(
            font,
            suit ? "W avanzar · S frenar · A/D a los costados · ESPACIO subir · SHIFT bajar" : "W/S/A/D moverte · ESPACIO subir · SHIFT bajar",
            center,
            32,
            -3023392
         );
         if (p.getY() < 600.0) {
            g.centeredText(font, "▼ Más abajo volvés al planeta ▼", center, 44, gold);
         }
      }
   }

   private static void suitJets(Minecraft mc) {
      if (SpaceWorld.is(mc.level)) {
         for (AbstractClientPlayer pl : mc.level.players()) {
            if (pl.tickCount % 2 == 0 && !(mc.player.distanceToSqr(pl) > 4096.0) && SpaceSuit.flying(pl)) {
               Vec3 move = new Vec3(pl.getX() - pl.xo, pl.getY() - pl.yo, pl.getZ() - pl.zo);
               if (!(move.length() < 0.06)) {
                  Vec3 back = move.normalize();
                  Vec3 at = pl.position().add(0.0, 0.9, 0.0).subtract(back.scale(0.7));
                  RandomSource r = pl.getRandom();
                  mc.level
                     .addParticle(
                        ParticleTypes.SOUL_FIRE_FLAME,
                        at.x + (r.nextDouble() - 0.5) * 0.3,
                        at.y + (r.nextDouble() - 0.5) * 0.3,
                        at.z + (r.nextDouble() - 0.5) * 0.3,
                        -back.x * 0.12,
                        -back.y * 0.12,
                        -back.z * 0.12
                     );
               }
            }
         }
      }
   }

   private static void oxygenBar(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.gui.hud.isHidden() && !mc.player.isSpectator()) {
         if (!HelmetHud.active(mc)) {
            ItemStack tank = OxygenTanks.worn(mc.player);
            if (!tank.isEmpty()) {
               int left = OxygenTanks.oxygen(tank);
               int max = tank.getMaxDamage();
               if (left < max || mc.player.isEyeInFluid(FluidTags.WATER)) {
                  int w = g.guiWidth();
                  int h = g.guiHeight();
                  int x = w / 2 + 10;
                  int y = h - 59 - (mc.player.getAirSupply() < mc.player.getMaxAirSupply() ? 10 : 0);
                  int width = 81;
                  float fraction = (float)left / max;
                  int color = fraction > 0.25F ? -11544321 : (mc.player.tickCount / 5 % 2 == 0 ? -42406 : -11930);
                  g.fill(x - 1, y - 1, x + width + 1, y + 6, -871753170);
                  g.fill(x, y, x + Math.round(width * fraction), y + 5, color);
                  g.fill(x, y, x + Math.round(width * fraction), y + 1, 1728053247);
                  g.text(mc.font, "O₂ " + OxygenTanks.seconds(left) + " s", x, y - 10, color, true);
               }
            }
         }
      }
   }

   private SpaceClient() {
   }
}
