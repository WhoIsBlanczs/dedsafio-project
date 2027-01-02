package ar.hombrosafio.gleba;

import ar.hombrosafio.gleba.GlebaDevourer.Action;
import ar.hombrosafio.space.Spaceflight;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.ResourceLocation;

public final class GlebaDevourerClient {
   public static void register() {
      EntityRendererRegistry.register(GlebaDevourers.TYPE, GlebaDevourerClient.Renderer::new);
      DevourerGrabClient.register();
   }

   private GlebaDevourerClient() {
   }

   public static final class Model extends EntityModel<GlebaDevourerClient.State> {
      private final ModelPart body = this.root().getChild("body");
      private final ModelPart head = this.body.getChild("head");
      private final ModelPart jaw = this.head.getChild("jaw");
      private final ModelPart heart = this.body.getChild("heart");
      private final ModelPart leftArm = this.body.getChild("left_arm");
      private final ModelPart rightArm = this.body.getChild("right_arm");
      private final ModelPart leftLeg = this.body.getChild("left_leg");
      private final ModelPart rightLeg = this.body.getChild("right_leg");

      public Model() {
         super(GlebaDevourerGeometry.layer().bakeRoot());
      }

      public void setupAnim(GlebaDevourerClient.State s) {
         super.setupAnim(s);
         float age = s.ageInTicks;
         float walk = s.walkAnimationPos * (s.fury ? 1.1F : 0.8F);
         float speed = Math.min(0.7F, s.walkAnimationSpeed * 2.0F);
         this.body.y = this.body.y + (float)Math.sin(age * 0.08) * 0.25F;
         this.body.zRot = this.body.zRot + (float)Math.sin(walk * 0.5) * speed * 0.06F;
         this.leftLeg.xRot = this.leftLeg.xRot + (float)Math.cos(walk) * speed;
         this.rightLeg.xRot = this.rightLeg.xRot - (float)Math.cos(walk) * speed;
         this.leftArm.xRot = this.leftArm.xRot - (float)Math.cos(walk) * speed * 0.55F;
         this.rightArm.xRot = this.rightArm.xRot + (float)Math.cos(walk) * speed * 0.55F;
         this.leftArm.zRot = this.leftArm.zRot + (float)Math.sin(age * 0.055) * 0.035F;
         this.rightArm.zRot = this.rightArm.zRot - (float)Math.sin(age * 0.055) * 0.035F;
         this.head.yRot = this.head.yRot + s.yRot * 0.008F;
         this.head.xRot = this.head.xRot + s.xRot * 0.008F;
         float pulse = 1.0F + (float)Math.sin(age * (s.fury ? 0.55 : 0.3)) * 0.055F;
         this.heart.xScale = pulse;
         this.heart.yScale = pulse;
         this.heart.zScale = pulse;
         ModelPart var10000 = this.body.getChild("left_organ_pipe");
         var10000.xRot = var10000.xRot + (float)Math.sin(age * 0.16) * 0.07F;
         var10000 = this.body.getChild("right_organ_pipe");
         var10000.xRot = var10000.xRot + (float)Math.sin(age * 0.16 + 1.7) * 0.07F;
         float t = s.attackTicks;
         switch (s.action) {
            case EMERGE:
               float amount = Math.max(0.0F, 1.0F - t / 40.0F);
               this.body.y += amount * 18.0F;
               this.body.xRot += amount * 0.35F;
               this.leftArm.xRot -= amount;
               this.rightArm.xRot -= amount;
               break;
            case ROAR:
               this.jaw.xRot += 0.65F;
               this.body.xRot -= 0.15F;
               this.leftArm.zRot += 0.4F;
               this.rightArm.zRot -= 0.4F;
               this.heart.xScale = pulse * 1.12F;
               break;
            case SWIPE: {
               float lift = t < 18.0F ? Math.min(1.0F, t / 12.0F) : Math.max(0.0F, 1.0F - (t - 18.0F) / 8.0F);
               this.leftArm.xRot -= lift * 2.3F;
               this.rightArm.xRot -= lift * 2.4F;
               this.body.xRot += (t >= 18.0F ? 0.38F : -0.12F) * lift;
               this.jaw.xRot += 0.4F;
               break;
            }
            case CHARGE:
               this.body.xRot += 0.28F;
               this.head.xRot -= 0.15F;
               this.leftArm.xRot -= 0.6F;
               this.rightArm.xRot -= 0.6F;
               this.jaw.xRot += 0.3F;
               break;
            case SPILL:
               this.jaw.xRot += 0.85F;
               this.head.xRot -= 0.3F;
               this.leftArm.zRot += 0.45F;
               this.rightArm.zRot -= 0.45F;
               this.heart.xScale = 1.12F + (float)Math.sin(age * 0.8) * 0.08F;
               this.heart.yScale = this.heart.xScale;
               break;
            case GRAB: {
               float lift = Math.clamp((t - 12.0F) / 18.0F, 0.0F, 1.0F);
               float reach = Math.min(1.0F, t / 12.0F);
               this.leftArm.xRot -= reach * (1.05F + lift * 0.3F);
               this.rightArm.xRot -= reach * (1.05F + lift * 0.3F);
               this.leftArm.yRot -= lift * 0.24F;
               this.rightArm.yRot += lift * 0.24F;
               this.leftArm.zRot -= reach * 0.12F;
               this.rightArm.zRot += reach * 0.12F;
               this.leftArm.getChild("left_forearm").xRot -= reach * 0.3F;
               this.rightArm.getChild("right_forearm").xRot -= reach * 0.3F;
               this.jaw.xRot += 0.35F;
               break;
            }
            case STAGGER:
               this.body.xRot += 0.35F;
               this.head.xRot += 0.3F;
               this.jaw.xRot += 0.45F;
               break;
            case DEATH:
               float progress = Math.min(1.0F, Math.max(s.deathTime, t) / 35.0F);
               this.body.zRot += progress * 1.45F;
               this.body.y += progress * 13.0F;
               this.leftArm.xRot -= progress * 0.8F;
         }
      }
   }

   public static final class Renderer extends MobRenderer<GlebaDevourer, GlebaDevourerClient.State, GlebaDevourerClient.Model> {
      public Renderer(Context context) {
         super(context, new GlebaDevourerClient.Model(), 1.45F);
      }

      public GlebaDevourerClient.State createRenderState() {
         return new GlebaDevourerClient.State();
      }

      public ResourceLocation getTextureLocation(GlebaDevourerClient.State state) {
         return Spaceflight.id("textures/entity/gleba_devourer.png");
      }

      public void extractRenderState(GlebaDevourer entity, GlebaDevourerClient.State state, float partial) {
         super.extractRenderState(entity, state, partial);
         state.action = entity.action();
         state.attackTicks = entity.actionTicks() + partial;
         state.fury = entity.enraged();
      }
   }

   public static final class State extends LivingEntityRenderState {
      public Action action = Action.IDLE;
      public float attackTicks;
      public boolean fury;
   }
}
