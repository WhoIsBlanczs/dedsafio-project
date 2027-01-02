package ar.hombrosafio.jurasico.client;

import ar.hombrosafio.jurasico.JurassicContent;
import ar.hombrosafio.jurasico.VineKeyPayload;
import ar.hombrosafio.jurasico.VineTrapPayload;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import ar.hombrosafio.compat.cliente.CharacterEvent;
import ar.hombrosafio.compat.cliente.KeyEvent;
import ar.hombrosafio.compat.cliente.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import ar.hombrosafio.compat.Input;
import net.minecraft.world.phys.Vec3;

public final class VineTrapScreen extends ar.hombrosafio.compat.cliente.Pantalla {
   private final UUID session;
   private final int letter;
   private final Vec3 anchor;
   private final float yaw;
   private final float pitch;
   private final Set<Integer> held = new HashSet();
   private static final ResourceLocation VINES = JurassicContent.id("textures/gui/vine_trap_overlay.png");
   private int progress;
   private int sequence;
   private long pressedUntil;
   private boolean targetHeld;

   public VineTrapScreen(VineTrapPayload payload) {
      super(Component.translatable("gui.hombrosafio.vine_trap.title"));
      this.session = payload.session();
      this.letter = payload.letter();
      this.anchor = payload.anchor();
      this.yaw = payload.yaw();
      this.pitch = payload.pitch();
      this.update(payload);
   }

   public UUID session() {
      return this.session;
   }

   public void freezePlayer() {
      if (this.minecraft.player != null && this.minecraft.player.isAlive()) {
         ar.hombrosafio.compat.cliente.C.sinTeclas(this.minecraft.player);
      }
   }

   public void update(VineTrapPayload payload) {
      this.progress = Math.clamp(payload.presses(), 0, 24);
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   public void onClose() {
   }

   public boolean keyPressed(KeyEvent event) {
      if (!this.held.add(event.key())) {
         return true;
      }

      if (Character.toUpperCase(event.keycode()) == this.letter) {
         this.targetHeld = true;
         this.pressedUntil = System.currentTimeMillis() + 100L;
         ClientPlayNetworking.send(new VineKeyPayload(this.session, this.letter, ++this.sequence));
      }

      return true;
   }

   public boolean keyReleased(KeyEvent event) {
      this.held.remove(event.key());
      if (Character.toUpperCase(event.keycode()) == this.letter) {
         this.targetHeld = false;
      }

      return true;
   }

   public void tick() {
      if (!this.minecraft.isWindowActive()) {
         this.held.clear();
         this.targetHeld = false;
      }
   }

   public boolean charTyped(CharacterEvent event) {
      return true;
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      return true;
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      return true;
   }

   public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
      return true;
   }

   public boolean mouseDragged(MouseButtonEvent event, double x, double y) {
      return true;
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
      g.fill(0, 0, this.width, this.height, 1711607304);
      g.blit(VINES, 0, 0, this.width, this.height, 0.0F, 1.0F, 0.0F, 1.0F);
      int cx = this.width / 2;
      int cy = this.height / 2;
      int panelW = Math.min(280, this.width - 12);
      int left = cx - panelW / 2;
      int top = cy - 84;
      g.fill(left - 2, top - 2, left + panelW + 2, cy + 87, -15390694);
      g.fill(left, top, left + panelW, cy + 85, -351266027);
      g.fill(left, top, left + panelW, top + 2, -9927871);
      g.centeredText(this.font, this.getTitle(), cx, cy - 70, -4860291);
      g.centeredText(this.font, Component.translatable("gui.hombrosafio.vine_trap.instruction"), cx, cy - 53, -2234675);
      boolean down = this.targetHeld || System.currentTimeMillis() < this.pressedUntil;
      int keyY = cy - 28 + (down ? 3 : 0);
      g.fill(cx - 25, cy - 24, cx + 25, cy + 24, -16315126);
      g.fill(cx - 25, keyY, cx + 25, keyY + 45, down ? -11376584 : -6902927);
      g.fill(cx - 23, keyY + 2, cx + 23, keyY + 40, down ? -13613017 : -2958412);
      g.fill(cx - 21, keyY + 3, cx + 21, keyY + 5, down ? -10455227 : -723748);
      g.pose().pushMatrix();
      g.pose().translate(cx, keyY + 10);
      g.pose().scale(3.0F, 3.0F);
      g.centeredText(this.font, String.valueOf((char)this.letter), 0, 0, down ? -2823767 : -14271707);
      g.pose().popMatrix();
      int barW = Math.min(228, panelW - 24);
      int bx = cx - barW / 2;
      int by = cy + 38;
      g.fill(bx - 2, by - 2, bx + barW + 2, by + 13, -10454210);
      g.fill(bx, by, bx + barW, by + 11, -16182772);
      int filled = Math.round((barW - 2) * this.progress / 24.0F);
      if (filled > 0) {
         g.fill(bx + 1, by + 1, bx + 1 + filled, by + 10, -9986753);
         g.fill(bx + 1, by + 1, bx + 1 + filled, by + 4, -4794251);
      }

      g.centeredText(this.font, this.progress + " / 24", cx, cy + 58, -3088983);
      g.centeredText(this.font, Component.translatable("gui.hombrosafio.vine_trap.hint"), cx, cy + 73, -7166078);
   }
}
