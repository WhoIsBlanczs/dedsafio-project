package ar.hombrosafio;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.compat.P;
import ar.hombrosafio.ViewSnapshot.Fallen;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.Disconnect;
import ar.hombrosafio.compat.cliente.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import ar.hombrosafio.compat.cliente.KeyEvent;
import ar.hombrosafio.compat.cliente.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class ClientUi {
   public static volatile ViewSnapshot view = ViewSnapshot.empty();
   public static volatile BonfireViewPayload bonfire = BonfireViewPayload.empty();
   public static volatile SafeBalancePayload safeBalance = new SafeBalancePayload(0L, 0L, 0L);

   private ClientUi() {
   }

   public static void register() {
      MenuScreens.register(SafeManager.SAFE_MENU_TYPE, ClientUi.SafeScreen::new);
      MenuScreens.register(SafeManager.PERSONAL_MENU_TYPE, ClientUi.SafeScreen::new);
      ClientPlayNetworking.registerGlobalReceiver(SafeViewPayload.TYPE, (payload, context) -> context.client().execute(() -> {
         if (context.player().containerMenu instanceof SafeMenu menu) {
            menu.receive(payload);
         }
      }));
      ClientPlayNetworking.registerGlobalReceiver(ViewSnapshot.TYPE, (payload, context) -> context.client().execute(() -> view = payload));
      ClientPlayNetworking.registerGlobalReceiver(BonfireViewPayload.TYPE, (payload, context) -> context.client().execute(() -> {
         bonfire = payload;
         if (context.client().screen instanceof BonfireScreen screen) {
            screen.reply(payload);
         }
      }));
      ClientPlayNetworking.registerGlobalReceiver(SafeBalancePayload.TYPE, (payload, context) -> context.client().execute(() -> safeBalance = payload));
      ClientPlayNetworking.registerGlobalReceiver(
         OpenSafePayload.TYPE,
         (payload, context) -> context.client().execute(() -> safeBalance = new SafeBalancePayload(payload.red(), payload.green(), payload.blue()))
      );
      ClientPlayNetworking.registerGlobalReceiver(OpenScreenPayload.TYPE, (payload, context) -> context.client().execute(() -> {
         if (payload.shop()) {
            openShop(context.player().getUUID());
         } else {
            open(context.player().getUUID());
         }
      }));
      ClientPlayConnectionEvents.DISCONNECT.register((Disconnect)(handler, client) -> {
         view = ViewSnapshot.empty();
         bonfire = BonfireViewPayload.empty();
         safeBalance = new SafeBalancePayload(0L, 0L, 0L);
      });
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("hombrosafio", "ritual"), (g, t) -> drawHud(g));
      HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("hombrosafio", "safe_hud"), (g, t) -> drawSafeHud(g));
      UseBlockCallback.EVENT
         .register(
            (UseBlockCallback)(player, level, hand, hit) -> {
               if (!level.isClientSide()) {
                  return InteractionResult.PASS;
               } else {
                  ViewSnapshot v = view;
                  BlockPos pos = hit.getBlockPos();
                  if (SpawnProtection.isSpawnStorage(level.getBlockState(pos))) {
                     return InteractionResult.PASS;
                  } else if (v.ready()
                     && v.revision() >= 3
                     && level.dimension().equals(Level.OVERWORLD)
                     && Math.abs(pos.getY() - v.y()) < 5
                     && Math.abs(pos.getX() - v.x()) <= 4
                     && pos.getZ() >= v.z() - 18
                     && pos.getZ() <= v.z() - 13) {
                     openShop(player.getUUID());
                     return InteractionResult.SUCCESS;
                  } else if (v.ready()
                     && level.dimension().equals(Level.OVERWORLD)
                     && Math.abs(pos.getY() - v.y()) < 12
                     && Math.hypot(pos.getX() - v.x(), pos.getZ() - v.z()) <= 7.0) {
                     ClientPlayNetworking.send(new SanctuaryActionPayload("open_fire", ""));
                     return InteractionResult.SUCCESS;
                  } else {
                     return InteractionResult.PASS;
                  }
               }
            }
         );
   }

   public static void open(UUID player) {
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> {
         if (mc.player != null && mc.player.getUUID().equals(player)) {
            mc.setScreen(new BonfireScreen());
         }
      });
   }

   public static void openShop(UUID player) {
      Minecraft mc = Minecraft.getInstance();
      mc.execute(() -> {
         if (mc.player != null && mc.player.getUUID().equals(player)) {
            mc.setScreen(new ClientUi.ShopScreen());
         }
      });
   }

   private static void send(String command) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         mc.player.connection.sendCommand(command);
      }

      mc.setScreen(null);
   }

   static String reviveCommand(Fallen player) {
      return "micosafio revivir " + player.name() + " tenedor";
   }

   private static void drawHud(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      ViewSnapshot v = view;
      if (mc.player != null && mc.level != null) {
         int w = g.guiWidth();
         int h = g.guiHeight();
         if (v.buildPercent() >= 0) {
            panel(g, w / 2 - 130, 12, 260, 36);
            g.centeredText(mc.font, "SANTUARIO · " + v.phase(), w / 2, 18, -1192040);
            g.fill(w / 2 - 116, 36, w / 2 + 116, 40, -13356741);
            g.fill(w / 2 - 116, 36, w / 2 - 116 + (int)(232 * v.buildPercent() / 100.0), 40, -2385333);
         }

         boolean atRitual = mc.level.dimension().equals(Level.OVERWORLD)
            && Math.hypot(mc.player.getX() - v.x(), mc.player.getZ() - v.z()) < 40.0
            && Math.abs(mc.player.getY() - v.y()) < 24.0;
         if (v.flashTicks() > 0 && atRitual) {
            int alpha = Math.min(62, v.flashTicks() * 4);
            g.fill(0, 0, w, h, alpha << 24 | 10088418);
         }
      }
   }

   private static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
      g.fill(x - 1, y - 1, x + w + 1, y + h + 1, -5078713);
      g.fill(x, y, x + w, y + h, -384166624);
   }

   private static void drawSafeHud(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.level != null) {
         SafeBalancePayload b = safeBalance;
         if (b.red() > 0L || b.green() > 0L || b.blue() > 0L) {
            record HudEntry(long count, ChipTier tier) {
            }

            ArrayList<HudEntry> list = new ArrayList();
            if (b.red() > 0L) {
               list.add(new HudEntry(b.red(), ChipTier.RED));
            }

            if (b.green() > 0L) {
               list.add(new HudEntry(b.green(), ChipTier.GREEN));
            }

            if (b.blue() > 0L) {
               list.add(new HudEntry(b.blue(), ChipTier.BLUE));
            }

            if (!list.isEmpty()) {
               int totalW = 8;

               for (int i = 0; i < list.size(); i++) {
                  HudEntry e = (HudEntry)list.get(i);
                  totalW += mc.font.width(String.valueOf(e.count)) + 2 + 16;
                  if (i > 0) {
                     totalW += 6;
                  }
               }

               int totalH = 20;
               int x = g.guiWidth() - totalW - 6;
               int y = 6;
               g.fill(x - 1, y - 1, x + totalW + 1, y + totalH + 1, -2013265920);
               g.fill(x, y, x + totalW, y + totalH, -1072426216);
               int curX = x + 5;

               for (int i = 0; i < list.size(); i++) {
                  HudEntry e = (HudEntry)list.get(i);
                  if (i > 0) {
                     curX += 6;
                  }

                  String text = String.valueOf(e.count);
                  g.text(mc.font, text, curX, y + 6, -1);
                  curX += mc.font.width(text) + 2;
                  g.item(new ItemStack(Casino.chip(e.tier)), curX, y + 2);
                  curX += 16;
               }
            }
         }
      }
   }

   private static int countChips(ChipTier tier) {
      Minecraft mc = Minecraft.getInstance();
      int n = 0;
      if (mc.player == null) {
         return 0;
      }

      for (ItemStack s : P.getNonEquipmentItems(mc.player.getInventory())) {
         if (Casino.tierOf(s) == tier) {
            n += s.getCount();
         }
      }

      return n;
   }

   public static final class SafeScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<SafeMenu> {
      private static final ResourceLocation CHIP_RED_TEX = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/item/chip_red.png");
      private static final ResourceLocation CHIP_GREEN_TEX = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/item/chip_green.png");
      private static final ResourceLocation CHIP_BLUE_TEX = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/item/chip_blue.png");
      private final List<Button> safeActions = new ArrayList();
      private EditBox redBox;
      private EditBox greenBox;
      private EditBox blueBox;

      public SafeScreen(SafeMenu menu, Inventory playerInventory, Component title) {
         super(menu, playerInventory, title, 270, menu.isTeamSafe() ? 226 : 202);
         this.titleLabelY = -1000;
         this.inventoryLabelY = -1000;
      }

      public boolean isPauseScreen() {
         return false;
      }

      protected void init() {
         super.init();
         this.safeActions.clear();
         this.redBox = new EditBox(this.font, this.leftPos + 12, this.topPos + 80, 46, 16, Component.literal("0"));
         this.redBox.setMaxLength(6);
         this.redBox.setHint(Component.literal("0"));
         this.redBox.setTextColor(-34936);
         this.redBox.setResponder(val -> {
            String filtered = val.replaceAll("[^0-9]", "");
            if (!filtered.equals(val)) {
               this.redBox.setValue(filtered);
            }
         });
         this.addRenderableWidget(this.redBox);
         this.greenBox = new EditBox(this.font, this.leftPos + 64, this.topPos + 80, 46, 16, Component.literal("0"));
         this.greenBox.setMaxLength(6);
         this.greenBox.setHint(Component.literal("0"));
         this.greenBox.setTextColor(-11145592);
         this.greenBox.setResponder(val -> {
            String filtered = val.replaceAll("[^0-9]", "");
            if (!filtered.equals(val)) {
               this.greenBox.setValue(filtered);
            }
         });
         this.addRenderableWidget(this.greenBox);
         this.blueBox = new EditBox(this.font, this.leftPos + 116, this.topPos + 80, 46, 16, Component.literal("0"));
         this.blueBox.setMaxLength(6);
         this.blueBox.setHint(Component.literal("0"));
         this.blueBox.setTextColor(-10044417);
         this.blueBox.setResponder(val -> {
            String filtered = val.replaceAll("[^0-9]", "");
            if (!filtered.equals(val)) {
               this.blueBox.setValue(filtered);
            }
         });
         this.addRenderableWidget(this.blueBox);
         this.addAction(28, "Depositar", "deposit");
         this.addAction(52, "Retirar", "withdraw");
         this.addAction(76, "Depositar todo", "deposit_all");
         this.updatePermissions();
      }

      private void addAction(int y, String label, String action) {
         ClientUi.SafeScreen.SafeButton button = new ClientUi.SafeScreen.SafeButton(
            this.leftPos + 170, this.topPos + y, 88, 20, Component.literal(label), b -> this.doAction(action)
         );
         this.safeActions.add(button);
         this.addRenderableWidget(button);
      }

      private void updatePermissions() {
         boolean writable = ((SafeMenu)this.menu).canEdit();

         for (Button button : this.safeActions) {
            button.active = writable;
         }

         this.redBox.setEditable(writable);
         this.greenBox.setEditable(writable);
         this.blueBox.setEditable(writable);
      }

      private int parseAmount(EditBox box) {
         String val = box.getValue().trim();
         if (val.isEmpty()) {
            return 0;
         }

         try {
            long l = Long.parseLong(val);
            return (int)Math.min(l, 2147483647L);
         } catch (NumberFormatException e) {
            return 0;
         }
      }

      private void doAction(String action) {
         if (((SafeMenu)this.menu).canEdit()) {
            if ("deposit_all".equals(action)) {
               ClientPlayNetworking.send(new SafeActionPayload(((SafeMenu)this.menu).containerId, "deposit_all", 0, 0, 0));
               this.redBox.setValue("");
               this.greenBox.setValue("");
               this.blueBox.setValue("");
               this.redBox.setFocused(false);
               this.greenBox.setFocused(false);
               this.blueBox.setFocused(false);
               this.setFocused(null);
            } else {
               int r = this.parseAmount(this.redBox);
               int g = this.parseAmount(this.greenBox);
               int b = this.parseAmount(this.blueBox);
               if (r > 0 || g > 0 || b > 0) {
                  ClientPlayNetworking.send(new SafeActionPayload(((SafeMenu)this.menu).containerId, action, r, g, b));
                  this.redBox.setValue("");
                  this.greenBox.setValue("");
                  this.blueBox.setValue("");
                  this.redBox.setFocused(false);
                  this.greenBox.setFocused(false);
                  this.blueBox.setFocused(false);
                  this.setFocused(null);
               }
            }
         }
      }

      public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
         boolean handled = super.mouseClicked(event, doubleClick);
         if (!this.redBox.isMouseOver(event.x(), event.y())
            && !this.greenBox.isMouseOver(event.x(), event.y())
            && !this.blueBox.isMouseOver(event.x(), event.y())) {
            this.redBox.setFocused(false);
            this.greenBox.setFocused(false);
            this.blueBox.setFocused(false);
            if (this.getFocused() == this.redBox || this.getFocused() == this.greenBox || this.getFocused() == this.blueBox) {
               this.setFocused(null);
            }
         }

         return handled;
      }

      public boolean keyPressed(KeyEvent event) {
         if (event.key() != 69 && !event.isEscape() && (this.minecraft == null || !C.matches(this.minecraft.options.keyInventory, event))) {
            if (event.isConfirmation()) {
               this.redBox.setFocused(false);
               this.greenBox.setFocused(false);
               this.blueBox.setFocused(false);
               this.setFocused(null);
               return true;
            } else if (this.redBox.isFocused() && C.keyPressed(this.redBox, event)) {
               return true;
            } else if (this.greenBox.isFocused() && C.keyPressed(this.greenBox, event)) {
               return true;
            } else {
               return this.blueBox.isFocused() && C.keyPressed(this.blueBox, event) ? true : super.keyPressed(event);
            }
         } else {
            this.onClose();
            return true;
         }
      }

      public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
         this.updatePermissions();
         g.text(this.font, this.title, this.leftPos + 4, this.topPos - 12, -1907998);
         g.fill(this.leftPos - 2, this.topPos - 2, this.leftPos + this.imageWidth + 2, this.topPos + this.imageHeight + 2, -1728053248);
         g.fill(this.leftPos - 1, this.topPos - 1, this.leftPos + this.imageWidth + 1, this.topPos + this.imageHeight + 1, -15921388);
         g.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, -166455777);
         g.fill(this.leftPos, this.topPos, this.leftPos + this.imageWidth, this.topPos + 2, -12037531);
         g.fill(this.leftPos, this.topPos, this.leftPos + 2, this.topPos + this.imageHeight, -12037531);
         g.fill(this.leftPos, this.topPos + this.imageHeight - 2, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, -15394784);
         g.fill(this.leftPos + this.imageWidth - 2, this.topPos, this.leftPos + this.imageWidth, this.topPos + this.imageHeight, -15394784);
         SafeViewPayload b = ((SafeMenu)this.menu).view();
         int balY = this.topPos + 8;
         int balX = this.leftPos + 12;
         g.text(this.font, "balance: ", balX, balY + 4, -1907998);
         balX += this.font.width("balance: ");
         String redStr = String.valueOf(b.red());
         g.text(this.font, redStr, balX, balY + 4, -39305);
         balX += this.font.width(redStr) + 3;
         g.blit(CHIP_RED_TEX, balX, balY, balX + 16, balY + 16, 0.0F, 1.0F, 0.0F, 1.0F);
         balX += 20;
         String greenStr = String.valueOf(b.green());
         g.text(this.font, greenStr, balX, balY + 4, -12259721);
         balX += this.font.width(greenStr) + 3;
         g.blit(CHIP_GREEN_TEX, balX, balY, balX + 16, balY + 16, 0.0F, 1.0F, 0.0F, 1.0F);
         balX += 20;
         String blueStr = String.valueOf(b.blue());
         g.text(this.font, blueStr, balX, balY + 4, -11161345);
         balX += this.font.width(blueStr) + 3;
         g.blit(CHIP_BLUE_TEX, balX, balY, balX + 16, balY + 16, 0.0F, 1.0F, 0.0F, 1.0F);
         int cardY = this.topPos + 28;
         int cardW = 46;
         int cardH = 48;
         int c0x = this.leftPos + 12;
         g.fill(c0x, cardY, c0x + 3, cardY + cardH, -53931);
         g.fill(c0x + 3, cardY, c0x + cardW, cardY + cardH, -15065818);
         g.fill(c0x + 3, cardY, c0x + cardW, cardY + 1, 872415231);
         g.fill(c0x + 3, cardY + cardH - 1, c0x + cardW, cardY + cardH, -15789801);
         g.fill(c0x + cardW - 1, cardY, c0x + cardW, cardY + cardH, -15789801);
         g.blit(CHIP_RED_TEX, c0x + 8, cardY + 8, c0x + 40, cardY + 40, 0.0F, 1.0F, 0.0F, 1.0F);
         int c1x = this.leftPos + 64;
         g.fill(c1x, cardY, c1x + 3, cardY + cardH, -13837986);
         g.fill(c1x + 3, cardY, c1x + cardW, cardY + cardH, -15065818);
         g.fill(c1x + 3, cardY, c1x + cardW, cardY + 1, 872415231);
         g.fill(c1x + 3, cardY + cardH - 1, c1x + cardW, cardY + cardH, -15789801);
         g.fill(c1x + cardW - 1, cardY, c1x + cardW, cardY + cardH, -15789801);
         g.blit(CHIP_GREEN_TEX, c1x + 8, cardY + 8, c1x + 40, cardY + 40, 0.0F, 1.0F, 0.0F, 1.0F);
         int c2x = this.leftPos + 116;
         g.fill(c2x, cardY, c2x + 3, cardY + cardH, -13722881);
         g.fill(c2x + 3, cardY, c2x + cardW, cardY + cardH, -15065818);
         g.fill(c2x + 3, cardY, c2x + cardW, cardY + 1, 872415231);
         g.fill(c2x + 3, cardY + cardH - 1, c2x + cardW, cardY + cardH, -15789801);
         g.fill(c2x + cardW - 1, cardY, c2x + cardW, cardY + cardH, -15789801);
         g.blit(CHIP_BLUE_TEX, c2x + 8, cardY + 8, c2x + 40, cardY + 40, 0.0F, 1.0F, 0.0F, 1.0F);
         int safeStartX = this.leftPos + 54;
         int safeY = this.topPos + 114;
         if (((SafeMenu)this.menu).isTeamSafe()) {
            g.text(
               this.font,
               ((SafeMenu)this.menu).canEdit() ? "Safe del equipo (9 espacios)" : "Solo lectura · rango Miembro",
               this.leftPos + 54,
               this.topPos + 103,
               -8024674
            );
         }

         for (int i = 0; i < ((SafeMenu)this.menu).safeSlotCount(); i++) {
            int sx = safeStartX + i * 18;
            g.fill(sx - 1, safeY - 1, sx + 17, safeY + 17, -12894128);
            g.fill(sx, safeY, sx + 16, safeY + 16, -15724266);
         }

         int invStartX = this.leftPos + 54;
         int invY = this.topPos + ((SafeMenu)this.menu).inventoryY();

         for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
               int sx = invStartX + c * 18;
               int sy = invY + r * 18;
               g.fill(sx - 1, sy - 1, sx + 17, sy + 17, -13683646);
               g.fill(sx, sy, sx + 16, sy + 16, -15592679);
            }
         }

         int hotbarY = this.topPos + ((SafeMenu)this.menu).inventoryY() + 58;

         for (int c = 0; c < 9; c++) {
            int sx = invStartX + c * 18;
            g.fill(sx - 1, hotbarY - 1, sx + 17, hotbarY + 17, -13683646);
            g.fill(sx, hotbarY, sx + 16, hotbarY + 16, -15592679);
         }

         super.extractRenderState(g, mouseX, mouseY, partial);
      }

      private static final class SafeButton extends ar.hombrosafio.compat.cliente.Boton {
         public SafeButton(int x, int y, int width, int height, Component message, OnPress onPress) {
            super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
         }

         protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
            int x = this.getX();
            int y = this.getY();
            int w = this.getWidth();
            int h = this.getHeight();
            boolean hovered = this.isHoveredOrFocused();
            int bg = !this.active ? -15526369 : (hovered ? -14076856 : -14933198);
            int borderLight = !this.active ? -14341062 : (hovered ? -10060641 : -12694426);
            int borderDark = !this.active ? -15921388 : (hovered ? -15196374 : -15657440);
            g.fill(x - 1, y - 1, x + w + 1, y + h + 1, -1442840576);
            g.fill(x, y, x + w, y + h, bg);
            g.fill(x, y, x + w, y + 1, borderLight);
            g.fill(x, y, x + 1, y + h, borderLight);
            g.fill(x, y + h - 1, x + w, y + h, borderDark);
            g.fill(x + w - 1, y, x + w, y + h, borderDark);
            int textColor = !this.active ? -10524550 : (hovered ? -1 : -2958357);
            Font font = Minecraft.getInstance().font;
            g.centeredText(font, this.getMessage(), x + w / 2, y + (h - 8) / 2, textColor);
         }
      }
   }

   private static final class ShopScreen extends ar.hombrosafio.compat.cliente.Pantalla {
      ShopScreen() {
         super(Component.literal("Tienda de Micosafío"));
      }

      public boolean isPauseScreen() {
         return false;
      }

      protected void init() {
         int y = this.height / 2 - 78;

         for (ShopOffer offer : ShopOffer.values()) {
            this.addRenderableWidget(Button.builder(Component.literal(offer.label() + " · " + offer.price() + " esmeraldas"), b -> {
               ClientPlayNetworking.send(new SanctuaryActionPayload("buy", offer.id));
               this.onClose();
            }).bounds(this.width / 2 - 136, y + 44 + offer.ordinal() * 24, 272, 20).build());
         }

         this.addRenderableWidget(Button.builder(Component.literal("Cerrar"), b -> this.onClose()).bounds(this.width / 2 - 136, y + 145, 272, 20).build());
      }

      public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
         int y = this.height / 2 - 88;
         ClientUi.panel(g, this.width / 2 - 146, y, 292, 188);
         g.centeredText(this.font, "TIENDA DE MICOSAFÍO", this.width / 2, y + 12, -9053);
         g.centeredText(this.font, "Moneda: esmeraldas del inventario", this.width / 2, y + 29, -7542313);
         super.extractRenderState(g, mouseX, mouseY, partial);
      }
   }
}
