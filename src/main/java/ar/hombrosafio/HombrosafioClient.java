package ar.hombrosafio;

import ar.hombrosafio.coliseo.MapacheCutsceneClient;
import ar.hombrosafio.config.AdminConfigMenu;
import ar.hombrosafio.config.AdminMenu;
import ar.hombrosafio.config.SeasonConfig;
import ar.hombrosafio.config.AdminMenu.SyncPayload;
import ar.hombrosafio.config.SeasonSync.FlagsPayload;
import ar.hombrosafio.config.client.AdminConfigScreen;
import ar.hombrosafio.crystal.CrystalClient;
import ar.hombrosafio.dungeon.client.DungeonClient;
import ar.hombrosafio.gleba.GlebaDevourerClient;
import ar.hombrosafio.gleba.GlebaMobsClient;
import ar.hombrosafio.gleba.nonato.NonatoClient;
import ar.hombrosafio.gulag.GulagHud;
import ar.hombrosafio.gulag.GulagRaceClient;
import ar.hombrosafio.handbook.HandbookClient;
import ar.hombrosafio.limbo.LimboClient;
import ar.hombrosafio.limbo.client.SoulIndicatorClient;
import ar.hombrosafio.limbo.leviatan.LeviatanClient;
import ar.hombrosafio.missions.DailyMissions;
import ar.hombrosafio.missions.MissionPedestalClient;
import ar.hombrosafio.missions.MissionRewardScreen;
import ar.hombrosafio.missions.MissionSelectionScreen;
import ar.hombrosafio.musica.FadeClient;
import ar.hombrosafio.musica.ForcedMusicClient;
import ar.hombrosafio.oil.Distillation;
import ar.hombrosafio.oil.DistillationScreen;
import ar.hombrosafio.oil.OilFluidClient;
import ar.hombrosafio.oil.OilMachine;
import ar.hombrosafio.oil.OilPumpRenderer;
import ar.hombrosafio.oil.OilPumpScreen;
import ar.hombrosafio.simon.SimonClient;
import ar.hombrosafio.space.GlebaFluidClient;
import ar.hombrosafio.space.SpaceClient;
import ar.hombrosafio.space.ThalassaAnimalsClient;
import ar.hombrosafio.trade.client.TradeClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;

public final class HombrosafioClient implements ClientModInitializer {
   public void onInitializeClient() {
      MenuScreens.register(AdminMenu.MENU, AdminConfigScreen::new);
      ClientPlayNetworking.registerGlobalReceiver(
         FlagsPayload.TYPE, (payload, context) -> context.client().execute(() -> SeasonConfig.applyRemote(payload.features(), payload.settings()))
      );
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> client.execute(SeasonConfig::clearRemote));
      ClientPlayNetworking.registerGlobalReceiver(SyncPayload.TYPE, (payload, context) -> context.client().execute(() -> {
         if (context.player().containerMenu instanceof AdminConfigMenu menu && menu.containerId == payload.containerId()) {
            menu.receive(payload.snapshot());
            if (context.client().gui.screen() instanceof AdminConfigScreen screen) {
               screen.refreshValues();
            }
         }
      }));
      LimboClient.register();
      LeviatanClient.register();
      CrystalClient.register();
      ThalassaAnimalsClient.register();
      BankRankingsClient.register();
      SoulIndicatorClient.register();
      HombrosafioClientConfig.getServerIp();
      DungeonClient.register();
      ClientUi.register();
      SpaceClient.register();
      BlockEntityRendererRegistry.register(OilMachine.TYPE, OilPumpRenderer::new);
      MenuScreens.register(OilMachine.MENU, OilPumpScreen::new);
      OilFluidClient.register();
      GlebaFluidClient.register();
      GlebaMobsClient.register();
      GlebaDevourerClient.register();
      NonatoClient.register();
      MenuScreens.register(Distillation.MENU, DistillationScreen::new);
      HandbookClient.register();
      MenuScreens.register(DailyMissions.SELECTION_MENU, MissionSelectionScreen::new);
      MenuScreens.register(DailyMissions.REWARD_MENU, MissionRewardScreen::new);
      CustomTotemClientEffects.register();
      MenuScreens.register(GreenMerchants.MENU_TYPE, GreenMerchantScreen::new);
      BlockEntityRendererRegistry.register(Casino.ENTITY_TYPE, SlotMachineRenderer::new);
      MenuScreens.register(PrimitiveBags.MENU_TYPE, PrimitiveBagScreen::new);
      MenuScreens.register(ProtectedChests.SINGLE_MENU, PinChestInventoryScreen::new);
      MenuScreens.register(ProtectedChests.DOUBLE_MENU, PinChestInventoryScreen::new);
      BlockEntityRendererRegistry.register(ProtectedChests.ENTITY_TYPE, PinChestRenderer::new);
      ClientPlayNetworking.registerGlobalReceiver(PinChestPayload.TYPE, (payload, context) -> context.client().execute(() -> PinChestScreen.receive(payload)));
      BlockEntityRendererRegistry.register(RefugeBlocks.GATE_TYPE, RefugeGateRenderer::new);
      MenuScreens.register(Compressor.MENU, CompressorScreen::new);
      RouletteHud.register();
      RouletteBreakHud.register();
      RouletteNoticeScreen.registerClient();
      RedRouletteClient.register();
      MeteorClient.register();
      TornadoClient.register();
      RitualClient.register();
      MissionPedestalClient.register();
      SimonClient.register();
      ForcedMusicClient.register();
      FadeClient.register();
      MapacheCutsceneClient.register();
      AcidRainClient.register();
      DeathVoteScreen.register();
      MenuScreens.register(RedDeathVote.MENU, DeathVoteScreen::new);
      MenuScreens.register(RedDisasters.MENU, DisasterBombScreen::new);
      DeathAnimationHud.register();
      RevilMomentHud.register();
      GulagHud.register();
      GulagRaceClient.register();
      MountainPortalClient.register();
      EntityRendererRegistry.register(GreenMerchants.TYPE, GreenMerchantRenderer::new);
      EntityRendererRegistry.register(GreenMerchants.DORMANT_TYPE, DormantMerchantRenderer::new);
      TradeClient.register();
   }
}
