package ar.hombrosafio;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import ar.hombrosafio.compat.cliente.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class CompressorScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<CompressorMenu> {
   private Button unprotect;
   private ResourceLocation icon;
   private ResourceLocation gray;
   private int iconWidth = 16;
   private int iconHeight = 16;

   public CompressorScreen(CompressorMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title, 176, 234);
      this.inventoryLabelX = 8;
      this.inventoryLabelY = 140;
      this.titleLabelX = 8;
      this.titleLabelY = 10;
   }

   protected void init() {
      super.init();
      this.unprotect = (Button)this.addRenderableWidget(
         Button.builder(
               Component.literal("Quitar protección"), b -> this.minecraft.gameMode.handleInventoryButtonClick(((CompressorMenu)this.menu).containerId, 0)
            )
            .bounds(this.leftPos + 68, this.topPos + 6, 100, 18)
            .build()
      );
      this.unprotect.visible = ((CompressorMenu)this.menu).owner();
   }

   protected void containerTick() {
      super.containerTick();
      this.unprotect.visible = ((CompressorMenu)this.menu).owner();
      this.unprotect.active = ((CompressorMenu)this.menu).owner();
   }

   private static void slot(GuiGraphicsExtractor g, int x, int y) {
      g.fill(x - 1, y - 1, x + 17, y + 17, -13158601);
      g.fill(x, y, x + 16, y + 16, -7631989);
      g.fill(x, y + 16, x + 17, y + 17, -1);
      g.fill(x + 16, y, x + 17, y + 17, -1);
   }

   private void center(GuiGraphicsExtractor g, String text, int x, int y) {
      g.text(this.font, text, x - this.font.width(text) / 2, y, -12566464, false);
   }

   private void prepareIcon() {
      ItemStack stack = ((CompressorMenu)this.menu).preview();
      if (!stack.isEmpty()) {
         ResourceLocation item = BuiltInRegistries.ITEM.getKey(stack.getItem());
         ResourceLocation next = ResourceLocation.fromNamespaceAndPath(item.getNamespace(), "textures/item/" + item.getPath() + ".png");
         if (!next.equals(this.icon)) {
            if (this.gray != null) {
               this.minecraft.getTextureManager().release(this.gray);
               this.gray = null;
            }

            this.icon = next;

            try {
               InputStream stream = this.minecraft.getResourceManager().getResourceOrThrow(this.icon).open();

               try {
                  NativeImage image = NativeImage.read(stream);
                  this.iconWidth = image.getWidth();
                  this.iconHeight = image.getHeight();

                  for (int y = 0; y < this.iconHeight; y++) {
                     for (int x = 0; x < this.iconWidth; x++) {
                        int color = ar.hombrosafio.compat.cliente.C.getPixel(image, x, y);
                        int luma = ((color >> 16 & 0xFF) * 54 + (color >> 8 & 0xFF) * 183 + (color & 0xFF) * 19) / 256;
                        ar.hombrosafio.compat.cliente.C.setPixel(image, x, y, color & 0xFF000000 | luma << 16 | luma << 8 | luma);
                     }
                  }

                  this.gray = Compressor.id("dynamic/compressor_preview_" + System.identityHashCode(this));
                  this.minecraft.getTextureManager().register(this.gray, new DynamicTexture(image));
               } catch (Throwable var11) {
                  if (stream != null) {
                     try {
                        stream.close();
                     } catch (Throwable var10) {
                        var11.addSuppressed(var10);
                     }
                  }

                  throw var11;
               }

               if (stream != null) {
                  stream.close();
               }
            } catch (IOException var12) {
            }
         }
      }
   }

   public void removed() {
      if (this.gray != null) {
         this.minecraft.getTextureManager().release(this.gray);
         this.gray = null;
      }

      super.removed();
   }

   boolean showsProductPreview() {
      return ((CompressorMenu)this.menu).processed() > 0
         && !((CompressorMenu)this.menu).preview().isEmpty()
         && ((CompressorMenu)this.menu).getSlot(2).getItem().isEmpty();
   }

   private static void downArrow(GuiGraphicsExtractor g, int x, int y, float progress) {
      g.fill(x + 5, y, x + 11, y + 12, -13158601);
      g.fill(x, y + 10, x + 16, y + 13, -13158601);
      g.fill(x + 2, y + 13, x + 14, y + 15, -13158601);
      g.fill(x + 4, y + 15, x + 12, y + 17, -13158601);
      g.fill(x + 6, y + 17, x + 10, y + 19, -13158601);
      arrowInterior(g, x, y, -7631989);
      int filled = (int)(18.0F * Math.clamp(progress, 0.0F, 1.0F));
      if (filled > 0) {
         g.enableScissor(x, y, x + 16, y + filled);
         arrowInterior(g, x, y, -1118482);
         g.disableScissor();
      }
   }

   private static void arrowInterior(GuiGraphicsExtractor g, int x, int y, int color) {
      g.fill(x + 6, y + 1, x + 10, y + 12, color);
      g.fill(x + 2, y + 11, x + 14, y + 12, color);
      g.fill(x + 4, y + 12, x + 12, y + 14, color);
      g.fill(x + 6, y + 14, x + 10, y + 17, color);
   }

   private static void panel(GuiGraphicsExtractor g, int x, int y, int width, int height) {
      g.fill(x, y, x + width, y + height, -16250872);
      g.fill(x + 1, y + 1, x + width - 1, y + height - 1, -11184811);
      g.fill(x + 2, y + 2, x + width - 2, y + height - 2, -3750202);
      g.fill(x + 2, y + 2, x + width - 2, y + 4, -1);
      g.fill(x + 2, y + 2, x + 4, y + height - 2, -1);
      g.fill(x + 4, y + height - 4, x + width - 2, y + height - 2, -11184811);
      g.fill(x + width - 4, y + 4, x + width - 2, y + height - 2, -11184811);
   }

   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractBackground(g, mx, my, partial);
      int x = this.leftPos;
      int y = this.topPos;
      panel(g, x, y, 176, 234);

      for (int i = 0; i < ((CompressorMenu)this.menu).slots.size(); i++) {
         if (i != 3) {
            Slot s = (Slot)((CompressorMenu)this.menu).slots.get(i);
            slot(g, x + s.x, y + s.y);
         }
      }

      this.center(g, "Entrada", x + 136, y + 26);
      this.center(g, "Ámbar", x + 52, y + 54);
      this.center(g, "Salida", x + 136, y + 93);
      int stock = ((CompressorMenu)this.menu).getSlot(1).getItem().getCount();
      double fraction = ((CompressorMenu)this.menu).batch() && ((CompressorMenu)this.menu).amberCost() > 0
         ? Math.max(
            0.0,
            ((CompressorMenu)this.menu).amberUsed()
               - (double)((CompressorMenu)this.menu).progress() * ((CompressorMenu)this.menu).amberCost() / ((CompressorMenu)this.menu).duration()
         )
         : 0.0;
      int height = (int)Math.ceil(76.0 * Math.min(64.0, stock + fraction) / 64.0);
      g.fill(x + 84, y + 37, x + 100, y + 117, -13158601);
      g.fill(x + 86, y + 39, x + 98, y + 115, -14408668);
      g.fill(x + 85, y + 116, x + 100, y + 117, -1);
      g.fill(x + 99, y + 38, x + 100, y + 117, -1);
      if (height > 0) {
         g.fill(x + 86, y + 115 - height, x + 98, y + 115, -3248108);
         g.fill(x + 87, y + 115 - height, x + 96, y + 115, -18386);

         for (int a = 114; a > 115 - height; a -= 4) {
            g.fill(x + 86, y + a, x + 98, y + a + 1, -5743083);
         }
      }

      downArrow(g, x + 128, y + 68, ((CompressorMenu)this.menu).unitProgress(partial));
      if (this.showsProductPreview()) {
         this.prepareIcon();
         int ix = x + 128;
         int iy = y + 106;
         int size = 16;
         double progress = ((CompressorMenu)this.menu).required() > 0
            ? (double)((CompressorMenu)this.menu).processed() / ((CompressorMenu)this.menu).required()
            : 0.0;
         if (this.gray != null) {
            g.blit(RenderPipelines.GUI_TEXTURED, this.gray, ix, iy, 0.0F, 0.0F, size, size, this.iconWidth, this.iconHeight, this.iconWidth, this.iconHeight);
            int filled = (int)Math.round(size * progress);
            if (filled > 0) {
               g.enableScissor(ix, iy + size - filled, ix + size, iy + size);
               g.blit(RenderPipelines.GUI_TEXTURED, this.icon, ix, iy, 0.0F, 0.0F, size, size, this.iconWidth, this.iconHeight, this.iconWidth, this.iconHeight);
               g.disableScissor();
            }
         } else {
            g.fakeItem(((CompressorMenu)this.menu).preview(), ix, iy);
         }
      }

      boolean ready = !((CompressorMenu)this.menu).batch() && !((CompressorMenu)this.menu).getSlot(2).getItem().isEmpty();

      String status = switch (((CompressorMenu)this.menu).status()) {
         case 1 -> "Comprimiendo · " + ((CompressorMenu)this.menu).processed() + " / " + ((CompressorMenu)this.menu).required();
         case 2 -> "Reponé material en la entrada";
         case 3 -> "Sin ámbar · proceso pausado";
         case 4 -> "Retirá los objetos de la salida";
         default -> ready ? "Producto listo" : "Colocá material y ámbar";
      };
      this.center(g, status, x + 88, y + 128);
      if (!((CompressorMenu)this.menu).owner()) {
         g.text(this.font, ((CompressorMenu)this.menu).locked() ? "Protegido con PIN" : "", x + 82, y + 11, -12566464, false);
      }
   }
}
