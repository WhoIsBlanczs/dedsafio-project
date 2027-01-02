package ar.hombrosafio.space;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public enum Planet {
   EARTH("Casa"),
   GLEBA("Gleba"),
   THALASSA("Thalassa");

   public final String label;

   Planet(String label) {
      this.label = label;
   }

   public ResourceKey<Level> key() {
      return switch (this) {
         case EARTH -> Level.OVERWORLD;
         case GLEBA -> RedPlanetWorld.KEY;
         case THALASSA -> ThalassaWorld.KEY;
      };
   }

   public boolean away() {
      return this != EARTH;
   }

   public static Planet byId(int id) {
      Planet[] all = values();
      return id >= 0 && id < all.length ? all[id] : EARTH;
   }

   public static Planet of(Level level) {
      if (level == null) {
         return EARTH;
      } else if (RedPlanetWorld.is(level)) {
         return GLEBA;
      } else {
         return ThalassaWorld.is(level) ? THALASSA : EARTH;
      }
   }

   public static boolean away(Level level) {
      return of(level).away();
   }

   public static Planet at(Level level, double x) {
      return SpaceWorld.is(level) ? SpaceWorld.planet(level) : of(level);
   }
}
