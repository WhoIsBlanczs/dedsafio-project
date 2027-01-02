package ar.hombrosafio;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import ar.hombrosafio.compat.cliente.ParticleProviderRegistry;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.WaterDropParticle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

public final class AcidRainClient {
   private static boolean active;
   private static int ticks;

   private AcidRainClient() {
   }

   public static void register() {
      ParticleProviderRegistry.getInstance().register(RedDisasters.ACID_DROP, AcidRainClient.Provider::new);
      ClientPlayNetworking.registerGlobalReceiver(AcidRainPayload.TYPE, (p, c) -> c.client().execute(() -> active = p.active()));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         active = false;
         ticks = 0;
      });
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)mc -> {
         if (active && mc.level != null && mc.player != null && mc.level.dimension().equals(Level.OVERWORLD)) {
            ticks++;
            ClientLevel level = mc.level;
            LocalPlayer p = mc.player;
            RandomSource random = level.getRandom();

            for (int i = 0; i < 18; i++) {
               double x = p.getX() + (random.nextDouble() - 0.5) * 14.0;
               double z = p.getZ() + (random.nextDouble() - 0.5) * 14.0;
               double y = p.getY() + 5.0 + random.nextDouble() * 5.0;
               BlockPos ground = BlockPos.containing(x, p.getEyeY(), z);
               if (level.hasChunkAt(ground) && RedDisasters.exposed(level, ground)) {
                  level.addParticle(RedDisasters.ACID_DROP, x, y, z, 0.0, -0.55, 0.0);
               }
            }

            if (ticks % 45 == 0 && RedDisasters.exposed(level, p.blockPosition().above())) {
               level.playLocalSound(p.getX(), p.getY(), p.getZ(), SoundEvents.WEATHER_RAIN, SoundSource.WEATHER, 0.3F, 0.85F, false);
            }
         }
      });
   }

   private static final class Drop extends WaterDropParticle {
      Drop(ClientLevel level, double x, double y, double z, SpriteSet sprites, RandomSource random) {
         super(level, x, y, z);
         this.setSprite(sprites.get(random));
         this.setColor(0.58F, 0.9F, 0.12F);
         this.yd = -0.8;
         this.gravity = 0.02F;
         this.lifetime = 20;
         this.quadSize = 0.16F;
      }
   }

   private record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
      public Particle createParticle(
         SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz
      ) {
         RandomSource random = level.random;
         return new AcidRainClient.Drop(level, x, y, z, this.sprites, random);
      }
   }
}
