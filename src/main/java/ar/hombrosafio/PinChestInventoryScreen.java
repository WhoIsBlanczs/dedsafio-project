package ar.hombrosafio;

import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import ar.hombrosafio.compat.cliente.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class PinChestInventoryScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<PinChestMenu> {
   private final PinChestMenu chest;
   private Button unprotect;
   private boolean confirming;

   public PinChestInventoryScreen(PinChestMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title, 176, 114 + menu.getRowCount() * 18);
      this.chest = menu;
      this.inventoryLabelY = this.imageHeight - 94;
   }

   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
      super.extractBackground(g, mouseX, mouseY, partial);
      ResourceLocation texture = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
      g.blit(RenderPipelines.GUI_TEXTURED, texture, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, this.chest.getRowCount() * 18 + 17, 256, 256);
      g.blit(RenderPipelines.GUI_TEXTURED, texture, this.leftPos, this.topPos + this.chest.getRowCount() * 18 + 17, 0.0F, 126.0F, this.imageWidth, 96, 256, 256);
   }

   protected void init() {
      super.init();
      this.confirming = false;
      this.unprotect = (Button)this.addRenderableWidget(Button.builder(Component.literal("Quitar PIN"), button -> {
         if (this.chest.canUnprotect()) {
            if (!this.confirming) {
               this.confirming = true;
               button.setMessage(Component.literal("¿Quitar?"));
               button.setTooltip(Tooltip.create(Component.literal("Se quitará el PIN; los objetos quedarán en el cofre.")));
            } else {
               button.active = false;
               this.minecraft.gameMode.handleInventoryButtonClick(this.chest.containerId, 0);
            }
         }
      }).bounds(this.leftPos + this.imageWidth + 4, this.topPos + 5, 66, 20).build());
      this.unprotect.setTooltip(Tooltip.create(Component.literal("Solo el dueño puede quitar la protección del cofre.")));
      this.unprotect.visible = this.chest.canUnprotect();
   }

   protected void containerTick() {
      super.containerTick();
      this.unprotect.visible = this.chest.canUnprotect();
   }
}
