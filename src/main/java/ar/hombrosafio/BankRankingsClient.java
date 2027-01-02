package ar.hombrosafio;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.BankRankings.Row;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import ar.hombrosafio.compat.cliente.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.component.ResolvableProfile;

public final class BankRankingsClient {
   private static BankRankings snapshot;
   private static long frames;
   private static final ResourceLocation[] CHIPS = new ResourceLocation[]{
      ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/item/chip_red.png"),
      ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/item/chip_green.png"),
      ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/item/chip_blue.png")
   };
   private static final Map<UUID, ResolvableProfile> profiles = new HashMap();
   private static long lastDraw;
   private static long openedAt;
   private static final ResourceLocation GOLD = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/gui/bank_gold.png");
   private static final ResourceLocation GLINT = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/gui/bank_glint.png");
   private static final BankRankingsClient.CachedName[] shinyNames = new BankRankingsClient.CachedName[3];

   public static BankRankings snapshot() {
      return snapshot;
   }

   public static long renderedFrames() {
      return frames;
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(BankRankings.TYPE, (p, c) -> c.client().execute(() -> snapshot = p));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> {
         snapshot = null;
         profiles.clear();
      });
   }

   public static boolean enabled() {
      return snapshot != null;
   }

   public static void begin(GuiGraphicsExtractor g) {
      long now = System.nanoTime() / 1000000L;
      if (now - lastDraw > 200L) {
         openedAt = now;
      }

      lastDraw = now;
      float scale = Math.min(1.0F, Math.min((g.guiWidth() - 12) / 900.0F, (g.guiHeight() - 12) / 240.0F));
      g.pose().pushMatrix();
      g.pose().translate((g.guiWidth() - 900.0F * scale) / 2.0F, 4.0F);
      g.pose().scale(scale, scale);
   }

   public static void end(GuiGraphicsExtractor g) {
      try {
         frames++;
         panel(g, 670, 225, "JUGADORES", snapshot.players(), true);
         g.pose().pushMatrix();
         g.pose().translate(0.0F, 116.0F);
         panel(g, 670, 225, "EQUIPOS", snapshot.teams(), false);
         g.pose().popMatrix();
      } finally {
         g.pose().popMatrix();
      }
   }

   private static void panel(GuiGraphicsExtractor g, int x, int width, String title, List<Row> rows, boolean players) {
      Minecraft mc = Minecraft.getInstance();
      Font font = mc.font;
      int height = 108;
      gold(g, x, 8, width, height);
      g.centeredText(font, title, x + width / 2, 17, -13097970);
      g.fill(x + 8, 32, x + width - 8, 33, 1885357088);
      if (rows.isEmpty()) {
         g.centeredText(font, "Sin depósitos", x + width / 2, 49, -10139613);
      }

      int split = players ? 112 : 94;

      for (int i = 0; i < rows.size(); i++) {
         Row r = (Row)rows.get(i);
         int y = 39 + i * 15;
         g.fill(x + 5, y - 2, x + width - 5, y + 11, i % 2 == 0 ? 423502600 : 218100413);
         g.text(font, Integer.toString(i + 1), x + 8, y, -10272227, false);
         int nameX = x + 23;
         if (players && r.playerId() != null) {
            PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(r.playerId());
            if (info != null) {
               profiles.computeIfAbsent(r.playerId(), id -> ResolvableProfile.createResolved(info.getProfile()));
            }

            if (info != null) {
               PlayerFaceExtractor.extractRenderState(g, info.getSkin(), nameX, y, 9);
            } else {
               C.extractRenderState(
                  g, (ResolvableProfile)profiles.computeIfAbsent(r.playerId(), id -> ResolvableProfile.createUnresolved(r.name())), nameX, y, 9
               );
            }

            nameX += 12;
         }

         String name = font.plainSubstrByWidth(r.name(), x + split - nameX - 5);
         if (!name.equals(r.name())) {
            name = font.plainSubstrByWidth(r.name(), x + split - nameX - 11) + "…";
         }

         int nameColor = players ? (i == 0 ? -10390 : (i == 1 ? -2038035 : (i == 2 ? -2715562 : -13031921))) : 0xFF000000 | r.color();
         if (players && i < 3) {
            g.text(font, shinyName(name, nameColor, i), nameX, y, nameColor, true);
         } else {
            g.text(font, name, nameX, y, nameColor, true);
         }

         money(g, x + split, y, width - split - 9, new long[]{r.red(), r.green(), r.blue()}, " ", -13031921);
      }
   }

   private static void gold(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      g.blit(GOLD, x, y, x + w, y + h, 0.0F, 1.0F, 0.0F, 1.0F);
      long elapsed = (System.nanoTime() / 1000000L - openedAt) % 4800L;
      double progress = (elapsed - 300L) / 1700.0;
      if (progress >= 0.0 && progress <= 1.0) {
         float u = (float)((512.0 - (-85.0 + progress * (w + 180))) / 1024.0);
         g.blit(GLINT, x + 3, y + 3, x + w - 3, y + h - 3, u + 0.0029296875F, u + (w - 3) / 1024.0F, 3.0F / h, (float)(h - 3) / h);
      }
   }

   private static FormattedCharSequence shinyName(String name, int color, int rank) {
      long frame = System.nanoTime() / 50000000L;
      BankRankingsClient.CachedName cached = shinyNames[rank];
      if (cached == null || cached.frame() != frame || cached.color() != color || !cached.name().equals(name)) {
         MutableComponent marked = Component.literal(name).withStyle(style -> style.withColor(color & 16777215).withFont(RouletteAnnouncement.FONT));
         ArrayList<FormattedCharSequence> glyphs = new ArrayList();
         RouletteChatGlint.wrap(marked.getVisualOrderText()).accept((index, style, cp) -> {
            glyphs.add(FormattedCharSequence.codepoint(cp, style));
            return true;
         });
         cached = new BankRankingsClient.CachedName(name, color, frame, FormattedCharSequence.composite(glyphs));
         shinyNames[rank] = cached;
      }

      return cached.text();
   }

   private static void money(GuiGraphicsExtractor g, int x, int y, int width, long[] amounts, String separator, int color) {
      Font font = Minecraft.getInstance().font;
      int full = 0;

      for (long n : amounts) {
         full += 12 + font.width(Long.toString(n));
      }

      full += 2 * font.width(separator);
      float scale = Math.min(1.0F, (float)width / Math.max(1, full));
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(scale, scale);

      try {
         int cursor = 0;

         for (int i = 0; i < 3; i++) {
            g.blit(CHIPS[i], cursor, 0, cursor + 10, 10, 0.0F, 1.0F, 0.0F, 1.0F);
            cursor += 12;
            String n = Long.toString(amounts[i]);
            g.text(font, n, cursor, 1, color, false);
            cursor += font.width(n);
            if (i < 2) {
               g.text(font, separator, cursor, 1, color, false);
               cursor += font.width(separator);
            }
         }
      } finally {
         g.pose().popMatrix();
      }
   }

   private BankRankingsClient() {
   }

   private record CachedName(String name, int color, long frame, FormattedCharSequence text) {
   }
}
