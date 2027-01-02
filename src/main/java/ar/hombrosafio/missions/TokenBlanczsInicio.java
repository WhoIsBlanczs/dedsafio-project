package ar.hombrosafio.missions;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;

public final class TokenBlanczsInicio implements ModInitializer {
   public void onInitialize() {
      ResourceKey var1 = ResourceKey.create(Registries.ITEM, DailyMissions.id("token_blanczs"));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register((ModifyEntries)var1x -> var1x.accept((net.minecraft.world.level.ItemLike)TokenHombro.ITEM));
      ServerTickEvents.END_SERVER_TICK.register(TokenBlanczs::tic);
   }
}
