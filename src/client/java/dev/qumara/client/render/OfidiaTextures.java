package dev.qumara.client.render;

import dev.qumara.QumaraMod;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.Optional;
import javax.imageio.ImageIO;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;

public final class OfidiaTextures {
   public static final Identifier ALBEDO = QumaraMod.id("dynamic/ofidia_albedo");
   public static final Identifier EMISSION = QumaraMod.id("dynamic/ofidia_emission");
   private static boolean loaded;

   public static void register() {
      if (!loaded) {
         Minecraft client = Minecraft.getInstance();
         if (client.getResourceManager() != null && client.getTextureManager() != null) {
            upload(client, QumaraMod.id("textures/entity/ofidia_albedo.jpg"), ALBEDO, false);
            upload(client, QumaraMod.id("textures/entity/ofidia_emission.jpg"), EMISSION, true);
            loaded = true;
         }
      }
   }

   private static void upload(Minecraft client, Identifier source, Identifier target, boolean emissive) {
      Optional<Resource> resource = client.getResourceManager().getResource(source);
      if (resource.isEmpty()) {
         throw new IllegalStateException("Missing Ofidia texture " + source);
      } else {
         try {
            try (InputStream in = resource.get().open()) {
               BufferedImage image = ImageIO.read(in);
               if (image == null) {
                  throw new IllegalStateException("Could not decode " + source);
               }

               NativeImage pixels = new NativeImage(image.getWidth(), image.getHeight(), false);

               for (int y = 0; y < image.getHeight(); y++) {
                  for (int x = 0; x < image.getWidth(); x++) {
                     int argb = image.getRGB(x, y);
                     int red = argb >>> 16 & 0xFF;
                     int green = argb >>> 8 & 0xFF;
                     int blue = argb & 0xFF;
                     int alpha = emissive ? Math.max(red, Math.max(green, blue)) : 255;
                     int abgr = alpha << 24 | blue << 16 | green << 8 | red;
                     pixels.setPixelABGR(x, y, abgr);
                  }
               }

               image.flush();
               client.getTextureManager().register(target, new DynamicTexture(target::toString, pixels));
            }
         } catch (Exception var18) {
            throw new IllegalStateException("Could not load Ofidia texture " + source, var18);
         }
      }
   }

   private OfidiaTextures() {
   }
}
