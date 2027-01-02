package ar.hombrosafio;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class RedRouletteClient {
   private static boolean active;

   private RedRouletteClient() {
   }

   public static void register() {
      ClientPlayNetworking.registerGlobalReceiver(RedRouletteLockPayload.TYPE, (payload, context) -> context.client().execute(() -> active = payload.active()));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> active = false);
   }

   public static boolean warning() {
      Minecraft mc = Minecraft.getInstance();
      return active && !mc.isLocalServer() && mc.player != null && !mc.player.isCreative() && !mc.player.isSpectator();
   }

   public static boolean confirmLeave(Screen parent, Button button, OnPress original) {
      Minecraft mc = Minecraft.getInstance();
      if (active && !mc.isLocalServer() && mc.getConnection() != null && mc.player != null && !mc.player.isCreative() && !mc.player.isSpectator()) {
         mc.gui.setScreen(confirmationScreen(parent, button, original));
         return true;
      } else {
         return false;
      }
   }

   public static ConfirmScreen confirmationScreen(Screen parent, Button button, OnPress original) {
      Minecraft mc = Minecraft.getInstance();
      return new ConfirmScreen(
         confirmed -> {
            if (confirmed) {
               original.onPress(button);
            } else {
               mc.gui.setScreen(parent);
            }
         },
         Component.literal("¿Seguro que querés salir?").withStyle(ChatFormatting.RED),
         Component.literal("Hay una ruleta roja activa. Si salís y no volvés a entrar e iniciar sesión en 35 segundos, morirás.").withStyle(ChatFormatting.RED),
         Component.literal("Salir igualmente"),
         Component.literal("Seguir jugando")
      );
   }
}
