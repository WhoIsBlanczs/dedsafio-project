package ar.hombrosafio.handbook;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.WoodUi;
import ar.hombrosafio.auction.AuctionMoney;
import ar.hombrosafio.handbook.HandbookPayload.Goal;
import ar.hombrosafio.handbook.HandbookPayload.MissionView;
import ar.hombrosafio.missions.MissionGoals;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

final class MissionsPage {
   static final int MAIN = -2513855;
   static final int MAIN_DARK = -7710188;
   static final int MAIN_INK = -8762868;
   static final int SIDE = -11565370;
   static final int SIDE_DARK = -14397313;
   static final int SIDE_INK = -14725498;
   static final int LIGHT_GREEN = -4661110;
   static final int BODY = -1319741;
   private final Font font;
   String selected = "";
   private String hover = "";
   List<Component> tip;
   ItemStack hoverStack = ItemStack.EMPTY;

   MissionsPage(Font font) {
      this.font = font;
   }

   void beginFrame() {
      this.hover = "";
      this.tip = null;
      this.hoverStack = ItemStack.EMPTY;
   }

   boolean click(List<MissionView> missions) {
      if (this.hover.isEmpty()) {
         return false;
      }

      this.selected = this.hover;
      return true;
   }

   MissionView chosen(List<MissionView> missions) {
      for (MissionView m : missions) {
         if (m.date().equals(this.selected)) {
            return m;
         }
      }

      MissionView first = (MissionView)sections(missions).stream().flatMap(s -> s.missions().stream()).findFirst().orElse(null);
      this.selected = first == null ? "" : first.date();
      return first;
   }

   static int percent(MissionView m) {
      int required = m.goals().stream().mapToInt(Goal::required).sum();
      int gathered = m.goals().stream().mapToInt(goal -> Math.min(goal.required(), goal.progress())).sum();
      if (m.phase() < 2 && (!m.secondary() || m.phase() <= 0)) {
         return m.goals().isEmpty() ? (m.phase() > 0 ? 100 : 0) : (required == 0 ? 0 : Math.clamp(gathered * 100 / required, 0, 100));
      } else {
         return 100;
      }
   }

   static boolean done(MissionView m) {
      return m.phase() == 3 || m.secondary() && m.phase() > 0 || m.goals().isEmpty() && m.phase() > 0;
   }

   static String status(MissionView m) {
      if (m.secondary()) {
         return m.phase() == 3 ? "Cobrada" : (m.phase() > 0 ? "Cobro pendiente" : (m.active() ? "En curso" : "Cerrada"));
      }

      if (m.goals().isEmpty()) {
         return m.phase() > 0 ? "Reconocida" : (m.active() ? "De evento" : "Cerrada");
      }

      return switch (m.phase()) {
         case 1 -> "Hacé espacio";
         case 2 -> "Ficha lista";
         case 3 -> "Entregada";
         default -> m.active() ? "En curso" : "Cerrada";
      };
   }

   static String hint(MissionView m) {
      if (m.secondary()) {
         return m.phase() == 3
            ? "Las fichas ya están en tu banco."
            : (
               m.phase() > 0
                  ? "Completada: el pago se acredita en cuanto se pueda."
                  : (m.active() ? "Al completarla, las fichas entran solas a tu banco. No hay que entregar nada." : "Esta misión ya no está activa.")
            );
      }

      if (m.goals().isEmpty()) {
         return m.phase() > 0 ? "Retirá tus premios en el pedestal de misiones." : "Un administrador te la otorga al terminar el evento.";
      }

      return switch (m.phase()) {
         case 1 -> "Hacé un lugar en el inventario para recibir la ficha.";
         case 2 -> "Llevá la ficha al pedestal de misiones para abrir tu caja de premios.";
         case 3 -> "Tus premios te esperan en el pedestal de misiones.";
         default -> m.active()
            ? "Juntá lo que falta: al completarla recibís una ficha para el pedestal. Los objetos se conservan."
            : "Esta misión ya no está activa.";
      };
   }

   static String rewardTitle(MissionView m) {
      return m.secondary() ? AuctionMoney.format(m.chips()) : "Caja de premios";
   }

   static String rewardWhere(MissionView m) {
      return m.secondary() ? "directo a tu banco" : "en el pedestal";
   }

