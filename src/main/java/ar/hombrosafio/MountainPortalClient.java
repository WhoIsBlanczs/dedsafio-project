package ar.hombrosafio;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class MountainPortalClient {
   private static float strength;
   private static float previous;

   static float strength() {
      return strength;
   }

   public static void register() {
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(h, c) -> {
         previous = 0.0F;
         strength = 0.0F;
      });
      ClientTickEvents.END_CLIENT_TICK
         .register(
            (EndTick)mc -> {
               previous = strength;
               if (mc.level != null && mc.player != null) {
                  boolean touching = false;
                  if (!mc.player.isSpectator()) {
                     AABB box = mc.player.getBoundingBox();

                     for (BlockPos pos : BlockPos.betweenClosed(
                        (int)Math.floor(box.minX),
                        (int)Math.floor(box.minY),
                        (int)Math.floor(box.minZ),
                        (int)Math.floor(box.maxX),
                        (int)Math.floor(box.maxY),
                        (int)Math.floor(box.maxZ)
                     )) {
                        BlockState state = mc.level.getBlockState(pos);
                        if (state.is(MountainPortal.BLOCK) && box.intersects(MountainPortal.plane(pos, (Direction)state.getValue(MountainPortalBlock.FACING)))) {
                           touching = true;
                           break;
                        }
                     }
                  }

                  strength = Math.clamp(strength + (touching ? 0.025F : -0.065F), 0.0F, 1.0F);
               } else {
                  previous = 0.0F;
                  strength = 0.0F;
               }
            }
         );
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("hombrosafio", "mountain_portal_overlay"), (g, delta) -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null) {
            float value = previous + (strength - previous) * delta.getGameTimeDeltaPartialTick(false);
            if (!(value <= 0.0F)) {
               float alpha = (0.12F + value * 0.6F) * Math.min(1.0F, value * 4.0F);
               float frame = ((float)mc.level.getGameTime() + delta.getGameTimeDeltaPartialTick(false)) % 48.0F;
               ResourceLocation texture = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/gui/mountain_portal_overlay.png");
               int tint = (int)(alpha * 255.0F) << 24 | 16777215;
               g.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0.0F, (int)frame * 192.0F, g.guiWidth(), g.guiHeight(), 192, 192, 192, 9216, tint);
            }
         }
      });
   }

   private MountainPortalClient() {
   }
}
