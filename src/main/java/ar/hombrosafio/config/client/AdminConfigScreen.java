package ar.hombrosafio.config.client;

import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.config.AdminConfigMenu;
import ar.hombrosafio.config.Category;
import ar.hombrosafio.config.Feature;
import ar.hombrosafio.config.Setting;
import ar.hombrosafio.config.Settings;
import ar.hombrosafio.config.AdminMenu.ActionPayload;
import ar.hombrosafio.config.AdminMenu.Snapshot;
import ar.hombrosafio.config.Feature.Applies;
import ar.hombrosafio.config.SeasonConfig.Change;
import ar.hombrosafio.config.Setting.Kind;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import ar.hombrosafio.compat.cliente.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class AdminConfigScreen extends ar.hombrosafio.compat.cliente.PantallaCofre<AdminConfigMenu> {
   private static final int W = 440;
   private static final int H = 256;
   private static final int PX = 120;
   private static final int PY = 50;
   private static final int PW = 312;
   private static final int ROW = 22;
   private static final int VISIBLE = 9;
   private static final int HISTORY_TAB = Category.values().length;
   private int tab;
   private int scroll;
   private boolean announce = true;
   private Button announceButton;
   private final List<Button> tabs = new ArrayList();
   private final List<AdminConfigScreen.Row> rows = new ArrayList();
   private long confirmUntil;
   private String confirming = "";

   public AdminConfigScreen(AdminConfigMenu menu, Inventory inventory, Component title) {
      super(menu, inventory, title, 440, 256);
   }

   protected void init() {
      super.init();
      this.tabs.clear();
      Category[] categories = Category.values();

      for (int i = 0; i <= categories.length; i++) {
         int index = i;
         String label = i < categories.length ? categories[i].title : "Historial";
         Button b = (Button)this.addRenderableWidget(
            Button.builder(Component.literal(label), x -> this.select(index)).bounds(this.leftPos + 8, this.topPos + 34 + i * 22, 104, 20).build()
         );
         if (i < categories.length) {
            b.setTooltip(Tooltip.create(Component.literal(categories[i].description)));
         }

         this.tabs.add(b);
      }

      this.announceButton = (Button)this.addRenderableWidget(Button.builder(Component.empty(), bx -> {
         this.announce = !this.announce;
         this.refreshAnnounce();
      }).bounds(this.leftPos + 440 - 8 - 130, this.topPos + 6, 130, 18).build());
      this.announceButton.setTooltip(Tooltip.create(Component.literal("Si está en Sí, al activar algo se avisa a todos con un título y un sonido.")));
      this.refreshAnnounce();
      this.buildRows();
   }

   private void refreshAnnounce() {
      this.announceButton
         .setMessage(
            Component.literal("Anunciar al activar: " + (this.announce ? "Sí" : "No")).withStyle(this.announce ? ChatFormatting.GOLD : ChatFormatting.GRAY)
         );
   }

   public void selectTab(Category category) {
      this.select(category == null ? HISTORY_TAB : category.ordinal());
   }

   private void select(int index) {
      this.tab = index;
      this.scroll = 0;
      this.buildRows();
   }

   private Snapshot snap() {
      return ((AdminConfigMenu)this.menu).snapshot();
   }

   private void send(int action, String key, double value) {
      ClientPlayNetworking.send(new ActionPayload(((AdminConfigMenu)this.menu).containerId, action, key, value, this.announce));
   }

   private void buildRows() {
      for (AdminConfigScreen.Row row : this.rows) {
         for (AbstractWidget w : row.widgets) {
            this.removeWidget(w);
         }
      }

      this.rows.clear();

      for (int i = 0; i < this.tabs.size(); i++) {
         ((Button)this.tabs.get(i)).active = i != this.tab;
      }

      if (this.tab == HISTORY_TAB) {
         this.buildHistory();
      } else {
         Category category = Category.values()[this.tab];

         for (Feature f : Feature.values()) {
            if (f.category == category) {
               this.rows.add(this.featureRow(f));
            }
         }

         for (Setting s : Settings.all()) {
            if (s.category == category) {
               this.rows.add(this.settingRow(s));
            }
         }

         if (this.rows.isEmpty()) {
            this.rows.add(new AdminConfigScreen.TextRow("No hay nada para configurar acá.", -7363686));
         }
      }

      for (AdminConfigScreen.Row row : this.rows) {
         for (AbstractWidget w : row.widgets) {
            this.addRenderableWidget(w);
         }
      }

      this.refreshValues();
      this.layout();
   }

   private AdminConfigScreen.FeatureRow featureRow(Feature f) {
      Button toggle = Button.builder(Component.empty(), b -> this.send(0, f.id, this.snap().on(f) ? 0.0 : 1.0)).bounds(0, 0, 96, 20).build();
      StringBuilder tip = new StringBuilder(f.title).append("\n").append(f.description).append("\nSe aplica: ").append(f.applies.text);
      List<Feature> needs = f.requires();
      if (!needs.isEmpty()) {
         tip.append("\nNecesita: ").append(String.join(", ", needs.stream().map(n -> n.title).toList()));
      }

      toggle.setTooltip(Tooltip.create(Component.literal(tip.toString())));
      return new AdminConfigScreen.FeatureRow(f, toggle);
   }

   private AdminConfigScreen.SettingRow settingRow(Setting s) {
      EditBox box = new EditBox(this.font, 0, 0, 56, 18, Component.literal(s.title));
      box.setMaxLength(12);
      box.setResponder(text -> {
         String filtered = text.replaceAll("[^0-9.]", "");
         if (!filtered.equals(text)) {
            box.setValue(filtered);
         }
      });
      String tip = s.title
         + (s.description.isEmpty() ? "" : "\n" + s.description)
         + "\nPor defecto: "
         + s.format(s.defaultValue)
         + " · Rango: "
         + s.format(s.min)
         + " a "
         + s.format(s.max);
      box.setTooltip(Tooltip.create(Component.literal(tip)));
      Button minus = Button.builder(Component.literal("−"), b -> this.send(1, s.key, s.clamp(this.snap().value(s) - s.step))).bounds(0, 0, 14, 18).build();
      Button plus = Button.builder(Component.literal("+"), b -> this.send(1, s.key, s.clamp(this.snap().value(s) + s.step))).bounds(0, 0, 14, 18).build();
      Button apply = Button.builder(Component.literal("OK"), b -> this.applyBox(box)).bounds(0, 0, 20, 18).build();
      apply.setTooltip(Tooltip.create(Component.literal("Aplicar el número escrito (o Enter)")));
      Button reset = Button.builder(Component.literal("Def"), b -> this.send(2, s.key, 0.0)).bounds(0, 0, 24, 18).build();
      reset.setTooltip(Tooltip.create(Component.literal("Volver al valor por defecto: " + s.format(s.defaultValue))));
      return new AdminConfigScreen.SettingRow(s, minus, box, plus, apply, reset);
   }

   private void applyBox(EditBox box) {
      for (AdminConfigScreen.Row row : this.rows) {
         if (row instanceof AdminConfigScreen.SettingRow r && r.box == box) {
            try {
               this.send(1, r.setting.key, Double.parseDouble(box.getValue()));
            } catch (NumberFormatException e) {
               box.setValue(Setting.trim(this.snap().value(r.setting)));
            }

            box.setFocused(false);
         }
      }
   }

   private void buildHistory() {
      Button fresh = Button.builder(Component.literal("Temporada nueva (solo base)"), b -> this.preset("nueva", b)).bounds(0, 0, 152, 20).build();
      fresh.setTooltip(Tooltip.create(Component.literal("Apaga todo menos la base y vuelve todos los números a sus valores por defecto.")));
      Button old = Button.builder(Component.literal("Todo como la anterior"), b -> this.preset("anterior", b)).bounds(0, 0, 152, 20).build();
      old.setTooltip(Tooltip.create(Component.literal("Activa todo como en la temporada anterior y vuelve todos los números a sus valores por defecto.")));
      this.rows.add(new AdminConfigScreen.ButtonsRow(fresh, old));
      List<Change> history = this.snap().history();
      if (history.isEmpty()) {
         this.rows.add(new AdminConfigScreen.TextRow("Todavía no hubo cambios.", -7363686));
      }

      for (int i = history.size() - 1; i >= 0; i--) {
         Change c = (Change)history.get(i);
         String detail = c.detail().startsWith("Temporada: ") ? c.detail().substring("Temporada: ".length()) : c.detail();
         this.rows.add(new AdminConfigScreen.TextRow(c.date().substring(5) + " · " + c.actor() + ": " + detail, -2824742));
      }
   }

   private void preset(String which, Button button) {
      long now = System.currentTimeMillis();
      if (this.confirming.equals(which) && now < this.confirmUntil) {
         this.confirming = "";
         this.send(3, which, 0.0);
         this.buildRows();
      } else {
         this.confirming = which;
         this.confirmUntil = now + 4000L;
         button.setMessage(Component.literal("¿Seguro? Click de nuevo").withStyle(ChatFormatting.RED));
      }
   }

   private void layout() {
      for (int i = 0; i < this.rows.size(); i++) {
         AdminConfigScreen.Row row = (AdminConfigScreen.Row)this.rows.get(i);
         boolean shown = i >= this.scroll && i < this.scroll + 9;
         int y = this.topPos + 50 + (i - this.scroll) * 22;
         int right = this.leftPos + 120 + 312;

         for (AbstractWidget w : row.widgets) {
            w.visible = shown;
         }

         if (shown) {
            if (row instanceof AdminConfigScreen.FeatureRow r) {
               r.toggle.setX(right - 98);
               r.toggle.setY(y + 1);
            } else if (row instanceof AdminConfigScreen.SettingRow r) {
               r.reset.setX(right - 26);
               r.apply.setX(right - 48);
               r.plus.setX(right - 64);
               r.box.setX(right - 122);
               r.minus.setX(right - 138);

               for (AbstractWidget w : r.widgets) {
                  w.setY(y + 2);
               }
            } else if (row instanceof AdminConfigScreen.ButtonsRow r) {
               int x = this.leftPos + 120 + 2;

               for (AbstractWidget w : r.widgets) {
                  w.setX(x);
                  w.setY(y + 1);
                  x += w.getWidth() + 4;
               }
            }
         }
      }
   }

   public void refreshValues() {
      if (this.tab != HISTORY_TAB) {
         for (AdminConfigScreen.Row row : this.rows) {
            if (row instanceof AdminConfigScreen.FeatureRow r) {
               boolean on = this.snap().on(r.feature);
               r.toggle.setMessage(Component.literal(on ? "● Activado" : "○ Desactivado").withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            } else if (row instanceof AdminConfigScreen.SettingRow r) {
               if (!r.box.isFocused()) {
                  r.box.setValue(Setting.trim(this.snap().value(r.setting)));
               }

               r.reset.active = this.snap().value(r.setting) != r.setting.defaultValue;
            }
         }
      } else {
         int keep = this.scroll;
         if (this.rows.size() != this.snap().history().size() + 1 && (this.rows.size() != 2 || !this.snap().history().isEmpty())) {
            for (AdminConfigScreen.Row row : this.rows) {
               for (AbstractWidget w : row.widgets) {
                  this.removeWidget(w);
               }
            }

            this.rows.clear();
            this.buildHistory();

            for (AdminConfigScreen.Row row : this.rows) {
               for (AbstractWidget w : row.widgets) {
                  this.addRenderableWidget(w);
               }
            }

            this.scroll = Math.min(keep, this.maxScroll());
            this.layout();
         }
      }
   }

   private int maxScroll() {
      return Math.max(0, this.rows.size() - 9);
   }

   public boolean mouseScrolled(double mx, double my, double sx, double sy) {
      int next = Math.clamp(this.scroll - (int)Math.signum(sy), 0, this.maxScroll());
      if (next != this.scroll) {
         this.scroll = next;
         this.layout();
         return true;
      } else {
         return super.mouseScrolled(mx, my, sx, sy);
      }
   }

   public boolean keyPressed(KeyEvent event) {
      if (this.getFocused() instanceof EditBox box && box.isFocused()) {
         if (event.input() == 257 || event.input() == 335) {
            this.applyBox(box);
            return true;
         }

         if (event.input() != 256) {
            C.keyPressed(box, event);
            return true;
         }
      }

      return super.keyPressed(event);
   }

   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractBackground(g, mx, my, partial);
      int x = this.leftPos;
      int y = this.topPos;
      g.fill(x, y, x + 440, y + 256, -15394016);
      g.outline(x, y, 440, 256, -9072759);
      g.fill(x + 2, y + 2, x + 440 - 2, y + 4, -1527734);
      g.fill(x + 120 - 2, y + 30, x + 120 + 312 + 2, y + 256 - 6, -14801367);

      for (int i = 0; i < Math.min(9, this.rows.size() - this.scroll); i++) {
         if ((i + this.scroll) % 2 == 0) {
            g.fill(x + 120, y + 50 + i * 22, x + 120 + 312, y + 50 + (i + 1) * 22, -14471887);
         }
      }

      if (this.rows.size() > 9) {
         int track = 198;
         int bar = Math.max(12, track * 9 / this.rows.size());
         int top = y + 50 + (track - bar) * this.scroll / Math.max(1, this.maxScroll());
         g.fill(x + 120 + 312 - 2, top, x + 120 + 312, top + bar, -9072759);
      }
   }

   protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
      g.text(this.font, this.title, 10, 11, -1527734);
      g.text(this.font, this.snap().newWorld() ? "Mundo nuevo" : "Mundo de la temporada anterior", 10, 22, -7363686);
      String header = this.tab == HISTORY_TAB ? "Historial de cambios (lo último arriba)" : Category.values()[this.tab].description;
      g.text(this.font, this.font.plainSubstrByWidth(header, 308), 122, 36, -5456203);

      for (int i = this.scroll; i < Math.min(this.rows.size(), this.scroll + 9); i++) {
         AdminConfigScreen.Row row = (AdminConfigScreen.Row)this.rows.get(i);
         int y = 50 + (i - this.scroll) * 22 + 7;
         if (row instanceof AdminConfigScreen.FeatureRow r) {
            boolean on = this.snap().on(r.feature);
            String extra = "";
            int extraColor = -1531824;
            if (r.feature.applies == Applies.RESTART) {
               extra = " (al reiniciar)";
            }

            if (on) {
               for (Feature need : r.feature.requires()) {
                  if (!this.snap().on(need)) {
                     extra = " ⚠ falta " + need.title;
                     extraColor = -13227;
                     break;
                  }
               }
            }

            int space = 208;
            String label = this.font.plainSubstrByWidth(r.feature.title, space);
            g.text(this.font, label, 124, y, on ? -1444882 : -6641759);
            int used = this.font.width(label);
            if (!extra.isEmpty() && used + 6 < space) {
               g.text(this.font, this.font.plainSubstrByWidth(extra, space - used), 124 + used, y, extraColor);
            }
         } else if (row instanceof AdminConfigScreen.SettingRow r) {
            boolean changed = this.snap().value(r.setting) != r.setting.defaultValue;
            String label = r.setting.title + (r.setting.kind == Kind.PERCENT ? " (%)" : (r.setting.unit.isEmpty() ? "" : " (" + r.setting.unit + ")"));
            g.text(this.font, this.font.plainSubstrByWidth(label, 168), 124, y, changed ? -8399105 : -1444882);
         } else if (row instanceof AdminConfigScreen.TextRow r) {
            g.text(this.font, this.font.plainSubstrByWidth(r.text, 304), 124, y, r.color);
         }
      }
   }

   private static final class ButtonsRow extends AdminConfigScreen.Row {
      ButtonsRow(Button... buttons) {
         this.widgets.addAll(List.of(buttons));
      }
   }

   private static final class FeatureRow extends AdminConfigScreen.Row {
      final Feature feature;
      final Button toggle;

      FeatureRow(Feature feature, Button toggle) {
         this.feature = feature;
         this.toggle = toggle;
         this.widgets.add(toggle);
      }
   }

   private abstract static class Row {
      final List<AbstractWidget> widgets = new ArrayList();
   }

   private static final class SettingRow extends AdminConfigScreen.Row {
      final Setting setting;
      final EditBox box;
      final Button minus;
      final Button plus;
      final Button apply;
      final Button reset;

      SettingRow(Setting setting, Button minus, EditBox box, Button plus, Button apply, Button reset) {
         this.setting = setting;
         this.minus = minus;
         this.box = box;
         this.plus = plus;
         this.apply = apply;
         this.reset = reset;
         this.widgets.addAll(List.of(minus, box, plus, apply, reset));
      }
   }

   private static final class TextRow extends AdminConfigScreen.Row {
      final String text;
      final int color;

      TextRow(String text, int color) {
         this.text = text;
         this.color = color;
      }
   }
}
