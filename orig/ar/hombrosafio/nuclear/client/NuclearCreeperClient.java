package ar.hombrosafio.nuclear.client;

import ar.hombrosafio.nuclear.NuclearCreeper;
import ar.hombrosafio.nuclear.NuclearCreepers;
import ar.hombrosafio.nuclear.client.NuclearExplosionParticle.Provider;
import com.geckolib.model.DefaultedEntityGeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class NuclearCreeperClient implements ClientModInitializer {
   public void onInitializeClient() {
      EntityRendererRegistry.register(NuclearCreepers.TYPE, NuclearCreeperClient.Renderer::new);
      ParticleProviderRegistry.getInstance().register(NuclearCreepers.BLAST, new Provider(1.0));
      ParticleProviderRegistry.getInstance().register(NuclearCreepers.CHARGED_BLAST, new Provider(1.6));
      ParticleProviderRegistry.getInstance().register(NuclearCreepers.CLOUD, ar.hombrosafio.nuclear.client.NuclearCloudParticle.Provider::new);
   }

   private static final class Renderer extends GeoEntityRenderer<NuclearCreeper, LivingEntityRenderState> {
      Renderer(Context context) {
         super(context, new DefaultedEntityGeoModel(NuclearCreepers.id("nuclear_creeper")));
         this.shadowRadius = 0.45F;
      }
   }
}
