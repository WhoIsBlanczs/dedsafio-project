package ar.hombrosafio.jurasico;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DinosaurDimensions {
   private static final DinosaurDimensions.Profile VELOXAR = new DinosaurDimensions.Profile(1.0F, 2.1F, 1.0F, 1.5F);
   private static final DinosaurDimensions.Profile REXODON = new DinosaurDimensions.Profile(2.5F, 4.0F, 2.0F, 2.6F);
   private static final DinosaurDimensions.Profile TOXILOFO = new DinosaurDimensions.Profile(1.2F, 2.5F, 1.2F, 1.8F);
   private static final DinosaurDimensions.Profile ESPINOTOR = new DinosaurDimensions.Profile(2.2F, 2.0F, 1.7F, 2.7F);
   private static final DinosaurDimensions.Profile TITANODON = new DinosaurDimensions.Profile(4.2F, 6.8F, 2.5F, 3.5F);
   private static final DinosaurDimensions.Profile MOSQUITO = new DinosaurDimensions.Profile(0.8F, 0.7F, 0.6F, 0.5F);

   public static DinosaurDimensions.Profile profile(String name) {
      return switch (name) {
         case "veloxar" -> VELOXAR;
         case "rexodon" -> REXODON;
         case "toxilofo" -> TOXILOFO;
         case "espinotor" -> ESPINOTOR;
         case "titanodon" -> TITANODON;
         case "ancient_mosquito" -> MOSQUITO;
         default -> null;
      };
   }

   private DinosaurDimensions() {
   }

   public record Profile(float width, float height, float front, float back) {
      public AABB box(JurassicDinosaur dinosaur, Vec3 pos) {
         double scale = dinosaur.getBbHeight() / this.height;
         double yaw = Math.toRadians(dinosaur.yBodyRot);
         double sin = Math.sin(yaw);
         double cos = Math.cos(yaw);
         double halfWidth = dinosaur.getBbWidth() / 2.0;
         double halfLength = (this.front + this.back) * scale / 2.0;
         double offset = (this.front - this.back) * scale / 2.0;
         double cx = pos.x - sin * offset;
         double cz = pos.z + cos * offset;
         double hx = Math.abs(cos) * halfWidth + Math.abs(sin) * halfLength;
         double hz = Math.abs(sin) * halfWidth + Math.abs(cos) * halfLength;
         return new AABB(cx - hx, pos.y, cz - hz, cx + hx, pos.y + dinosaur.getBbHeight(), cz + hz);
      }
   }
}
