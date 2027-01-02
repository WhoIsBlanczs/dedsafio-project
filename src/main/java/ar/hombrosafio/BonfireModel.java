package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.EntitySpawnReason;
import com.google.gson.Gson;
import com.mojang.math.Transformation;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display.BillboardConstraints;
import net.minecraft.world.entity.Display.BlockDisplay;
import net.minecraft.world.entity.Display.TextDisplay;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class BonfireModel {
   private static final String TAG = "hs_bonfire_model_v3";

   public static List<BonfireModel.Log> logs() {
      try {
         InputStream stream = BonfireModel.class.getResourceAsStream("/assets/hombrosafio/bonfire.json");

         List var1;
         try {
            if (stream == null) {
               throw new IllegalStateException("Missing bonfire geometry");
            }

            var1 = List.of((BonfireModel.Log[])new Gson().fromJson(new InputStreamReader(stream, StandardCharsets.UTF_8), BonfireModel.Log[].class));
         } catch (Throwable var4) {
            if (stream != null) {
               try {
                  stream.close();
               } catch (Throwable var3) {
                  var4.addSuppressed(var3);
               }
            }

            throw var4;
         }

         if (stream != null) {
            stream.close();
         }

         return var1;
      } catch (IOException e) {
         throw new IllegalStateException(e);
      }
   }

   public static void place(ServerLevel level, BlockPos center) {
      for (Display old : level.getEntitiesOfClass(Display.class, new AABB(center).inflate(10.0), e -> P.entityTags(e).contains("hs_bonfire_model_v3"))) {
         old.discard();
      }

      for (BonfireModel.Log log : logs()) {
         Vector3f from = new Vector3f(log.from[0], log.from[1], log.from[2]);
         Vector3f axis = new Vector3f(log.to[0], log.to[1], log.to[2]).sub(from);
         float length = axis.length();
         Quaternionf rotation = new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), new Vector3f(axis).normalize());
         Vector3f offset = rotation.transform(new Vector3f(-log.width / 2.0F, 0.0F, -log.width / 2.0F)).add(from);
         BlockDisplay display = (BlockDisplay)ar.hombrosafio.compat.P.create(EntityType.BLOCK_DISPLAY, level, EntitySpawnReason.COMMAND);
         if (display == null) {
            throw new IllegalStateException("Cannot create bonfire display");
         }

         display.setPos(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
         display.setBlockState(Blocks.OAK_LOG.defaultBlockState());
         display.setTransformation(new Transformation(offset, rotation, new Vector3f(log.width, length, log.width), new Quaternionf()));
         display.setViewRange(2.0F);
         display.setBrightnessOverride(new Brightness(12, 15));
         display.addTag("hs_bonfire_model_v3");
         level.addFreshEntity(display);
      }
   }

   public static void shopLabel(ServerLevel level, BlockPos center) {
      String tag = "hs_shop_label";

      for (Display old : level.getEntitiesOfClass(Display.class, new AABB(center).inflate(3.0), e -> P.entityTags(e).contains(tag))) {
         old.discard();
      }

      TextDisplay display = (TextDisplay)ar.hombrosafio.compat.P.create(EntityType.TEXT_DISPLAY, level, EntitySpawnReason.COMMAND);
      if (display != null) {
         display.setPos(center.getX() + 0.5, center.getY() + 3.4, center.getZ() + 0.5);
         display.setText(Component.literal("§6§lTIENDA DE MICOSAFÍO\n§fClic derecho en el mostrador"));
         display.setLineWidth(220);
         display.setBackgroundColor(-1725818346);
         display.setBillboardConstraints(BillboardConstraints.CENTER);
         display.setBrightnessOverride(new Brightness(15, 15));
         display.setViewRange(0.8F);
         display.addTag(tag);
         level.addFreshEntity(display);
      }
   }

   public record Log(float[] from, float[] to, float width) {
   }
}
