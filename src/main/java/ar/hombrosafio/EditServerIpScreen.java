package ar.hombrosafio;

import ar.hombrosafio.compat.cliente.C;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.Screen;
import ar.hombrosafio.compat.cliente.KeyEvent;
import ar.hombrosafio.compat.cliente.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class EditServerIpScreen extends ar.hombrosafio.compat.cliente.Pantalla {
   private static final ResourceLocation BACKGROUND_TEX = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/gui/title_background.png");
   private final Screen parent;
   private EditBox ipBox;

   public EditServerIpScreen(Screen parent) {
      super(Component.literal("Configurar Servidor"));
      this.parent = parent;
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void init() {
      super.init();
      int panelW = 280;
      int panelH = 145;
      int panelX = (this.width - panelW) / 2;
      int panelY = (this.height - panelH) / 2;
      this.ipBox = new EditBox(this.font, panelX + 20, panelY + 52, panelW - 40, 20, Component.literal("IP del Servidor"));
      this.ipBox.setMaxLength(128);
      this.ipBox.setValue(HombrosafioClientConfig.getServerIp());
      this.ipBox.setTextColor(-1);
      this.ipBox.setFocused(true);
      this.addRenderableWidget(this.ipBox);
      this.addRenderableWidget(
         new EditServerIpScreen.ModalButton(panelX + 20, panelY + 82, 115, 22, Component.literal("Guardar"), true, b -> this.saveAndClose())
      );
      this.addRenderableWidget(
         new EditServerIpScreen.ModalButton(
            panelX + 145, panelY + 82, 115, 22, Component.literal("Por Defecto"), false, b -> this.ipBox.setValue("158.23.58.93")
         )
      );
      this.addRenderableWidget(
         new EditServerIpScreen.ModalButton(panelX + 20, panelY + 110, panelW - 40, 20, Component.literal("Cancelar"), false, b -> this.onClose())
      );
   }

   private void saveAndClose() {
      String val = this.ipBox.getValue().trim();
      if (!val.isEmpty()) {
         HombrosafioClientConfig.setServerIp(val);
      }

      this.onClose();
   }

   public void onClose() {
      if (this.minecraft != null) {
         this.minecraft.setScreen(this.parent);
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      boolean handled = super.mouseClicked(event, doubleClick);
      if (this.ipBox != null && !this.ipBox.isMouseOver(event.x(), event.y())) {
         this.ipBox.setFocused(false);
         if (this.getFocused() == this.ipBox) {
            this.setFocused(null);
         }
      }

      return handled;
   }

   public boolean keyPressed(KeyEvent event) {
      if (event.isEscape()) {
         this.onClose();
         return true;
      }

      if (this.ipBox != null && this.ipBox.isFocused()) {
         if (event.isConfirmation()) {
            this.saveAndClose();
            return true;
         }

         if (C.keyPressed(this.ipBox, event)) {
            return true;
         }
      }

      if (super.keyPressed(event)) {
         return true;
      } else if (event.isConfirmation()) {
         this.saveAndClose();
         return true;
      } else {
         return false;
      }
   }

   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
      float texAspect = 1.7777778F;
      float screenAspect = (float)this.width / Math.max(1, this.height);
      float u0 = 0.0F;
      float u1 = 1.0F;
      float v0 = 0.0F;
      float v1 = 1.0F;
      if (screenAspect > texAspect) {
         float vSpan = texAspect / screenAspect;
         v0 = (1.0F - vSpan) * 0.5F;
         v1 = v0 + vSpan;
      } else {
         float uSpan = screenAspect / texAspect;
         u0 = (1.0F - uSpan) * 0.5F;
         u1 = u0 + uSpan;
      }

      g.blit(BACKGROUND_TEX, 0, 0, this.width, this.height, u0, u1, v0, v1);
      g.fill(0, 0, this.width, this.height, -1442840576);
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
      int panelW = 280;
      int panelH = 145;
      int panelX = (this.width - panelW) / 2;
      int panelY = (this.height - panelH) / 2;
      g.fill(panelX - 2, panelY - 2, panelX + panelW + 2, panelY + panelH + 2, -1442840576);
      g.fill(panelX, panelY, panelX + panelW, panelY + panelH, -200010206);
      g.fill(panelX, panelY, panelX + panelW, panelY + 1, -2838729);
      g.fill(panelX, panelY, panelX + 1, panelY + panelH, -2838729);
      g.fill(panelX, panelY + panelH - 1, panelX + panelW, panelY + panelH, -11255789);
      g.fill(panelX + panelW - 1, panelY, panelX + panelW, panelY + panelH, -11255789);
      g.centeredText(this.font, "DIRECCIÓN DEL SERVIDOR", panelX + panelW / 2, panelY + 14, -10496);
      g.centeredText(this.font, "IP y puerto para conectarse a Micosafío", panelX + panelW / 2, panelY + 32, -5983287);
      super.extractRenderState(g, mouseX, mouseY, partial);
   }

   private static final class ModalButton extends ar.hombrosafio.compat.cliente.Boton {
      private final boolean primary;

      public ModalButton(int x, int y, int width, int height, Component message, boolean primary, OnPress onPress) {
         super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
         this.primary = primary;
      }

      protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
         int x = this.getX();
         int y = this.getY();
         int w = this.getWidth();
         int h = this.getHeight();
         boolean hovered = this.isHoveredOrFocused();
         g.fill(x - 1, y, x + w + 1, y + h + 1, 1426063360);
         if (this.primary) {
            int borderCol = hovered ? -6027 : -2843864;
            g.fill(x + 1, y, x + w - 1, y + 1, borderCol);
            g.fill(x + 1, y + h - 1, x + w - 1, y + h, hovered ? -3899370 : -8761846);
            g.fill(x, y + 1, x + 1, y + h - 1, borderCol);
            g.fill(x + w - 1, y + 1, x + w, y + h - 1, hovered ? -2518754 : -7579633);
            int topR = hovered ? 255 : 220;
            int topG = hovered ? 200 : 145;
            int topB = hovered ? 60 : 25;
            int botR = hovered ? 180 : 120;
            int botG = hovered ? 100 : 60;
            int botB = hovered ? 15 : 6;

            for (int r = 1; r < h - 1; r++) {
               float t = (float)(r - 1) / (h - 3);
               int red = (int)(topR + t * (botR - topR));
               int green = (int)(topG + t * (botG - topG));
               int blue = (int)(topB + t * (botB - topB));
               int color = 0xFF000000 | red << 16 | green << 8 | blue;
               g.fill(x + 1, y + r, x + w - 1, y + r + 1, color);
            }

            g.fill(x + 2, y + 2, x + w - 2, y + 4, (hovered ? 85 : 51) << 24 | 16777215);
            Font font = Minecraft.getInstance().font;
            g.centeredText(font, this.getMessage(), x + w / 2 + 1, y + (h - 9) / 2 + 1, -1725229824);
            g.centeredText(font, this.getMessage(), x + w / 2, y + (h - 9) / 2, hovered ? -1 : -3403);
         } else {
            int bg = hovered ? -803067331 : -1441589726;
            int borderTopLeft = hovered ? -9402189 : -13090215;
            int borderBotRight = hovered ? -12035462 : -14670282;
            g.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
            g.fill(x + 1, y, x + w - 1, y + 1, borderTopLeft);
            g.fill(x, y + 1, x + 1, y + h - 1, borderTopLeft);
            g.fill(x + 1, y + h - 1, x + w - 1, y + h, borderBotRight);
            g.fill(x + w - 1, y + 1, x + w, y + h - 1, borderBotRight);
            Font font = Minecraft.getInstance().font;
            g.centeredText(font, this.getMessage(), x + w / 2, y + (h - 9) / 2, hovered ? -1 : -3287062);
         }
      }
   }
}
