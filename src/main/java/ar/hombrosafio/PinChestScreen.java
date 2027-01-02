package ar.hombrosafio;

import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.screens.Screen;
import ar.hombrosafio.compat.cliente.CharacterEvent;
import ar.hombrosafio.compat.cliente.KeyEvent;
import net.minecraft.network.chat.Component;

public final class PinChestScreen extends ar.hombrosafio.compat.cliente.Pantalla {
   private final UUID session;
   private final boolean setup;
   private final boolean compressor;
   private String digits = "";
   private String confirmation = "";
   private String message = "";
   private boolean waiting;
   private boolean legacyMode;
   private final boolean legacyAvailable;
   private int keyDigit = -1;
   private int x;
   private int y;
   private Button accept;

   private static String message(String text) {
      return text.startsWith("__compressor__") ? text.substring(14) : text;
   }

   public PinChestScreen(PinChestPayload payload) {
      super(Component.literal(payload.setup() ? "Crear PIN" : "Introducir PIN"));
      this.session = payload.session();
      this.setup = payload.setup();
      this.compressor = payload.message().startsWith("__compressor__");
      this.message = message(payload.message());
      this.legacyAvailable = payload.legacy();
   }

   public static void receive(PinChestPayload payload) {
      Minecraft client = Minecraft.getInstance();
      if (payload.message().equals("__complete__")) {
         if (client.screen instanceof PinChestScreen screen && screen.session.equals(payload.session())) {
            client.setScreen(null);
         }
      } else {
         if (client.screen instanceof PinChestScreen screen && screen.session.equals(payload.session())) {
            screen.waiting = false;
            screen.digits = "";
            screen.confirmation = "";
            screen.message = message(payload.message());
            screen.updateButton();
         } else {
            client.setScreen(new PinChestScreen(payload));
         }
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void init() {
      this.x = (this.width - 186) / 2;
      this.y = (this.height - 228) / 2;

      for (int i = 1; i <= 9; i++) {
         int digit = i;
         this.addRenderableWidget(
            new PinChestScreen.Key(this.x + 29 + (i - 1) % 3 * 44, this.y + 72 + (i - 1) / 3 * 26, 40, 22, String.valueOf(i), false, b -> this.append(digit))
         );
      }

      this.addRenderableWidget(new PinChestScreen.Key(this.x + 29, this.y + 150, 40, 22, "BOR", false, b -> {
         if (!this.waiting) {
            this.digits = "";
            this.message = "";
         }
      }));
      this.addRenderableWidget(new PinChestScreen.Key(this.x + 73, this.y + 150, 40, 22, "0", false, b -> this.append(0)));
      this.addRenderableWidget(new PinChestScreen.Key(this.x + 117, this.y + 150, 40, 22, "←", false, b -> {
         if (!this.waiting && !this.digits.isEmpty()) {
            this.digits = this.digits.substring(0, this.digits.length() - 1);
         }
      }));
      this.accept = (Button)this.addRenderableWidget(new PinChestScreen.Key(this.x + 29, this.y + 190, 128, 23, "", true, b -> this.submit()));
      if (this.legacyAvailable) {
         this.addRenderableWidget(new PinChestScreen.Key(this.x + 108, this.y + 175, 49, 12, "Anterior", false, b -> {
            if (!this.waiting) {
               this.legacyMode = !this.legacyMode;
               this.digits = "";
               this.message = this.legacyMode ? "Ingresá el PIN antiguo y confirmá." : "";
               this.updateButton();
            }
         }));
      }

      this.updateButton();
   }

   private void updateButton() {
      if (this.accept != null) {
         this.accept.active = !this.waiting && this.legacyMode;
         this.accept.setMessage(Component.literal(this.legacyMode ? "Abrir con PIN anterior" : (this.waiting ? "Comprobando…" : "Envío automático")));
      }
   }

   private void append(int digit) {
      if (!this.waiting && this.digits.length() < (this.legacyMode ? 8 : 4)) {
         this.digits = this.digits + digit;
         this.message = "";
         if (!this.legacyMode && this.digits.length() == 4) {
            this.submit();
         }
      }
   }

   private void submit() {
      if (!this.waiting) {
         if (this.digits.length() >= 4 && (this.legacyMode || this.digits.length() == 4)) {
            if (this.setup && this.confirmation.isEmpty()) {
               this.confirmation = this.digits;
               this.digits = "";
               this.message = "";
               this.updateButton();
            } else if (this.setup && !this.confirmation.equals(this.digits)) {
               this.confirmation = "";
               this.digits = "";
               this.message = "No coinciden. Creá el PIN otra vez.";
               this.updateButton();
            } else {
               ClientPlayNetworking.send(new PinChestSubmitPayload(this.session, this.digits, false));
               this.digits = "";
               this.confirmation = "";
               this.waiting = true;
               this.message = "Comprobando…";
               this.updateButton();
            }
         } else {
            this.message = "Usá exactamente 4 dígitos.";
         }
      }
   }

   public boolean charTyped(CharacterEvent event) {
      if (event.codepoint() >= 48 && event.codepoint() <= 57) {
         int digit = event.codepoint() - 48;
         if (this.keyDigit == digit) {
            this.keyDigit = -1;
            return true;
         } else {
            this.keyDigit = -1;
            this.append(digit);
            return true;
         }
      } else {
         return super.charTyped(event);
      }
   }

   public boolean keyPressed(KeyEvent event) {
      if (event.isEscape()) {
         this.onClose();
         return true;
      }

      int key = event.key();
      int digit = key >= 30 && key <= 38 ? key - 29 : (key == 39 ? 0 : (key >= 89 && key <= 97 ? key - 88 : (key == 98 ? 0 : -1)));
      if (digit >= 0) {
         this.keyDigit = digit;
         this.append(digit);
         return true;
      }

      this.keyDigit = -1;
      if (event.isConfirmation()) {
         this.submit();
         return true;
      }

      if (event.key() == 42) {
         if (!this.waiting && !this.digits.isEmpty()) {
            this.digits = this.digits.substring(0, this.digits.length() - 1);
         }

         return true;
      } else {
         return super.keyPressed(event);
      }
   }

   public void removed() {
      ClientPlayNetworking.send(new PinChestSubmitPayload(this.session, "", true));
      this.digits = "";
      this.confirmation = "";
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
      g.fill(0, 0, this.width, this.height, -1727723248);
      g.fill(this.x - 2, this.y - 2, this.x + 188, this.y + 230, -16381682);
      g.fill(this.x, this.y, this.x + 186, this.y + 228, -5076400);
      g.fill(this.x + 1, this.y + 1, this.x + 185, this.y + 227, -14933458);
      g.fill(this.x + 7, this.y + 5, this.x + 179, this.y + 39, -15262424);
      g.centeredText(
         this.font,
         this.setup ? (this.confirmation.isEmpty() ? "CREAR PIN" : "CONFIRMAR PIN") : (this.compressor ? "COMPRESOR PROTEGIDO" : "COFRE PROTEGIDO"),
         this.x + 93,
         this.y + 12,
         -1059934
      );
      g.centeredText(
         this.font,
         this.setup
            ? (
               this.confirmation.isEmpty()
                  ? (this.compressor ? "Protegé el compresor con un PIN" : "Protegé este cofre con un PIN")
                  : "Ingresá el mismo PIN otra vez"
            )
            : "Ingresá el PIN para abrirlo",
         this.x + 93,
         this.y + 27,
         -6445128
      );
      g.fill(this.x + 29, this.y + 44, this.x + 157, this.y + 66, -6521523);
      g.fill(this.x + 30, this.y + 45, this.x + 156, this.y + 65, -15657183);
      g.centeredText(this.font, this.digits.isEmpty() ? "— — — —" : "•".repeat(this.digits.length()), this.x + 93, this.y + 52, -661560);
      g.centeredText(
         this.font,
         this.legacyMode ? "PIN anterior" : (this.legacyAvailable ? "4 dígitos" : "Exactamente 4 dígitos"),
         this.legacyAvailable ? this.x + 62 : this.x + 93,
         this.y + 177,
         -7892059
      );
      super.extractRenderState(g, mouseX, mouseY, partial);
      if (!this.message.isEmpty()) {
         g.centeredText(this.font, this.message, this.x + 93, this.y + 218, this.waiting ? -2636647 : -27757);
      }
   }

   private static final class Key extends ar.hombrosafio.compat.cliente.Boton {
      private final boolean gold;

      Key(int x, int y, int width, int height, String text, boolean gold, OnPress press) {
         super(x, y, width, height, Component.literal(text), press, DEFAULT_NARRATION);
         this.gold = gold;
      }

      protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
         int x = this.getX();
         int y = this.getY();
         int w = this.getWidth();
         int h = this.getHeight();
         boolean hover = this.isHoveredOrFocused();
         g.fill(x, y + 2, x + w, y + h + 2, -16183785);
         g.fill(x, y, x + w, y + h, this.gold ? (hover ? -4616619 : -6982842) : (hover ? -12760479 : -13616306));
         g.fill(x, y, x + w, y + 1, this.gold ? -1982068 : -10391158);
         g.fill(x, y + h - 1, x + w, y + h, this.gold ? -10664147 : -15261907);
         g.centeredText(Minecraft.getInstance().font, this.getMessage(), x + w / 2, y + (h - 8) / 2, this.active ? -594724 : -7304315);
      }
   }
}
