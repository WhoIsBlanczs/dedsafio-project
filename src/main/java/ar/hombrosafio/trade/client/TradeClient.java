package ar.hombrosafio.trade.client;

import ar.hombrosafio.trade.TradeManager;
import ar.hombrosafio.trade.TradeSyncPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.MenuScreens;

public final class TradeClient {
   private static volatile TradeSyncPayload latestSync;

   private TradeClient() {
   }

   public static TradeSyncPayload getLatestSync(int containerId) {
      TradeSyncPayload payload = latestSync;
      return payload != null && payload.containerId() == containerId ? payload : null;
   }

   public static void register() {
      MenuScreens.register(TradeManager.TRADE_MENU, TradeScreen::new);
      ClientPlayNetworking.registerGlobalReceiver(TradeSyncPayload.TYPE, (payload, context) -> context.client().execute(() -> {
         latestSync = payload;
         if (context.client().gui.screen() instanceof TradeScreen screen) {
            screen.receive(payload);
         }
      }));
   }
}
