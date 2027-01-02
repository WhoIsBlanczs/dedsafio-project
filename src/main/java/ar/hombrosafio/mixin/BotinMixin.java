package ar.hombrosafio.mixin;

import ar.hombrosafio.config.SeasonDrops;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** En la 1.21.1 Fabric no avisa del botin ya calculado; la tabla se reconoce por su secuencia aleatoria. */
@Mixin(LootTable.class)
public abstract class BotinMixin {
   @Shadow
   @Final
   private Optional<ResourceLocation> randomSequence;

   @Inject(method = "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootContext;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;", at = @At("RETURN"))
   private void hs$botin(LootContext context, CallbackInfoReturnable<ObjectArrayList<ItemStack>> cir) {
      this.randomSequence.ifPresent(id -> SeasonDrops.modifica(id, context, cir.getReturnValue()));
   }
}