   static String compactChips(long chips) {
      if (chips <= 0L) {
         return "—";
      }

      long unit = chips >= 10000L ? 10000L : (chips >= 100L ? 100L : 1L);
      String name = unit == 10000L ? "roja" : (unit == 100L ? "verde" : "azul");
      String plural = unit == 10000L ? "rojas" : (unit == 100L ? "verdes" : "azules");
      long tenths = chips * 10L / unit;
      String amount = tenths % 10L == 0L ? Long.toString(tenths / 10L) : tenths / 10L + "," + tenths % 10L;
      return "+" + amount + " " + (tenths == 10L ? name : plural);
   }

   static ItemStack rewardIcon(MissionView m) {
      return m.secondary() ? MissionAdminScreen.chipIcon(m.chips()) : stack(m.goals().isEmpty() ? "minecraft:writable_book" : "minecraft:chest");
   }

   static ItemStack goalIcon(Goal goal) {
      return MissionGoals.icon(goal.kind(), goal.item());
   }

   static int accent(MissionView m) {
      return m.secondary() ? -11565370 : -2513855;
   }

   static int accentInk(MissionView m) {
      return m.secondary() ? -14725498 : -8762868;
   }

   private static List<MissionView> pending(List<MissionView> missions) {
      ArrayList<MissionView> out = new ArrayList(missions.stream().filter(m -> !done(m)).toList());
      out.addAll(missions.stream().filter(MissionsPage::done).toList());
      return out;
   }

   private static List<MissionsPage.Section> sections(List<MissionView> all) {
      List<MissionView> main = pending(all.stream().filter(m -> m.active() && !m.secondary()).toList());
      List<MissionView> side = pending(all.stream().filter(m -> m.active() && m.secondary()).toList());
      List<MissionView> closed = all.stream().filter(m -> !m.active()).toList();
      ArrayList<MissionsPage.Section> out = new ArrayList();
      if (!main.isEmpty()) {
         out.add(new MissionsPage.Section("Principales", -2513855, stack("minecraft:chest"), main));
      }

      if (!side.isEmpty()) {
         out.add(new MissionsPage.Section("Secundarias", -11565370, MissionAdminScreen.chipIcon(100L), side));
      }

      if (!closed.isEmpty()) {
         out.add(new MissionsPage.Section("Archivadas", -7572138, stack("minecraft:book"), closed));
      }

      return out;
   }

   int list(GuiGraphicsExtractor g, List<MissionView> missions, int x, int y, int w, int h, int listW, int scroll, int mx, int my, boolean inView) {
      this.chosen(missions);
      return this.ledger(g, missions, x, y, w, h, listW, scroll, mx, my, inView);
   }

   private static void tick(GuiGraphicsExtractor g, int x, int y) {
      g.fill(x, y, x + 7, y + 7, -14796270);
      g.fill(x + 1, y + 1, x + 6, y + 6, -11630034);
      g.fill(x + 1, y + 3, x + 2, y + 4, -1);
      g.fill(x + 2, y + 4, x + 3, y + 5, -1);
      g.fill(x + 3, y + 3, x + 4, y + 4, -1);
      g.fill(x + 4, y + 2, x + 5, y + 3, -1);
      g.fill(x + 5, y + 1, x + 6, y + 2, -1);
   }

   private int ledger(GuiGraphicsExtractor g, List<MissionView> missions, int x, int y, int w, int h, int listW, int scroll, int mx, int my, boolean inView) {
      g.fill(x, y, x + w, y + h, -4478583);
      int cy = y - scroll;
      int rowH = 30;

      for (MissionsPage.Section section : sections(missions)) {
         long finished = section.missions().stream().filter(MissionsPage::done).count();
         g.fill(x, cy, x + listW, cy + 16, -3886704);
         g.fill(x, cy + 15, x + listW, cy + 16, -4216440);
         g.fill(x, cy + 2, x + 4, cy + 14, section.color());
         this.drawItem(g, section.icon(), x + 7, cy + 3, 10);
         g.text(this.font, section.title().toUpperCase(), x + 20, cy + 4, -12966892, false);
         String count = finished + " / " + section.missions().size();
         g.text(this.font, count, x + listW - 6 - this.font.width(count), cy + 4, -8756922, false);
         g.fill(x + 24 + this.font.width(section.title().toUpperCase()), cy + 8, x + listW - 12 - this.font.width(count), cy + 9, -4216440);
         cy += 18;

         for (MissionView m : section.missions()) {
            if (cy + rowH >= y && cy < y + h) {
               boolean chosen = m.date().equals(this.selected);
               boolean over = inView && inside(mx, my, x, cy, listW, rowH);
               this.ledgerRow(g, m, x, cy, listW, rowH, chosen, over && !chosen);
               if (over) {
                  this.hover = m.date();
               }
            }

            cy += rowH + 2;
         }

         cy += 2;
      }

      for (int by = cy; by < y + h; by += 22) {
         WoodUi.blankRow(g, x, by, listW, 20);
      }

      return cy + scroll - y;
   }

