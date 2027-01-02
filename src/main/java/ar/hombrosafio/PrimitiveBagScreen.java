package ar.hombrosafio;

import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import ar.hombrosafio.compat.cliente.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class PrimitiveBagScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<PrimitiveBagMenu> {
   private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");

   public PrimitiveBagScreen(PrimitiveBagMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title, 176, 114 + menu.rows() * 18);
      this.inventoryLabelY = 20 + menu.rows() * 18;
   }

   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
      super.extractBackground(g, mouseX, mouseY, partial);
      int upper = 17 + ((PrimitiveBagMenu)this.menu).rows() * 18;
      g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, this.leftPos, this.topPos, 0.0F, 0.0F, 176, upper, 256, 256);
      g.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, this.leftPos, this.topPos + upper, 0.0F, 126.0F, 176, 96, 256, 256);
   }
}
