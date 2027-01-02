package ar.hombrosafio;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.NodeList;

public final class GifTexture {
   private static final ExecutorService DECODER = Executors.newSingleThreadExecutor(
      Thread.ofPlatform().daemon(true).name("Micosafio death animation decoder").factory()
   );
   private static final Logger LOGGER = LoggerFactory.getLogger("hombrosafio");
   private final Minecraft client;
   private final ResourceLocation textureId;
   private final List<int[]> frames;
   private final long[] cumulativeDelayMillis;
   private final long loopDurationMillis;
   private final int width;
   private final int height;
   private DynamicTexture texture;
   private int uploadedFrame = -1;

   private GifTexture(Minecraft client, ResourceLocation source, List<int[]> frames, long[] delays, int width, int height) {
      this.client = client;
      this.textureId = ResourceLocation.fromNamespaceAndPath(source.getNamespace(), source.getPath() + "_current");
      this.frames = List.copyOf(frames);
      this.cumulativeDelayMillis = delays;
      this.loopDurationMillis = Math.max(1L, delays[delays.length - 1]);
      this.width = width;
      this.height = height;
   }

   public int getWidth() {
      return this.width;
   }

   public int getHeight() {
      return this.height;
   }

   public long getLoopDurationMillis() {
      return this.loopDurationMillis;
   }

   public ResourceLocation getFrameAt(long elapsedMillis) {
      long time = Math.clamp(elapsedMillis, 0L, this.loopDurationMillis - 1L);
      int frame = Arrays.binarySearch(this.cumulativeDelayMillis, time + 1L);
      if (frame < 0) {
         frame = -frame - 1;
      }

      if (frame != this.uploadedFrame) {
         if (this.texture == null) {
            NativeImage image = new NativeImage(this.width, this.height, false);
            image.getPixelBytes().order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().put((int[])this.frames.get(frame));
            this.texture = new DynamicTexture(() -> "hombrosafio_death_animation", image);
            this.client.getTextureManager().register(this.textureId, this.texture);
         } else {
            this.texture.getPixels().getPixelBytes().order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().put((int[])this.frames.get(frame));
            this.texture.upload();
         }

         this.uploadedFrame = frame;
      }

      return this.textureId;
   }

   public static CompletableFuture<Optional<GifTexture>> loadAsync(Minecraft client, ResourceLocation source) {
      return CompletableFuture.supplyAsync(() -> decode(client, source), DECODER);
   }

   private static Optional<GifTexture> decode(Minecraft client, ResourceLocation source) {
      long start = System.nanoTime();
      Optional<Resource> resource = client.getResourceManager().getResource(source);
      if (resource.isEmpty()) {
         return Optional.empty();
      }

      Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("gif");
      if (!readers.hasNext()) {
         return Optional.empty();
      }

      ImageReader reader = (ImageReader)readers.next();

      Optional var46;
      try {
         InputStream stream;
         label242: {
            stream = ((Resource)resource.get()).open();

            Optional var48;
            try {
               label224: {
                  ImageInputStream input = ImageIO.createImageInputStream(stream);

                  label203: {
                     try {
                        reader.setInput(input, false);
                        int count = reader.getNumImages(true);
                        if (count == 0) {
                           var46 = Optional.empty();
                           break label203;
                        }

                        int width = reader.getWidth(0);
                        int height = reader.getHeight(0);
                        IIOMetadataNode streamTree = (IIOMetadataNode)reader.getStreamMetadata().getAsTree("javax_imageio_gif_stream_1.0");
                        NodeList screens = streamTree.getElementsByTagName("LogicalScreenDescriptor");
                        if (screens.getLength() > 0) {
                           IIOMetadataNode screen = (IIOMetadataNode)screens.item(0);
                           width = Integer.parseInt(screen.getAttribute("logicalScreenWidth"));
                           height = Integer.parseInt(screen.getAttribute("logicalScreenHeight"));
                        }

                        BufferedImage canvas = new BufferedImage(width, height, 2);
                        ArrayList<int[]> frames = new ArrayList(count);
                        long[] delays = new long[count];
                        long total = 0L;

                        for (int i = 0; i < count; i++) {
                           BufferedImage raw = reader.read(i);
                           IIOMetadataNode metadata = (IIOMetadataNode)reader.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
                           IIOMetadataNode descriptor = (IIOMetadataNode)metadata.getElementsByTagName("ImageDescriptor").item(0);
                           int x = Integer.parseInt(descriptor.getAttribute("imageLeftPosition"));
                           int y = Integer.parseInt(descriptor.getAttribute("imageTopPosition"));
                           NodeList controls = metadata.getElementsByTagName("GraphicControlExtension");
                           IIOMetadataNode control = controls.getLength() == 0 ? null : (IIOMetadataNode)controls.item(0);
                           String disposal = control == null ? "none" : control.getAttribute("disposalMethod");
                           int[] previous = "restoreToPrevious".equals(disposal) ? canvas.getRGB(0, 0, width, height, null, 0, width) : null;
                           Graphics2D graphics = canvas.createGraphics();
                           graphics.drawImage(raw, x, y, null);
                           graphics.dispose();
                           int[] pixels = canvas.getRGB(0, 0, width, height, null, 0, width);

                           for (int p = 0; p < pixels.length; p++) {
                              int argb = pixels[p];
                              pixels[p] = argb & -16711936 | argb >>> 16 & 0xFF | (argb & 0xFF) << 16;
                           }

                           frames.add(pixels);
                           if ("restoreToBackgroundColor".equals(disposal)) {
                              Graphics2D clear = canvas.createGraphics();
                              clear.setComposite(AlphaComposite.Clear);
                              clear.fillRect(x, y, raw.getWidth(), raw.getHeight());
                              clear.dispose();
                           } else if (previous != null) {
                              canvas.setRGB(0, 0, width, height, previous, 0, width);
                           }

                           int delay = control == null ? 50 : Math.max(20, Integer.parseInt(control.getAttribute("delayTime")) * 10);
                           delays[i] = total += delay;
                        }

                        LOGGER.info(
                           "Death animation decoded off-thread: {} frames, {}x{}, {} ms; playback uses one GPU texture",
                           new Object[]{count, width, height, (System.nanoTime() - start) / 1000000L}
                        );
                        var48 = Optional.of(new GifTexture(client, source, frames, delays, width, height));
                     } catch (Throwable var42) {
                        if (input != null) {
                           try {
                              input.close();
                           } catch (Throwable var41) {
                              var42.addSuppressed(var41);
                           }
                        }

                        throw var42;
                     }

                     if (input != null) {
                        input.close();
                     }
                     break label224;
                  }

                  if (input != null) {
                     input.close();
                  }
                  break label242;
               }
            } catch (Throwable var43) {
               if (stream != null) {
                  try {
                     stream.close();
                  } catch (Throwable var40) {
                     var43.addSuppressed(var40);
                  }
               }

               throw var43;
            }

            if (stream != null) {
               stream.close();
            }

            return var48;
         }

         if (stream != null) {
            stream.close();
         }
      } catch (Exception e) {
         LOGGER.error("Could not load death animation {}", source, e);
         return Optional.empty();
      } finally {
         reader.dispose();
      }

      return var46;
   }
}