   private void ledgerRow(GuiGraphicsExtractor g, MissionView m, int x, int y, int w, int h, boolean chosen, boolean over) {
      WoodUi.row(g, x, y, w, h, chosen, over);
      if (!chosen) {
         g.fill(x, y, x + 2, y + h, accent(m));
      }

      WoodUi.smallWell(g, x + 4, y + 3, 24, false);
      ItemStack icon = m.goals().isEmpty() ? rewardIcon(m) : goalIcon((Goal)m.goals().getFirst());
      g.item(icon, x + 8, y + 7);
      if (done(m)) {
         tick(g, x + 20, y + 19);
      }

      int text = chosen ? -1 : (m.active() ? -12966892 : -11849186);
      String state = done(m) ? "✔ " + status(m) : (m.goals().isEmpty() ? status(m) : (m.knownProgress() ? percent(m) + "%" : "—"));
      String reward = m.secondary() ? compactChips(m.chips()) : (m.goals().isEmpty() ? "Evento" : "Premios");
      int rightW = Math.max(this.font.width(state), this.font.width(reward) + 12);
      g.text(this.font, state, x + w - 6 - this.font.width(state), y + 5, chosen ? (done(m) ? -4661110 : -1) : (done(m) ? -13673954 : -11849186), chosen);
      this.drawItem(g, rewardIcon(m), x + w - 6 - this.font.width(reward) - 11, y + 16, 10);
      g.text(this.font, reward, x + w - 6 - this.font.width(reward), y + 17, chosen ? (m.secondary() ? -4204289 : -7258) : accentInk(m), chosen);
      g.text(this.font, this.clip(m.title(), w - 40 - rightW), x + 32, y + 5, text, chosen);
      int sx = x + 32;
      int sw = w - 40 - rightW - 4;
      int sy = y + 18;
      if (m.goals().isEmpty()) {
         g.text(this.font, "Misión de evento", sx, sy - 1, chosen ? -1511208 : -8756922, false);
      } else {
         int n = Math.min(m.goals().size(), Math.max(1, sw / 8));
         int segGap = 2;
         int seg = Math.max(3, (sw - (n - 1) * segGap) / n);

         for (int i = 0; i < n; i++) {
            Goal goal = (Goal)m.goals().get(i);
            int gx = sx + i * (seg + segGap);
            g.fill(gx, sy, gx + seg, sy + 5, chosen ? -12890581 : -4808580);
            int part = !m.knownProgress() ? 0 : (done(m) ? seg : seg * Math.min(goal.required(), goal.progress()) / Math.max(1, goal.required()));
            if (part > 0) {
               g.fill(gx, sy, gx + part, sy + 5, !done(m) && goal.progress() < goal.required() ? accent(m) : (chosen ? -4661110 : -13673954));
            }
         }
      }
   }

   int panel(GuiGraphicsExtractor g, List<MissionView> missions, int x, int w, int y, int mx, int my, boolean inPanel) {
      MissionView m = this.chosen(missions);
      return m == null ? y : this.sheet(g, m, x, w, y, mx, my, inPanel);
   }

