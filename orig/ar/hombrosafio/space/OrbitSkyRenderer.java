package ar.hombrosafio.space;

import ar.hombrosafio.limbo.Limbo;
import ar.hombrosafio.limbo.client.LimboAtmosphere;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class OrbitSkyRenderer {
   public static final RenderPipeline PIPELINE = RenderPipeline.builder(new Snippet[0])
      .withBindGroupLayout(BindGroupLayouts.GLOBALS)
      .withBindGroupLayout(BindGroupLayouts.PROJECTION)
      .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
      .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1)
      .withLocation(Spaceflight.id("pipeline/orbit_sky"))
      .withVertexShader(Spaceflight.id("core/orbit_sky"))
      .withFragmentShader(Spaceflight.id("core/orbit_sky"))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
      .withCull(false)
      .withVertexBinding(0, DefaultVertexFormat.POSITION)
      .withPrimitiveTopology(PrimitiveTopology.QUADS)
      .build();
   public static final RenderPipeline LIMBO_PIPELINE = RenderPipeline.builder(new Snippet[0])
      .withBindGroupLayout(BindGroupLayouts.GLOBALS)
      .withBindGroupLayout(BindGroupLayouts.PROJECTION)
      .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
      .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER1)
      .withLocation(Spaceflight.id("pipeline/limbo_sky"))
      .withVertexShader(Spaceflight.id("core/orbit_sky"))
      .withFragmentShader(Spaceflight.id("core/limbo_sky"))
      .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
      .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
      .withCull(false)
      .withVertexBinding(0, DefaultVertexFormat.POSITION)
      .withPrimitiveTopology(PrimitiveTopology.QUADS)
      .build();
   private static final int CUBE_INDEX_COUNT = 36;
   private static final float FOG_R = 0.32F;
   private static final float FOG_G = 0.02F;
   private static final float FOG_B = 0.04F;
   private static final Vector4f TIMING = new Vector4f();
   private static final Vector3f EXTRA = new Vector3f();
   private static final Matrix4f PLANET_PARAMETERS = new Matrix4f();
   public static final float PLANET_RADIUS = 24000.0F;
   private static final double SURFACE_DRIFT = 3.5E-4;
   private static GpuBuffer cube;

   private OrbitSkyRenderer() {
   }

   public static void dibujaCielo() {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null && enabled(minecraft.level) && !skyHidden(minecraft)) {
         boolean limbo = Limbo.is(minecraft.level);
         float blend = limbo ? 1.0F : amount();
         double cameraY = minecraft.gameRenderer.mainCamera().position().y;
         double atmosphereY = FlightVisuals.atmosphereY(cameraY, redPlanet());
         float clouds = limbo ? 0.0F : cloudsAt(atmosphereY);
         if (!(blend <= 0.0F) || !(clouds <= 0.0F)) {
            TIMING.set((float)(minecraft.level.getGameTime() % 240000L) / 20.0F, blend, (float)atmosphereY, clouds);
            if (limbo && LimboAtmosphere.interior(minecraft.gameRenderer.mainCamera())) {
               TIMING.y = 0.25F;
            }

            EXTRA.set(
               (float)(minecraft.gameRenderer.mainCamera().position().x * 2.0E-5),
               (float)(minecraft.gameRenderer.mainCamera().position().z * 2.0E-5),
               coverAt(atmosphereY)
            );
            PLANET_PARAMETERS.identity()
               .m00(24000.0F)
               .m11(surfaceDistanceAt(cameraY))
               .m22(planetBelow().ordinal())
               .m33(jumpProgress())
               .m20(approach())
               .m21(destinationRed() ? 1.0F : 0.0F)
               .m23(here().away() ? 0.0F : 1.0F)
               .m13(jumpingToThalassa() ? 1.0F : 0.0F)
               .m30((float)(minecraft.gameRenderer.mainCamera().position().x * 3.5E-4))
               .m31((float)(minecraft.gameRenderer.mainCamera().position().z * 3.5E-4));
            GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
               .writeTransform(minecraft.gameRenderer.mainCamera().getViewRotationMatrix(new Matrix4f()), TIMING, EXTRA, PLANET_PARAMETERS);
            AutoStorageIndexBuffer indices = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
            GpuBuffer indexBuffer = indices.getBuffer(36);
            RenderTarget target = minecraft.gameRenderer.mainRenderTarget();
            boolean low = atmosphereY < 340.0;
            AbstractTexture gleba = minecraft.getTextureManager()
               .getTexture(
                  Spaceflight.id(
                     low && ThalassaWorld.is(minecraft.level)
                        ? "textures/sky/thalassa_cloud_panorama.png"
                        : (redPlanet() && low ? "textures/sky/gleba_cloud_panorama.png" : "textures/sky/gleba_distant.png")
                  )
               );
            AbstractTexture earth = minecraft.getTextureManager()
               .getTexture(Spaceflight.id(here().away() ? "textures/sky/overworld_distant.png" : "textures/sky/thalassa_distant.png"));
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            RenderPass pass = encoder.createRenderPass(
               () -> "Cielo", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty()
            );

            try {
               pass.setPipeline(RenderSystem.getCompiledPipeline(limbo ? LIMBO_PIPELINE : PIPELINE));
               RenderSystem.bindDefaultUniforms(pass);
               pass.setUniform("DynamicTransforms", transforms);
               pass.setUniform("Sampler0", gleba.getTextureView(), gleba.getSampler());
               pass.setUniform("Sampler1", earth.getTextureView(), earth.getSampler());
               pass.setVertexBuffer(0, cube().slice());
               pass.setIndexBuffer(indexBuffer, indices.type());
               pass.drawIndexed(36, 1, 0, 0, 0);
            } catch (Throwable var20) {
               if (pass != null) {
                  try {
                     pass.close();
                  } catch (Throwable var19) {
                     var20.addSuppressed(var19);
                  }
               }

               throw var20;
            }

            if (pass != null) {
               pass.close();
            }

            encoder.submit();
         }
      }
   }

   private static boolean skyHidden(Minecraft minecraft) {
      FogType fluid = minecraft.gameRenderer.mainCamera().getFluidInCamera();
      return fluid != FogType.LAVA && fluid != FogType.POWDER_SNOW && (fluid != FogType.WATER || !here().away())
         ? minecraft.getCameraEntity() instanceof LivingEntity living && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))
         : true;
   }

   public static float amount() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && enabled(mc.level) && !skyHidden(mc)) {
         double y = FlightVisuals.atmosphereY(mc.gameRenderer.mainCamera().position().y, redPlanet());
         return here().away() && y < 340.0 ? 1.0F : blendAt(y);
      } else {
         return 0.0F;
      }
   }

   public static float blendAt(double y) {
      return smooth((y - 370.0) / 70.0);
   }

   public static float cloudsAt(double y) {
      return smooth((y - 300.0) / 40.0) * (1.0F - smooth((y - 370.0) / 70.0));
   }

   public static float coverAt(double y) {
      return smooth((y - 300.0) / 40.0);
   }

   private static Spaceship cameraShip() {
      Entity entity = Minecraft.getInstance().getCameraEntity();
      return entity instanceof Spaceship ship ? ship : (entity != null && entity.getVehicle() instanceof Spaceship ship ? ship : null);
   }

   private static boolean enabled(Level level) {
      return level.dimension().equals(Level.OVERWORLD) || RedPlanetWorld.is(level) || ThalassaWorld.is(level) || SpaceWorld.is(level) || Limbo.is(level);
   }

   private static Planet here() {
      Minecraft mc = Minecraft.getInstance();
      return Planet.at(mc.level, mc.gameRenderer.mainCamera().position().x);
   }

   public static Planet planetBelow() {
      Planet here = here();
      Spaceship ship = cameraShip();
      return !here.away() && ship != null ? ship.planet() : here;
   }

   private static boolean jumpingToThalassa() {
      Spaceship ship = cameraShip();
      return ship != null && ship.phase() == 7 && ship.destination() == Planet.THALASSA;
   }

   public static boolean redPlanet() {
      Minecraft mc = Minecraft.getInstance();
      Spaceship ship = cameraShip();
      return mc.level != null && (RedPlanetWorld.is(mc.level) || SpaceWorld.is(mc.level) && here() == Planet.GLEBA) || ship != null && ship.redPlanet();
   }

   private static boolean destinationRed() {
      Spaceship ship = cameraShip();
      return FlightVisuals.destinationRed(ship == null ? -1 : ship.phase(), here().away());
   }

   private static float approach() {
      Spaceship ship = cameraShip();
      if (ship == null) {
         return 0.0F;
      } else {
         return ship.phase() == 10
            ? 0.12F * ship.progress() / 40.0F
            : (ship.jumping() ? Math.clamp(0.12F + ship.progress() * 1.76F / 200.0F, 0.0F, 1.0F) : 0.0F);
      }
   }

   public static float jumpProgress() {
      Spaceship ship = cameraShip();
      return ship != null && ship.jumping()
         ? Math.clamp((ship.progress() + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 200.0F, 0.0F, 1.0F)
         : -1.0F;
   }

   public static float surfaceDistanceAt(double y) {
      double height = Math.clamp(y - 405.0, 0.0, 8000.0);
      return (float)(100.0 + height * 0.28 + height * height * 0.002);
   }

   public static boolean hideTerrain() {
      Minecraft mc = Minecraft.getInstance();
      return mc.level != null
         && enabled(mc.level)
         && !SpaceWorld.is(mc.level)
         && !skyHidden(mc)
         && FlightVisuals.atmosphereY(mc.gameRenderer.mainCamera().position().y, redPlanet()) >= 340.0;
   }

   private static float smooth(double value) {
      float t = (float)Math.clamp(value, 0.0, 1.0);
      return t * t * (3.0F - 2.0F * t);
   }

   public static void tintFog(FogData data) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && enabled(mc.level) && !skyHidden(mc)) {
         double height = FlightVisuals.atmosphereY(mc.gameRenderer.mainCamera().position().y, redPlanet());
         if (here().away() && height < 300.0) {
            if (mc.gameRenderer.mainCamera().getFluidInCamera() != FogType.WATER) {
               if (ThalassaWorld.is(mc.level)) {
                  data.color.set(0.025F, 0.06F, 0.24F, 1.0F);
               } else {
                  data.color.set(0.42F, 0.035F, 0.055F, 1.0F);
               }

               data.environmentalStart = 64.0F;
               data.environmentalEnd = 360.0F;
            }
         } else {
            float a = blendAt(height);
            float space = smooth((height - 410.0) / 190.0);
            float clouds = cloudsAt(height);
            if (!(a <= 0.0F) || !(clouds <= 0.0F)) {
               data.color.x = Mth.lerp(space, data.color.x, 0.005F);
               data.color.y = Mth.lerp(space, data.color.y, 0.009F);
               data.color.z = Mth.lerp(space, data.color.z, 0.025F);
               boolean ocean = ThalassaWorld.is(mc.level);
               data.color.x = Mth.lerp(clouds, data.color.x, ocean ? 0.2F : 0.78F);
               data.color.y = Mth.lerp(clouds, data.color.y, ocean ? 0.27F : 0.83F);
               data.color.z = Mth.lerp(clouds, data.color.z, ocean ? 0.62F : 0.87F);
               if (clouds > 0.1F) {
                  data.environmentalStart = Mth.lerp(clouds, data.environmentalStart, 0.0F);
                  data.environmentalEnd = Mth.lerp(clouds, data.environmentalEnd, 35.0F);
                  data.renderDistanceStart = Mth.lerp(clouds, data.renderDistanceStart, 0.0F);
                  data.renderDistanceEnd = Mth.lerp(clouds, data.renderDistanceEnd, 55.0F);
               }

               if (a > 0.99F) {
                  data.environmentalStart = 100000.0F;
                  data.environmentalEnd = 1000000.0F;
                  data.renderDistanceStart = 100000.0F;
                  data.renderDistanceEnd = 1000000.0F;
                  data.skyEnd = 1000000.0F;
               }
            }
         }
      }
   }

   public static void close() {
      if (cube != null) {
         cube.close();
         cube = null;
      }
   }

   public static int tintClouds(int argb) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null || !enabled(mc.level) || skyHidden(mc)) {
         return argb;
      } else {
         return RedPlanetWorld.is(mc.level)
            ? argb & 16777215
            : (int)((argb >>> 24 & 0xFF) * (1.0F - coverAt(mc.gameRenderer.mainCamera().position().y))) << 24 | argb & 16777215;
      }
   }

   private static GpuBuffer cube() {
      if (cube != null) {
         return cube;
      }

      VertexFormat format = DefaultVertexFormat.POSITION;
      ByteBufferBuilder bytes = ByteBufferBuilder.exactlySized(24 * format.getVertexSize());

      try {
         BufferBuilder builder = new BufferBuilder(bytes, PrimitiveTopology.QUADS, format);
         float s = 10.0F;
         float[][] faces = new float[][]{
            {-s, s, -s, s, s, -s, s, s, s, -s, s, s},
            {-s, -s, -s, -s, -s, s, s, -s, s, s, -s, -s},
            {s, -s, -s, s, -s, s, s, s, s, s, s, -s},
            {-s, -s, -s, -s, s, -s, -s, s, s, -s, -s, s},
            {-s, -s, s, -s, s, s, s, s, s, s, -s, s},
            {-s, -s, -s, s, -s, -s, s, s, -s, -s, s, -s}
         };

         for (float[] face : faces) {
            for (int i = 0; i < face.length; i += 3) {
               builder.addVertex(face[i], face[i + 1], face[i + 2]);
            }
         }

         MeshData mesh = builder.buildOrThrow();

         try {
            cube = RenderSystem.getDevice().createBuffer(null, 32, mesh.vertexBuffer());
         } catch (Throwable var12) {
            if (mesh != null) {
               try {
                  mesh.close();
               } catch (Throwable var11) {
                  var12.addSuppressed(var11);
               }
            }

            throw var12;
         }

         if (mesh != null) {
            mesh.close();
         }
      } catch (Throwable var13) {
         if (bytes != null) {
            try {
               bytes.close();
            } catch (Throwable var10) {
               var13.addSuppressed(var10);
            }
         }

         throw var13;
      }

      if (bytes != null) {
         bytes.close();
      }

      return cube;
   }

   public static void renderSky() {
      CieloSeguro.dibuja();
   }
}
