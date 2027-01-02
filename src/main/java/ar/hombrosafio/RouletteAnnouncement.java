package ar.hombrosafio;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;

public final class RouletteAnnouncement {
   public static final Resource FONT = new Resource(ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette_chat"));
   public static final Resource ICON_FONT = new Resource(ResourceLocation.fromNamespaceAndPath("hombrosafio", "roulette_icons"));
   public static final char FIRST_ICON = '\ue7d0';
   public static final char MULTI_ICON = '\ue7d8';
   public static final int TITLE_MAX = 48;
   public static final int DESCRIPTION_MAX = 400;
   public static final int DESCRIPTION_LINES = 6;
   public static final int CONNECTION_GRAY = 11184810;

   public static String glyph(RouletteColor color) {
      return String.valueOf((char)(59344 + color.ordinal()));
   }

   public static MutableComponent icon(RouletteColor color) {
      return iconGlyph(glyph(color));
   }

   public static MutableComponent multiIcon() {
      return iconGlyph(String.valueOf('\ue7d8'));
   }

   private static MutableComponent iconGlyph(String glyph) {
      return Component.literal(glyph).withStyle(s -> s.withFont(ICON_FONT).withColor(16777215).withBold(false).withItalic(false));
   }

   public static int titleColor(RouletteColor color) {
      return color.argb & 16777215;
   }

   public static int bodyColor(RouletteColor color) {
      int rgb = titleColor(color);
      int r = rgb >> 16 & 0xFF;
      int g = rgb >> 8 & 0xFF;
      int b = rgb & 0xFF;
      return r + (255 - r) * 45 / 100 << 16 | g + (255 - g) * 45 / 100 << 8 | b + (255 - b) * 45 / 100;
   }

   public static String defaultTitle(RouletteColor color) {
      return switch (color) {
         case YELLOW -> "Cambio de Dificultad";
         case RED -> "Momento ReviiL";
         case PINK -> "Ruleta Rosa";
         case PURPLE -> "Ruleta Morada";
         case BLUE -> "Ruleta Azul";
         case CYAN -> "Ruleta Cian";
         case GREEN -> "Ruleta Verde";
         case ORANGE -> "Ruleta Naranja";
         default -> throw new MatchException(null, null);
      };
   }

   public static String normalizeTitle(String title) {
      String t = title == null ? "" : title.strip();
      if (t.isEmpty()) {
         return t;
      }

      char last = t.charAt(t.length() - 1);
      return last != ':' && last != '!' && last != '?' && last != '.' ? t + ":" : t;
   }

   public static MutableComponent notice(RouletteColor color, String title, String description) {
      MutableComponent root = Component.empty();
      root.append(icon(color));
      root.append(Component.literal(" "));
      root.append(Component.literal(normalizeTitle(title)).withStyle(s -> s.withColor(titleColor(color)).withBold(true).withFont(FONT)));
      String body = description == null ? "" : description.strip();
      if (!body.isEmpty()) {
         root.append(Component.literal("\n"));
         root.append(Component.literal(body).withStyle(s -> s.withColor(bodyColor(color)).withBold(false)));
      }

      return root;
   }

   public static MutableComponent message(RouletteColor color, String text) {
      String t = text == null ? "" : text.strip();
      if (color != RouletteColor.YELLOW && color != RouletteColor.RED) {
         int colon = t.indexOf(58);
         if (colon > 0 && colon <= 48 && !t.substring(colon + 1).isBlank()) {
            return notice(color, t.substring(0, colon + 1), t.substring(colon + 1));
         }
      }

      return notice(color, defaultTitle(color), t);
   }

   public static MutableComponent connection(Component vanilla) {
      return Component.empty().append(multiIcon()).append(Component.literal(" ")).append(ChatPresentation.recolor(vanilla, TextColor.fromRgb(11184810)));
   }

   public static boolean isConnectionMessage(Component message) {
      return message.getContents() instanceof TranslatableContents t
         && (t.getKey().startsWith("multiplayer.player.joined") || t.getKey().equals("multiplayer.player.left"));
   }

   public static String problem(String title, String description) {
      String t = title == null ? "" : title.strip();
      String d = description == null ? "" : description.strip();
      if (t.isEmpty() || t.length() > 48) {
         return "El título debe tener entre 1 y 48 caracteres.";
      } else if (t.chars().anyMatch(Character::isISOControl)) {
         return "El título va en una sola línea.";
      } else if (d.length() > 400) {
         return "La descripción puede tener hasta 400 caracteres.";
      } else if (d.chars().anyMatch(c -> c != 10 && Character.isISOControl(c))) {
         return "La descripción tiene caracteres no permitidos.";
      } else if (d.lines().count() > 6L) {
         return "La descripción puede tener hasta 6 líneas.";
      } else {
         return (t + d).chars().anyMatch(c -> c >= 57344 && c <= 63743) ? "El texto no puede llevar glifos privados." : null;
      }
   }

   private RouletteAnnouncement() {
   }
}
