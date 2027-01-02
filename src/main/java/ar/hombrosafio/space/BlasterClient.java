package ar.hombrosafio.space;

import ar.hombrosafio.space.PhoraBlaster.Fire;
import ar.hombrosafio.space.PhoraBlaster.Hit;
import ar.hombrosafio.space.PhoraBlaster.Magazine;
import ar.hombrosafio.space.PhoraBlaster.Reload;
import ar.hombrosafio.space.PhoraBlaster.Spec;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class BlasterClient {
   public static KeyMapping RELOAD;
   private static final ResourceLocation MUZZLE_FLASH_TEX = Spaceflight.id("textures/entity/blaster_muzzle_flash.png");
   private static final int HIT_TICKS = 9;
   private static int cooldown;
   private static int hitTicks;
   private static boolean kill;
   private static boolean headshot;
   private static boolean pendingShot;
   private static boolean askedReload;
   private static Item lastHeldItem;
   private static float currAds;
   private static float prevAds;
   private static float currSprint;
   private static float prevSprint;
   private static float currRecoil;
   private static float prevRecoil;
   private static float currFlash;
   private static float prevFlash;
   private static float currSwayX;
   private static float prevSwayX;
   private static float currSwayY;
   private static float prevSwayY;
   private static float currBobPhase;
   private static float prevBobPhase;
   private static float currBobAmp;
   private static float prevBobAmp;
   private static float currBloom;
   private static float prevBloom;
   private static float recoilSide = 1.0F;
   private static float muzzleRoll;
   private static float pendingRecoveryPitch;
   private static boolean hasLookBaseline;
   private static float lastYaw;
   private static float lastPitch;
   private static final int GREEN = -10493878;
   private static final int DIM = -14471126;
   private static final int CREAM = -1446423;
   private static final int RED = -44976;
   private static final int AMBER = -16310;
   private static final int GOLD = -10166;

   public static void register() {
      Category category = Category.register(Spaceflight.id("weapons"));
      RELOAD = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.hombrosafio.blaster_reload", 21, category));
      ClientTickEvents.END_CLIENT_TICK.register(BlasterClient::tick);
      ClientPlayNetworking.registerGlobalReceiver(Hit.TYPE, (v, c) -> c.client().execute(() -> {
         hitTicks = 9;
         kill = v.kill();
         headshot = v.headshot();
         Minecraft mc = c.client();
         if (headshot) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(PhoraBlaster.SOUND_HEADSHOT, 1.0F, 0.9F));
         } else {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(PhoraBlaster.SOUND_HIT, kill ? 1.12F : 1.0F, 0.85F));
         }
      }));
      HudElementRegistry.addLast(Spaceflight.id("blaster_hud"), BlasterClient::draw);
   }

   public static boolean holding() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player != null && mc.gui.screen() == null && !mc.player.isSpectator() && PhoraBlaster.isWeapon(mc.player.getMainHandItem());
   }

   private static Spec heldSpec() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player == null ? PhoraBlaster.SPEC_RIFLE : PhoraBlaster.specOf(mc.player.getMainHandItem());
   }

   public static boolean aiming() {
      return holding() && Minecraft.getInstance().options.keyUse.isDown();
   }

   public static float adsProgress() {
      return adsProgress(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true));
   }

   public static float adsProgress(float partial) {
      return Mth.lerp(partial, prevAds, currAds);
   }

   public static float adsFovZoom() {
      Minecraft mc = Minecraft.getInstance();
      float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
      return Mth.lerp(smooth(adsProgress(partial)), 1.0F, heldSpec().adsFov());
   }

   public static boolean fullyScoped() {
      if (!holding()) {
         return false;
      } else {
         Minecraft mc = Minecraft.getInstance();
         if (mc.options.getCameraType().isFirstPerson() && heldSpec().scoped()) {
            float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
            return smooth(adsProgress(partial)) > 0.72F;
         } else {
            return false;
         }
      }
   }

   public static void clicked() {
      pendingShot = true;
   }

   private static void tick(Minecraft mc) {
      prevAds = currAds;
      prevSprint = currSprint;
      prevRecoil = currRecoil;
      prevFlash = currFlash;
      prevSwayX = currSwayX;
      prevSwayY = currSwayY;
      prevBobPhase = currBobPhase;
      prevBobAmp = currBobAmp;
      prevBloom = currBloom;
      if (hitTicks > 0) {
         hitTicks--;
      }

      if (cooldown > 0) {
         cooldown--;
      }

      if (!holding()) {
         lastHeldItem = null;
         pendingShot = false;
         hasLookBaseline = false;
         pendingRecoveryPitch = 0.0F;
         currAds *= 0.6F;
         currSprint *= 0.6F;
         currRecoil *= 0.5F;
         currFlash = 0.0F;
         currSwayX *= 0.5F;
         currSwayY *= 0.5F;
         currBobAmp *= 0.5F;
         currBloom *= 0.5F;

         while (RELOAD.consumeClick()) {
         }
      } else {
         LocalPlayer player = mc.player;
         ItemStack held = player.getMainHandItem();
         if (held.getItem() != lastHeldItem) {
            lastHeldItem = held.getItem();
            prevAds = 0.0F;
            currAds = 0.0F;
            prevRecoil = 0.0F;
            currRecoil = 0.0F;
            prevFlash = 0.0F;
            currFlash = 0.0F;
            pendingRecoveryPitch = 0.0F;
            askedReload = false;
            pendingShot = false;
            cooldown = 3;
         }

         Spec spec = PhoraBlaster.specOf(held);
         Magazine mag = PhoraBlaster.magazine(held);
         if (!mag.reloading()) {
            askedReload = mag.ammo() <= 0 && askedReload;
         }

         while (RELOAD.consumeClick()) {
            if (!mag.reloading() && mag.ammo() < spec.magazine()) {
               ClientPlayNetworking.send(new Reload());
            }
         }

         boolean adsWanted = aiming() && !mag.reloading();
         currAds = currAds + ((adsWanted ? 1.0F : 0.0F) - currAds) * spec.adsSpeed();
         if (Math.abs(currAds) < 0.002F) {
            currAds = 0.0F;
         }

         boolean sprinting = player.isSprinting() && !adsWanted && !mag.reloading() && currRecoil < 0.15F;
         currSprint = currSprint + ((sprinting ? 1.0F : 0.0F) - currSprint) * 0.3F;
         float dYaw = 0.0F;
         float dPitch = 0.0F;
         if (hasLookBaseline) {
            dYaw = Mth.wrapDegrees(player.getYRot() - lastYaw);
            dPitch = player.getXRot() - lastPitch;
         }

         hasLookBaseline = true;
         lastYaw = player.getYRot();
         lastPitch = player.getXRot();
         if (pendingRecoveryPitch > 0.001F) {
            if (dPitch > 0.35F) {
               pendingRecoveryPitch = Math.max(0.0F, pendingRecoveryPitch - dPitch * 0.8F);
            } else {
               float recover = Math.min(pendingRecoveryPitch, Math.max(0.04F, pendingRecoveryPitch * 0.34F));
               player.setXRot(Mth.clamp(player.getXRot() + recover, -90.0F, 90.0F));
               pendingRecoveryPitch -= recover;
               lastPitch = player.getXRot();
            }
         }

         float swayScale = 1.0F - 0.72F * currAds;
         float targetSwayX = Mth.clamp(-dYaw * 0.0042F, -0.026F, 0.026F) * swayScale;
         float targetSwayY = Mth.clamp(-dPitch * 0.0036F, -0.02F, 0.02F) * swayScale;
         currSwayX = currSwayX + (targetSwayX - currSwayX) * 0.35F;
         currSwayY = currSwayY + (targetSwayY - currSwayY) * 0.35F;
         float horizSpeed = (float)player.getDeltaMovement().horizontalDistance();
         float targetBobAmp = (player.onGround() ? Mth.clamp(horizSpeed * 6.5F, 0.0F, 1.0F) : 0.0F) * (1.0F - 0.78F * currAds);
         currBobAmp = currBobAmp + (targetBobAmp - currBobAmp) * 0.28F;
         currBobPhase = currBobPhase + (sprinting ? 0.48F : 0.34F) * Math.max(0.2F, currBobAmp);
         currRecoil = currRecoil * (spec.scoped() ? 0.72F : 0.56F);
         if (currRecoil < 0.004F) {
            currRecoil = 0.0F;
         }

         currFlash = Math.max(0.0F, currFlash - 0.45F);
         float moveBloom = SpaceSuit.flying(player)
            ? Mth.clamp((float)player.getDeltaMovement().length() * 3.8F, 0.0F, 0.52F)
            : (player.onGround() ? Mth.clamp(horizSpeed * 4.5F, 0.0F, 0.52F) : 0.85F);
         float targetBloom = (moveBloom + currRecoil * 0.65F + (sprinting ? 0.25F : 0.0F)) * (1.0F - 0.88F * currAds);
         currBloom = currBloom + (targetBloom - currBloom) * 0.36F;
         boolean trigger = spec.automatic() ? pendingShot || mc.options.keyAttack.isDown() : pendingShot;
         pendingShot = false;
         if (trigger && cooldown <= 0 && !mag.reloading()) {
            cooldown = spec.fireInterval();
            if (mag.ammo() > 0) {
               boolean adsNow = aiming();
               ClientPlayNetworking.send(new Fire(adsNow));
               currRecoil = 1.0F;
               recoilSide = -recoilSide;
               currFlash = 1.0F;
               muzzleRoll = (float)(Math.random() * 360.0);
               float pitchKick = adsNow ? spec.pitchKickAds() : spec.pitchKickHip();
               float yawKick = (float)((Math.random() - 0.5) * spec.yawKick());
               player.setXRot(Mth.clamp(player.getXRot() - pitchKick, -90.0F, 90.0F));
               player.setYRot(player.getYRot() + yawKick);
               pendingRecoveryPitch = Math.min(3.5F, pendingRecoveryPitch + pitchKick * 0.68F);
               lastYaw = player.getYRot();
               lastPitch = player.getXRot();
            } else if (!askedReload) {
               askedReload = true;
               ClientPlayNetworking.send(new Fire(false));
            }
         }
      }
   }

   public static void renderFirstPerson(
      PlayerRenderState playerState,
      FirstPersonHandsAndItemsRenderState handsState,
      float partialTicks,
      float equipProgress,
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      Minecraft mc
   ) {
      if (mc.player != null) {
         Spec spec = PhoraBlaster.specOf(mc.player.getMainHandItem());
         float ads = smooth(Mth.lerp(partialTicks, prevAds, currAds));
         if (!spec.scoped() || !(ads > 0.72F)) {
            HumanoidArm mainArm = mc.player.getMainArm();
            HumanoidArm offArm = mainArm.getOpposite();
            float s = mainArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
            float sprint = smooth(Mth.lerp(partialTicks, prevSprint, currSprint));
            float recoil = Mth.lerp(partialTicks, prevRecoil, currRecoil);
            float flash = Mth.lerp(partialTicks, prevFlash, currFlash);
            float swayX = Mth.lerp(partialTicks, prevSwayX, currSwayX);
            float swayY = Mth.lerp(partialTicks, prevSwayY, currSwayY);
            float bobPhase = Mth.lerp(partialTicks, prevBobPhase, currBobPhase);
            float bobAmp = Mth.lerp(partialTicks, prevBobAmp, currBobAmp);
            float reloadProg = 0.0F;
            Magazine mag = PhoraBlaster.magazine(mc.player.getMainHandItem());
            if (mag.reloading() && mc.level != null) {
               float remaining = Math.max(0.0F, (float)mag.reloadEnd() - ((float)mc.level.getGameTime() + partialTicks));
               reloadProg = Mth.clamp(1.0F - remaining / spec.reloadTicks(), 0.0F, 1.0F);
            }

            float cant = 0.0F;
            float magDrop = 0.0F;
            float lockJolt = 0.0F;
            if (reloadProg > 0.0F) {
               if (reloadProg < 0.18F) {
                  cant = smooth(reloadProg / 0.18F);
               } else if (reloadProg < 0.74F) {
                  cant = 1.0F;
               } else {
                  cant = 1.0F - smooth((reloadProg - 0.74F) / 0.26F);
               }

               if (reloadProg > 0.16F && reloadProg < 0.36F) {
                  magDrop = smooth((reloadProg - 0.16F) / 0.2F);
               } else if (reloadProg >= 0.36F && reloadProg < 0.54F) {
                  magDrop = 1.0F;
               } else if (reloadProg >= 0.54F && reloadProg < 0.72F) {
                  magDrop = 1.0F - smooth((reloadProg - 0.54F) / 0.18F);
               }

               if (reloadProg > 0.66F && reloadProg < 0.8F) {
                  lockJolt = Mth.sin((reloadProg - 0.66F) / 0.14F * (float) Math.PI);
               }
            }

            float tx = Mth.lerp(ads, s * spec.hipTx(), 0.0F);
            float ty = Mth.lerp(ads, spec.hipTy(), spec.adsTy());
            float tz = Mth.lerp(ads, spec.hipTz(), spec.adsTz());
            float ry = Mth.lerp(ads, s * -4.0F, 0.0F);
            float rx = Mth.lerp(ads, 1.0F, 0.0F);
            float rz = Mth.lerp(ads, s * -2.5F, 0.0F);
            tx -= s * 0.09F * sprint;
            ty -= 0.06F * sprint;
            tz += 0.05F * sprint;
            ry += s * 28.0F * sprint;
            rx -= 10.0F * sprint;
            rz += s * 14.0F * sprint;
            tx -= s * 0.055F * cant;
            ty += 0.025F * cant;
            tz += 0.04F * cant - 0.015F * lockJolt;
            rz += s * 30.0F * cant;
            rx += 12.0F * cant + 3.0F * lockJolt;
            ry += s * 18.0F * cant;
            tx += swayX + Mth.cos(bobPhase) * 0.011F * bobAmp;
            ty += swayY - Math.abs(Mth.sin(bobPhase)) * 0.013F * bobAmp - equipProgress * 0.55F + lockJolt * 0.022F + recoil * 0.012F;
            if (spec.scoped()) {
               tz += recoil * 0.13F;
               rx += recoil * 9.0F;
            } else if (spec.pistolGrip()) {
               tz += recoil * (0.055F - 0.02F * ads);
               rx += recoil * (8.2F - 3.2F * ads);
            } else {
               tz += recoil * (0.075F - 0.025F * ads);
               rx += recoil * (5.2F - 2.4F * ads);
            }

            rz += recoil * recoilSide * 1.6F;
            pose.pushPose();
            pose.translate(tx, ty, tz);
            pose.rotateDegrees(Axis.YP, ry);
            pose.rotateDegrees(Axis.XP, rx);
            pose.rotateDegrees(Axis.ZP, rz);
            pose.pushPose();
            float ms = spec.modelScale();
            pose.scale(ms, ms, ms);
            handsState.mainHandRenderState.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
            if (flash > 0.01F) {
               float flashSize = (0.13F + 0.14F * flash) * spec.muzzleScale() * (1.0F - 0.25F * ads);
               submitMuzzleFlash(pose, collector, spec.muzzleZ(), flashSize, muzzleRoll, flash);
            }

            submitPlayerArms(pose, playerState, collector, light, mc, mainArm, offArm, s, cant, magDrop, spec.pistolGrip());
            pose.popPose();
         }
      }
   }

   private static void submitMuzzleFlash(PoseStack pose, SubmitNodeCollector collector, float muzzleZ, float half, float rollDeg, float alpha) {
      pose.pushPose();
      pose.translate(0.0F, 0.014F, muzzleZ);
      pose.rotateDegrees(Axis.ZP, rollDeg);
      int a = Mth.clamp(Math.round(alpha * 255.0F), 0, 255);
      int col = a << 24 | 16777215;
      collector.submitCustomGeometry(pose, RenderTypes.eyes(MUZZLE_FLASH_TEX), (p, vc) -> {
         emitFlashQuad(p, vc, -half, -half, 0.0F, half, -half, 0.0F, half, half, 0.0F, -half, half, 0.0F, col);
         float zSpan = half * 1.45F;
         float rSlim = half * 0.55F;
         emitFlashQuad(p, vc, -rSlim, 0.0F, 0.04F, -rSlim, 0.0F, -zSpan, rSlim, 0.0F, -zSpan, rSlim, 0.0F, 0.04F, col);
         emitFlashQuad(p, vc, 0.0F, -rSlim, 0.04F, 0.0F, -rSlim, -zSpan, 0.0F, rSlim, -zSpan, 0.0F, rSlim, 0.04F, col);
      });
      pose.popPose();
   }

   private static void emitFlashQuad(
      Pose p,
      VertexConsumer vc,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      int col
   ) {
      float[][] pts = new float[][]{{x0, y0, z0, 0.0F, 1.0F}, {x1, y1, z1, 1.0F, 1.0F}, {x2, y2, z2, 1.0F, 0.0F}, {x3, y3, z3, 0.0F, 0.0F}};

      for (int face = 0; face < 2; face++) {
         for (int i = 0; i < 4; i++) {
            float[] v = pts[face == 0 ? i : 3 - i];
            vc.addVertex(p, v[0], v[1], v[2])
               .setColor(col)
               .setUv(v[3], v[4])
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(15728880)
               .setNormal(p, 0.0F, 0.0F, 1.0F);
         }
      }
   }

   private static void submitPlayerArms(
      PoseStack pose,
      PlayerRenderState playerState,
      SubmitNodeCollector collector,
      int light,
      Minecraft mc,
      HumanoidArm mainArm,
      HumanoidArm offArm,
      float s,
      float cant,
      float magDrop,
      boolean pistolGrip
   ) {
      AvatarRenderState avatarState = playerState.avatarRenderState;
      if (avatarState != null) {
         if (mc.getEntityRenderDispatcher().getRenderer(avatarState) instanceof AvatarRenderer<?> avatarRenderer) {
            ResourceLocation skin = avatarState.skin.body().texturePath();
            if (pistolGrip) {
               renderAnchoredArm(
                  pose,
                  collector,
                  light,
                  mainArm,
                  avatarRenderer,
                  avatarState,
                  skin,
                  s,
                  s * 0.035F,
                  -0.095F,
                  0.06F,
                  s * 32.0F,
                  -82.0F,
                  s * -14.0F,
                  0.66F,
                  0.96F
               );
               float fx = Mth.lerp(cant, s * -0.042F, s * -0.025F);
               float fy = Mth.lerp(cant, -0.11F, -0.14F) - 0.14F * magDrop;
               float fz = Mth.lerp(cant, 0.035F, 0.065F);
               float fYaw = Mth.lerp(cant, s * -36.0F, s * -28.0F);
               float fPitch = Mth.lerp(cant, -78.0F, -64.0F) - 10.0F * magDrop;
               float fRoll = Mth.lerp(cant, s * 16.0F, s * 10.0F);
               renderAnchoredArm(pose, collector, light, offArm, avatarRenderer, avatarState, skin, -s, fx, fy, fz, fYaw, fPitch, fRoll, 0.66F, 0.96F);
            } else {
               renderAnchoredArm(
                  pose,
                  collector,
                  light,
                  mainArm,
                  avatarRenderer,
                  avatarState,
                  skin,
                  s,
                  s * 0.045F,
                  -0.095F,
                  0.025F,
                  s * 36.0F,
                  -83.0F,
                  s * -16.0F,
                  0.68F,
                  0.98F
               );
               float fx = Mth.lerp(cant, s * -0.045F, s * -0.035F);
               float fy = Mth.lerp(cant, -0.115F, -0.145F) - 0.14F * magDrop;
               float fz = Mth.lerp(cant, -0.34F, -0.11F);
               float fYaw = Mth.lerp(cant, s * -58.0F, s * -44.0F);
               float fPitch = Mth.lerp(cant, -76.0F, -64.0F) - 10.0F * magDrop;
               float fRoll = Mth.lerp(cant, s * 18.0F, s * 12.0F);
               renderAnchoredArm(pose, collector, light, offArm, avatarRenderer, avatarState, skin, -s, fx, fy, fz, fYaw, fPitch, fRoll, 0.68F, 0.98F);
            }
         }
      }
   }

   private static void renderAnchoredArm(
      PoseStack pose,
      SubmitNodeCollector collector,
      int light,
      HumanoidArm arm,
      AvatarRenderer<?> avatarRenderer,
      AvatarRenderState avatarState,
      ResourceLocation skin,
      float armSign,
      float anchorX,
      float anchorY,
      float anchorZ,
      float yawDeg,
      float pitchDeg,
      float rollDeg,
      float armThick,
      float armLen
   ) {
      pose.pushPose();
      pose.translate(anchorX, anchorY, anchorZ);
      pose.rotateDegrees(Axis.YP, yawDeg);
      pose.rotateDegrees(Axis.XP, pitchDeg);
      pose.rotateDegrees(Axis.ZP, rollDeg);
      pose.scale(armThick, armLen, armThick);
      pose.translate(armSign * 0.375F, -0.67F, 0.0F);
      if (arm == HumanoidArm.RIGHT) {
         avatarRenderer.renderRightHand(pose, collector, light, skin, avatarState.showRightSleeve);
      } else {
         avatarRenderer.renderLeftHand(pose, collector, light, skin, avatarState.showLeftSleeve);
      }

      pose.popPose();
   }

   private static float smooth(float x) {
      float t = Mth.clamp(x, 0.0F, 1.0F);
      return t * t * (3.0F - 2.0F * t);
   }

   private static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.gui.hud.isHidden()) {
         int w = g.guiWidth();
         int h = g.guiHeight();
         int cx = w / 2;
         int cy = h / 2;
         float partial = delta.getGameTimeDeltaPartialTick(true);
         if (holding()) {
            Spec spec = heldSpec();
            float ads = smooth(adsProgress(partial));
            float bloom = Mth.lerp(partial, prevBloom, currBloom);
            boolean firstPerson = mc.options.getCameraType().isFirstPerson();
            boolean fullyScoped = firstPerson && spec.scoped() && ads > 0.72F;
            if (fullyScoped) {
               float scopeAlpha = Mth.clamp((ads - 0.72F) / 0.24F, 0.0F, 1.0F);
               drawSniperScope(g, mc.font, w, h, cx, cy, scopeAlpha);
            } else if (firstPerson) {
               if (ads > 0.02F) {
                  int layers = 6;
                  int maxH = Math.max(18, h / 7);
                  int maxW = Math.max(24, w / 7);

                  for (int i = 0; i < layers; i++) {
                     float frac = 1.0F - (float)i / layers;
                     int va = Math.round(32.0F * ads * frac * frac);
                     if (va > 0) {
                        int vigCol = va << 24;
                        int y0 = maxH * i / layers;
                        int y1 = maxH * (i + 1) / layers;
                        int x0 = maxW * i / layers;
                        int x1 = maxW * (i + 1) / layers;
                        g.fill(x0, y0, w - x0, y1, vigCol);
                        g.fill(x0, h - y1, w - x0, h - y0, vigCol);
                        g.fill(x0, y1, x1, h - y1, vigCol);
                        g.fill(w - x1, y1, w - x0, h - y1, vigCol);
                     }
                  }
               }

               float hipAlpha = 1.0F - ads;
               if (hipAlpha > 0.03F) {
                  int ha = Math.round(235.0F * hipAlpha);
                  int oa = Math.round(140.0F * hipAlpha);
                  int barCol = ha << 24 | 15330793;
                  int edgeCol = oa << 24;
                  int gap = (spec.scoped() ? 9 : 5) + Math.round(bloom * 13.0F);
                  int len = spec.pistolGrip() ? 4 : 5;
                  g.fill(cx - gap - len - 1, cy - 1, cx - gap + 1, cy + 2, edgeCol);
                  g.fill(cx - gap - len, cy, cx - gap, cy + 1, barCol);
                  g.fill(cx + gap - 1, cy - 1, cx + gap + len + 1, cy + 2, edgeCol);
                  g.fill(cx + gap, cy, cx + gap + len, cy + 1, barCol);
                  g.fill(cx - 1, cy - gap - len - 1, cx + 2, cy - gap + 1, edgeCol);
                  g.fill(cx, cy - gap - len, cx + 1, cy - gap, barCol);
                  g.fill(cx - 1, cy + gap - 1, cx + 2, cy + gap + len + 1, edgeCol);
                  g.fill(cx, cy + gap, cx + 1, cy + gap + len, barCol);
               }

               if (ads > 0.08F) {
                  int da = Math.round(240.0F * ads);
                  int ga = Math.round(150.0F * ads);
                  int dot = da << 24 | 15269852;
                  int glow = ga << 24 | 6283338;
                  g.fill(cx - 2, cy, cx + 3, cy + 1, glow);
                  g.fill(cx, cy - 2, cx + 1, cy + 3, glow);
                  g.fill(cx - 1, cy - 1, cx + 1, cy + 1, dot);
               } else {
                  int pa = Math.round(190.0F * (1.0F - ads));
                  g.fill(cx, cy, cx + 1, cy + 1, pa << 24 | 6283338);
               }
            }

            Magazine mag = PhoraBlaster.magazine(mc.player.getMainHandItem());
            Font font = mc.font;
            int maxAmmo = spec.magazine();
            int pw = 108;
            int ph = 34;
            int x = w - pw - 6;
            int y = h - ph - 6;
            g.fill(x, y, x + pw, y + ph, -1610085622);
            g.fill(x, y, x + pw, y + 1, -13931729);
            g.fill(x, y + ph - 1, x + pw, y + ph, -15321830);
            String ammo = String.valueOf(mag.ammo());
            int lowMark = Math.max(1, maxAmmo / 4);
            int color = mag.ammo() == 0 ? -44976 : (mag.ammo() <= lowMark ? -16310 : -1446423);
            g.pose().pushMatrix();
            g.pose().translate(x + 6, y + 5);
            g.pose().scale(2.0F, 2.0F);
            g.text(font, ammo, 0, 0, color, true);
            g.pose().popMatrix();
            g.text(font, "/ " + maxAmmo, x + 8 + font.width(ammo) * 2, y + 12, -6310746, true);
            g.text(font, spec.hudLabel(), x + pw - 6 - font.width(spec.hudLabel()), y + 5, -10506654, false);
            int barSpan = 96;
            if (maxAmmo >= 25) {
               int step = 3;
               int startX = x + (pw - maxAmmo * step) / 2;

               for (int i = 0; i < maxAmmo; i++) {
                  int bx = startX + i * step;
                  g.fill(bx, y + ph - 9, bx + 2, y + ph - 5, i < mag.ammo() ? -10493878 : -14471126);
               }
            } else {
               int step = barSpan / maxAmmo;
               int barW = Math.max(2, step - 2);
               int startX = x + (pw - maxAmmo * step + 2) / 2;

               for (int i = 0; i < maxAmmo; i++) {
                  int bx = startX + i * step;
                  g.fill(bx, y + ph - 9, bx + barW, y + ph - 5, i < mag.ammo() ? -10493878 : -14471126);
               }
            }

            long now = mc.level == null ? 0L : mc.level.getGameTime();
            int promptY = fullyScoped ? cy + Math.max(28, (int)(Math.min(w, h) * 0.28F)) : cy + 16;
            if (mag.reloading()) {
               float p = 1.0F - Math.clamp((float)(mag.reloadEnd() - now) / spec.reloadTicks(), 0.0F, 1.0F);
               String text = "RECARGANDO";
               g.text(font, text, cx - font.width(text) / 2, promptY, -16310, true);
               g.fill(cx - 30, promptY + 11, cx + 30, promptY + 13, -14471126);
               g.fill(cx - 30, promptY + 11, cx - 30 + (int)(60.0F * p), promptY + 13, -10493878);
            } else if (mag.ammo() == 0) {
               String text = "[R] RECARGAR";
               g.text(font, text, cx - font.width(text) / 2, promptY, -44976, true);
            } else if (mag.ammo() <= lowMark && !fullyScoped) {
               String text = "MUNICIÓN BAJA";
               g.text(font, text, cx - font.width(text) / 2, promptY, -16310, true);
            }
         }

         if (hitTicks > 0) {
            float fade = Math.min(1.0F, hitTicks / 9.0F * 1.6F);
            int a = (int)(255.0F * fade);
            int baseRgb = kill ? -44976 : (headshot ? -10166 : -1446423);
            int color = a << 24 | baseRgb & 16777215;
            int maxTick = headshot ? 9 : 7;

            for (int i = 3; i <= maxTick; i++) {
               g.fill(cx - i - 1, cy - i - 1, cx - i + 1, cy - i + 1, color);
               g.fill(cx + i - 1, cy - i - 1, cx + i + 1, cy - i + 1, color);
               g.fill(cx - i - 1, cy + i - 1, cx - i + 1, cy + i + 1, color);
               g.fill(cx + i - 1, cy + i - 1, cx + i + 1, cy + i + 1, color);
            }
         }
      }
   }

   private static void drawSniperScope(GuiGraphicsExtractor g, Font font, int w, int h, int cx, int cy, float alpha) {
      int r = Math.max(48, Math.round(Math.min(w, h) * 0.44F));
      int maskCol = Math.round(248.0F * alpha) << 24;
      int rimCol = Math.round(145.0F * alpha) << 24 | 3829302;
      int lineCol = Math.round(215.0F * alpha) << 24 | 791566;
      int milCol = Math.round(210.0F * alpha) << 24 | 6283338;
      int centerDot = Math.round(255.0F * alpha) << 24 | 15269852;

      for (int py = 0; py < h; py++) {
         int dy = py - cy;
         if (Math.abs(dy) >= r) {
            g.fill(0, py, w, py + 1, maskCol);
         } else {
            int halfChord = (int)Math.floor(Math.sqrt((double)r * r - (double)dy * dy));
            int lx = Math.max(0, cx - halfChord);
            int rx = Math.min(w, cx + halfChord);
            if (lx > 0) {
               g.fill(0, py, lx, py + 1, maskCol);
            }

            if (rx < w) {
               g.fill(rx, py, w, py + 1, maskCol);
            }

            if (lx > 1) {
               g.fill(lx, py, lx + 1, py + 1, rimCol);
            }

            if (rx < w - 1) {
               g.fill(rx - 1, py, rx, py + 1, rimCol);
            }
         }
      }

      g.fill(cx - r, cy, cx + r, cy + 1, lineCol);
      g.fill(cx, cy - r, cx + 1, cy + r, lineCol);
      g.fill(cx - r, cy - 1, cx - r / 2, cy + 2, -16447482);
      g.fill(cx + r / 2, cy - 1, cx + r, cy + 2, -16447482);
      g.fill(cx - 1, cy + r / 2, cx + 2, cy + r, -16447482);
      int step = Math.max(8, r / 7);

      for (int i = 1; i <= 3; i++) {
         int ox = i * step;
         g.fill(cx - ox, cy - 3, cx - ox + 1, cy + 4, milCol);
         g.fill(cx + ox, cy - 3, cx + ox + 1, cy + 4, milCol);
      }

      for (int i = 1; i <= 4; i++) {
         int oy = i * step;
         int halfTick = i % 2 == 0 ? 5 : 3;
         g.fill(cx - halfTick, cy + oy, cx + halfTick + 1, cy + oy + 1, milCol);
      }

      g.fill(cx - 2, cy - 1, cx + 3, cy + 2, milCol);
      g.fill(cx - 1, cy - 2, cx + 2, cy + 3, milCol);
      g.fill(cx - 1, cy - 1, cx + 1, cy + 1, centerDot);
      String tag = "4.0x PHORA";
      g.text(font, tag, cx - font.width(tag) / 2, cy - r + 14, Math.round(215.0F * alpha) << 24 | 6283338, true);
   }

   private BlasterClient() {
   }
}