   private int sheet(GuiGraphicsExtractor g, MissionView m, int x, int w, int y, int mx, int my, boolean inPanel) {
      int cx = x + w / 2;

      for (FormattedCharSequence line : this.lines(Component.literal(m.title()), w - 16, 2)) {
         g.centeredText(this.font, line, cx, y + 2, -529706);
         y += 10;
      }

      y += 4;
      String kind = m.secondary() ? "SECUNDARIA" : (m.goals().isEmpty() ? "EVENTO" : "PRINCIPAL");
      String state = status(m);
      int kw = this.font.width(kind) + 8;
      int total = kw + 6 + this.font.width(state);
      int kx = cx - total / 2;
      g.fill(kx, y, kx + kw, y + 11, m.secondary() ? -14397313 : -7710188);
      g.fill(kx, y, kx + kw, y + 1, accent(m));
      g.text(this.font, kind, kx + 4, y + 2, -2850, false);
      g.text(this.font, state, kx + kw + 6, y + 2, done(m) ? -4661110 : -2507111);
      y += 16;
      boolean known = m.goals().isEmpty() || m.knownProgress();
      String pct = known ? percent(m) + "%" : "—";
      WoodUi.bar(g, x + 9, y + 1, w - 24 - this.font.width(pct), 7, known ? percent(m) : 0);
      g.text(this.font, pct, x + w - 9 - this.font.width(pct), y, percent(m) >= 100 ? -4661110 : -661034);
      y += 14;
      if (!m.goals().isEmpty()) {
         WoodUi.groove(g, x + 6, y, w - 12);
         y += 5;
         g.text(this.font, "Objetivos", x + 9, y, -10072);
         y += 12;

         for (Goal goal : m.goals()) {
            boolean over = inPanel && inside(mx, my, x + 6, y, w - 12, 20);
            WoodUi.slot(g, x + 8, y, 20, over);
            ItemStack icon = goalIcon(goal);
            g.item(icon, x + 10, y + 2);
            boolean complete = m.knownProgress() && goal.progress() >= goal.required() || done(m);
            String count = (!m.knownProgress() && !done(m) ? "—" : Integer.toString(done(m) ? goal.required() : goal.progress())) + "/" + goal.required();
            String name = MissionGoals.label(goal.kind(), goal.item()).getString();
            g.text(this.font, this.clip(name, w - 40 - this.font.width(count)), x + 32, y + 2, complete ? -4661110 : -1319741);
            g.text(this.font, count, x + w - 9 - this.font.width(count), y + 2, complete ? -4661110 : -2507111);
            int bw = w - 41;
            int fill = bw * (complete ? 100 : (m.knownProgress() ? Math.min(100, goal.progress() * 100 / Math.max(1, goal.required())) : 0)) / 100;
            g.fill(x + 32, y + 13, x + 32 + bw, y + 15, -11916779);
            if (fill > 0) {
               g.fill(x + 32, y + 13, x + 32 + fill, y + 15, complete ? -10453945 : accent(m));
            }

            if (over) {
               this.goalTip(goal, icon, name);
            }

            y += 22;
         }
      }

      WoodUi.groove(g, x + 6, y, w - 12);
      y += 6;
      g.text(this.font, "Recompensa", x + 9, y, -10072);
      y += 12;
      WoodUi.smallWell(g, x + 8, y, 24, false);
      g.item(rewardIcon(m), x + 12, y + 4);
      g.text(this.font, this.clip(rewardTitle(m), w - 46), x + 37, y + 3, m.secondary() ? -4204289 : -661034);
      g.text(this.font, this.clip(rewardWhere(m), w - 46), x + 37, y + 13, -2507111);
      y += 30;

      for (FormattedCharSequence line : this.font.split(Component.literal(hint(m)), w - 18)) {
         g.text(this.font, line, x + 9, y, done(m) ? -4661110 : -2507111);
         y += 10;
      }

      return y + 2;
   }

   private void goalTip(Goal goal, ItemStack icon, String name) {
      if (goal.kind().equals("item")) {
         this.hoverStack = icon;
      } else {
         this.tip = List.of(
            Component.literal(name),
            Component.literal(goal.kind().equals("visit") ? "Entrá a ese mundo mientras la misión esté activa" : "Cuenta desde que empezó la misión")
         );
      }
   }

   private List<FormattedCharSequence> lines(Component text, int width, int max) {
      List<FormattedCharSequence> all = this.font.split(text, width);
      return all.size() <= max ? all : all.subList(0, max);
   }

   private void drawItem(GuiGraphicsExtractor g, ItemStack stack, int x, int y, int size) {
      if (!stack.isEmpty()) {
         g.pose().pushMatrix();
         g.pose().translate(x, y);
         g.pose().scale(size / 16.0F, size / 16.0F);
         g.item(stack, 0, 0);
         g.pose().popMatrix();
      }
   }

   static ItemStack stack(String id) {
      ResourceLocation key = ResourceLocation.tryParse(id);
      Item item = key == null ? null : (Item)P.getValue(BuiltInRegistries.ITEM, key);
      return item == null ? ItemStack.EMPTY : item.getDefaultInstance();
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

   private record Section(String title, int color, ItemStack icon, List<MissionView> missions) {
   }
}
