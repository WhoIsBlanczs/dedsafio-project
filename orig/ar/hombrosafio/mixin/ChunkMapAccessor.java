package ar.hombrosafio.mixin;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChunkMap.class)
public interface ChunkMapAccessor {
   @Invoker("removeEntity")
   void hombrosafio$removeEntity(Entity var1);

   @Invoker("addEntity")
   void hombrosafio$addEntity(Entity var1);
}
