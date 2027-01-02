package ar.hombrosafio.mixin;

import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.limbo.client.LimboChestState;
import net.minecraft.client.renderer.MultiblockChestResources;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState;
import net.minecraft.client.renderer.blockentity.state.ChestRenderState.ChestMaterialType;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChestRenderer.class)
public abstract class LimboChestRendererMixin {
   @Unique
   private static final MultiblockChestResources<SpriteId> HS$LIMBO = new MultiblockChestResources(
      Sheets.CHEST_MAPPER.apply(Limbo.id("limbo")), Sheets.CHEST_MAPPER.apply(Limbo.id("limbo_left")), Sheets.CHEST_MAPPER.apply(Limbo.id("limbo_right"))
   );

   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/client/renderer/blockentity/state/ChestRenderState;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V",
      at = @At("TAIL")
   )
   private void hs$limboChest(BlockEntity chest, ChestRenderState state, float partial, Vec3 camera, CrumblingOverlay overlay, CallbackInfo ci) {
      Level level = chest.getLevel();
      ((LimboChestState)state)
         .hs$limboChest(level != null && Limbo.is(level) && (state.material == ChestMaterialType.REGULAR || state.material == ChestMaterialType.CHRISTMAS));
   }

   @Redirect(
      method = "submit(Lnet/minecraft/client/renderer/blockentity/state/ChestRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/Sheets;chooseSprite(Lnet/minecraft/client/renderer/blockentity/state/ChestRenderState$ChestMaterialType;Lnet/minecraft/world/level/block/state/properties/ChestType;)Lnet/minecraft/client/resources/model/sprite/SpriteId;"
      )
   )
   private SpriteId hs$limboSprite(ChestMaterialType material, ChestType type, ChestRenderState state) {
      return ((LimboChestState)state).hs$limboChest() ? (SpriteId)HS$LIMBO.select(type) : Sheets.chooseSprite(material, type);
   }
}
