package ar.hombrosafio;

import ar.hombrosafio.config.AdminMenu;
import ar.hombrosafio.config.FeaturePacks;
import ar.hombrosafio.config.SeasonConfig;
import ar.hombrosafio.config.SeasonConfigCommands;
import ar.hombrosafio.config.SeasonDrops;
import ar.hombrosafio.config.SeasonSync;
import ar.hombrosafio.crystal.CrystalEvent;
import ar.hombrosafio.gleba.GlebaChest;
import ar.hombrosafio.gleba.GlebaDevourers;
import ar.hombrosafio.gleba.GlebaMobs;
import ar.hombrosafio.gleba.GlebaResources;
import ar.hombrosafio.gleba.nonato.Nonato;
import ar.hombrosafio.oil.OilMachine;
import ar.hombrosafio.space.CubeBlocks;
import ar.hombrosafio.space.CubeWorld;
import ar.hombrosafio.space.GlebaContent;
import ar.hombrosafio.space.OxygenTanks;
import ar.hombrosafio.space.SpaceSuit;
import ar.hombrosafio.space.SpaceWorld;
import ar.hombrosafio.space.Spaceflight;
import ar.hombrosafio.space.ThalassaAnimals;
import ar.hombrosafio.space.ThalassaContent;
import ar.hombrosafio.space.ThalassaWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.minecraft.world.item.CreativeModeTabs;

public final class CasinoBootstrap implements ModInitializer {
   public void onInitialize() {
      SeasonConfig.register();
      SeasonConfigCommands.register();
      AdminMenu.register();
      SeasonSync.register();
      FeaturePacks.register();
      SeasonDrops.register();
      DisabledNetheriteArmor.register();
      NetheriteHammer.register();
      Casino.register();
      ProtectedChests.register();
      Compressor.register();
      OilMachine.register();
      Spaceflight.register();
      GlebaContent.register();
      ThalassaWorld.register();
      OxygenTanks.register();
      SpaceSuit.register();
      SpaceWorld.register();
      CubeBlocks.register();
      CubeWorld.register();
      ThalassaContent.register();
      ThalassaAnimals.register();
      GlebaResources.register();
      GlebaChest.register();
      GlebaMobs.register();
      GlebaDevourers.register();
      Nonato.register();
      PrimitiveBags.register();
      EnderBagItem.register();
      CutleryItems.register();
      CustomTotems.register();
      MountainPortal.register();
      SteelBeamBlock.register();
      RefugeBlocks.register();
      HeartItems.register();
      MagicTemplate.register();
      Zombification.register();
      CrystalEvent.register();
      GreenMerchants.register();
      MerchantWorkshop.register();
      Cambista.register();
      CasinoExchange.register();
      SulfurArmor.register();
      SulfurProgression.register();
      SafeManager.register();
      ItemNameColors.register();
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register((ModifyOutput)output -> {
         output.prepend(SafeManager.SAFE_ITEM);
         output.prepend(SafeManager.PERSONAL_SAFE_ITEM);
         output.prepend(Casino.MACHINE_ITEM);
      });
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.OP_BLOCKS).register((ModifyOutput)output -> output.accept(SafeManager.SAFE_ITEM));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register((ModifyOutput)output -> {
         ChipTier[] tiers = ChipTier.values();

         for (int i = tiers.length - 1; i >= 0; i--) {
            output.prepend(Casino.chip(tiers[i]));
         }
      });
   }
}
