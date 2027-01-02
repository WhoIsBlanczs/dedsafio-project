package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.limbo.Limbo;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

//CLIENTE
@Mixin(net.minecraft.client.renderer.blockentity.ChestRenderer.class)
public abstract class LimboChestRendererMixin {
   @Redirect(
      method = "render",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Sheets;chooseMaterial(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/level/block/state/properties/ChestType;Z)Lnet/minecraft/client/resources/model/Material;")
   )
   private Material hs$limboSprite(BlockEntity chest, ChestType type, boolean christmas) {
      if (chest.getLevel() != null && Limbo.is(chest.getLevel()) && chest.getType() == BlockEntityType.CHEST) {
         return new Material(Sheets.CHEST_SHEET, Limbo.id("entity/chest/limbo" + (type == ChestType.LEFT ? "_left" : (type == ChestType.RIGHT ? "_right" : ""))));
      } else {
         return Sheets.chooseMaterial(chest, type, christmas);
      }
   }
}
