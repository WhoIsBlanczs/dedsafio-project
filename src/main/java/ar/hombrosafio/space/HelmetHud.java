package ar.hombrosafio.space;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.missions.MissionGoals;
import java.lang.reflect.Field;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class HelmetHud {
   private static final int CYAN = -6033935;
   private static final int DIM = -2136740367;
   private static final int FAINT = 1084485105;
   private static final int GOLD = -11930;
   private static final int RED = -42406;
   private static final int PANEL = 1342575648;
   private static final String[] POINTS = new String[]{"N", "NE", "E", "SE", "S", "SO", "O", "NO"};
   private static int wornSince = -1;
   private static Field bossEvents;

   public static boolean active(Minecraft mc) {
      LocalPlayer p = mc.player;
      return p != null
         && !p.isSpectator()
         && !mc.options.hideGui
         && mc.options.getCameraType().isFirstPerson()
         && p.getVehicle() == null
         && p.getItemBySlot(EquipmentSlot.HEAD).is(SpaceSuit.HELMET);
   }

   public static boolean booting(Minecraft mc) {
      return wornSince >= 0 && mc.player != null && mc.player.tickCount - wornSince < 30;
   }

   public static void draw(GuiGraphicsExtractor g, float partial) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer p = mc.player;
      boolean worn = p != null && !p.isSpectator() && p.getVehicle() == null && p.getItemBySlot(EquipmentSlot.HEAD).is(SpaceSuit.HELMET);
      if (!worn) {
         wornSince = -1;
      } else {
         if (wornSince < 0 || wornSince > p.tickCount) {
            wornSince = p.tickCount;
         }

         if (active(mc) && !BlasterClient.fullyScoped()) {
            float time = p.tickCount - wornSince + partial;
            float boot = smooth(time / 30.0F);
            int w = g.guiWidth();
            int h = g.guiHeight();
            int cx = w / 2;
            int cy = h / 2;
            Font font = mc.font;
            visor(g, w, h, boot);
            float yaw = p.getViewYRot(partial);
            float pitch = p.getViewXRot(partial);
            float perDegree = (float)h / ((Integer)mc.options.fov().get()).intValue();
            compass(g, font, cx, yaw, boot, 12 + 19 * bossBars(mc));
            ladder(g, font, cx, cy, pitch, perDegree, boot);
            if (!BlasterClient.holding()) {
               reticle(g, cx, cy, boot);
            }

            Vec3 move = new Vec3(p.getX() - p.xo, p.getY() - p.yo, p.getZ() - p.zo);
            tapes(g, font, cx, cy, move.length() * 20.0, p.getY(), boot);
            suitPanel(g, font, p, h, boot);
            worldPanel(g, font, mc, p, w, h, boot);
            targets(g, font, mc, p, w, h, boot);
            warnings(g, font, p, cx, h, time);
            if (time < 60.0F) {
               String status = time < 30.0F ? "INICIANDO SISTEMAS" + ".".repeat(1 + (int)(time / 6.0F) % 3) : "SISTEMAS EN LÍNEA";
               g.centeredText(font, status, cx, cy + 28, alpha(time < 30.0F ? -6033935 : -11930, time < 30.0F ? 1.0F : 1.0F - smooth((time - 45.0F) / 15.0F)));
            }
         }
      }
   }

   private static void visor(GuiGraphicsExtractor g, int w, int h, float boot) {
      g.fillGradient(0, 0, w, 22, -1879048192, 0);
      g.fillGradient(0, h - 16, w, h, 0, Integer.MIN_VALUE);

      for (int i = 0; i < 10; i++) {
         int a = 112 - i * 7 << 24;
         g.fill(i * 2, 0, i * 2 + 2, h, a);
         g.fill(w - i * 2 - 2, 0, w - i * 2, h, a);
      }

      int r = 42;

      for (int y = 0; y < r; y++) {
         int inset = r - (int)Math.round(Math.sqrt(r * r - (double)(r - y) * (r - y)));
         g.fill(0, y, inset, y + 1, -805306368);
         g.fill(w - inset, y, w, y + 1, -805306368);
         g.fill(0, h - 1 - y, inset, h - y, -805306368);
         g.fill(w - inset, h - 1 - y, w, h - y, -805306368);
         int glow = alpha(-2136740367, boot);
         g.fill(inset, y, inset + 1, y + 1, glow);
         g.fill(w - inset - 1, y, w - inset, y + 1, glow);
         g.fill(inset, h - 1 - y, inset + 1, h - y, glow);
         g.fill(w - inset - 1, h - 1 - y, w - inset, h - y, glow);
      }

      int len = (int)(26.0F * boot);
      int c = alpha(-6033935, boot);
      g.fill(48, 30, 48 + len, 31, c);
      g.fill(48, 30, 49, 30 + len / 2, c);
      g.fill(w - 48 - len, 30, w - 48, 31, c);
      g.fill(w - 49, 30, w - 48, 30 + len / 2, c);
   }

   private static int bossBars(Minecraft mc) {
      try {
         if (bossEvents == null) {
            bossEvents = BossHealthOverlay.class.getDeclaredField("events");
            bossEvents.setAccessible(true);
         }

         return Math.min(3, ((Map)bossEvents.get(mc.gui.getBossOverlay())).size());
      } catch (ReflectiveOperationException | RuntimeException e) {
         return 0;
      }
   }

   private static void compass(GuiGraphicsExtractor g, Font font, int cx, float yaw, float boot, int y) {
      float heading = ((yaw + 180.0F) % 360.0F + 360.0F) % 360.0F;
      int half = (int)(80.0F * boot);
      g.fill(cx - half, y + 10, cx + half, y + 11, alpha(-2136740367, boot));

      for (int deg = (int)Math.floor((heading - 42.0F) / 5.0F) * 5; deg <= heading + 42.0F; deg += 5) {
         int x = cx + Math.round((deg - heading) * 2.0F);
         if (Math.abs(x - cx) <= half) {
            int d = (deg % 360 + 360) % 360;
            boolean major = d % 45 == 0;
            g.fill(x, y + (major ? 5 : 8), x + 1, y + 10, alpha(major ? -6033935 : -2136740367, boot));
            if (major) {
               g.centeredText(font, POINTS[d / 45], x, y - 4, alpha(d == 0 ? -11930 : -6033935, boot));
            }
         }
      }

      g.centeredText(font, "▼", cx, y + 11, alpha(-11930, boot));
      g.centeredText(font, String.format(Locale.ROOT, "%03d°", new Object[]{Math.round(heading) % 360}), cx, y + 20, alpha(-6033935, boot));
   }

   private static void ladder(GuiGraphicsExtractor g, Font font, int cx, int cy, float pitch, float perDegree, float boot) {
      for (int elev = -80; elev <= 80; elev += 10) {
         int y = cy - Math.round((elev + pitch) * perDegree);
         if (Math.abs(y - cy) <= 60) {
            float fade = boot * (1.0F - Math.abs(y - cy) / 70.0F);
            int col = alpha(elev == 0 ? -6033935 : -2136740367, fade);
            int outer = elev == 0 ? 70 : 34;
            int inner = elev == 0 ? 22 : 16;
            if (elev < 0) {
               for (int x = inner; x < outer; x += 4) {
                  g.fill(cx - x - 2, y, cx - x, y + 1, col);
                  g.fill(cx + x, y, cx + x + 2, y + 1, col);
               }
            } else {
               g.fill(cx - outer, y, cx - inner, y + 1, col);
               g.fill(cx + inner, y, cx + outer, y + 1, col);
            }

            if (elev != 0) {
               g.fill(cx - outer, y, cx - outer + 1, y + (elev > 0 ? 3 : -3), col);
               g.fill(cx + outer - 1, y, cx + outer, y + (elev > 0 ? 3 : -3), col);
               String label = Integer.toString(Math.abs(elev));
               g.text(font, label, cx + outer + 3, y - 4, col, false);
               g.text(font, label, cx - outer - 3 - font.width(label), y - 4, col, false);
            }
         }
      }
   }

   private static void reticle(GuiGraphicsExtractor g, int cx, int cy, float boot) {
      int c = alpha(-6033935, boot);
      int s = 9;

      for (int sx = -1; sx <= 1; sx += 2) {
         for (int sy = -1; sy <= 1; sy += 2) {
            int x = cx + sx * s;
            int y = cy + sy * s;
            g.fill(Math.min(x, x - sx * 4), y, Math.max(x, x - sx * 4) + 1, y + 1, c);
            g.fill(x, Math.min(y, y - sy * 4), x + 1, Math.max(y, y - sy * 4) + 1, c);
         }
      }

      g.fill(cx, cy, cx + 1, cy + 1, alpha(-11930, boot));
   }

   private static void tapes(GuiGraphicsExtractor g, Font font, int cx, int cy, double speed, double altitude, float boot) {
      tape(g, font, cx - 118, cy, speed, 2.0, 5, "VEL", String.format(Locale.ROOT, "%.1f", new Object[]{speed}), "m/s", true, boot);
      tape(g, font, cx + 118, cy, altitude, 0.5, 20, "ALT", Long.toString(Math.round(altitude)), "m", false, boot);
   }

   private static void tape(
      GuiGraphicsExtractor g,
      Font font,
      int x,
      int cy,
      double value,
      double pxPerUnit,
      int step,
      String name,
      String shown,
      String unit,
      boolean left,
      float boot
   ) {
      int half = (int)(48.0F * boot);
      int col = alpha(-2136740367, boot);
      g.fill(x, cy - half, x + 1, cy + half, col);
      double first = Math.floor((value - half / pxPerUnit) / step) * step;

      for (double v = first; v <= value + half / pxPerUnit; v += step) {
         int y = cy - (int)Math.round((v - value) * pxPerUnit);
         if (Math.abs(y - cy) <= half && !(v < 0.0)) {
            boolean major = Math.round(v) % (step * 5) == 0L;
            int len = major ? 6 : 3;
            g.fill(left ? x - len : x + 1, y, left ? x : x + 1 + len, y + 1, col);
         }
      }

      int bw = Math.max(34, font.width(shown) + 8);
      int bx = left ? x - bw - 8 : x + 8;
      g.fill(bx, cy - 6, bx + bw, cy + 6, alpha(1342575648, boot));
      g.outline(bx, cy - 6, bw, 12, alpha(-6033935, boot));
      g.centeredText(font, shown, bx + bw / 2, cy - 4, alpha(-6033935, boot));
      g.centeredText(font, name + " · " + unit, bx + bw / 2, cy - half - 11, alpha(-2136740367, boot));
   }

   private static void suitPanel(GuiGraphicsExtractor g, Font font, Player p, int h, float boot) {
      int x = 28;
      int y = h - 92;
      int col = alpha(-6033935, boot);
      g.fill(x - 4, y - 4, x + 92, y + 66, alpha(1342575648, boot));
      g.fill(x - 4, y - 4, x + 92, y - 3, col);
      g.text(font, "TRAJE · HS-1", x, y, alpha(-11930, boot), false);
      String[] names = new String[]{"CASCO", "PECHERA", "PIERNAS", "BOTAS"};
      EquipmentSlot[] slots = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

      for (int i = 0; i < 4; i++) {
         ItemStack stack = p.getItemBySlot(slots[i]);
         boolean suit = SpaceSuit.fullSuitPiece(stack, slots[i]);
         int ry = y + 11 + i * 9;
         float health = !suit ? 0.0F : (i == 1 ? 1.0F : (stack.isDamageableItem() ? 1.0F - (float)stack.getDamageValue() / stack.getMaxDamage() : 1.0F));
         g.text(font, names[i], x, ry, alpha(suit ? -6033935 : -42406, boot), false);
         bar(g, x + 44, ry + 2, 40, health, suit ? (health > 0.3F ? -6033935 : -11930) : -42406, boot);
      }

      ItemStack tank = OxygenTanks.worn(p);
      int oy = y + 49;
      if (tank.isEmpty()) {
         g.text(font, "O₂  SIN TANQUE", x, oy, alpha(-42406, boot), false);
      } else {
         float air = (float)OxygenTanks.oxygen(tank) / tank.getMaxDamage();
         g.text(font, "O₂ " + OxygenTanks.seconds(OxygenTanks.oxygen(tank)) + " s", x, oy, alpha(air > 0.25F ? -6033935 : -42406, boot), false);
         bar(g, x + 44, oy + 2, 40, air, air > 0.25F ? -11544321 : -42406, boot);
      }
   }

   private static void worldPanel(GuiGraphicsExtractor g, Font font, Minecraft mc, Player p, int w, int h, float boot) {
      int x = w - 120;
      int y = h - 92;
      g.fill(x - 4, y - 4, x + 92, y + 44, alpha(1342575648, boot));
      g.fill(x - 4, y - 4, x + 92, y - 3, alpha(-6033935, boot));
      boolean space = SpaceWorld.is(mc.level);
      boolean cube = CubeClient.inside(mc, p.position());
      Planet planet = Planet.at(mc.level, p.getX());
      String id = mc.level.dimension().location().toString();
      String named = (String)MissionGoals.worlds().getOrDefault(id, mc.level.dimension().location().getPath().replace('_', ' '));
      String place = cube
         ? "CUBO PHORA"
         : (
            space
               ? "ESPACIO · " + (planet == Planet.EARTH ? "CASA" : planet.label.toUpperCase())
               : named.replaceFirst("^(la|el) ", "").toUpperCase(Locale.ROOT)
         );
      g.text(font, "ENTORNO", x, y, alpha(-11930, boot), false);
      g.text(font, place.length() > 16 ? place.substring(0, 16) : place, x, y + 11, alpha(-6033935, boot), false);
      boolean vacuum = space && !p.isPassenger();
      g.text(
         font,
         vacuum ? "AIRE: VACÍO" : (p.isEyeInFluid(FluidTags.WATER) ? "AIRE: AGUA" : "AIRE: RESPIRABLE"),
         x,
         y + 20,
         alpha(vacuum ? -11930 : -6033935, boot),
         false
      );
      boolean weightless = SpaceWorld.zeroGravity(p) || space;
      g.text(font, weightless ? "GRAVEDAD: 0 G" : "GRAVEDAD: 1 G", x, y + 29, alpha(weightless ? -11930 : -6033935, boot), false);
   }

   private static void targets(GuiGraphicsExtractor g, Font font, Minecraft mc, Player p, int w, int h, float boot) {
      if (!(boot < 1.0F)) {
         Spaceship nearest = null;
         double best = 16384.0;

         for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Spaceship s) {
               double d = s.distanceToSqr(p);
               if (d < best) {
                  best = d;
                  nearest = s;
               }
            }
         }

         if (nearest != null) {
            Camera camera = C.mainCamera(mc.gameRenderer);
            Vec3 d = nearest.position().add(nearest.cabinOffset(new Vec3(0.0, 2.6, 0.0), 1.0F)).subtract(C.position(camera));
            double dist = d.length();
            if (!(dist < 12.0)) {
               Vec3 forward = Vec3.directionFromRotation(C.xRot(camera), C.yRot(camera));
               Vec3 right = forward.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
               Vec3 up = right.cross(forward);
               double focal = h / 2.0 / Math.tan(Math.toRadians(C.getFov(camera) / 2.0));
               double ahead = d.dot(forward);
               int cx = w / 2;
               int cy = h / 2;
               int m = 50;
               int mx = ahead > 0.1 ? cx + (int)Math.round(focal * d.dot(right) / ahead) : Integer.MIN_VALUE;
               int my = ahead > 0.1 ? cy - (int)Math.round(focal * d.dot(up) / ahead) : Integer.MIN_VALUE;
               double relYaw = Math.atan2(d.dot(right), ahead);
               double relPitch = Math.atan2(-d.dot(up), Math.max(0.001, Math.hypot(ahead, d.dot(right))));
               String label = "NAVE  " + Math.round(dist) + " m";
               if (ahead > 0.1 && mx > m && mx < w - m && my > m && my < h - m) {
                  int s = Math.max(8, Math.min(26, (int)(240.0 / dist)));

                  for (int sx = -1; sx <= 1; sx += 2) {
                     for (int sy = -1; sy <= 1; sy += 2) {
                        int x = mx + sx * s;
                        int y = my + sy * s;
                        g.fill(Math.min(x, x - sx * 5), y, Math.max(x, x - sx * 5) + 1, y + 1, -11930);
                        g.fill(x, Math.min(y, y - sy * 5), x + 1, Math.max(y, y - sy * 5) + 1, -11930);
                     }
                  }

                  g.centeredText(font, label, mx, my - s - 11, -11930);
               } else {
                  double angle = Math.atan2(relPitch, relYaw);
                  String arrow = Math.abs(Math.cos(angle)) > Math.abs(Math.sin(angle))
                     ? (Math.cos(angle) > 0.0 ? "▶" : "◀")
                     : (Math.sin(angle) > 0.0 ? "▼" : "▲");
                  g.centeredText(font, arrow + " " + label, cx, cy - 34, -11930);
               }
            }
         }
      }
   }

   private static void warnings(GuiGraphicsExtractor g, Font font, Player p, int cx, int h, float time) {
      String text = null;
      ItemStack tank = OxygenTanks.worn(p);
      boolean space = SpaceWorld.is(p.level());
      if (!space || !tank.isEmpty() && OxygenTanks.oxygen(tank) > 0) {
         if (!tank.isEmpty() && OxygenTanks.oxygen(tank) < tank.getMaxDamage() / 4) {
            text = "⚠ OXÍGENO BAJO";
         } else if (space && p.getY() < 600.0) {
            text = "▼ REINGRESO A LA ATMÓSFERA ▼";
         } else if (space && !SpaceSuit.fullSuit(p)) {
            text = "TRAJE INCOMPLETO · PROPULSORES APAGADOS";
         } else if (p.hurtTime > 0) {
            text = "⚠ IMPACTO";
         }
      } else {
         text = "⚠ SIN OXÍGENO ⚠";
      }

      if (text != null) {
         boolean on = (int)(time / 8.0F) % 2 == 0;
         g.centeredText(Minecraft.getInstance().font, text, cx, h - 72, on ? -42406 : -25958);
      }
   }

   private static void bar(GuiGraphicsExtractor g, int x, int y, int width, float fraction, int color, float boot) {
      g.fill(x, y, x + width, y + 4, alpha(1610612736, boot));
      g.fill(x, y, x + Math.round(width * Math.clamp(fraction, 0.0F, 1.0F)), y + 4, alpha(color, boot));
   }

   private static int alpha(int argb, float f) {
      return Math.max(4, Math.round((argb >>> 24 & 0xFF) * Math.clamp(f, 0.0F, 1.0F))) << 24 | argb & 16777215;
   }

   private static float smooth(float x) {
      float t = Math.clamp(x, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private HelmetHud() {
   }
}
