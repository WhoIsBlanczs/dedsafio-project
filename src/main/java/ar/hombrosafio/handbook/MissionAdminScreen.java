package ar.hombrosafio.handbook;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.auction.AuctionMoney;
import ar.hombrosafio.missions.MissionGoals;
import ar.hombrosafio.missions.SecondaryMissions;
import ar.hombrosafio.missions.DailyMissionData.Requirement;
import ar.hombrosafio.missions.MissionAdmin.Action;
import ar.hombrosafio.missions.MissionAdmin.Row;
import ar.hombrosafio.missions.MissionAdmin.Snapshot;
import ar.hombrosafio.missions.MissionGoals.Kind;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import ar.hombrosafio.compat.cliente.KeyEvent;
import ar.hombrosafio.compat.cliente.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MissionAdminScreen extends ar.hombrosafio.compat.cliente.Pantalla {
   private static final int TEXT = -593952;
   private static final int SOFT = -3287062;
   private static final int MUTED = -7695448;
   private static final int GREEN = -7540043;
   private static final int RED = -34182;
   private static final int GOLD = -14003;
   private static final int GOLD_DEEP = -1727721;
   private static final int YELLOW = -8054;
   private static Snapshot snapshot;
   private static int remembered;
   private final List<MissionAdminScreen.Hit> hits = new ArrayList();
   private int left;
   private int top;
   private int panelW;
   private int panelH;
   private int pad;
   private int bodyY;
   private int bodyH;
   private int listW;
   private int listScroll;
   private int goalScroll;
   private int detailX;
   private int detailW;
   private int selected;
   private Kind kind;
   private EditBox titleBox;
   private EditBox targetBox;
   private EditBox countBox;
   private EditBox chipsBox;
   private int chipsFor;
   private List<String> suggestions;
   private int confirmDelete;
   private int ticks;
   private boolean renameOnFocusLoss;
   private boolean focusTitle;
   private String message;
   private boolean messageOk;
   private List<Component> tip;

   public MissionAdminScreen() {
      super(Component.literal("Administrar misiones"));
      this.selected = remembered;
      this.kind = Kind.KILL;
      this.chipsFor = -1;
      this.suggestions = List.of();
      this.confirmDelete = -1;
      this.message = "";
      this.messageOk = true;
   }

   static void registerClient() {
      ClientPlayNetworking.registerGlobalReceiver(Snapshot.TYPE, (payload, context) -> context.client().execute(() -> {
         snapshot = payload;
         if (context.client().screen instanceof MissionAdminScreen screen) {
            screen.update(payload);
         } else if (payload.open()) {
            MissionAdminScreen screen = new MissionAdminScreen();
            context.client().setScreen(screen);
            screen.update(payload);
         }
      }));
   }

   public static boolean request(String action) {
      return send(new Action(action, 0, "", "", 0, ""));
   }

   private static boolean send(Action action) {
      if (Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(Action.TYPE)) {
         ClientPlayNetworking.send(action);
         return true;
      } else {
         return false;
      }
   }

   private void act(String action) {
      this.act(action, 0, "", "", "");
   }

   private void act(String action, int count, String kindId, String target, String text) {
      Row row = this.row();
      send(new Action(action, row == null ? 0 : row.number(), kindId, target, count, text));
   }

   private void update(Snapshot payload) {
      if (!payload.message().isEmpty() || payload.open()) {
         this.message = payload.message();
         this.messageOk = payload.ok();
      }

      if (payload.focus() > 0) {
         this.select(payload.focus());
         this.focusTitle = true;
      }

      if (this.row() == null && !payload.missions().isEmpty()) {
         this.select(((Row)payload.missions().getFirst()).number());
      }

      this.syncTitle(false);
      this.syncChips(false);
      if (this.focusTitle && this.titleBox != null && this.row() != null) {
         this.focusTitle = false;
         this.setFocused(this.titleBox);
         this.titleBox.setFocused(true);
         this.titleBox.moveCursorToEnd(false);
         this.titleBox.setHighlightPos(0);
      }
   }

   private void select(int number) {
      if (number != this.selected) {
         this.goalScroll = 0;
         this.confirmDelete = -1;
      }

      this.selected = number;
      remembered = number;
      this.syncTitle(true);
      this.syncChips(true);
   }

   private void syncChips(boolean force) {
      if (this.chipsBox != null) {
         Row row = this.row();
         int number = row == null ? -1 : row.number();
         if (force || number != this.chipsFor || !this.chipsBox.isFocused()) {
            if (force || number != this.chipsFor || this.chipsBox.getValue().isBlank()) {
               this.chipsBox.setValue(row != null && row.secondary() && row.chips() > 0L ? AuctionMoney.format(row.chips()) : "");
            }

            this.chipsFor = number;
         }
      }
   }

   private void syncTitle(boolean force) {
      if (this.titleBox != null) {
         Row row = this.row();
         if (force || !this.titleBox.isFocused()) {
            this.renameOnFocusLoss = false;
            this.titleBox.setValue(row == null ? "" : row.title());
         }
      }
   }

   private Row row() {
      if (snapshot == null) {
         return null;
      }

      for (Row r : snapshot.missions()) {
         if (r.number() == this.selected) {
            return r;
         }
      }

      return null;
   }

   protected void init() {
      boolean small = this.width < 420;
      this.left = small ? 4 : 10;
      this.top = small ? 4 : 10;
      this.panelW = this.width - this.left * 2;
      this.panelH = this.height - this.top * 2;
      this.pad = small ? 6 : 8;
      this.bodyY = this.top + this.pad + 30;
      this.bodyH = this.top + this.panelH - this.pad - this.bodyY;
      this.listW = Math.clamp(this.panelW * 34 / 100, 110, 170);
      this.detailX = this.left + this.pad + this.listW + 8;
      this.detailW = this.left + this.panelW - this.pad - this.detailX;
      String oldTitle = this.titleBox == null ? null : this.titleBox.getValue();
      String oldTarget = this.targetBox == null ? "" : this.targetBox.getValue();
      String oldCount = this.countBox == null ? "1" : this.countBox.getValue();
      this.titleBox = new EditBox(this.font, this.detailX + 6, this.bodyY + 5, this.detailW - 80, 12, Component.literal("Título"));
      this.titleBox.setBordered(false);
      this.titleBox.setMaxLength(80);
      this.titleBox.setTextColor(-593952);
      this.titleBox.setResponder(v -> this.renameOnFocusLoss = true);
      this.targetBox = new EditBox(this.font, 0, 0, 80, 12, Component.literal("Objetivo"));
      this.targetBox.setBordered(false);
      this.targetBox.setMaxLength(120);
      this.targetBox.setValue(oldTarget);
      this.targetBox.setResponder(v -> this.refreshSuggestions());
      this.countBox = new EditBox(this.font, 0, 0, 30, 12, Component.literal("Cantidad"));
      this.countBox.setBordered(false);
      this.countBox.setMaxLength(6);
      this.countBox.setValue(oldCount);
      this.countBox.setResponder(v -> {
         String digits = v.replaceAll("[^0-9]", "");
         if (!digits.equals(v)) {
            this.countBox.setValue(digits);
         }
      });
      String oldChips = this.chipsBox == null ? null : this.chipsBox.getValue();
      this.chipsBox = new EditBox(this.font, 0, 0, 80, 12, Component.literal("Fichas"));
      this.chipsBox.setBordered(false);
      this.chipsBox.setMaxLength(48);
      this.chipsBox.setTextColor(-593952);
      this.chipsBox.setHint(Component.literal("ej: 2 verdes 50 azules").withColor(-7695448));
      this.addRenderableWidget(this.titleBox);
      this.addRenderableWidget(this.targetBox);
      this.addRenderableWidget(this.countBox);
      this.addRenderableWidget(this.chipsBox);
      if (oldChips != null) {
         this.chipsBox.setValue(oldChips);
      }

      if (oldTitle != null) {
         this.titleBox.setValue(oldTitle);
      } else {
         this.syncTitle(true);
      }

      this.refreshSuggestions();
      if (snapshot != null) {
         this.update(snapshot);
      }
   }

   public void tick() {
      this.ticks++;
      if (this.minecraft.player != null && this.minecraft.level != null) {
         if (this.ticks % 100 == 0) {
            request("refresh");
         }

         if (this.renameOnFocusLoss && !this.titleBox.isFocused()) {
            this.rename();
         }
      } else {
         this.onClose();
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void onClose() {
      if (this.renameOnFocusLoss) {
         this.rename();
      }

      this.minecraft.setScreen(null);
   }

   private void rename() {
      this.renameOnFocusLoss = false;
      Row row = this.row();
      if (row != null && !this.titleBox.getValue().trim().equals(row.title()) && !this.titleBox.getValue().isBlank()) {
         this.act("rename", 0, "", "", this.titleBox.getValue());
      }
   }

   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      float texAspect = 1.7916666F;
      float screenAspect = (float)this.width / Math.max(1, this.height);
      float u0 = 0.0F;
      float u1 = 1.0F;
      float v0 = 0.0F;
      float v1 = 1.0F;
      if (screenAspect > texAspect) {
         float span = texAspect / screenAspect;
         v0 = (1.0F - span) / 2.0F;
         v1 = v0 + span;
      } else {
         float span = screenAspect / texAspect;
         u0 = (1.0F - span) / 2.0F;
         u1 = u0 + span;
      }

      g.blit(HandbookScreen.NEBULA, 0, 0, this.width, this.height, u0, u1, v0, v1);
      g.fill(0, 0, this.width, this.height, -1945959157);
      HandbookScreen.rect(g, this.left, this.top, this.panelW, this.panelH, -1006105836);
      g.fill(this.left + 1, this.top, this.left + this.panelW - 1, this.top + 1, -1325411718);
      g.fill(this.left, this.top + 1, this.left + 1, this.top + this.panelH - 1, 1625662231);
      g.fill(this.left + this.panelW - 1, this.top + 1, this.left + this.panelW, this.top + this.panelH - 1, 1625662231);
      g.fill(this.left + 1, this.top + this.panelH - 1, this.left + this.panelW - 1, this.top + this.panelH, 1616126976);
      int lineY = this.bodyY - 6;
      int lineX = this.left + this.pad;
      int lineW = this.panelW - this.pad * 2;

      for (int i = 0; i < HandbookScreen.ROULETTE.length; i++) {
         g.fill(
            lineX + lineW * i / HandbookScreen.ROULETTE.length,
            lineY,
            lineX + lineW * (i + 1) / HandbookScreen.ROULETTE.length,
            lineY + 1,
            HandbookScreen.ROULETTE[i] & -1325400065
         );
      }
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
      this.hits.clear();
      this.tip = null;
      this.header(g, mx, my);
      this.list(g, mx, my);
      Row row = this.row();
      boolean editable = row != null && row.state() == 0 && !row.event();
      this.titleBox.visible = row != null;
      this.targetBox.visible = this.countBox.visible = editable;
      this.chipsBox.visible = row != null && row.secondary();
      if (row == null) {
         g.text(this.font, snapshot == null ? "Cargando…" : "Todavía no hay misiones. Creá una con «+ Nueva».", this.detailX + 6, this.bodyY + 8, -7695448);
      } else {
         this.detail(g, row, editable, mx, my);
      }

      super.extractRenderState(g, mx, my, partial);
      if (editable && this.targetBox.isFocused() && this.kind.needsTarget()) {
         g.nextStratum();
         this.dropdown(g, mx, my);
      }

      if (this.tip != null) {
         g.nextStratum();
         this.drawTip(g, this.tip, mx, my);
      }
   }

   private void header(GuiGraphicsExtractor g, int mx, int my) {
      int x = this.left + this.pad;
      int y = this.top + this.pad;
      int h = 22;
      this.drawItem(g, new ItemStack(Items.WRITABLE_BOOK), x + 2, y + 3, 16);
      g.text(this.font, "Misiones", x + 22, y + 3, -14003);
      g.text(this.font, "Administración", x + 22, y + 13, -7695448);
      int bw = Math.max(58, this.font.width("+ Secundaria") + 10);
      int gap = 4;
      int bx = this.left + this.panelW - this.pad - bw * 3 - gap * 2;
      this.button(
         g,
         bx,
         y,
         bw,
         h,
         "+ Principal",
         true,
         mx,
         my,
         () -> send(new Action("create", 0, "", "", 0, "Nueva misión")),
         List.of(
            Component.literal("Nueva misión principal"),
            Component.literal("Borrador con objetivos y caja de premios"),
            Component.literal("que se retira en el pedestal con su ficha.")
         )
      );
      this.button(
         g,
         bx + bw + gap,
         y,
         bw,
         h,
         "+ Secundaria",
         true,
         mx,
         my,
         () -> send(new Action("create_secondary", 0, "", "", 0, "Nueva secundaria")),
         List.of(
            Component.literal("Nueva misión secundaria"),
            Component.literal("Con objetivos; paga fichas del casino"),
            Component.literal("directo al banco de cada jugador.")
         )
      );
      this.button(
         g,
         bx + (bw + gap) * 2,
         y,
         bw,
         h,
         "+ Evento",
         false,
         mx,
         my,
         () -> send(new Action("create_event", 0, "", "", 0, "Nueva misión de evento")),
         List.of(
            Component.literal("Nueva misión de evento"),
            Component.literal("Sin objetivos: la otorgás vos con"),
            Component.literal("/misiones admin otorgar <n> <jugadores>.")
         )
      );
      if (!this.message.isEmpty()) {
         int mxl = x + 22 + Math.max(this.font.width("Administración"), this.font.width("Misiones")) + 12;
         int mw = bx - 8 - mxl;
         if (mw > 30) {
            List<FormattedCharSequence> lines = this.font.split(Component.literal(this.message), mw);
            int ly = y + (lines.size() > 1 ? 2 : 7);

            for (int i = 0; i < Math.min(2, lines.size()); i++) {
               g.text(this.font, (FormattedCharSequence)lines.get(i), mxl, ly, this.messageOk ? -7540043 : -34182);
               ly += 10;
            }

            if (inside(mx, my, mxl, y, mw, h) && lines.size() > 2) {
               this.tip = List.of(Component.literal(this.message));
            }
         }
      }
   }

   private void list(GuiGraphicsExtractor g, int mx, int my) {
      int x = this.left + this.pad;
      int y0 = this.bodyY;
      int w = this.listW;
      int rowH = 24;
      List<Row> rows = snapshot == null ? List.of() : snapshot.missions();
      int content = rows.size() * (rowH + 3);
      this.listScroll = Math.clamp(this.listScroll, 0, Math.max(0, content - this.bodyH));
      g.enableScissor(x - 1, y0 - 1, x + w + 1, y0 + this.bodyH + 1);
      int y = y0 - this.listScroll;

      for (Row r : rows) {
         if (y + rowH >= y0 && y <= y0 + this.bodyH) {
            boolean chosen = r.number() == this.selected;
            boolean over = inside(mx, my, x, y, w, rowH) && inside(mx, my, x, y0, w, this.bodyH);
            HandbookScreen.tile(g, x, y, w, rowH, chosen ? 2 : (over ? 1 : 0));
            int dot = r.state() == 1 ? -7540043 : (r.state() == 0 ? -8054 : -7695448);
            g.fill(x + 6, y + 9, x + 11, y + 14, dot);
            String num = "#" + r.number();
            int chipW = r.secondary() ? 12 : 0;
            g.text(this.font, num, x + 15, y + 4, chosen ? -14003 : -7695448);
            g.text(
               this.font, this.clip(r.title(), w - 20 - this.font.width(num) - 4 - chipW), x + 19 + this.font.width(num), y + 4, chosen ? -593952 : -3287062
            );
            if (r.secondary()) {
               this.drawItem(g, chipIcon(r.chips()), x + w - 13, y + 3, 10);
            }

            String state = (r.state() == 0 ? "Borrador" : (r.state() == 1 ? "Activa" : "Inactiva"))
               + (r.event() ? " · evento" : (r.secondary() ? " · secundaria" : " · principal"))
               + (r.event() ? "" : " · " + r.goals().size() + " obj.");
            g.text(this.font, this.clip(state, w - 20), x + 15, y + 14, dot & -1325400065);
            if (over) {
               int n = r.number();
               this.hits.add(new MissionAdminScreen.Hit(x, y, w, rowH, () -> this.select(n), null));
            }
         }

         y += rowH + 3;
      }

      g.disableScissor();
      if (content > this.bodyH) {
         int thumb = Math.max(12, this.bodyH * this.bodyH / content);
         int ty = y0 + (this.bodyH - thumb) * this.listScroll / Math.max(1, content - this.bodyH);
         g.fill(x + w + 2, ty, x + w + 4, ty + thumb, -11905688);
      }
   }

   private void detail(GuiGraphicsExtractor g, Row row, boolean editable, int mx, int my) {
      int x = this.detailX;
      int w = this.detailW;
      int y = this.bodyY;
      HandbookScreen.tile(g, x, y, w - 70, 20, this.titleBox.isFocused() ? 1 : 0);
      this.titleBox.setX(x + 6);
      this.titleBox.setY(y + 6);
      this.titleBox.setWidth(w - 82);
      String state = row.state() == 0 ? "Borrador" : (row.state() == 1 ? "Activa" : "Inactiva");
      int sc = row.state() == 1 ? -7540043 : (row.state() == 0 ? -8054 : -7695448);
      g.text(this.font, "#" + row.number(), x + w - 64, y + 2, -14003);
      g.text(this.font, state, x + w - 64, y + 11, sc);
      y += 24;
      String info = row.event()
         ? "Misión de evento"
         : (row.secondary() ? "Secundaria · " : "Principal · ") + row.goals().size() + (row.goals().size() == 1 ? " objetivo" : " objetivos");
      if (row.secondary()) {
         info = info + " · paga " + (row.chips() > 0L ? AuctionMoney.format(row.chips()) : "— (elegí cuánto)");
      }

      if (row.state() > 0) {
         info = info + " · " + row.earned() + " la completaron · " + row.submitted() + " entregaron";
      }

      g.text(this.font, this.clip(info, w - 4), x + 2, y, -7695448);
      y += 13;
      int buttonsY = this.bodyY + this.bodyH - 20;
      int chipsY = row.secondary() ? buttonsY - 26 : buttonsY;
      int addY = editable ? chipsY - 26 : chipsY;
      int listTop = y;
      int listH = addY - 4 - listTop;
      this.goals(g, row, editable, x, listTop, w, listH, mx, my);
      if (editable) {
         this.addRow(g, x, addY, w, mx, my);
      }

      if (row.secondary()) {
         this.chipsRow(g, row, x, chipsY, w, mx, my);
      }

      this.actions(g, row, x, buttonsY, w, mx, my);
   }

   private void goals(GuiGraphicsExtractor g, Row row, boolean editable, int x, int y0, int w, int h, int mx, int my) {
      if (h >= 10) {
         if (row.event()) {
            for (FormattedCharSequence line : this.font
               .split(
                  Component.literal(
                     "Las misiones de evento no tienen objetivos: cuando termine el evento, otorgala con /misiones admin otorgar "
                        + row.number()
                        + " <jugadores>."
                  ),
                  w - 8
               )) {
               g.text(this.font, line, x + 4, y0 + 2, -3287062);
               y0 += 10;
            }
         } else if (row.goals().isEmpty()) {
            g.text(this.font, this.clip(editable ? "Sin objetivos. Elegí un tipo abajo y añadí el primero." : "Sin objetivos.", w - 8), x + 4, y0 + 4, -7695448);
         } else {
            int rowH = 20;
            int content = row.goals().size() * (rowH + 2);
            this.goalScroll = Math.clamp(this.goalScroll, 0, Math.max(0, content - h));
            g.enableScissor(x - 1, y0, x + w + 1, y0 + h);
            int y = y0 - this.goalScroll;

            for (int i = 0; i < row.goals().size(); i++) {
               Requirement goal = (Requirement)row.goals().get(i);
               if (y + rowH >= y0 && y <= y0 + h) {
                  boolean over = inside(mx, my, x, y, w, rowH) && inside(mx, my, x, y0, w, h);
                  HandbookScreen.tile(g, x, y, w, rowH, over ? 1 : 0);
                  g.item(MissionGoals.icon(goal), x + 3, y + 2);
                  String count = "× " + goal.count();
                  int right = editable ? 22 : 6;
                  g.text(this.font, this.clip(MissionGoals.label(goal).getString(), w - 30 - right - this.font.width(count)), x + 23, y + 6, -3287062);
                  g.text(this.font, count, x + w - right - this.font.width(count), y + 6, -14003);
                  if (editable) {
                     int bx = x + w - 18;
                     int by = y + 3;
                     boolean overX = inside(mx, my, bx, by, 14, 14) && over;
                     HandbookScreen.rect(g, bx, by, 14, 14, overX ? -6079942 : 822083583);
                     g.text(this.font, "✕", bx + 4, by + 3, overX ? -593952 : -34182);
                     int index = i;
                     if (overX) {
                        this.hits
                           .add(
                              new MissionAdminScreen.Hit(
                                 bx, by, 14, 14, () -> this.act("goal_remove", index, "", "", ""), List.of(Component.literal("Quitar objetivo"))
                              )
                           );
                     }
                  }

                  if (over && !goal.kind().equals("item")) {
                     this.tip = List.of(MissionGoals.label(goal), Component.literal(hint(Kind.of(goal.kind()))));
                  }
               }

               y += rowH + 2;
            }

            g.disableScissor();
            if (content > h) {
               int thumb = Math.max(10, h * h / content);
               int ty = y0 + (h - thumb) * this.goalScroll / Math.max(1, content - h);
               g.fill(x + w + 2, ty, x + w + 4, ty + thumb, -11905688);
            }
         }
      }
   }

   private void addRow(GuiGraphicsExtractor g, int x, int y, int w, int mx, int my) {
      int h = 22;
      int kindW = Math.min(84, w / 4);
      int countW = 40;
      int addW = 50;
      int gap = 4;
      int tx = x + kindW + gap;
      int tw = w - kindW - countW - addW - gap * 3;
      boolean overKind = inside(mx, my, x, y, kindW, h);
      HandbookScreen.tile(g, x, y, kindW, h, overKind ? 1 : 0);
      g.item(MissionGoals.kindIcon(this.kind), x + 3, y + 3);
      g.text(this.font, this.clip(this.kind.verb, kindW - 26), x + 22, y + 7, -593952);
      if (overKind) {
         this.hits
            .add(
               new MissionAdminScreen.Hit(
                  x,
                  y,
                  kindW,
                  h,
                  () -> this.cycleKind(1),
                  List.of(Component.literal("Tipo: " + this.kind.verb), Component.literal(hint(this.kind)), Component.literal("Clic: siguiente tipo"))
               )
            );
      }

      HandbookScreen.tile(g, tx, y, tw, h, this.targetBox.isFocused() ? 1 : 0);
      boolean free = !this.kind.needsTarget();
      this.targetBox.visible = !free;
      if (free) {
         g.text(this.font, this.clip(this.kind == Kind.FISH ? "Cualquier pesca" : "Cualquier animal", tw - 10), tx + 6, y + 7, -3287062);
      } else {
         String target = this.resolvedTarget();
         boolean valid = MissionGoals.problem(this.kind, target, 1) == null;
         int iconW = valid ? 18 : 0;
         if (valid) {
            g.item(MissionGoals.icon(this.kind.id, target), tx + 3, y + 3);
         }

         this.targetBox.setX(tx + 5 + iconW);
         this.targetBox.setY(y + 7);
         this.targetBox.setWidth(tw - 10 - iconW);
         this.targetBox
            .setHint(
               Component.literal(
                     this.kind == Kind.VISIT
                        ? "Buscar mundo"
                        : (this.kind == Kind.KILL ? "Buscar mob" : (this.kind == Kind.MINE ? "Buscar bloque" : "Buscar (vacío: lo de tu mano)"))
                  )
                  .withColor(-7695448)
            );
         if (!this.targetBox.getValue().isBlank() && !valid && !this.targetBox.isFocused()) {
            g.fill(tx + 2, y + h - 3, tx + tw - 2, y + h - 2, -34182);
         }
      }

      int cx = tx + tw + gap;
      HandbookScreen.tile(g, cx, y, countW, h, this.countBox.isFocused() ? 1 : 0);
      this.countBox.visible = this.kind != Kind.VISIT;
      if (this.kind == Kind.VISIT) {
         g.text(this.font, "1", cx + 8, y + 7, -7695448);
      } else {
         g.text(this.font, "×", cx + 4, y + 7, -7695448);
         this.countBox.setX(cx + 12);
         this.countBox.setY(y + 7);
         this.countBox.setWidth(countW - 14);
      }

      int ax = cx + countW + gap;
      this.button(g, ax, y, addW, h, "Añadir", true, mx, my, this::addGoal, null);
   }

   private void chipsRow(GuiGraphicsExtractor g, Row row, int x, int y, int w, int mx, int my) {
      int h = 22;
      int saveW = 58;
      int gap = 4;
      int boxW = w - saveW - gap;
      HandbookScreen.tile(g, x, y, boxW, h, this.chipsBox.isFocused() ? 1 : 0);
      long parsed = this.parsedChips();
      this.drawItem(g, chipIcon(parsed > 0L ? parsed : row.chips()), x + 3, y + 3, 16);
      String preview = this.chipsBox.getValue().isBlank() ? "" : (parsed > 0L ? "= " + AuctionMoney.format(parsed) : "?");
      int previewW = this.chipsBox.isFocused() && !preview.isEmpty() ? Math.min(boxW / 2, this.font.width(preview) + 6) : 0;
      this.chipsBox.setX(x + 23);
      this.chipsBox.setY(y + 7);
      this.chipsBox.setWidth(boxW - 28 - previewW);
      if (previewW > 0) {
         g.text(this.font, this.clip(preview, previewW - 4), x + boxW - previewW, y + 7, parsed > 0L ? -7540043 : -34182);
      }

      boolean changed = parsed > 0L && parsed != row.chips();
      this.button(
         g,
         x + boxW + gap,
         y,
         saveW,
         h,
         "Guardar",
         changed,
         mx,
         my,
         this::saveChips,
         List.of(
            Component.literal("Fichas que paga"),
            Component.literal("Entran solas al banco de cada jugador"),
            Component.literal("cuando completa la misión. Máx. 100 rojas.")
         )
      );
      if (inside(mx, my, x, y, boxW, h) && !this.chipsBox.isFocused()) {
         this.tip = List.of(Component.literal("Fichas que paga"), Component.literal("Escribí, por ejemplo: 250, 2 verdes 50 azules o 1 roja."));
      }
   }

   private long parsedChips() {
      try {
         return SecondaryMissions.parse(this.chipsBox.getValue());
      } catch (IllegalArgumentException e) {
         return 0L;
      }
   }

   private void saveChips() {
      if (this.chipsBox.getValue().isBlank()) {
         this.message = "Escribí cuántas fichas paga, por ejemplo: 2 verdes 50 azules.";
         this.messageOk = false;
      } else {
         try {
            SecondaryMissions.parse(this.chipsBox.getValue());
         } catch (IllegalArgumentException e) {
            this.message = e.getMessage();
            this.messageOk = false;
            return;
         }

         this.act("chips", 0, "", "", this.chipsBox.getValue());
         this.chipsBox.setFocused(false);
         this.setFocused(null);
      }
   }

   static ItemStack chipIcon(long chips) {
      String path = chips >= 10000L ? "casino_token_red" : (chips >= 100L ? "casino_token_green" : "casino_token_blue");
      Item item = (Item)P.getValue(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath("hombrosafio", path));
      return item == null ? ItemStack.EMPTY : new ItemStack(item);
   }

   private void actions(GuiGraphicsExtractor g, Row row, int x, int y, int w, int mx, int my) {
      int gap = 4;
      int n = (row.state() == 0 ? 4 : 3) - (row.secondary() ? 1 : 0);
      int bw = (w - gap * (n - 1)) / n;
      int h = 20;
      boolean editor = snapshot != null && snapshot.rewardEditor();
      int bx = x;
      if (!row.secondary()) {
         String prizes = row.rewards() ? "Premios ✔" : "Premios ⚠";
         this.button(
            g,
            x,
            y,
            bw,
            h,
            prizes,
            false,
            mx,
            my,
            () -> this.act("rewards"),
            List.of(
               Component.literal("Premios"),
               Component.literal(row.rewards() ? "Configurados. Clic para editarlos." : "Sin configurar: hacen falta para publicar."),
               Component.literal(editor ? "Al cerrar el cofre se guardan." : "Necesitás OP y estar en creativo.")
            )
         );
         bx += bw + gap;
      }

      if (row.state() == 0) {
         this.button(
            g,
            bx,
            y,
            bw,
            h,
            "Publicar",
            true,
            mx,
            my,
            () -> this.act("publish"),
            List.of(Component.literal("Publicar"), Component.literal("La activa y avisa a todos los jugadores."))
         );
      } else if (row.state() == 1) {
         this.button(
            g,
            bx,
            y,
            bw,
            h,
            "Desactivar",
            false,
            mx,
            my,
            () -> this.act("deactivate"),
            List.of(Component.literal("Desactivar"), Component.literal("Deja de contar progreso. Fichas y premios se conservan."))
         );
      } else {
         this.button(g, bx, y, bw, h, "Activar", true, mx, my, () -> this.act("activate"), null);
      }

      bx += bw + gap;
      this.button(
         g,
         bx,
         y,
         bw,
         h,
         "Duplicar",
         false,
         mx,
         my,
         () -> this.act("duplicate"),
         List.of(
            Component.literal("Duplicar"),
            Component.literal(row.secondary() ? "Nuevo borrador con los mismos objetivos y fichas." : "Nuevo borrador con los mismos objetivos y premios.")
         )
      );
      if (row.state() == 0) {
         bx += bw + gap;
         boolean sure = this.confirmDelete == row.number();
         this.button(g, bx, y, bw, h, sure ? "¿Seguro?" : "Borrar", false, mx, my, () -> {
            if (this.confirmDelete == row.number()) {
               this.confirmDelete = -1;
               this.act("delete");
            } else {
               this.confirmDelete = row.number();
            }
         }, List.of(Component.literal("Borrar borrador"), Component.literal(sure ? "Clic otra vez para borrarlo." : "Pide confirmación.")));
         if (sure) {
            g.fill(bx + 2, y + h - 2, bx + bw - 2, y + h - 1, -34182);
         }
      }
   }

   private void dropdown(GuiGraphicsExtractor g, int mx, int my) {
      if (!this.suggestions.isEmpty()) {
         int rowH = 16;
         int w = Math.max(160, this.targetBox.getWidth() + 40);
         int h = this.suggestions.size() * rowH + 4;
         int x = Math.min(this.targetBox.getX() - 25, this.width - w - 4);
         int y = this.targetBox.getY() - 8 - h;
         HandbookScreen.rect(g, x, y, w, h, -12958362);
         HandbookScreen.rect(g, x + 1, y + 1, w - 2, h - 2, -167113450);
         g.fill(x + 1, y, x + w - 1, y + 1, -1727721);
         int ry = y + 2;
         boolean anyOver = inside(mx, my, x, y, w, h);

         for (String id : this.suggestions) {
            boolean over = inside(mx, my, x, ry, w, rowH);
            boolean preferred = !anyOver && id.equals(this.suggestions.getFirst()) && !this.targetBox.getValue().isBlank();
            if (over || preferred) {
               g.fill(x + 1, ry, x + w - 1, ry + rowH, over ? 1090505037 : 654297421);
            }

            if (preferred) {
               g.text(this.font, "↵", x + w - 12, ry + 4, -1727721);
            }

            this.drawItem(g, MissionGoals.icon(this.kind.id, id), x + 3, ry, 16);
            String name = MissionGoals.target(this.kind, id).getString();
            g.text(this.font, this.clip(name, w - (preferred ? 40 : 26)), x + 22, ry + 4, !over && !preferred ? -593952 : -14003);
            this.hits.add(new MissionAdminScreen.Hit(x, ry, w, rowH, () -> {
               this.targetBox.setValue(id);
               this.targetBox.moveCursorToEnd(false);
               this.targetBox.setFocused(false);
               this.setFocused(this.countBox);
               this.countBox.setFocused(true);
               this.suggestions = List.of();
            }, null));
            ry += rowH;
         }
      }
   }

   private void cycleKind(int step) {
      Kind[] kinds = Kind.values();
      this.kind = kinds[Math.floorMod(this.kind.ordinal() + step, kinds.length)];
      this.targetBox.setValue("");
      if (this.kind == Kind.VISIT) {
         this.countBox.setValue("1");
      }

      this.refreshSuggestions();
   }

   private void refreshSuggestions() {
      if (this.targetBox != null) {
         String value = this.targetBox.getValue();
         boolean exact = MissionGoals.problem(this.kind, value, 1) == null && !value.isBlank();
         this.suggestions = this.kind.needsTarget() && !exact ? MissionGoals.suggest(this.kind, value, 6) : List.of();
      }
   }

   private String resolvedTarget() {
      String value = this.targetBox.getValue().trim();
      if (value.isEmpty() && (this.kind == Kind.ITEM || this.kind == Kind.CRAFT || this.kind == Kind.MINE) && this.minecraft.player != null) {
         ItemStack held = this.minecraft.player.getMainHandItem();
         if (!held.isEmpty()) {
            if (this.kind == Kind.MINE) {
               return held.getItem() instanceof BlockItem block ? BuiltInRegistries.BLOCK.getKey(block.getBlock()).toString() : "";
            }

            return BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
         }
      }

      return !value.isEmpty() && MissionGoals.problem(this.kind, value, 1) != null && !this.suggestions.isEmpty() ? (String)this.suggestions.getFirst() : value;
   }

   private void addGoal() {
      String target = this.kind.needsTarget() ? this.resolvedTarget() : "";
      int count = this.kind == Kind.VISIT ? 1 : parse(this.countBox.getValue());
      if (this.kind.needsTarget() && target.isBlank()) {
         this.message = this.kind != Kind.ITEM && this.kind != Kind.CRAFT
            ? "Elegí " + (this.kind == Kind.KILL ? "un mob" : (this.kind == Kind.MINE ? "un bloque" : "un mundo")) + "."
            : "Escribí un objeto o tené uno en la mano.";
         this.messageOk = false;
      } else {
         String problem = MissionGoals.problem(this.kind, target, count);
         if (problem != null) {
            this.message = problem;
            this.messageOk = false;
         } else {
            this.act("goal_add", count, this.kind.id, target, "");
            this.targetBox.setValue("");
            this.targetBox.setFocused(false);
            this.countBox.setFocused(false);
            this.setFocused(null);
         }
      }
   }

   private static int parse(String s) {
      try {
         return Integer.parseInt(s.trim());
      } catch (NumberFormatException e) {
         return 0;
      }
   }

   private static String hint(Kind kind) {
      return switch (kind) {
         case ITEM -> "Tenerlos en el inventario (se conservan)";
         case KILL -> "Matar mobs desde que empieza la misión";
         case MINE -> "Romper bloques desde que empieza la misión";
         case CRAFT -> "Craftear desde que empieza la misión";
         case FISH -> "Pescar con caña desde que empieza la misión";
         case BREED -> "Criar animales desde que empieza la misión";
         case VISIT -> "Entrar a ese mundo con la misión activa";
         default -> throw new MatchException(null, null);
      };
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      for (int i = this.hits.size() - 1; i >= 0; i--) {
         MissionAdminScreen.Hit hit = (MissionAdminScreen.Hit)this.hits.get(i);
         if (inside(event.x(), event.y(), hit.x(), hit.y(), hit.w(), hit.h())) {
            if (this.titleBox.isFocused() && this.renameOnFocusLoss) {
               this.rename();
            }

            boolean kindButton = hit.tip() != null && !hit.tip().isEmpty() && ((Component)hit.tip().getFirst()).getString().startsWith("Tipo:");
            if (kindButton && event.button() == 3) {
               this.cycleKind(-1);
            } else {
               if (event.button() != 1) {
                  return true;
               }

               hit.action().run();
            }

            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            return true;
         }
      }

      return super.mouseClicked(event, doubleClick);
   }

   public boolean mouseScrolled(double x, double y, double dx, double dy) {
      if (inside(x, y, this.left + this.pad, this.bodyY, this.listW, this.bodyH)) {
         this.listScroll -= (int)(dy * 20.0);
         return true;
      } else if (inside(x, y, this.detailX, this.bodyY, this.detailW, this.bodyH)) {
         this.goalScroll -= (int)(dy * 20.0);
         return true;
      } else {
         return super.mouseScrolled(x, y, dx, dy);
      }
   }

   public boolean keyPressed(KeyEvent event) {
      if (event.isConfirmation()) {
         if (this.titleBox.isFocused()) {
            this.rename();
            this.titleBox.setFocused(false);
            this.setFocused(null);
            return true;
         }

         if (this.chipsBox.isFocused()) {
            this.saveChips();
            return true;
         }

         if (this.targetBox.isFocused() || this.countBox.isFocused()) {
            this.addGoal();
            return true;
         }
      }

      return super.keyPressed(event);
   }

   private void button(
      GuiGraphicsExtractor g, int x, int y, int w, int h, String label, boolean primary, int mx, int my, Runnable action, List<Component> tooltip
   ) {
      boolean over = inside(mx, my, x, y, w, h);
      if (primary) {
         HandbookScreen.gold(g, x, y, w, h, over);
      } else {
         HandbookScreen.tile(g, x, y, w, h, over ? 1 : 0);
      }

      String text = this.clip(label, w - 6);
      g.text(this.font, text, x + (w - this.font.width(text)) / 2, y + (h - 8) / 2, primary ? -12772864 : -3287062, !primary);
      this.hits.add(new MissionAdminScreen.Hit(x, y, w, h, action, tooltip));
      if (over && tooltip != null) {
         this.tip = tooltip;
      }
   }

   private void drawTip(GuiGraphicsExtractor g, List<Component> lines, int mx, int my) {
      int w = 0;

      for (Component line : lines) {
         w = Math.max(w, this.font.width(line));
      }

      w += 14;
      int h = lines.size() * 11 + 9;
      int x = mx + 12 + w > this.width - 4 ? mx - w - 8 : mx + 12;
      int y = Math.clamp(my + 10, 4, Math.max(4, this.height - h - 4));
      x = Math.clamp(x, 4, Math.max(4, this.width - w - 4));
      HandbookScreen.rect(g, x, y, w, h, -12958362);
      HandbookScreen.rect(g, x + 1, y + 1, w - 2, h - 2, -167113450);
      g.fill(x + 1, y, x + w - 1, y + 1, -1727721);
      int ly = y + 5;

      for (int i = 0; i < lines.size(); i++) {
         g.text(this.font, (Component)lines.get(i), x + 7, ly, i == 0 ? -14003 : -7695448);
         ly += 11;
      }
   }

   private void drawItem(GuiGraphicsExtractor g, ItemStack stack, int x, int y, int size) {
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(size / 16.0F, size / 16.0F);
      g.item(stack, 0, 0);
      g.pose().popMatrix();
   }

   private String clip(String text, int width) {
      if (width <= 0) {
         return "";
      } else {
         return this.font.width(text) <= width ? text : this.font.plainSubstrByWidth(text, Math.max(0, width - this.font.width("…"))) + "…";
      }
   }

   private static boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   private record Hit(int x, int y, int w, int h, Runnable action, List<Component> tip) {
   }
}
