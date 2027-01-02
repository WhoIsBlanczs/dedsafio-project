package ar.hombrosafio.missions;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.ModifyOutput;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;

public final class TokenBlanczsInicio implements ModInitializer {
   public void onInitialize() {
      ResourceKey var1 = ResourceKey.create(Registries.ITEM, DailyMissions.id("token_blanczs"));
      CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.INGREDIENTS).register((ModifyOutput)var1x -> var1x.accept(var0));
      ServerTickEvents.END_SERVER_TICK.register(TokenBlanczs::tic);
   }
}
