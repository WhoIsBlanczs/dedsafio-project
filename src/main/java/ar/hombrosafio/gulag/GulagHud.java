package ar.hombrosafio.gulag;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.gulag.GulagPayload.Row;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.itemgroup.v1.FabricCreativeInventoryScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import ar.hombrosafio.compat.cliente.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import ar.hombrosafio.compat.cliente.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.item.CreativeModeTab;

public final class GulagHud {
   private static GulagPayload state = GulagPayload.NONE;
   private static final Map<UUID, PlayerSkin> skins = new HashMap();
   private static CreativeModeInventoryScreen buildInventory;

   public static boolean hidesName(UUID player) {
      return state.visible() && state.hiddenNames().contains(player);
   }

   public static boolean active() {
      return state.visible();
   }

   public static boolean longRace() {
      return state.visible() && state.phase().startsWith("Carrera larga");
   }

   public static void register() {
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> {
         if (!(state.visible() && state.phase().startsWith("Build Battle · Construcción") && mc.screen instanceof CreativeModeInventoryScreen screen)) {
            buildInventory = null;
         } else if (buildInventory != screen) {
            CreativeModeTab tab = (CreativeModeTab)P.getValue(BuiltInRegistries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath("hombrosafio", "build_battle"));
            FabricCreativeInventoryScreen pages = (FabricCreativeInventoryScreen)(Object)screen;
            int page = pages.getPage(tab);
            if (page >= 0) {
               pages.switchToPage(page);
               if (pages.setSelectedItemGroup(tab)) {
                  buildInventory = screen;
               }
            }
         }
      });
      ClientPlayNetworking.registerGlobalReceiver(GulagPayload.TYPE, (p, c) -> c.client().execute(() -> {
         state = p;
         GulagMusic.receive(c.client(), p);
         if (c.client().getConnection() != null) {
            for (Row row : p.top()) {
               PlayerInfo info = c.client().getConnection().getPlayerInfo(row.id());
               if (info != null) {
                  skins.put(row.id(), info.getSkin());
               }
            }
         }
      }));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> {
         state = GulagPayload.NONE;
         skins.clear();
         GulagMusic.stop(c);
      });
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("hombrosafio", "gulag_top"), (g, d) -> render(g));
   }

   private static void render(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (state.visible() && mc.level != null) {
         if (state.phase().startsWith("Build Battle")) {
            String theme = mc.font.plainSubstrByWidth(state.arena(), g.guiWidth() / 2);
            String detail = state.phase()
               + (state.seconds() > 0 ? " · " + String.format("%d:%02d", new Object[]{state.seconds() / 60, state.seconds() % 60}) : "");
            g.text(mc.font, theme, (g.guiWidth() - mc.font.width(theme)) / 2, 8, -8790);
            g.text(mc.font, detail, (g.guiWidth() - mc.font.width(detail)) / 2, 20, -1591809);
         }

         boolean expanded = mc.options.keyPlayerList.isDown();
         if (state.phase().startsWith("Carrera larga") && !expanded && !state.role().equals("Espectador")) {
            renderLongRaceHud(g, mc);
         } else {
            Font font = mc.font;
            int w = expanded ? 176 : 148;
            int h = expanded ? 278 : 121;
            int limit = expanded ? 15 : 5;
            float scale = Math.min(0.85F, Math.min((g.guiHeight() - 16.0F) / h, g.guiWidth() * (expanded ? 0.32F : 0.22F) / w));
            float x = g.guiWidth() / scale - w - 8.0F;
            float y = 8.0F / scale;
            g.pose().pushMatrix();
            g.pose().scale(scale, scale);
            g.pose().translate(x, y);
            g.fill(-2, -2, w + 2, h + 2, -603517933);
            g.fill(0, 0, w, h, -435020502);
            g.fill(0, 0, 3, h, -13051460);
            g.fill(3, 0, w, expanded ? 29 : 27, -15189181);
            String clock = state.seconds() > 0 ? String.format("%d:%02d", new Object[]{state.seconds() / 60, state.seconds() % 60}) : "";
            g.text(
               font,
               state.phase().startsWith("Build Battle")
                  ? "BUILD BATTLE"
                  : (
                     state.phase().startsWith("Pilares")
                        ? "PILARES"
                        : (
                           state.phase().startsWith("Fundición")
                              ? "LA FUNDICIÓN"
                              : (
                                 state.phase().startsWith("Papa Caliente")
                                    ? "PAPA CALIENTE"
                                    : (
                                       state.phase().equals("Piso en caída")
                                          ? "PISO EN CAÍDA"
                                          : (
                                             state.phase().startsWith("Carrera larga")
                                                ? "GRAN PREMIO"
                                                : (state.phase().startsWith("Duelo Orbital") ? "DUELO ORBITAL" : ColiseoHud.titulo("GULAG", state))
                                          )
                                    )
                              )
                        )
                  ),
               10,
               6,
               -9243439
            );
            if (expanded) {
               g.text(font, "SEGUNDA OPORTUNIDAD", 10, 18, -4663330);
               g.text(font, font.plainSubstrByWidth(state.phase(), w - 20 - font.width(clock)) + " " + clock, 10, 35, -864381);
               ColiseoHud.texto(g, font, ColiseoHud.recorte(font, state.arena().isEmpty() ? "Preparando partida" : state.arena(), w - 20), 10, 47, -5521200);
               g.text(font, "TOP 15", 10, 63, -1248779);
               g.text(font, "PTS", w - 30, 63, -5521200);
            } else {
               g.text(font, clock, w - 9 - font.width(clock), 6, -864381);
               g.text(font, font.plainSubstrByWidth("TOP 5 · " + state.role(), w - 20), 10, 18, -4663330);
            }

            for (int i = 0; i < limit; i++) {
               int ry = (expanded ? 76 : 32) + i * 11;
               boolean exists = i < state.top().size();
               Row row = exists ? (Row)state.top().get(i) : null;
               boolean own = row != null && mc.player != null && row.id().equals(mc.player.getUUID());
               g.fill(8, ry - 1, w - 6, ry + 10, own ? -14333107 : (i % 2 == 0 ? 1613907544 : 807612736));
               int color = i == 0 ? -12197 : (i == 1 ? -2431249 : (i == 2 ? -2579332 : -7297609));
               g.text(font, Integer.toString(i + 1), 11, ry + 1, color);
               if (row == null) {
                  g.text(font, "—", 41, ry + 1, -10456189);
               } else {
                  PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(row.id());
                  if (info != null) {
                     skins.put(row.id(), info.getSkin());
                  }

                  PlayerFaceExtractor.extractRenderState(g, (PlayerSkin)skins.getOrDefault(row.id(), DefaultPlayerSkin.get(row.id())), 29, ry, 9);
                  g.text(
                     font, font.plainSubstrByWidth(row.name(), expanded ? 86 : 61), 41, ry + 1, row.winner() ? -9243439 : (row.online() ? -1116936 : -7233359)
                  );
                  String points = Integer.toString(row.points());
                  g.text(font, points, w - 10 - font.width(points), ry + 1, -995464);
               }
            }

            int footer = expanded ? 244 : 91;
            g.fill(9, footer, w - 8, footer + 1, -13282463);
            g.text(
               font,
               (expanded ? "Tu puesto: " : "") + (state.rank() == 0 ? "—" : "#" + state.rank()) + " · " + state.points() + " pts",
               10,
               footer + 6,
               -1379595
            );
            g.text(
               font,
               expanded
                  ? state.role() + " · Ronda " + state.round()
                  : (
                     state.phase().startsWith("Fundición · ")
                        ? font.plainSubstrByWidth(state.phase().substring(12), w - 20)
                        : (
                           !state.phase().startsWith("Carrera larga") && !state.phase().startsWith("Duelo Orbital")
                              ? "TAB: top 15 · R" + state.round()
                              : font.plainSubstrByWidth(state.role(), w - 20)
                        )
                  ),
               10,
               footer + 19,
               -9250357
            );
            g.pose().popMatrix();
         }
      }
   }

   private static void renderLongRaceHud(GuiGraphicsExtractor g, Minecraft mc) {
      Font font = mc.font;
      int w = 158;
      int h = 116;
      float scale = Math.min(0.9F, Math.min((g.guiHeight() - 16.0F) / h, g.guiWidth() * 0.24F / w));
      float x = g.guiWidth() / scale - w - 8.0F;
      float y = 8.0F / scale;
      g.pose().pushMatrix();
      g.pose().scale(scale, scale);
      g.pose().translate(x, y);
      g.fill(-2, -2, w + 2, h + 2, -603517933);
      g.fill(0, 0, w, h, -435020502);
      g.fill(0, 0, 3, h, -13051460);
      g.fill(3, 0, w, 23, -15189181);
      String clock = state.seconds() > 0 ? String.format("%d:%02d", new Object[]{state.seconds() / 60, state.seconds() % 60}) : "";
      g.text(font, "GRAN PREMIO", 10, 7, -9243439);
      g.text(font, clock, w - 9 - font.width(clock), 7, -864381);
      String role = state.role();
      if (role.startsWith("Llegaste")) {
         g.text(font, "¡META!", 10, 34, -9243487);
         g.text(font, font.plainSubstrByWidth(role, w - 20), 10, 50, -12197);
         g.text(font, "Esperando al resto...", 10, 68, -6310716);
      } else {
         int cp = 0;
         int cpTotal = 30;
         int lap = 1;
         int laps = 1;
         int place = state.rank();
         Matcher m = Pattern.compile("CP\\s+(\\d+)/(\\d+).*?V(\\d+)/(\\d+)(?:.*?(\\d+)°)?").matcher(role);
         if (m.find()) {
            cp = Integer.parseInt(m.group(1));
            cpTotal = Math.max(1, Integer.parseInt(m.group(2)));
            lap = Integer.parseInt(m.group(3));
            laps = Math.max(1, Integer.parseInt(m.group(4)));
            if (m.group(5) != null) {
               place = Integer.parseInt(m.group(5));
            }
         }

         int racers = Math.max(place, state.remaining());
         int placeColor = place == 1 ? -12197 : (place == 2 ? -2431249 : (place == 3 ? -2579332 : -1116936));
         g.fill(8, 29, w - 8, 48, 1612723012);
         g.text(font, "PUESTO", 13, 35, -6310716);
         String posText = (place > 0 ? place + "°" : "—") + (racers > 0 ? " / " + racers : "");
         g.text(font, posText, w - 13 - font.width(posText), 35, placeColor);
         int lapsLeft = Math.max(0, laps - lap);
         g.text(font, "Vuelta " + lap + "/" + laps, 10, 55, -1116936);
         String lapRight = lapsLeft == 0 ? "¡Última!" : (lapsLeft == 1 ? "Queda 1" : "Quedan " + lapsLeft);
         g.text(font, lapRight, w - 10 - font.width(lapRight), 55, lapsLeft == 0 ? -12197 : -9250357);
         int cpLeft = Math.max(0, cpTotal - cp);
         g.text(font, "Aros " + cp + "/" + cpTotal, 10, 71, -1116936);
         String cpRight = cpLeft == 0 ? "¡Meta!" : (cpLeft == 1 ? "Falta 1" : "Faltan " + cpLeft);
         g.text(font, cpRight, w - 10 - font.width(cpRight), 71, cpLeft <= 3 ? -12197 : -4663330);
         int barW = w - 20;
         int fillW = Math.min(barW, Math.round(barW * ((float)cp / cpTotal)));
         g.fill(10, 84, 10 + barW, 90, -14733506);
         if (fillW > 0) {
            g.fill(10, 84, 10 + fillW, 90, -13051460);
         }
      }

      g.fill(9, 97, w - 8, 98, -13282463);
      g.text(font, "TAB: ver posiciones", 10, 103, -9250357);
      g.pose().popMatrix();
   }
}
