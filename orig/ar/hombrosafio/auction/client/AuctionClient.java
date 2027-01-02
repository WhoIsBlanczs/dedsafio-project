package ar.hombrosafio.auction.client;

import ar.hombrosafio.auction.AuctionHouse;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

public final class AuctionClient implements ClientModInitializer {
   public void onInitializeClient() {
      MenuScreens.register(AuctionHouse.PRICE_MENU, AuctionPriceScreen::new);
   }
}
