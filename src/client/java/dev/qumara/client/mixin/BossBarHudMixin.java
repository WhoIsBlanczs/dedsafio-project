package dev.qumara.client.mixin;

import dev.qumara.cinematic.QumaraCameraEntity;
import dev.qumara.client.hud.BossBarHudAccess;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BossHealthOverlay.class})
public abstract class BossBarHudMixin implements BossBarHudAccess {
   @Shadow
   @Final
   private Map<UUID, LerpingBossEvent> events;
   @Unique
   private final Map<UUID, LerpingBossEvent> qumara$stash = new LinkedHashMap<>();

   @Override
   public Map<UUID, LerpingBossEvent> qumara$bars() {
      return this.events;
   }

   @Inject(
      method = {"extractRenderState"},
      at = {@At("HEAD")}
   )
   private void qumara$hide(GuiGraphicsExtractor context, CallbackInfo ci) {
      String name = Component.translatable("entity.qumara.qumara").getString();
      String ofidia = Component.translatable("entity.qumara.ofidia").getString();
      boolean cinematic = Minecraft.getInstance().getCameraEntity() instanceof QumaraCameraEntity;
      List<UUID> hide = new ArrayList<>();

      for (Entry<UUID, LerpingBossEvent> e : this.events.entrySet()) {
         if (cinematic || e.getValue().getName().getString().equals(name) || e.getValue().getName().getString().equals(ofidia)) {
            hide.add(e.getKey());
         }
      }

      for (UUID id : hide) {
         this.qumara$stash.put(id, this.events.remove(id));
      }
   }

   @Inject(
      method = {"extractRenderState"},
      at = {@At("RETURN")}
   )
   private void qumara$restore(GuiGraphicsExtractor context, CallbackInfo ci) {
      this.events.putAll(this.qumara$stash);
      this.qumara$stash.clear();
   }
}
