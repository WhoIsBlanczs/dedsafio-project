package ar.hombrosafio.gleba;

import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class FluidHallucinationScreen extends ar.hombrosafio.compat.cliente.Pantalla {
   private LinearLayout layout;
   private boolean capturedHud;
   private boolean previouslyHidden;

   public FluidHallucinationScreen() {
      super(Component.translatable("screen.hombrosafio.fluid.title"));
   }

   protected void init() {
      if (!this.capturedHud) {
         this.previouslyHidden = this.minecraft.options.hideGui;
         this.capturedHud = true;
      }

      if (!net.minecraft.client.Minecraft.getInstance().options.hideGui) {
         this.minecraft.options.hideGui = !net.minecraft.client.Minecraft.getInstance().options.hideGui;
      }

      this.layout = LinearLayout.vertical();
      this.layout.defaultCellSetting().alignHorizontallyCenter().padding(10);
      this.layout.addChild(new StringWidget(this.title, this.font));
      this.layout
         .addChild(
            new MultiLineTextWidget(Component.translatable("screen.hombrosafio.fluid.message"), this.font).setMaxWidth(this.width - 50).setCentered(true)
         );
      this.layout.defaultCellSetting().padding(2);
      this.layout.addChild(Button.builder(Component.translatable("screen.hombrosafio.fluid.close"), b -> this.onClose()).width(200).build());
      this.layout.arrangeElements();
      this.layout.visitWidgets(x$0 -> this.addRenderableWidget(x$0));
      this.repositionElements();
   }

   protected void repositionElements() {
      if (this.layout != null) {
         FrameLayout.centerInRectangle(this.layout, this.getRectangle());
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void removed() {
      if (this.capturedHud && this.minecraft.options.hideGui != this.previouslyHidden) {
         this.minecraft.options.hideGui = !net.minecraft.client.Minecraft.getInstance().options.hideGui;
      }

      super.removed();
   }

   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      this.extractPanorama(g, partial);
      this.extractBlurredBackground(g);
      renderMenuBackgroundTexture(g.g, MENU_BACKGROUND, 0, 0, 0.0F, 0.0F, this.width, this.height);
   }
}
