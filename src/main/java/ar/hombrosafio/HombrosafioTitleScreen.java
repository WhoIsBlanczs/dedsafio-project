package ar.hombrosafio;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import ar.hombrosafio.compat.cliente.KeyEvent;
import ar.hombrosafio.compat.cliente.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerData.Type;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;

public final class HombrosafioTitleScreen extends ar.hombrosafio.compat.cliente.Pantalla {
   private static final ResourceLocation BACKGROUND_TEX = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/gui/title_background.png");
   private static final ResourceLocation LOGO_TEX = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/gui/title_logo.png");
   private int logoX;
   private int logoY;
   private int logoW;
   private int logoH;

   public HombrosafioTitleScreen() {
      super(Component.literal("Micosafío 4"));
   }

   public boolean isPauseScreen() {
      return false;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   protected void init() {
      super.init();
      int centerX = this.width / 2;
      int playW = Math.min(200, Math.max(160, this.width - 24));
      int playH = 28;
      int secGap = 4;
      int secW = (playW - secGap) / 2;
      int actualClusterW = secW * 2 + secGap;
      playW = actualClusterW;
      int secH = 20;
      int ipBtnH = 17;
      int ipBtnW = playW;
      int gap1 = 6;
      int gap2 = 6;
      int controlClusterH = playH + gap1 + secH + gap2 + ipBtnH;
      int footerMargin = 22;
      int topMargin = 12;
      int usableH = this.height - footerMargin - topMargin;
      int paddingBetweenLogoAndButtons = 14;
      int maxLogoH = Math.max(32, usableH - controlClusterH - paddingBetweenLogoAndButtons);
      int targetLogoW = Math.min(400, (int)(this.width * 0.7F));
      int targetLogoH = targetLogoW / 2;
      this.logoH = Math.min(targetLogoH, maxLogoH);
      this.logoW = this.logoH * 2;
      if (this.logoW > targetLogoW) {
         this.logoW = targetLogoW;
         this.logoH = this.logoW / 2;
      }

      int totalContentH = this.logoH + paddingBetweenLogoAndButtons + controlClusterH;
      int startY = topMargin;
      if (usableH > totalContentH) {
         int extraSpace = usableH - totalContentH;
         startY = topMargin + (int)(extraSpace * 0.38F);
      }

      this.logoX = centerX - this.logoW / 2;
      this.logoY = startY;
      int o1X = this.logoX + (int)(this.logoW * 0.105F);
      int o1Y = this.logoY + (int)(this.logoH * 0.245F);
      int o1W = Math.max(14, (int)(this.logoW * 0.115F));
      int o1H = Math.max(14, (int)(this.logoH * 0.325F));
      this.addRenderableWidget(new HombrosafioTitleScreen.SecretOButton(o1X, o1Y, o1W, o1H, b -> this.openSingleplayer()));
      int o2X = this.logoX + (int)(this.logoW * 0.495F);
      int o2Y = this.logoY + (int)(this.logoH * 0.21F);
      int o2W = Math.max(14, (int)(this.logoW * 0.105F));
      int o2H = Math.max(14, (int)(this.logoH * 0.415F));
      this.addRenderableWidget(new HombrosafioTitleScreen.SecretOButton(o2X, o2Y, o2W, o2H, b -> this.openSingleplayer()));
      int o3X = this.logoX + (int)(this.logoW * 0.855F);
      int o3Y = this.logoY + (int)(this.logoH * 0.255F);
      int o3W = Math.max(14, (int)(this.logoW * 0.12F));
      int o3H = Math.max(14, (int)(this.logoH * 0.33F));
      this.addRenderableWidget(new HombrosafioTitleScreen.SecretOButton(o3X, o3Y, o3W, o3H, b -> this.openSingleplayer()));
      int playY = this.logoY + this.logoH + paddingBetweenLogoAndButtons;
      int playX = centerX - playW / 2;
      this.addRenderableWidget(new HombrosafioTitleScreen.GoldPlayButton(playX, playY, playW, playH, Component.literal("JUGAR"), b -> this.connectToServer()));
      int secY = playY + playH + gap1;
      int optX = playX;
      int quitX = playX + secW + secGap;
      this.addRenderableWidget(new HombrosafioTitleScreen.SecondaryButton(optX, secY, secW, secH, Component.literal("Opciones"), b -> {
         if (this.minecraft != null) {
            this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options));
         }
      }));
      this.addRenderableWidget(new HombrosafioTitleScreen.SecondaryButton(quitX, secY, secW, secH, Component.literal("Salir"), b -> {
         if (this.minecraft != null) {
            this.minecraft.stop();
         }
      }));
      String currentIp = HombrosafioClientConfig.getServerIp();
      Component ipText = Component.literal("§6Servidor: §f" + currentIp + "  §7[✎]");
      int ipBtnX = playX;
      int ipBtnY = secY + secH + gap2;
      HombrosafioTitleScreen.ServerBadgeButton ipButton = new HombrosafioTitleScreen.ServerBadgeButton(ipBtnX, ipBtnY, ipBtnW, ipBtnH, ipText, b -> {
         if (this.minecraft != null) {
            this.minecraft.setScreen(new EditServerIpScreen(this));
         }
      });
      ipButton.setTooltip(Tooltip.create(Component.literal("Clic para cambiar la IP del servidor")));
      this.addRenderableWidget(ipButton);
   }

   private void connectToServer() {
      if (this.minecraft != null) {
         String ip = HombrosafioClientConfig.getServerIp();
         ServerData serverData = new ServerData("Micosafío", ip, Type.OTHER);
         ServerAddress serverAddress = ServerAddress.parseString(ip);
         ConnectScreen.startConnecting(this, this.minecraft, serverAddress, serverData, false, null);
      }
   }

   public boolean keyPressed(KeyEvent event) {
      if (super.keyPressed(event)) {
         return true;
      } else if (event.isConfirmation()) {
         this.connectToServer();
         return true;
      } else {
         return false;
      }
   }

   private void openSingleplayer() {
      if (this.minecraft != null) {
         this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
         this.minecraft.setScreen(new SelectWorldScreen(this));
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (super.mouseClicked(event, doubleClick)) {
         return true;
      } else if (event.button() == 1 && this.isClickOnSecretO(event.x(), event.y())) {
         this.openSingleplayer();
         return true;
      } else {
         return false;
      }
   }

   private boolean isClickOnSecretO(double mouseX, double mouseY) {
      if (this.logoW > 0 && this.logoH > 0) {
         double relX = (mouseX - this.logoX) / this.logoW;
         double relY = (mouseY - this.logoY) / this.logoH;
         if (!(relY < 0.2) && !(relY > 0.65)) {
            boolean onFirstO = relX >= 0.1 && relX <= 0.225;
            boolean onMiddleO = relX >= 0.49 && relX <= 0.605;
            boolean onFinalO = relX >= 0.85 && relX <= 0.98;
            return onFirstO || onMiddleO || onFinalO;
         } else {
            return false;
         }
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
      g.fillGradient(0, 0, this.width, 45, 1711276032, 0);
      g.fillGradient(0, this.height - 50, this.width, this.height, 0, 1996488704);
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
      if (this.logoW > 0 && this.logoH > 0) {
         g.blit(LOGO_TEX, this.logoX, this.logoY, this.logoX + this.logoW, this.logoY + this.logoH, 0.0F, 1.0F, 0.0F, 1.0F);
      }

      super.extractRenderState(g, mouseX, mouseY, partial);
      g.text(this.font, "Micosafío 4 · v" + HombrosafioClientConfig.getModVersion(), 12, this.height - 14, -1713188944);
      String mcVer = "Minecraft 1.21.1 · Fabric";
      g.text(this.font, mcVer, this.width - this.font.width(mcVer) - 12, this.height - 14, 1728053247);
   }

   private static final class GoldPlayButton extends ar.hombrosafio.compat.cliente.Boton {
      public GoldPlayButton(int x, int y, int width, int height, Component message, OnPress onPress) {
         super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
      }

      protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
         int x = this.getX();
         int y = this.getY();
         int w = this.getWidth();
         int h = this.getHeight();
         boolean hovered = this.isHoveredOrFocused();
         if (hovered) {
            g.fill(x - 3, y - 2, x + w + 3, y + h + 2, 620733696);
            g.fill(x - 2, y - 1, x + w + 2, y + h + 1, 1224726272);
            g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 2013259392);
         } else {
            g.fill(x - 1, y + 2, x + w + 1, y + h + 3, 1426063360);
            g.fill(x, y + 3, x + w, y + h + 4, 855638016);
            g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 584354304);
         }

         int topBorder = hovered ? -1 : -2596;
         int sideBorder = hovered ? -10929 : -1727721;
         int botBorder = hovered ? -7389184 : -11262976;
         int cornerTop = hovered ? -3400 : -997530;
         int cornerBot = hovered ? -5615104 : -12444672;
         g.fill(x + 1, y, x + w - 1, y + 1, topBorder);
         g.fill(x, y + 1, x + 1, y + h - 1, sideBorder);
         g.fill(x + w - 1, y + 1, x + w, y + h - 1, sideBorder);
         g.fill(x + 1, y + h - 1, x + w - 1, y + h, botBorder);
         g.fill(x, y, x + 1, y + 1, cornerTop);
         g.fill(x + w - 1, y, x + w, y + 1, cornerTop);
         g.fill(x, y + h - 1, x + 1, y + h, cornerBot);
         g.fill(x + w - 1, y + h - 1, x + w, y + h, cornerBot);
         int innerTop = hovered ? -544 : -5985;
         int innerSide = hovered ? -8062 : -673746;
         int innerBot = hovered ? -5024512 : -8570880;
         g.fill(x + 2, y + 1, x + w - 2, y + 2, innerTop);
         g.fill(x + 1, y + 2, x + 2, y + h - 2, innerSide);
         g.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, innerSide);
         g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, innerBot);
         int bodyH = h - 4;

         for (int r = 0; r < bodyH; r++) {
            float t = (float)r / Math.max(1, bodyH - 1);
            int red;
            int green;
            int blue;
            if (hovered) {
               if (t < 0.15F) {
                  float p = t / 0.15F;
                  red = 255;
                  green = (int)(255.0F - p * 18.0F);
                  blue = (int)(240.0F - p * 145.0F);
               } else if (t < 0.35F) {
                  float p = (t - 0.15F) / 0.2F;
                  red = 255;
                  green = (int)(237.0F - p * 22.0F);
                  blue = (int)(95.0F - p * 50.0F);
               } else if (t < 0.42F) {
                  red = 255;
                  green = 232;
                  blue = 75;
               } else if (t < 0.75F) {
                  float p = (t - 0.42F) / 0.33F;
                  red = 255;
                  green = (int)(210.0F - p * 32.0F);
                  blue = (int)(30.0F - p * 30.0F);
               } else {
                  float p = (t - 0.75F) / 0.25F;
                  red = (int)(255.0F - p * 18.0F);
                  green = (int)(175.0F - p * 45.0F);
                  blue = 0;
               }
            } else if (t < 0.15F) {
               float p = t / 0.15F;
               red = 255;
               green = (int)(250.0F - p * 32.0F);
               blue = (int)(222.0F - p * 162.0F);
            } else if (t < 0.35F) {
               float p = (t - 0.15F) / 0.2F;
               red = 255;
               green = (int)(218.0F - p * 24.0F);
               blue = (int)(60.0F - p * 38.0F);
            } else if (t < 0.42F) {
               red = 255;
               green = 212;
               blue = 48;
            } else if (t < 0.75F) {
               float p = (t - 0.42F) / 0.33F;
               red = 255;
               green = (int)(195.0F - p * 38.0F);
               blue = (int)(16.0F - p * 16.0F);
            } else {
               float p = (t - 0.75F) / 0.25F;
               red = (int)(252.0F - p * 28.0F);
               green = (int)(155.0F - p * 45.0F);
               blue = 0;
            }

            int color = 0xFF000000 | red << 16 | green << 8 | blue;
            g.fill(x + 2, y + 2 + r, x + w - 2, y + 3 + r, color);
         }

         long cycle = System.currentTimeMillis() % 3200L;
         if (cycle < 950L) {
            float shineT = (float)cycle / 950.0F;
            int shineCenterX = x - 25 + (int)(shineT * (w + 50));

            for (int r = 0; r < bodyH; r++) {
               int py = y + 2 + r;
               int skew = (int)(r * 0.75F);
               int scx = shineCenterX - skew;
               int hx1 = Math.max(x + 2, scx - 4);
               int hx2 = Math.min(x + w - 2, scx + 5);
               if (hx1 < hx2) {
                  int haloAlpha = hovered ? 68 : 44;
                  g.fill(hx1, py, hx2, py + 1, haloAlpha << 24 | 16771208);
               }

               int cx1 = Math.max(x + 2, scx - 1);
               int cx2 = Math.min(x + w - 2, scx + 2);
               if (cx1 < cx2) {
                  int coreAlpha = hovered ? 136 : 94;
                  g.fill(cx1, py, cx2, py + 1, coreAlpha << 24 | 16777202);
               }
            }
         }

         Font font = Minecraft.getInstance().font;
         Component msg = this.getMessage();
         int textX = x + w / 2;
         int textY = y + (h - 8) / 2;
         g.centeredText(font, msg, textX + 1, textY + 1, -12969984);
         int textColor = hovered ? -1 : -1040;
         g.centeredText(font, msg, textX, textY, textColor);
      }
   }

   private static final class SecondaryButton extends ar.hombrosafio.compat.cliente.Boton {
      public SecondaryButton(int x, int y, int width, int height, Component message, OnPress onPress) {
         super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
      }

      protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
         int x = this.getX();
         int y = this.getY();
         int w = this.getWidth();
         int h = this.getHeight();
         boolean hovered = this.isHoveredOrFocused();
         g.fill(x - 1, y, x + w + 1, y + h + 1, 1711276032);
         int bg = hovered ? -803067331 : -1441589726;
         int borderTopLeft = hovered ? -9402189 : -13090215;
         int borderBotRight = hovered ? -12035462 : -14670282;
         g.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
         g.fill(x, y, x + w, y + 1, borderTopLeft);
         g.fill(x, y, x + 1, y + h, borderTopLeft);
         g.fill(x, y + h - 1, x + w, y + h, borderBotRight);
         g.fill(x + w - 1, y, x + w, y + h, borderBotRight);
         if (hovered) {
            g.fill(x + 2, y + 2, x + w - 2, y + 3, 687865855);
         }

         Font font = Minecraft.getInstance().font;
         int textColor = hovered ? -1 : -3287062;
         g.centeredText(font, this.getMessage(), x + w / 2, y + (h - 8) / 2, textColor);
      }
   }

   private static final class SecretOButton extends ar.hombrosafio.compat.cliente.Boton {
      public SecretOButton(int x, int y, int width, int height, OnPress onPress) {
         super(x, y, width, height, Component.empty(), onPress, DEFAULT_NARRATION);
      }

      protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
         if (this.isHoveredOrFocused()) {
            g.fill(this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + this.getHeight(), 956290816);
         }
      }
   }

   private static final class ServerBadgeButton extends ar.hombrosafio.compat.cliente.Boton {
      public ServerBadgeButton(int x, int y, int width, int height, Component message, OnPress onPress) {
         super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
      }

      protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
         int x = this.getX();
         int y = this.getY();
         int w = this.getWidth();
         int h = this.getHeight();
         boolean hovered = this.isHoveredOrFocused();
         int bg = hovered ? -585490642 : -1727197161;
         int border = hovered ? -2838729 : 1431660151;
         g.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);
         g.fill(x, y, x + w, y + 1, border);
         g.fill(x, y + h - 1, x + w, y + h, border);
         g.fill(x, y, x + 1, y + h, border);
         g.fill(x + w - 1, y, x + w, y + h, border);
         Font font = Minecraft.getInstance().font;
         g.centeredText(font, this.getMessage(), x + w / 2, y + (h - 8) / 2, -1);
      }
   }
}
