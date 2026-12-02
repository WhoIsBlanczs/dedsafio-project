package net.ruleta.cajero.client;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.ruleta.cajero.CajeroRed;
import net.ruleta.cajero.CajeroServidor;

@Environment(EnvType.CLIENT)
public class PantallaCajero extends Screen {
   private static final Identifier MARCO = CajeroCliente.tex("marco");
   private static final Identifier BOTON = CajeroCliente.tex("boton");
   private static final Identifier FICHAS = CajeroCliente.tex("fichas");
   private static final Identifier FLECHA_ARRIBA = CajeroCliente.tex("flecha_arriba");
   private static final Identifier FLECHA_ABAJO = CajeroCliente.tex("flecha_abajo");
   private static final int W = 176;
   private static final int H = 176;
   private static final int BTN_W = 61;
   private static final int BTN_H = 16;
   private static final int FLECHA_W = 12;
   private static final int FLECHA_H = 10;
   private static final int[] COLX = new int[]{51, 87, 124};
   private static final int FLECHA_ARRIBA_Y = 56;
   private static final int FILA_Y = 70;
   private static final int FLECHA_ABAJO_Y = 87;
   private static final int ORO = -19456;
   private final BlockPos pos;
   private PantallaCajero.Modo modo = PantallaCajero.Modo.MENU;
   private final int[] cant = new int[3];
   private String mensaje = "";
   private boolean mensajeOk;
   private long mensajeHasta;
   private long bloqueadoHasta;
   private int mantenerCol = -1;
   private int mantenerDir;
   private int mantenerTicks;
   private double gs = 1.0;
   private int k = 1;
   private int px0;
   private int py0;
   private static final int BTN_MENU_Y = 132;
   private static final int BTN_OK_X = 57;
   private static final int BTN_OK_Y = 140;

   public PantallaCajero(BlockPos pos) {
      super(Component.literal("Cajero"));
      this.pos = pos;
   }

   public boolean isPauseScreen() {
      return false;
   }

   private void medir() {
      Window ventana = Minecraft.getInstance().getWindow();
      this.gs = ventana.getGuiScale();
      int kAlto = (int)Math.floor(0.8 * ventana.getHeight() / 176.0);
      int kAncho = (int)Math.floor(0.9 * ventana.getWidth() / 176.0);
      this.k = Math.max(1, Math.min(kAlto, kAncho));
      this.px0 = (ventana.getWidth() - 176 * this.k) / 2;
      this.py0 = (ventana.getHeight() - 176 * this.k) / 2;
   }

   private double localX(double mx) {
      return (mx * this.gs - this.px0) / this.k;
   }

   private double localY(double my) {
      return (my * this.gs - this.py0) / this.k;
   }

   private static boolean dentro(double x, double y, int rx, int ry, int rw, int rh) {
      return x >= rx && x < rx + rw && y >= ry && y < ry + rh;
   }

   private int btnIngresarX() {
      return 22;
   }

   private int btnSacarX() {
      return 92;
   }

   private int contarEnInventario(int i) {
      Player jugador = Minecraft.getInstance().player;
      if (jugador == null) {
         return 0;
      }

      return CajeroServidor.contarGrupo(jugador, i);
   }

   private int max(int i) {
      if (this.modo == PantallaCajero.Modo.SACAR) {
         long usado = 0L;

         for (int j = 0; j < 3; j++) {
            if (j != i) {
               usado += this.cant[j] * CajeroCliente.VALOR[j];
            }
         }

         long libre = CajeroCliente.saldo - usado;
         return libre <= 0L ? 0 : (int)Math.min(99L, libre / CajeroCliente.VALOR[i]);
      } else {
         return Math.min(99, this.contarEnInventario(i));
      }
   }

   private boolean cambiar(int col, int delta) {
      int antes = this.cant[col];
      this.cant[col] = Math.max(0, Math.min(this.max(col), antes + delta));
      return this.cant[col] != antes;
   }

