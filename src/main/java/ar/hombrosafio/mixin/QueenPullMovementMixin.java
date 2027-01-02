package ar.hombrosafio.mixin;

import ar.hombrosafio.compat.cliente.*;
import ar.hombrosafio.jurasico.client.QueenAttackClient;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

//CLIENTE
@Mixin(Entity.class)
public abstract class QueenPullMovementMixin {
   @ModifyVariable(method = "move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V", at = @At("HEAD"), argsOnly = true)
   private Vec3 hs$gentleQueenPull(Vec3 movement, @Local(argsOnly = true) MoverType type) {
      return type == MoverType.SELF && (Object)this instanceof LocalPlayer player ? QueenAttackClient.pullMovement(player, movement) : movement;
   }
}
