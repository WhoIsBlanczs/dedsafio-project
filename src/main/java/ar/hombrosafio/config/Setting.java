package ar.hombrosafio.config;

import java.util.Locale;

public final class Setting {
   public final String key;
   public final Category category;
   public final String title;
   public final String description;
   public final Setting.Kind kind;
   public final double defaultValue;
   public final double min;
   public final double max;
   public final double step;
   public final String unit;
   final int index;

   Setting(
      int index,
      String key,
      Category category,
      String title,
      String description,
      Setting.Kind kind,
      double defaultValue,
      double min,
      double max,
      double step,
      String unit
   ) {
      if (!(defaultValue < min) && !(defaultValue > max)) {
         this.index = index;
         this.key = key;
         this.category = category;
         this.title = title;
         this.description = description;
         this.kind = kind;
         this.defaultValue = defaultValue;
         this.min = min;
         this.max = max;
         this.step = step;
         this.unit = unit;
      } else {
         throw new IllegalArgumentException(key + " default out of range");
      }
   }

   public double get() {
      return SeasonConfig.value(this);
   }

   public int getInt() {
      return (int)Math.round(this.get());
   }

   public double chance() {
      return this.kind == Setting.Kind.PERCENT ? this.get() / 100.0 : this.get();
   }

   public double clamp(double value) {
      if (Double.isNaN(value)) {
         return this.defaultValue;
      }

      double v = Math.max(this.min, Math.min(this.max, value));
      if (this.kind == Setting.Kind.INT) {
         v = Math.round(v);
      } else {
         v = Math.round(v * 10000.0) / 10000.0;
      }

      return v;
   }

   public String format(double value) {
      return switch (this.kind) {
         case INT -> Long.toString(Math.round(value)) + (this.unit.isEmpty() ? "" : " " + this.unit);
         case DECIMAL -> trim(value) + (this.unit.isEmpty() ? "" : " " + this.unit);
         case PERCENT -> trim(value) + " %";
      };
   }

   public static String trim(double value) {
      String s = String.format(Locale.ROOT, "%.4f", new Object[]{value});
      s = s.replaceAll("0+$", "");
      return s.endsWith(".") ? s.substring(0, s.length() - 1) : s;
   }

   public enum Kind {
      INT,
      DECIMAL,
      PERCENT;
   }
}