   private void sonido(SoundEvent s, float tono) {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, tono));
   }

   private void click() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
   }

   private void ir(PantallaCajero.Modo nuevo) {
      this.modo = nuevo;
      Arrays.fill(this.cant, 0);
      this.mensaje = "";
      this.mantenerCol = -1;
   }

   private void confirmar() {
      if (System.currentTimeMillis() >= this.bloqueadoHasta) {
         if (this.cant[0] + this.cant[1] + this.cant[2] <= 0) {
            this.poner(false, "Elige una cantidad");
            this.sonido(SoundEvents.VILLAGER_NO, 1.0F);
         } else {
            this.bloqueadoHasta = System.currentTimeMillis() + 400L;
            ClientPlayNetworking.send(
               new CajeroRed.AccionPayload(this.pos, this.modo == PantallaCajero.Modo.INGRESAR, this.cant[0], this.cant[1], this.cant[2])
            );
         }
      }
   }

   private void poner(boolean ok, String texto) {
      this.mensaje = texto;
      this.mensajeOk = ok;
      this.mensajeHasta = System.currentTimeMillis() + 2500L;
   }

   public void recibirRespuesta(boolean ok, String clave) {
      String t = switch (clave) {
         case "retirado" -> "Retiro completado";
         case "ingresado" -> "Ingreso completado";
         case "saldo" -> "Saldo insuficiente";
         case "fichas" -> "No tienes esas deditas";
         case "vacio" -> "Elige una cantidad";
         case "lejos" -> "El cajero está muy lejos";
         case "lleno" -> "El saldo ya no puede crecer más";
         default -> clave;
      };
      this.poner(ok, t);
      if (Boolean.getBoolean("ruleta.capturas")) {
         System.out.println("CAJERO_RESPUESTA " + ok + " " + clave);
      }

      if (ok) {
         Arrays.fill(this.cant, 0);
         this.sonido(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F);
      } else {
         this.sonido(SoundEvents.VILLAGER_NO, 1.0F);
      }
   }

   public void renderBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float parcial) {
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
      g.fillGradient(0, 0, this.width, this.height, -1072689136, -804253680);
      this.medir();
      double lx = this.localX(mx);
      double ly = this.localY(my);
      g.pose().pushMatrix();
      g.pose().translate((float)((float)(this.px0 / this.gs)), (float)((float)(this.py0 / this.gs)));
      float esc = (float)(this.k / this.gs);
      g.pose().scale((float)(esc), (float)(esc));
      g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, MARCO, (int)(0), (int)(0), (float)(0.0F), (float)(0.0F), 176, 176, 176, 176);

      String titulo = switch (this.modo) {
         case MENU -> "Cajero";
         case SACAR -> "Sacar Dinero";
         case INGRESAR -> "Ingresar Dinero";
      };
      this.texto(g, titulo, 88.0F, 7.0F, -1, 54.0F, 0.9F);
      if (this.modo == PantallaCajero.Modo.MENU) {
         g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, FICHAS, 46, 36, 0.0F, 0.0F, 84, 64, 42, 32, 42, 32);
         this.boton(g, this.btnIngresarX(), 132, "Ingresar Dinero", lx, ly);
         this.boton(g, this.btnSacarX(), 132, "Sacar Dinero", lx, ly);
      } else {
         this.dibujarSaldo(g);

         for (int i = 0; i < 3; i++) {
            this.columna(g, i, lx, ly);
         }

         g.fill(43, 108, 133, 130, -2013265920);
         if (!this.mensaje.isEmpty() && System.currentTimeMillis() < this.mensajeHasta) {
            this.texto(g, this.mensaje, 88.0F, 119.0F, this.mensajeOk ? -11141291 : -43691, 84.0F, 0.8F);
         }

         this.boton(g, 57, 140, this.modo == PantallaCajero.Modo.SACAR ? "Sacar" : "Ingresar", lx, ly);
      }

      g.pose().popMatrix();
      if (Boolean.getBoolean("ruleta.capturas") && this.modo != this.modoAvisado) {
         this.modoAvisado = this.modo;
         System.out.println("CAJERO_BOTONES " + this.modo + " menu=" + this.px(52) + "," + this.py(140) + " arriba=" + this.px(COLX[1]) + "," + this.py(61)
            + " arriba2=" + this.px(COLX[2]) + "," + this.py(61) + " ok=" + this.px(87) + "," + this.py(148));
      }
   }

   private PantallaCajero.Modo modoAvisado;

   private int px(int x) {
      return this.px0 + x * this.k;
   }

   private int py(int y) {
      return this.py0 + y * this.k;
   }

   private void texto(GuiGraphicsExtractor g, String s, float cx, float cy, int color, float maxW, float escMax) {
      float w = this.font.width(s);
      float sc = Math.min(escMax, maxW / Math.max(1.0F, w));
      g.pose().pushMatrix();
      g.pose().translate((float)(cx - w * sc / 2.0F), (float)(cy - 4.0F * sc));
      g.pose().scale((float)(sc), (float)(sc));
      g.text(this.font, s, 0, 0, color, true);
      g.pose().popMatrix();
   }

   private void boton(GuiGraphicsExtractor g, int x, int y, String texto, double lx, double ly) {
      boolean hover = dentro(lx, ly, x, y, 61, 16);
      g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, BOTON, (int)(x), (int)(y), (float)(0.0F), (float)(hover ? 16.0F : 0.0F), 61, 16, 61, 32);
      this.texto(g, texto, x + 30.5F, y + 8.0F + 0.5F, hover ? -96 : -1, 50.0F, 0.8F);
   }

   private void dibujarSaldo(GuiGraphicsExtractor g) {
      long[] p = CajeroCliente.partes(CajeroCliente.saldo);
      boolean[] ver = new boolean[]{p[0] > 0L, p[1] > 0L, p[2] > 0L};
      if (!ver[0] && !ver[1] && !ver[2]) {
         ver[2] = true;
      }

      float sc = 0.85F;
      String etiqueta = "Saldo:";
      float total = this.font.width(etiqueta) * sc + 4.0F;

      for (int i = 0; i < 3; i++) {
         if (ver[i]) {
            total += this.font.width(Long.toString(p[i])) * sc + 2.0F + 12.0F + 4.0F;
         }
      }

      total -= 4.0F;
      float x = 88.0F - total / 2.0F;
      float cy = 44.0F;
      this.textoIzq(g, etiqueta, x, cy, -19456, sc);
      x += this.font.width(etiqueta) * sc + 4.0F;

      for (int i = 0; i < 3; i++) {
         if (ver[i]) {
            String t = Long.toString(p[i]);
            this.textoIzq(g, t, x, cy, -1, sc);
            x += this.font.width(t) * sc + 2.0F;
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, CajeroCliente.icono(i), (int)(Math.round(x)), (int)(Math.round(cy - 6.5F)), (float)(0.0F), (float)(0.0F), 12, 13, 12, 13);
            x += 16.0F;
         }
      }
   }

   private void textoIzq(GuiGraphicsExtractor g, String s, float x, float cy, int color, float sc) {
      g.pose().pushMatrix();
      g.pose().translate((float)(x), (float)(cy - 4.0F * sc));
      g.pose().scale((float)(sc), (float)(sc));
      g.text(this.font, s, 0, 0, color, true);
      g.pose().popMatrix();
   }

   private void columna(GuiGraphicsExtractor g, int i, double lx, double ly) {
      int cx = COLX[i];
      boolean puedeSubir = this.cant[i] < this.max(i);
      boolean puedeBajar = this.cant[i] > 0;
      this.flecha(g, FLECHA_ARRIBA, cx - 6, 56, puedeSubir, lx, ly);
      this.flecha(g, FLECHA_ABAJO, cx - 6, 87, puedeBajar, lx, ly);
      g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, CajeroCliente.icono(i), (int)(cx - 12 - 1), (int)(70), (float)(0.0F), (float)(0.0F), 12, 13, 12, 13);
      this.textoIzq(g, Integer.toString(this.cant[i]), cx + 3.0F, 77.0F, -1, 1.0F);
   }

   private void flecha(GuiGraphicsExtractor g, Identifier tex, int x, int y, boolean activa, double lx, double ly) {
      boolean hover = activa && dentro(lx, ly, x, y, 12, 10);
      float a = !activa ? 0.3F : (hover ? 1.0F : 0.85F);
      g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, tex, (int)(x), (int)(y - (hover ? 1 : 0)), (float)(0.0F), (float)(0.0F), 12, 10, 12, 10);
   }

   private int[] flechaBajo(double lx, double ly) {
      for (int i = 0; i < 3; i++) {
         int x = COLX[i] - 6;
         if (dentro(lx, ly, x, 56, 12, 10)) {
            return new int[]{i, 1};
         }

         if (dentro(lx, ly, x, 87, 12, 10)) {
            return new int[]{i, -1};
         }
      }

      return null;
   }

   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent evento$, boolean doble$) {
      double mx = evento$.x();
      double my = evento$.y();
      int boton = evento$.button();
      if (boton != com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
         return super.mouseClicked(evento$, doble$);
      }

      this.medir();
      double lx = this.localX(mx);
      double ly = this.localY(my);
      if (Boolean.getBoolean("ruleta.capturas")) {
         System.out.println("CAJERO_CLICK " + this.modo + " " + (int)lx + "," + (int)ly);
      }

      if (this.modo == PantallaCajero.Modo.MENU) {
         if (dentro(lx, ly, this.btnIngresarX(), 132, 61, 16)) {
            this.click();
            this.ir(PantallaCajero.Modo.INGRESAR);
            return true;
         } else if (dentro(lx, ly, this.btnSacarX(), 132, 61, 16)) {
            this.click();
            this.ir(PantallaCajero.Modo.SACAR);
            return true;
         } else {
            return super.mouseClicked(evento$, doble$);
         }
      } else {
         int[] f = this.flechaBajo(lx, ly);
         if (f != null) {
            if (this.cambiar(f[0], f[1] * (net.minecraft.client.Minecraft.getInstance().hasShiftDown() ? 10 : 1))) {
               this.click();
            }

            this.mantenerCol = f[0];
            this.mantenerDir = f[1];
            this.mantenerTicks = 0;
            return true;
         } else if (dentro(lx, ly, 57, 140, 61, 16)) {
            this.click();
            this.confirmar();
            return true;
         } else {
            return super.mouseClicked(evento$, doble$);
         }
      }
   }

   public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent evento$) {
      this.mantenerCol = -1;
      return super.mouseReleased(evento$);
   }

   public boolean mouseScrolled(double mx, double my, double deltaX, double delta) {
      if (this.modo != PantallaCajero.Modo.MENU) {
         this.medir();
         double lx = this.localX(mx);
         double ly = this.localY(my);

         for (int i = 0; i < 3; i++) {
            if (dentro(lx, ly, COLX[i] - 17, 56, 34, 41)) {
               int paso = net.minecraft.client.Minecraft.getInstance().hasShiftDown() ? 10 : 1;
               this.cambiar(i, delta > 0.0 ? paso : -paso);
               return true;
            }
         }
      }

      return super.mouseScrolled(mx, my, deltaX, delta);
   }

   public void tick() {
      for (int i = 0; i < 3; i++) {
         if (this.cant[i] > this.max(i)) {
            this.cant[i] = this.max(i);
         }
      }

      if (this.mantenerCol >= 0) {
         this.mantenerTicks++;
         if (this.mantenerTicks > 8 && this.mantenerTicks % 2 == 0) {
            this.cambiar(this.mantenerCol, this.mantenerDir * (net.minecraft.client.Minecraft.getInstance().hasShiftDown() ? 10 : 1));
         }
      }
   }

   public boolean keyPressed(net.minecraft.client.input.KeyEvent evento$) {
      int tecla = evento$.key();
      int escaneo = 0;
      int mods = evento$.modifiers();
      if (tecla == 256 && this.modo != PantallaCajero.Modo.MENU) {
         this.ir(PantallaCajero.Modo.MENU);
         return true;
      } else {
         return super.keyPressed(evento$);
      }
   }

   private enum Modo {
      MENU,
      SACAR,
      INGRESAR;
   }
}
