package ar.hombrosafio.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.class)
public abstract class GlebaOrganicMiningMixin {
   private static final TagKey<Block> HS_ORGANIC = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("hombrosafio", "sword_mineable_organic"));

   @Inject(method = "getDestroyProgress", at = @At("RETURN"), cancellable = true)
   private void hs$sliceOrganicBlocks(BlockState state, Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
      if (state.is(HS_ORGANIC) && player.getMainHandItem().is(ItemTags.SWORDS)) {
         cir.setReturnValue((Float)cir.getReturnValue() * 4.0F);
      }
   }
}
