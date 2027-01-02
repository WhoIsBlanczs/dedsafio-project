package ar.hombrosafio.oil;


public final class OilFluidClient {
   public static void register() {
      net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry.INSTANCE.register(OilMachine.SOURCE_OIL, OilMachine.FLOWING_OIL, new net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler(OilMachine.id("block/oil_still"), OilMachine.id("block/oil_flow"), -1));
   }

   private OilFluidClient() {
   }
}
