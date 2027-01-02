package ar.hombrosafio.space;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.renderer.block.FluidModel.Unbaked;
import net.minecraft.client.resources.model.sprite.Material;

public final class GlebaFluidClient {
   public static void register() {
      Material still = new Material(Spaceflight.id("block/gleba_water_still"));
      Material flowing = new Material(Spaceflight.id("block/gleba_water_flow"));
      FluidRenderingRegistry.register(GlebaContent.WATER, GlebaContent.FLOWING_WATER, new Unbaked(still, flowing, null, state -> -1));
   }

   private GlebaFluidClient() {
   }
}
