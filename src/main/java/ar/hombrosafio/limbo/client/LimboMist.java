package ar.hombrosafio.limbo.client;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.compat.P;
import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.limbo.LimboLayout;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import ar.hombrosafio.compat.cliente.ParticleProviderRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.SingleQuadParticle.FacingCameraMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.client.ParticleStatus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public final class LimboMist {
   static final int PER_TICK = 3;
   static final int RADIUS = 20;

   public static void register() {
      ParticleProviderRegistry.getInstance().register(Limbo.MIST, LimboMist.Provider::new);
      ClientTickEvents.END_CLIENT_TICK.register(LimboMist::tick);
   }

   private static void tick(Minecraft mc) {
      ClientLevel level = mc.level;
      LocalPlayer player = mc.player;
      if (level != null && player != null && !mc.isPaused() && Limbo.is(level)) {
         BlockPos feet = player.blockPosition();
         if (LimboLayout.logicalX(feet.getX()) < 242) {
            ParticleStatus status = (ParticleStatus)mc.options.particles().get();
            int count = status == ParticleStatus.MINIMAL ? 0 : (status == ParticleStatus.DECREASED ? 1 : 3);
            RandomSource random = level.getRandom();
            MutableBlockPos pos = new MutableBlockPos();

            for (int i = 0; i < count; i++) {
               double x = player.getX() + (random.nextDouble() * 2.0 - 1.0) * 20.0;
               double z = player.getZ() + (random.nextDouble() * 2.0 - 1.0) * 20.0;

               for (int y = feet.getY() + 2; y >= feet.getY() - 4; y--) {
                  pos.set(x, y, z);
                  if (level.getBlockState(pos).isAir() && P.isSolidRender(level.getBlockState(pos.below()))) {
                     level.addParticle(
                        Limbo.MIST, x, y + 0.05 + random.nextDouble() * 0.75, z, (random.nextDouble() - 0.5) * 0.015, 0.0, (random.nextDouble() - 0.5) * 0.015
                     );
                     break;
                  }
               }
            }
         }
      }
   }

   private LimboMist() {
   }

   static final class Particle extends net.minecraft.client.particle.TextureSheetParticle {
      private final FacingCameraMode tilt;
      private final float peak;
      private final float spin;

      Particle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, TextureAtlasSprite sprite) {
         super(level, x, y, z);
         this.setSprite(sprite);
         this.xd = vx;
         this.yd = vy;
         this.zd = vz;
         this.gravity = 0.0F;
         this.friction = 0.998F;
         this.hasPhysics = false;
         this.quadSize = 1.3F + this.random.nextFloat() * 1.6F;
         float pitch = (this.random.nextFloat() - 0.5F) * 0.36F;
         float bank = (this.random.nextFloat() - 0.5F) * 0.36F;
         this.tilt = (target, camera, partial) -> target.rotationX((float) (-Math.PI / 2) + pitch).rotateY(bank);
         this.lifetime = 150 + this.random.nextInt(80);
         this.roll = this.oRoll = this.random.nextFloat() * (float) Math.PI * 2.0F;
         this.spin = (this.random.nextFloat() - 0.5F) * 0.006F;
         float shade = 0.55F + this.random.nextFloat() * 0.2F;
         this.rCol = shade;
         this.gCol = shade * 0.96F;
         this.bCol = shade * 1.08F;
         this.peak = 0.35F + this.random.nextFloat() * 0.15F;
         this.alpha = 0.0F;
      }

      public FacingCameraMode getFacingCameraMode() {
         return this.tilt;
      }

      public net.minecraft.client.particle.ParticleRenderType getRenderType() {
         return net.minecraft.client.particle.ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
      }

      public void tick() {
         super.tick();
         this.oRoll = this.roll;
         this.roll = this.roll + this.spin;
         this.alpha = this.peak * Math.min(1.0F, this.age / 50.0F) * Math.min(1.0F, (this.lifetime - this.age) / 70.0F);
      }

      public void render(com.mojang.blaze3d.vertex.VertexConsumer state, Camera camera, float partial) {
         Vec3 eye = C.position(camera);
         double dx = this.x - eye.x;
         double dy = (this.y - eye.y) * 2.5;
         double dz = this.z - eye.z;
         float near = (float)Math.clamp((Math.sqrt(dx * dx + dy * dy + dz * dz) - 1.0) / 2.5, 0.0, 1.0);
         float base = this.alpha;
         this.alpha = base * near;
         super.render(state, camera, partial);
         this.alpha = base;
      }

      protected int getLightColor(float partial) {
         return Math.max(super.getLightColor(partial), 96);
      }
   }

   record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
      public net.minecraft.client.particle.Particle createParticle(
         SimpleParticleType type, ClientLevel level, double x, double y, double z, double vx, double vy, double vz
      ) {
         RandomSource random = level.random;
         return new LimboMist.Particle(level, x, y, z, vx, vy, vz, this.sprites.get(random));
      }
   }
}
