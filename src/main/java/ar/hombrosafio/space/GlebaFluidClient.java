package ar.hombrosafio.space;


public final class GlebaFluidClient {
   public static void register() {
      net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry.INSTANCE.register(GlebaContent.WATER, GlebaContent.FLOWING_WATER, new net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler(Spaceflight.id("block/gleba_water_still"), Spaceflight.id("block/gleba_water_flow"), -1));
   }

   private GlebaFluidClient() {
   }
}
