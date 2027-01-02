package ar.hombrosafio.coliseo;

import com.tom.cpm.api.ICPMPlugin;
import com.tom.cpm.api.IClientAPI;
import com.tom.cpm.api.ICommonAPI;
import com.tom.cpm.shared.io.ModelFile;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class MapacheCpm implements ICPMPlugin {
   public static final String NORMAL = "mapache_jefe";
   public static final String BEAST = "mapache_malvado";
   private static ICommonAPI api;
   private static final Map<String, ModelFile> MODELS = new HashMap();

   public void initClient(IClientAPI client) {
   }

   public void initCommon(ICommonAPI common) {
      api = common;
   }

   public String getOwnerModId() {
      return "hombrosafio";
   }

   static boolean ready() {
      return api != null;
   }

   private static ModelFile model(String name) {
      return (ModelFile)MODELS.computeIfAbsent(name, n -> {
         try {
            InputStream in = MapacheCpm.class.getResourceAsStream("/data/hombrosafio/cpm/" + n + ".cpmmodel");

            ModelFile t$;
            try {
               if (in == null) {
                  throw new IllegalStateException("Falta el modelo " + n);
               }

               t$ = ModelFile.load(in);
            } catch (Throwable t$x) {
               if (in != null) {
                  try {
                     in.close();
                  } catch (Throwable x2) {
                     t$x.addSuppressed(x2);
                  }
               }

               throw t$x;
            }

            if (in != null) {
               in.close();
            }

            return t$;
         } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer el modelo " + n, e);
         }
      });
   }

   static void wear(ServerPlayer player, String name) {
      if (ready()) {
         api.setPlayerModel(Player.class, player, model(name), false);
      }
   }

   static void play(ServerPlayer player, String animation) {
      if (ready()) {
         api.playAnimation(Player.class, player, animation);
      }
   }

   static void play(ServerPlayer player, String animation, int value) {
      if (ready()) {
         api.playAnimation(Player.class, player, animation, value);
      }
   }

   static void reset(ServerPlayer player) {
      if (ready()) {
         api.resetPlayerModel(Player.class, player);
      }
   }
}
