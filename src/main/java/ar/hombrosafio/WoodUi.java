package ar.hombrosafio;

import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class WoodUi {
   public static final int OUTLINE = -15464188;
   public static final int OUTLINE_INNER = -14150645;
   public static final int OAK = -8502235;
   public static final int OAK_LIGHT = -5938118;
   public static final int OAK_DARK = -11656432;
   public static final int GRAIN = -9751015;
   public static final int PEG = -11919088;
   public static final int LIP = -11919344;
   public static final int LIP_INNER = -9882344;
   public static final int BEAM = -8568028;
   public static final int BEAM_EDGE = -12707060;
   public static final int BEAM_LIGHT = -6332105;
   public static final int PLANK = -7382739;
   public static final int PLANK_SEAM = -8697309;
   public static final int PLANK_SEAM_LIGHT = -6659275;
   public static final int GROOVE_LIGHT = -6133701;
   public static final int PARCHMENT = -4478583;
   public static final int ROW = -3031137;
   public static final int ROW_HOVER = -2109778;
   public static final int ROW_LIGHT = -2438487;
   public static final int ROW_SHADOW = -4216440;
   public static final int ROW_GAP = -4807548;
   public static final int SCROLL_TRACK = -6386836;
   public static final int SCROLL_THUMB = -9749474;
   public static final int SCROLL_THUMB_LIGHT = -6529740;
   public static final int GREEN = -11310275;
   public static final int GREEN_HOVER = -10453945;
   public static final int GREEN_LIGHT = -9663920;
   public static final int GREEN_DARK = -12890581;
   public static final int GREEN_EDGE = -13746655;
   public static final int INK = -12966892;
   public static final int INK_SOFT = -11849186;
   public static final int INK_MUTED = -8756922;
   public static final int INK_GREEN = -13673954;
   public static final int TITLE = -529706;
   public static final int CREAM = -661034;
   public static final int TAN = -2507111;
   public static final int WARM = -10072;
   public static final int HOVER_EDGE = -3237276;

   private WoodUi() {
   }

   public static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, int ix, int iy, int iw, int ih) {
      g.fill(x - 2, y - 2, x + w + 2, y + h + 2, -15464188);
      g.fill(x - 1, y - 1, x + w + 1, y + h + 1, -14150645);
      g.fill(x, y, x + w, y + h, -8502235);
      g.fill(x + 1, y + 1, x + w - 1, y + 3, -5938118);
      g.fill(x + 1, y + 1, x + 3, y + h - 1, -5938118);
      g.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, -11656432);
      g.fill(x + w - 3, y + 1, x + w - 1, y + h - 1, -11656432);
      g.fill(x + 3, y + 6, x + w - 3, y + 7, -9751015);
      g.fill(x + 3, y + h - 7, x + w - 3, y + h - 6, -9751015);
      g.fill(x + 6, y + 7, x + 7, y + h - 7, -9751015);
      g.fill(x + w - 7, y + 7, x + w - 6, y + h - 7, -9751015);
      g.fill(x + 4, y + 4, x + 7, y + 7, -11919088);
      g.fill(x + w - 7, y + 4, x + w - 4, y + 7, -11919088);
      g.fill(x + 4, y + h - 7, x + 7, y + h - 4, -11919088);
      g.fill(x + w - 7, y + h - 7, x + w - 4, y + h - 4, -11919088);
      g.fill(ix - 2, iy - 2, ix + iw + 2, iy + ih + 2, -11919344);
      g.fill(ix - 1, iy - 1, ix + iw + 1, iy + ih + 1, -9882344);
   }

   public static void beam(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      g.fill(x, y, x + w, y + h, -8568028);
      if (w <= h) {
         g.fill(x, y, x + 1, y + h, -12707060);
         g.fill(x + 1, y, x + 3, y + h, -6332105);
         g.fill(x + w - 2, y, x + w - 1, y + h, -11656432);
         g.fill(x + w - 1, y, x + w, y + h, -12707060);
      } else {
         g.fill(x, y, x + w, y + 1, -12707060);
         g.fill(x, y + 1, x + w, y + 3, -6332105);
         g.fill(x, y + h - 2, x + w, y + h - 1, -11656432);
         g.fill(x, y + h - 1, x + w, y + h, -12707060);
      }
   }

   public static void planks(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      g.fill(x, y, x + w, y + h, -7382739);

      for (int py = y + 18; py < y + h - 4; py += 18) {
         g.fill(x + 1, py, x + w - 1, py + 1, -8697309);
         g.fill(x + 1, py + 1, x + w - 1, py + 2, -6659275);
      }
   }

   public static void groove(GuiGraphicsExtractor g, int x, int y, int w) {
      g.fill(x, y, x + w, y + 1, -11656432);
      g.fill(x, y + 1, x + w, y + 2, -6133701);
   }

   public static void row(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean selected, boolean hovered) {
      if (selected) {
         g.fill(x, y, x + w, y + h, hovered ? -10453945 : -11310275);
         g.fill(x, y, x + w, y + 1, -9663920);
         g.fill(x, y, x + 1, y + h, -9663920);
         g.fill(x, y + h - 1, x + w, y + h, -12890581);
         g.fill(x + w - 1, y, x + w, y + h, -12890581);
         g.outline(x, y, w, h, -13746655);
      } else {
         g.fill(x, y, x + w, y + h, hovered ? -2109778 : -3031137);
         g.fill(x + 1, y, x + w - 1, y + 1, -2438487);
         g.fill(x, y + h - 1, x + w, y + h, -4216440);
      }
   }

   public static void blankRow(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      g.fill(x, y, x + w, y + h, -3031137);
      g.fill(x + 1, y, x + w - 1, y + 1, -2438487);
   }

   public static void well(GuiGraphicsExtractor g, int x, int y, int size) {
      g.fill(x, y, x + size, y + size, -11985132);
      g.fill(x + 1, y + 1, x + size - 1, y + size - 1, -9426910);
      g.fill(x + 3, y + 3, x + size - 3, y + size - 3, -12182254);
      int wx = x + 5;
      int wy = y + 5;
      int ws = size - 10;
      g.fill(wx, wy, wx + ws, wy + ws, -15389882);
      g.fill(wx, wy, wx + ws, wy + 1, -14532769);
      g.fill(wx, wy, wx + 1, wy + ws, -14532769);
      g.fill(wx, wy + ws - 1, wx + ws, wy + ws, -15852239);
      g.fill(wx + ws - 1, wy, wx + ws, wy + ws, -15852239);
   }

   public static void slot(GuiGraphicsExtractor g, int x, int y, int size, boolean hovered) {
      g.fill(x, y, x + size, y + size, -13953527);
      g.fill(x + 1, y + 1, x + size - 1, y + size - 1, hovered ? -9550811 : -10866151);
      g.fill(x + 1, y + 1, x + size - 1, y + 2, -12706034);
      g.fill(x + 1, y + 1, x + 2, y + size - 1, -12706034);
      g.fill(x + 1, y + size - 2, x + size - 1, y + size - 1, -7711440);
      g.fill(x + size - 2, y + 1, x + size - 1, y + size - 1, -7711440);
      if (hovered) {
         g.outline(x, y, size, size, -3237276);
      }
   }

   public static void smallWell(GuiGraphicsExtractor g, int x, int y, int size, boolean hovered) {
      g.fill(x, y, x + size, y + size, -11985132);
      g.fill(x + 1, y + 1, x + size - 1, y + size - 1, -9426910);
      g.fill(x + 2, y + 2, x + size - 2, y + size - 2, -15389882);
      g.fill(x + 2, y + 2, x + size - 2, y + 3, -14532769);
      g.fill(x + 2, y + size - 3, x + size - 2, y + size - 2, -15852239);
      if (hovered) {
         g.outline(x, y, size, size, -3237276);
      }
   }

   public static void bar(GuiGraphicsExtractor g, int x, int y, int w, int h, int percent) {
      g.fill(x, y, x + w, y + h, -13953527);
      g.fill(x + 1, y + 1, x + w - 1, y + h - 1, -11916779);
      int fill = (w - 2) * Math.clamp(percent, 0, 100) / 100;
      if (fill > 0) {
         g.fill(x + 1, y + 1, x + 1 + fill, y + h - 1, percent >= 100 ? -10453945 : -11310275);
         g.fill(x + 1, y + 1, x + 1 + fill, y + 2, -9663920);
      }
   }

   public static void scrollbar(GuiGraphicsExtractor g, int trackX, int y, int h, int visible, int total, int offset) {
      if (total > visible) {
         g.fill(trackX, y + 2, trackX + 4, y + h - 2, -6386836);
         int maxScroll = total - visible;
         int thumbH = Math.min(h - 4, Math.max(18, (h - 4) * visible / total));
         int thumbY = y + 2 + (h - 4 - thumbH) * Math.clamp(offset, 0, maxScroll) / Math.max(1, maxScroll);
         g.fill(trackX, thumbY, trackX + 4, thumbY + thumbH, -9749474);
         g.fill(trackX, thumbY, trackX + 3, thumbY + 1, -6529740);
      }
   }

   public static void tooltip(GuiGraphicsExtractor g, List<Component> lines, int mx, int my, int screenW, int screenH) {
      Font font = Minecraft.getInstance().font;
      int w = 0;

      for (Component line : lines) {
         w = Math.max(w, font.width(line));
      }

      w += 12;
      int h = lines.size() * 11 + 7;
      int x = mx + 12 + w > screenW - 4 ? mx - w - 8 : mx + 12;
      int y = Math.clamp(my + 10, 4, Math.max(4, screenH - h - 4));
      x = Math.clamp(x, 4, Math.max(4, screenW - w - 4));
      g.fill(x - 1, y - 1, x + w + 1, y + h + 1, -15464188);
      g.fill(x, y, x + w, y + h, -163963378);
      g.fill(x, y, x + w, y + 1, -5938118);
      g.fill(x, y, x + 1, y + h, -5938118);
      g.fill(x, y + h - 1, x + w, y + h, -11656432);
      g.fill(x + w - 1, y, x + w, y + h, -11656432);
      int ly = y + 4;

      for (int i = 0; i < lines.size(); i++) {
         g.text(font, (Component)lines.get(i), x + 6, ly, i == 0 ? -10072 : -2507111);
         ly += 11;
      }
   }

   public static class WoodButton extends ar.hombrosafio.compat.cliente.Boton {
      private final BooleanSupplier highlighted;
      private ItemStack icon = ItemStack.EMPTY;

      public WoodButton(int bx, int by, int bw, int bh, Component text, OnPress onPress, BooleanSupplier highlighted) {
         super(bx, by, bw, bh, text, onPress, DEFAULT_NARRATION);
         this.highlighted = highlighted;
      }

      public WoodUi.WoodButton icon(ItemStack icon) {
         this.icon = icon;
         return this;
      }

      protected void extractContents(GuiGraphicsExtractor g, int mx, int my, float partial) {
         int bx = this.getX();
         int by = this.getY();
         int bw = this.getWidth();
         int bh = this.getHeight();
         boolean selected = this.highlighted.getAsBoolean();
         boolean hovered = this.active && this.isHoveredOrFocused();
         int fill = !this.active ? -11981284 : (selected ? (hovered ? -10453945 : -11310275) : (hovered ? -8893914 : -10405347));
         int topBevel = !this.active ? -10929627 : (selected ? -9663920 : (hovered ? -6921929 : -8433878));
         int botBevel = !this.active ? -13098477 : (selected ? -12890581 : -12573680);
         g.fill(bx, by, bx + bw, by + bh, -13953527);
         g.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, fill);
         g.fill(bx + 1, by + 1, bx + bw - 1, by + 2, topBevel);
         g.fill(bx + 1, by + 1, bx + 2, by + bh - 1, topBevel);
         g.fill(bx + 1, by + bh - 2, bx + bw - 1, by + bh - 1, botBevel);
         g.fill(bx + bw - 2, by + 1, bx + bw - 1, by + bh - 1, botBevel);
         Font font = Minecraft.getInstance().font;
         int textColor = !this.active ? -6386566 : (!selected && !hovered ? -661034 : -1);
         if (this.icon.isEmpty()) {
            g.centeredText(font, this.getMessage(), bx + bw / 2, by + (bh - 8) / 2, textColor);
         } else {
            int textW = font.width(this.getMessage());
            boolean showText = bw >= 20 + textW + 8;
            int total = 16 + (showText ? 4 + textW : 0);
            int ix = bx + (bw - total) / 2;
            g.item(this.icon, ix, by + (bh - 16) / 2);
            if (showText) {
               g.text(font, this.getMessage(), ix + 20, by + (bh - 8) / 2, textColor);
            }
         }
      }
   }
}
