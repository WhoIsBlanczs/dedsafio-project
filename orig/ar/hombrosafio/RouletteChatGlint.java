package ar.hombrosafio;

import net.minecraft.util.FormattedCharSequence;

public final class RouletteChatGlint {
   public static FormattedCharSequence wrap(FormattedCharSequence original) {
      double seconds = System.nanoTime() / 1.0E9;
      return sink -> original.accept((index, style, codePoint) -> {
         boolean specialName = style.getFont().equals(ChatPresentation.SPECIAL_NAME_FONT);
         if (!specialName && !style.getFont().equals(RouletteAnnouncement.FONT)) {
            return sink.accept(index, style, codePoint);
         }

         int rgb = style.getColor() == null ? 16777215 : style.getColor().getValue();
         int highlight = specialName ? 16770209 : 16777215;
         double shine = 0.7 * Math.pow(Math.max(0.0, Math.cos((seconds * 0.65 - index * 0.045) * Math.PI * 2.0)), 18.0);
         int r = (int)((rgb >> 16 & 0xFF) * (1.0 - shine) + (highlight >> 16 & 0xFF) * shine);
         int g = (int)((rgb >> 8 & 0xFF) * (1.0 - shine) + (highlight >> 8 & 0xFF) * shine);
         int b = (int)((rgb & 0xFF) * (1.0 - shine) + (highlight & 0xFF) * shine);
         return sink.accept(index, style.withColor(r << 16 | g << 8 | b), codePoint);
      });
   }

   private RouletteChatGlint() {
   }
}
