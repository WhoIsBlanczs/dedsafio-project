package ar.hombrosafio.oil;

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry;
import net.minecraft.client.renderer.block.FluidModel.Unbaked;
import net.minecraft.client.resources.model.sprite.Material;

public final class OilFluidClient {
   public static void register() {
      Material still = new Material(OilMachine.id("block/oil_still"));
      Material flow = new Material(OilMachine.id("block/oil_flow"));
      FluidRenderingRegistry.register(OilMachine.SOURCE_OIL, OilMachine.FLOWING_OIL, new Unbaked(still, flow, null, state -> -1));
   }

   private OilFluidClient() {
   }
}
