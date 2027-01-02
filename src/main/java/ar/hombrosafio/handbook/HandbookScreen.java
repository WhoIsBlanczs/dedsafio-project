package ar.hombrosafio.handbook;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.cliente.C;
import ar.hombrosafio.RouletteDifficultyChange;
import ar.hombrosafio.WoodUi;
import ar.hombrosafio.WoodUi.WoodButton;
import ar.hombrosafio.handbook.HandbookCatalog.Entry;
import ar.hombrosafio.handbook.HandbookCatalog.Preview;
import ar.hombrosafio.handbook.HandbookWorlds.World;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import ar.hombrosafio.compat.cliente.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import ar.hombrosafio.compat.cliente.KeyEvent;
import ar.hombrosafio.compat.cliente.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class HandbookScreen extends ar.hombrosafio.compat.cliente.Pantalla {
   static final int BG = -1006105836;
   static final int TILE = -938273246;
   static final int TILE_HOVER = -534631875;
   static final int TILE_SEL = -265542638;
   static final int PANEL = -670364135;
   static final int EDGE_LIGHT = -13879984;
   static final int EDGE_DARK = -15723746;
   static final int HOVER_LIGHT = -9402189;
   static final int HOVER_DARK = -12035462;
   static final int TEXT = -593952;
   static final int SOFT = -3287062;
   static final int MUTED = -7695448;
   static final int ACCENT = -7351297;
   static final int GOLD = -14003;
   static final int GOLD_DEEP = -1727721;
   static final int[] ROULETTE = new int[]{-46261, -26066, -10166, -9706645, -12197658, -11563521, -5088257, -41032};
   static final ResourceLocation NEBULA = ResourceLocation.fromNamespaceAndPath("hombrosafio", "textures/gui/title_background.png");
   private static final int LIGHT_GREEN = -4661110;
   private static final int BODY = -1319741;
   private static final int ROW_H = 20;
   private static final int ROW_STEP = 22;
   private static final int DIV_W = 8;
   private static final int WELL = 44;
   private static final List<HandbookScreen.WorldInfo> WORLDS = List.of(
      new HandbookScreen.WorldInfo(
         "selva",
         "Selva Ancestral",
         -8400022,
         "minecraft:jungle_sapling",
         "Bajá por la soga del campamento de excavación hasta la niebla.",
         "Dinosaurios, mosquitos prehistóricos, enredaderas que atrapan y la Reina Carnívora.",
         "Fibra primitiva, escamas grandes, calcio, fruta de conservación y la armadura de la selva.",
         "Comida y armadura completa."
      ),
      new HandbookScreen.WorldInfo(
         "gleba",
         "Gleba",
         -2068390,
         "hombrosafio:glebanoid_heart",
         "Despegá con la nave espacial desde una plataforma de lanzamiento.",
         "Devoradores, cerebros, gusanos de carne, parásitos voladores y pulpos con dientes en el agua blanca.",
         "Fibra, cuero, pulmones y corazones glebanoides para su equipo.",
         "Buena armadura, comida y la nave a mano para volver."
      ),
      new HandbookScreen.WorldInfo(
         "limbo",
         "Limbo",
         -4616973,
         "hombrosafio:polvo_fantasmal",
         "Te lleva la Parca, que aparece cuando alguien rompe una cama.",
         "Fantasmas que atraviesan paredes y un agua que te quita corazones.",
         "Polvos de colores, lingote espectral y el tridente del Limbo.",
         "Paciencia: la salida está al oeste del laberinto."
      ),
      new HandbookScreen.WorldInfo(
         "thalassa",
         "Thalassa",
         -11544321,
         "hombrosafio:abyssal_pearl",
         "Con la nave, desde la órbita, apuntá al planeta azul y saltá.",
         "El agua te ahoga muy rápido, y ahogados y guardianes te pinchan el tanque.",
         "Aguamarina en el fondo profundo y perlas abisales en las ruinas hundidas.",
         "Un tanque de oxígeno en la pechera; la estación de oxígeno lo recarga."
      )
   );
   private static HandbookScreen.Page lastPage = HandbookScreen.Page.MISSIONS;
   private static String lastSelected = "";
   private HandbookScreen.Page page = lastPage;
   private EditBox search;
   private WoodButton adminButton;
   private int fx;
   private int fy;
   private int fw;
   private int fh;
   private int ix;
   private int iy;
   private int iw;
   private int ih;
   private int bodyX;
   private int bodyY;
   private int bodyW;
   private int bodyH;
   private int gridW;
   private int detailW;
   private int rightX;
   private int rightW;
   private int viewX;
   private int viewY;
   private int viewW;
   private int viewH;
   private int scroll;
   private int contentHeight;
   private int ticks;
   private int columns = 1;
   private int tile = 24;
   private int recipeIndex;
   private int detailScroll;
   private int detailHeight;
   private int gridSlotX;
   private int gridSlotY;
   private boolean supported = true;
   private List<Entry> filtered = List.of();
   private List<Entry> usedSource = null;
   private Map<String, List<Entry>> usedIn = Map.of();
   private Entry selected;
   private Entry hoverEntry;
   private Entry hoverJump;
   private int hoverArrow;
   private String hoveredChange = "";
   private String hoverWorld = "";
   private ItemStack hoveredGoal = ItemStack.EMPTY;
   private List<Component> tip;
   private MissionsPage missionsPage;
   private String selectedChange = "";
   private String selectedWorld = "";

   public HandbookScreen() {
      super(Component.translatable("gui.hombrosafio.handbook.title"));
   }

   private static Component tr(String key, Object... args) {
      return Component.translatable("gui.hombrosafio.handbook." + key, args);
   }

   protected void init() {
      String query = this.search == null ? "" : this.search.getValue();
      if (this.missionsPage == null) {
         this.missionsPage = new MissionsPage(this.font);
      }

      boolean small = this.width < 480 || this.height < 300;
      int margin = small ? 4 : 12;
      int frame = small ? 10 : 12;
      this.fw = Math.min(this.width - margin * 2, 620);
      this.fh = Math.min(this.height - margin * 2, 380);
      this.fx = (this.width - this.fw) / 2;
      this.fy = (this.height - this.fh) / 2;
      this.ix = this.fx + frame;
      this.iy = this.fy + frame;
      this.iw = this.fw - frame * 2;
      this.ih = this.fh - frame * 2;
      int tabH = small ? 18 : 22;
      int gap = 4;
      int tabW = (this.iw - 6 - gap * 3) / 4;
      HandbookScreen.Page[] pages = HandbookScreen.Page.values();
      String[] icons = new String[]{"minecraft:writable_book", "minecraft:crafting_table", "minecraft:filled_map", "hombrosafio:token_hombro"};

      for (int i = 0; i < pages.length; i++) {
         HandbookScreen.Page destination = pages[i];
         int tx = this.ix + 3 + i * (tabW + gap);
         int tw = i == pages.length - 1 ? this.ix + this.iw - 3 - tx : tabW;
         this.addRenderableWidget(
            new WoodButton(tx, this.iy + 3, tw, tabH, label(destination), b -> this.page(destination), () -> this.page == destination).icon(stack(icons[i]))
         );
      }

      this.bodyX = this.ix;
      this.bodyY = this.iy + tabH + 6 + 6;
      this.bodyW = this.iw;
      this.bodyH = Math.max(40, this.iy + this.ih - this.bodyY);
      this.detailW = Math.clamp(this.bodyW * 40 / 100, 130, 230);
      this.gridW = this.bodyW - this.detailW - 8;
      this.rightX = this.bodyX + this.gridW + 8;
      this.rightW = this.detailW;
      this.tile = this.gridW >= 330 ? 38 : 24;
      this.search = new EditBox(this.font, this.bodyX + 24, this.bodyY + 6, Math.max(30, this.gridW - 32), 12, tr("search"));
      this.search.setBordered(false);
      this.search.setTextColor(-12966892);
      this.search.setTextShadow(false);
      this.search.setHint(Component.literal("Buscar…").withColor(-8756922));
      this.search.setMaxLength(64);
      this.search.setValue(query);
      this.search.setResponder(value -> {
         this.scroll = 0;
         this.catalogChanged();
      });
      this.addRenderableWidget(this.search);
      Component admin = Component.literal("Administrar misiones");
      int adminW = Math.min(this.rightW - 12, Math.max(90, this.font.width(admin) + 16));
      if (this.font.width(admin) > adminW - 8) {
         admin = Component.literal("Administrar");
      }

      this.adminButton = (WoodButton)this.addRenderableWidget(
         new WoodButton(
            this.rightX + (this.rightW - adminW) / 2, this.bodyY + this.bodyH - 26, adminW, 20, admin, b -> MissionAdminScreen.request("open"), () -> false
         )
      );
      this.layoutView();
      this.catalogChanged();
      this.supported = HandbookClient.request(!HandbookClient.hasCatalog);
   }

   private void layoutView() {
      this.search.visible = this.page == HandbookScreen.Page.RECIPES;
      this.viewX = this.bodyX;
      this.viewW = this.gridW;
      this.viewY = this.page == HandbookScreen.Page.RECIPES ? this.bodyY + 22 : this.bodyY;
      this.viewH = this.bodyY + this.bodyH - this.viewY;
      this.updateAdmin();
   }

   private void updateAdmin() {
      boolean show = this.page == HandbookScreen.Page.MISSIONS && this.supported && HandbookClient.hasSnapshot && HandbookClient.snapshot.admin();
      this.adminButton.visible = show;
      this.adminButton.active = show;
   }

   public void catalogChanged() {
      String query = this.search == null ? "" : this.search.getValue().toLowerCase(Locale.ROOT).trim();
      List<Entry> catalog = HandbookClient.catalog;
      this.filtered = catalog.stream()
         .filter(
            entry -> query.isEmpty()
               || entry.item().getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)
               || entry.id().toLowerCase(Locale.ROOT).contains(query)
               || tr("section." + entry.section()).getString().toLowerCase(Locale.ROOT).contains(query)
         )
         .toList();
      if (this.usedSource != catalog) {
         this.usedSource = catalog;
         this.usedIn = HandbookCatalog.usedIn(catalog);
      }

      String want = this.selected != null ? this.selected.id() : lastSelected;
      this.selected = (Entry)catalog.stream().filter(e -> e.id().equals(want)).findFirst().orElse(null);
   }

   private void page(HandbookScreen.Page next) {
      this.page = next;
      lastPage = next;
      this.scroll = 0;
      this.detailScroll = 0;
      this.search.setFocused(false);
      this.setFocused(null);
      this.layoutView();
   }

   public void tick() {
      this.ticks++;
      if (this.ticks % 20 == 0) {
         this.supported = HandbookClient.request(!HandbookClient.hasCatalog);
      }

      if (this.minecraft.player == null || this.minecraft.level == null) {
         this.onClose();
      }

      this.updateAdmin();
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void onClose() {
      this.minecraft.setScreen(null);
   }

   public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
      super.extractBackground(g, mx, my, partial);
      this.extractTransparentBackground(g);
      WoodUi.frame(g, this.fx, this.fy, this.fw, this.fh, this.ix, this.iy, this.iw, this.ih);
      WoodUi.planks(g, this.ix, this.iy, this.iw, this.bodyY - 6 - this.iy);
      WoodUi.beam(g, this.ix, this.bodyY - 6, this.iw, 6);
      g.fill(this.bodyX, this.bodyY, this.bodyX + this.gridW, this.bodyY + this.bodyH, -4478583);
      WoodUi.beam(g, this.bodyX + this.gridW, this.bodyY, 8, this.bodyH);
      WoodUi.planks(g, this.rightX, this.bodyY, this.rightW, this.bodyH);
      if (this.page == HandbookScreen.Page.RECIPES && this.supported) {
         WoodUi.row(g, this.bodyX, this.bodyY, this.gridW, 20, false, this.search.isFocused() || inside(mx, my, this.bodyX, this.bodyY, this.gridW, 20));
         g.fill(this.bodyX, this.bodyY + 20, this.bodyX + this.gridW, this.bodyY + 22, -4807548);
         g.item(new ItemStack(Items.SPYGLASS), this.bodyX + 4, this.bodyY + 2);
         g.fill(this.bodyX + 24, this.bodyY + 16, this.bodyX + this.gridW - 8, this.bodyY + 17, this.search.isFocused() ? -11849186 : -4216440);
      }

      if (this.page == HandbookScreen.Page.MISSIONS && this.adminButton.visible) {
         WoodUi.groove(g, this.rightX + 6, this.adminButton.getY() - 7, this.rightW - 12);
      }
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float partial) {
      this.hoverEntry = null;
      this.hoverJump = null;
      this.hoverArrow = 0;
      this.hoveredChange = "";
      this.hoverWorld = "";
      this.hoveredGoal = ItemStack.EMPTY;
      this.tip = null;
      this.missionsPage.beginFrame();
      this.updateAdmin();
      if (!this.supported) {
         this.contentHeight = 0;
         g.enableScissor(this.viewX, this.viewY, this.viewX + this.viewW, this.viewY + this.viewH);
         this.blankRows(g, this.viewY);
         g.disableScissor();
         g.textWithWordWrap(this.font, tr("unsupported"), this.viewX + 8, this.viewY + 8, this.viewW - 16, -11849186);
         this.panelHeader(g, Component.literal("Guía"), stack("minecraft:writable_book"), "", 0);
      } else {
         g.enableScissor(this.viewX, this.viewY, this.viewX + this.viewW, this.viewY + this.viewH);
         switch (this.page) {
            case MISSIONS:
               this.missions(g, mx, my);
               break;
            case RECIPES:
               this.recipes(g, mx, my);
               break;
            case WORLDS:
               this.worlds(g, mx, my);
               break;
            case CHANGES:
               this.changes(g, mx, my);
         }

         g.disableScissor();
         int room = this.page == HandbookScreen.Page.MISSIONS && this.adminButton.visible ? this.adminButton.getY() - 10 - this.bodyY : this.bodyH;
         g.enableScissor(this.rightX, this.bodyY, this.rightX + this.rightW, this.bodyY + room);
         int start = this.bodyY + 8 - this.detailScroll;

         int end = switch (this.page) {
            case MISSIONS -> this.missionPanel(g, start, mx, my);
            case RECIPES -> this.detail(g, start, mx, my);
            case WORLDS -> this.worldPanel(g, start);
            case CHANGES -> this.changePanel(g, start);
         };
         g.disableScissor();
         this.detailHeight = end + this.detailScroll - this.bodyY + 8;
         this.detailScroll = Math.clamp(this.detailScroll, 0, Math.max(0, this.detailHeight - room));
         WoodUi.scrollbar(g, this.rightX + this.rightW - 5, this.bodyY, room, room, this.detailHeight, this.detailScroll);
      }

      this.clampScroll();
      WoodUi.scrollbar(g, this.viewX + this.viewW - 5, this.viewY, this.viewH, this.viewH, this.contentHeight, this.scroll);
      if (this.page == HandbookScreen.Page.MISSIONS) {
         if (this.missionsPage.tip != null) {
            this.tip = this.missionsPage.tip;
         }

         if (!this.missionsPage.hoverStack.isEmpty()) {
            this.hoveredGoal = this.missionsPage.hoverStack;
         }
      }

      super.extractRenderState(g, mx, my, partial);
      if (this.tip != null) {
         g.nextStratum();
         WoodUi.tooltip(g, this.tip, mx, my, this.width, this.height);
      } else if (!this.hoveredGoal.isEmpty()) {
         g.setTooltipForNextFrame(this.font, this.hoveredGoal, mx, my);
      }
   }

   private int listW() {
      return this.contentHeight > this.viewH ? this.viewW - 6 : this.viewW;
   }

   private void ledgerRow(GuiGraphicsExtractor g, int y, int indent, boolean chosen, boolean over) {
      WoodUi.row(g, this.viewX + indent, y, this.listW() - indent, 20, chosen, over);
      g.fill(this.viewX, y + 20, this.viewX + this.viewW, y + 22, -4807548);
   }

   private void blankRows(GuiGraphicsExtractor g, int y) {
      while (y < this.viewY + this.viewH) {
         WoodUi.blankRow(g, this.viewX, y, this.listW(), 20);
         g.fill(this.viewX, y + 20, this.viewX + this.viewW, y + 22, -4807548);
         y += 22;
      }
   }

   private void emptyLedger(GuiGraphicsExtractor g, Component text) {
      this.contentHeight = 0;
      this.blankRows(g, this.viewY);
      g.textWithWordWrap(this.font, text, this.viewX + 8, this.viewY + 22 + 6, this.viewW - 16, -11849186);
   }

   private int panelHeader(GuiGraphicsExtractor g, Component title, ItemStack icon, String corner, int cornerColor) {
      int y = this.bodyY + 8 - this.detailScroll;
      return this.panelHeader(g, y, title, icon, corner, cornerColor);
   }

   private int panelHeader(GuiGraphicsExtractor g, int y, Component title, ItemStack icon, String corner, int cornerColor) {
      List<FormattedCharSequence> lines = this.font.split(title, this.rightW - 16);

      for (int i = 0; i < Math.min(2, lines.size()); i++) {
         g.centeredText(this.font, (FormattedCharSequence)lines.get(i), this.rightX + this.rightW / 2, y + 3, -529706);
         y += 10;
      }

      y += 8;
      int wx = this.rightX + (this.rightW - 44) / 2;
      WoodUi.well(g, wx, y, 44);
      if (!icon.isEmpty()) {
         this.drawItem(g, icon, wx + 6, y + 6, 32);
      } else {
         g.pose().pushMatrix();
         g.pose().translate(wx + 17, y + 11);
         g.pose().scale(2.0F, 2.0F);
         g.text(this.font, "?", 0, 0, -2507111);
         g.pose().popMatrix();
      }

      if (!corner.isEmpty()) {
         g.text(this.font, corner, wx + 44 - 7 - this.font.width(corner), y + 44 - 16, cornerColor);
      }

      return y + 44 + 6;
   }

   private int centered(GuiGraphicsExtractor g, Component text, int y, int color, int maxLines) {
      List<FormattedCharSequence> lines = this.font.split(text, this.rightW - 16);

      for (int i = 0; i < Math.min(maxLines, lines.size()); i++) {
         g.centeredText(this.font, (FormattedCharSequence)lines.get(i), this.rightX + this.rightW / 2, y, color);
         y += 10;
      }

      return y;
   }

   private int paragraph(GuiGraphicsExtractor g, Component text, int y, int color) {
      for (FormattedCharSequence line : this.font.split(text, this.rightW - 20)) {
         g.text(this.font, line, this.rightX + 9, y, color);
         y += 10;
      }

      return y;
   }

   private void missions(GuiGraphicsExtractor g, int mx, int my) {
      if (!HandbookClient.hasSnapshot) {
         this.emptyLedger(g, tr("loading"));
      } else {
         HandbookPayload data = HandbookClient.snapshot;
         if (data.missions().isEmpty()) {
            this.emptyLedger(g, tr("no_missions"));
         } else {
            this.contentHeight = this.missionsPage
               .list(g, data.missions(), this.viewX, this.viewY, this.viewW, this.viewH, this.listW(), this.scroll, mx, my, this.inView(mx, my));
            this.clampScroll();
         }
      }
   }

   private int missionPanel(GuiGraphicsExtractor g, int y, int mx, int my) {
      if (HandbookClient.hasSnapshot && !HandbookClient.snapshot.missions().isEmpty()) {
         return this.missionsPage.panel(g, HandbookClient.snapshot.missions(), this.rightX, this.rightW, y, mx, my, this.inPanel(mx, my));
      }

      y = this.panelHeader(g, y, tr("missions"), stack("minecraft:writable_book"), "", 0);
      return this.centered(g, HandbookClient.hasSnapshot ? tr("no_missions") : tr("loading"), y + 2, -2507111, 4);
   }

   private int gap() {
      return this.tile >= 38 ? 4 : 2;
   }

   private int itemSize() {
      return this.tile >= 38 ? 32 : 16;
   }

   private void recipes(GuiGraphicsExtractor g, int mx, int my) {
      if (!HandbookClient.hasCatalog) {
         this.emptyLedger(g, tr("loading"));
      } else {
         int step = this.tile + this.gap();
         this.columns = Math.max(1, (this.viewW - 6 + this.gap()) / step);
         int total = 2;

         for (int i = 0; i < this.filtered.size(); i = this.sectionEnd(i)) {
            total += 14 + (this.sectionEnd(i) - i + this.columns - 1) / this.columns * step + 6;
         }

         this.contentHeight = total;
         this.clampScroll();
         if (this.filtered.isEmpty()) {
            g.text(this.font, tr("no_results"), this.viewX + 8, this.viewY + 10, -11849186, false);
         }

         int y = this.viewY + 2 - this.scroll;

         for (int start = 0; start < this.filtered.size(); start = this.sectionEnd(start)) {
            int end = this.sectionEnd(start);
            if (y + 14 >= this.viewY && y <= this.viewY + this.viewH) {
               String key = ((Entry)this.filtered.get(start)).section();
               g.fill(this.viewX + 2, y + 4, this.viewX + 8, y + 10, -12966892);
               g.fill(this.viewX + 3, y + 5, this.viewX + 7, y + 9, sectionColor(key));
               g.text(this.font, tr("section." + key), this.viewX + 11, y + 3, -12966892, false);
               g.fill(this.viewX + 14 + this.font.width(tr("section." + key)), y + 7, this.viewX + this.listW() - 4, y + 8, -4216440);
            }

            y += 14;

            for (int i = start; i < end; i++) {
               Entry entry = (Entry)this.filtered.get(i);
               int x = this.viewX + 1 + (i - start) % this.columns * step;
               int ty = y + (i - start) / this.columns * step;
               if (ty + this.tile >= this.viewY && ty <= this.viewY + this.viewH) {
                  boolean over = this.inView(mx, my) && inside(mx, my, x, ty, this.tile, this.tile);
                  boolean chosen = entry == this.selected;
                  WoodUi.row(g, x, ty, this.tile, this.tile, chosen, over);
                  if (over && !chosen) {
                     g.outline(x, ty, this.tile, this.tile, -8756922);
                  }

                  int size = this.itemSize();
                  this.drawItem(g, entry.item(), x + (this.tile - size) / 2, ty + (this.tile - size) / 2, size);
                  if (over) {
                     this.hoverEntry = entry;
                     this.tip = chosen
                        ? List.of(entry.item().getHoverName())
                        : List.of(entry.item().getHoverName(), Component.literal("Clic para ver la receta"));
                  }
               }
            }

            y += (end - start + this.columns - 1) / this.columns * step + 6;
         }
      }
   }

   private int detail(GuiGraphicsExtractor g, int y, int mx, int my) {
      int x = this.rightX;
      int w = this.rightW;
      if (this.selected != null && HandbookClient.hasCatalog) {
         int cx = x + 9;
         y = this.panelHeader(g, y, this.selected.item().getHoverName(), this.selected.item(), "", 0);
         y = this.centered(g, tr("section." + this.selected.section()), y, -2507111, 1);
         y += 6;
         List<Preview> previews = this.selected.recipes();
         this.recipeIndex = Math.floorMod(this.recipeIndex, previews.size());
         Preview preview = (Preview)previews.get(this.recipeIndex);
         String kindText = tr("kind." + preview.kind()).getString();
         int iconW = preview.station().isEmpty() ? 0 : 20;
         if (this.font.width(kindText) > w - 20 - iconW && kindText.contains(" · ")) {
            kindText = kindText.substring(0, kindText.indexOf(" · "));
         }

         kindText = this.clip(kindText, w - 20 - iconW);
         int kx = x + (w - iconW - this.font.width(kindText)) / 2;
         if (iconW > 0) {
            g.item(preview.station(), kx, y - 4);
         }

         g.text(this.font, kindText, kx + iconW, y, -2507111);
         y += 18;
         int slot = 22;
         int step = 24;
         String kind = preview.kind();
         if (kind.equals("shaped") || kind.equals("shapeless")) {
            int sx = x + (w - (step * 3 - 2 + 16 + 26)) / 2;
            this.gridSlotX = sx;
            this.gridSlotY = y;

            for (int i = 0; i < 9; i++) {
               this.recipeSlot(g, (List<ItemStack>)preview.slots().get(i), sx + i % 3 * step, y + i / 3 * step, slot, mx, my, true);
            }

            g.text(this.font, "→", sx + step * 3 + 2, y + step + 7, -661034);
            this.recipeSlot(g, List.of(preview.result()), sx + step * 3 + 14, y + step - 2, 26, mx, my, false);
            y += step * 3 + 8;
         } else if (!kind.equals("furnace") && !kind.equals("compressor")) {
            int n = preview.slots().size();
            int sx = x + (w - (n * step - 2 + 16 + 26)) / 2;
            this.gridSlotX = sx;
            this.gridSlotY = y;

            for (int i = 0; i < n; i++) {
               this.recipeSlot(g, (List<ItemStack>)preview.slots().get(i), sx + i * step, y, slot, mx, my, true);
            }

            g.text(this.font, "→", sx + n * step + 2, y + 7, -661034);
            this.recipeSlot(g, List.of(preview.result()), sx + n * step + 14, y - 2, 26, mx, my, false);
            y += step + 12;
         } else {
            int sx = x + (w - (slot + 16 + 26)) / 2;
            this.gridSlotX = sx;
            this.gridSlotY = y;
            this.recipeSlot(g, (List<ItemStack>)preview.slots().get(0), sx, y, slot, mx, my, true);
            this.recipeSlot(g, (List<ItemStack>)preview.slots().get(1), sx, y + step + 12, slot, mx, my, true);
            g.text(this.font, "→", sx + slot + 4, y + step, -661034);
            this.recipeSlot(g, List.of(preview.result()), sx + slot + 16, y + step - 6, 26, mx, my, false);
            y += step * 2 + 20;
         }

         if (previews.size() > 1) {
            String label = this.recipeIndex + 1 + " / " + previews.size();
            int lx = x + (w - this.font.width(label)) / 2;
            boolean inPanel = this.inPanel(mx, my);
            boolean overL = inPanel && inside(mx, my, lx - 22, y - 3, 16, 14);
            boolean overR = inPanel && inside(mx, my, lx + this.font.width(label) + 6, y - 3, 16, 14);
            g.text(this.font, "◀", lx - 18, y, overL ? -1 : -2507111);
            g.text(this.font, label, lx, y, -661034);
            g.text(this.font, "▶", lx + this.font.width(label) + 10, y, overR ? -1 : -2507111);
            if (overL) {
               this.hoverArrow = -1;
            } else if (overR) {
               this.hoverArrow = 1;
            }

            y += 16;
         }

         if (kind.equals("compressor")) {
            g.text(
               this.font,
               this.clip(tr("compression_cost", preview.inputCount(), preview.amberCount(), preview.duration() / 20).getString(), w - 20),
               cx,
               y,
               -2507111
            );
            y += 12;
         }

         List<Component> descriptions = Screen.getTooltipFromItem(this.minecraft, this.selected.item());
         int limit = 3;

         for (int i = 1; i < descriptions.size() && limit > 0; i++) {
            for (FormattedCharSequence line : this.font.split((FormattedText)descriptions.get(i), w - 20)) {
               if (limit-- > 0) {
                  g.text(this.font, line, cx, y, -2507111);
                  y += 10;
                  continue;
               }
            }
         }

         List<Entry> uses = ((List)this.usedIn.getOrDefault(this.selected.id(), List.of())).stream().filter(e -> e != this.selected).toList();
         if (!uses.isEmpty()) {
            y += 4;
            WoodUi.groove(g, x + 6, y, w - 12);
            y += 7;
            g.centeredText(this.font, "Se usa en", x + w / 2, y, -661034);
            y += 12;
            int per = Math.max(1, (w - 18 + 2) / 22);
            int ux = x + (w - (Math.min(per, uses.size()) * 22 - 2)) / 2;

            for (int i = 0; i < uses.size() && i < per * 2; i++) {
               Entry use = (Entry)uses.get(i);
               int tx = ux + i % per * 22;
               int ty = y + i / per * 22;
               boolean over = inside(mx, my, tx, ty, 20, 20) && this.inPanel(mx, my);
               WoodUi.slot(g, tx, ty, 20, over);
               g.item(use.item(), tx + 2, ty + 2);
               if (over) {
                  this.hoverJump = use;
                  this.tip = List.of(use.item().getHoverName(), Component.literal("Clic para ver la receta"));
               }
            }

            y += (Math.min(uses.size(), per * 2) + per - 1) / per * 22;
         }

         return y;
      } else {
         y = this.panelHeader(g, y, tr("recipes_short"), stack("minecraft:crafting_table"), "", 0);
         return this.centered(
            g, Component.literal(HandbookClient.hasCatalog ? "Elegí un objeto para ver su receta" : tr("loading").getString()), y + 2, -2507111, 4
         );
      }
   }

   private void recipeSlot(GuiGraphicsExtractor g, List<ItemStack> options, int x, int y, int size, int mx, int my, boolean ingredient) {
      boolean over = !options.isEmpty() && inside(mx, my, x, y, size, size) && this.inPanel(mx, my);
      if (ingredient) {
         WoodUi.slot(g, x, y, size, over);
      } else {
         WoodUi.smallWell(g, x, y, size, over);
      }

      if (!options.isEmpty()) {
         ItemStack shown = (ItemStack)options.get(Math.floorMod(this.ticks / 20, options.size()));
         g.item(shown, x + (size - 16) / 2, y + (size - 16) / 2);
         g.itemDecorations(this.font, shown, x + (size - 16) / 2, y + (size - 16) / 2);
         if (over) {
            ArrayList<Component> lines = new ArrayList();
            lines.add(shown.getHoverName());
            if (!ingredient) {
               this.tip = lines;
            } else {
               if (options.size() > 1) {
                  List<String> names = options.stream().map(s -> s.getHoverName().getString()).distinct().limit(3L).toList();
                  lines.add(Component.literal("Uno de: " + String.join(", ", names) + (options.size() > 3 ? "…" : "")));
               }

               String id = BuiltInRegistries.ITEM.getKey(shown.getItem()).toString();
               Entry own = (Entry)HandbookClient.catalog.stream().filter(e -> e.id().equals(id)).findFirst().orElse(null);
               if (own != null && own != this.selected) {
                  lines.add(Component.literal("Clic para ver su receta").withColor(-4661110));
                  this.hoverJump = own;
               }

               int uses = ((List)this.usedIn.getOrDefault(id, List.of())).size();
               if (uses > 0) {
                  lines.add(Component.literal(uses == 1 ? "Se usa en 1 crafteo" : "Se usa en " + uses + " crafteos"));
               }

               this.tip = lines;
            }
         }
      }
   }

   private void select(Entry entry) {
      this.selected = entry;
      this.recipeIndex = 0;
      this.detailScroll = 0;
      lastSelected = entry.id();
      if (!this.filtered.contains(entry)) {
         this.search.setValue("");
      }

      int at = this.filtered.indexOf(entry);
      if (at >= 0) {
         int step = this.tile + this.gap();
         int y = 2;

         for (int start = 0; start < this.filtered.size(); start = this.sectionEnd(start)) {
            int end = this.sectionEnd(start);
            y += 14;
            if (at < end) {
               y += (at - start) / this.columns * step;
               break;
            }

            y += (end - start + this.columns - 1) / this.columns * step + 6;
         }

         if (y < this.scroll) {
            this.scroll = Math.max(0, y - 16);
         } else if (y + this.tile > this.scroll + this.viewH) {
            this.scroll = y + this.tile - this.viewH + 4;
         }

         this.clampScroll();
      }
   }

   private List<HandbookScreen.WorldInfo> shownWorlds() {
      ArrayList<HandbookScreen.WorldInfo> shown = new ArrayList();

      for (HandbookScreen.WorldInfo info : WORLDS) {
         for (World w : HandbookWorlds.ALL) {
            if (w.id().equals(info.id()) && w.feature().on()) {
               shown.add(info);
            }
         }
      }

      return shown;
   }

   private void worlds(GuiGraphicsExtractor g, int mx, int my) {
      List<String> visited = HandbookClient.snapshot.visited();
      List<HandbookScreen.WorldInfo> shown = this.shownWorlds();
      if (shown.isEmpty()) {
         this.emptyLedger(g, Component.literal("No hay mundos habilitados esta temporada."));
      } else {
         if (shown.stream().noneMatch(wx -> wx.id().equals(this.selectedWorld))) {
            this.selectedWorld = ((HandbookScreen.WorldInfo)shown.getFirst()).id();
         }

         this.contentHeight = shown.size() * 22;
         this.clampScroll();
         int y = this.viewY - this.scroll;
         int w = this.listW();

         for (HandbookScreen.WorldInfo info : shown) {
            boolean known = visited.contains(info.id());
            boolean chosen = info.id().equals(this.selectedWorld);
            boolean over = this.inView(mx, my) && inside(mx, my, this.viewX, y, w, 20);
            this.ledgerRow(g, y, 0, chosen, over && !chosen);
            if (known) {
               g.item(stack(info.icon()), this.viewX + 3, y + 2);
            } else {
               g.text(this.font, "?", this.viewX + 8, y + 6, chosen ? -1 : -8756922, chosen);
            }

            String state = known ? "Visitado" : "Sin descubrir";
            boolean roomForState = w - 30 - this.font.width(state) >= this.font.width(known ? info.name() : "???") + 6;
            if (roomForState) {
               g.text(
                  this.font,
                  state,
                  this.viewX + w - 6 - this.font.width(state),
                  y + 6,
                  chosen ? (known ? -4661110 : -2507111) : (known ? -13673954 : -8756922),
                  chosen
               );
            }

            g.text(
               this.font,
               this.clip(known ? info.name() : "???", w - 28 - (roomForState ? this.font.width(state) + 6 : 0)),
               this.viewX + 23,
               y + 6,
               chosen ? -1 : (known ? -12966892 : -8756922),
               chosen
            );
            if (over) {
               this.hoverWorld = info.id();
            }

            y += 22;
         }

         this.blankRows(g, y);
      }
   }

   private String[][] fields(HandbookScreen.WorldInfo w) {
      return new String[][]{{"Cómo llegar", w.how()}, {"Peligros", w.danger()}, {"Qué conseguís", w.loot()}, {"Qué llevar", w.bring()}};
   }

   private int worldPanel(GuiGraphicsExtractor g, int y) {
      HandbookScreen.WorldInfo info = (HandbookScreen.WorldInfo)this.shownWorlds()
         .stream()
         .filter(w -> w.id().equals(this.selectedWorld))
         .findFirst()
         .orElse(null);
      if (info == null) {
         y = this.panelHeader(g, y, Component.literal("Mundos"), stack("minecraft:filled_map"), "", 0);
         return this.centered(g, Component.literal("No hay mundos habilitados esta temporada."), y + 2, -2507111, 4);
      }

      boolean known = HandbookClient.snapshot.visited().contains(info.id());
      y = this.panelHeader(g, y, Component.literal(known ? info.name() : "???"), known ? stack(info.icon()) : ItemStack.EMPTY, "", 0);
      y = this.centered(g, Component.literal(known ? "Visitado" : "Sin descubrir"), y, known ? info.color() : -2507111, 1);
      if (!known) {
         return this.centered(g, Component.literal("Se revela cuando lo visites."), y + 6, -2507111, 3);
      }

      y += 4;

      for (String[] f : this.fields(info)) {
         WoodUi.groove(g, this.rightX + 6, y, this.rightW - 12);
         y += 6;
         g.text(this.font, f[0], this.rightX + 9, y, -10072);
         y += 11;
         y = this.paragraph(g, Component.literal(f[1]), y, -1319741) + 4;
      }

      return y;
   }

   private void changes(GuiGraphicsExtractor g, int mx, int my) {
      List<String> ids = HandbookClient.activeChanges;
      if (ids.isEmpty()) {
         this.emptyLedger(g, tr("no_changes"));
      } else {
         if (!ids.contains(this.selectedChange)) {
            this.selectedChange = "";
         }

         this.contentHeight = ids.size() * 22;
         this.clampScroll();
         int y = this.viewY - this.scroll;
         int w = this.listW();

         for (String id : ids) {
            if (y + 22 >= this.viewY && y < this.viewY + this.viewH) {
               RouletteDifficultyChange item = HandbookChanges.byId(id);
               boolean chosen = id.equals(this.selectedChange);
               boolean over = this.inView(mx, my) && inside(mx, my, this.viewX, y, w, 20);
               this.ledgerRow(g, y, 0, chosen, over && !chosen);
               g.item(stack(HandbookChanges.icon(id)), this.viewX + 3, y + 2);
               g.text(this.font, this.clip(item == null ? id : item.announcement, w - 28), this.viewX + 23, y + 6, chosen ? -1 : -12966892, chosen);
               if (over) {
                  this.hoveredChange = id;
               }
            }

            y += 22;
         }

         this.blankRows(g, y);
      }
   }

   private int changePanel(GuiGraphicsExtractor g, int y) {
      List<String> ids = HandbookClient.activeChanges;
      RouletteDifficultyChange change = HandbookChanges.byId(this.selectedChange);
      if (change != null && ids.contains(this.selectedChange)) {
         y = this.panelHeader(g, y, tr("changes"), stack(HandbookChanges.icon(this.selectedChange)), "", 0);
         y = this.centered(g, Component.literal(change.announcement), y + 2, -661034, 4);
         Component ago = this.ago(this.selectedChange);
         if (!ago.getString().isEmpty()) {
            y = this.centered(g, ago, y + 2, -2507111, 1);
         }

         y += 4;
         WoodUi.groove(g, this.rightX + 6, y, this.rightW - 12);
         y = this.paragraph(g, Component.literal(change.description), y + 7, -1319741);
         return this.paragraph(g, tr("changes_since", when(this.selectedChange)), y + 6, -2507111);
      } else {
         y = this.panelHeader(g, y, tr("changes"), stack("hombrosafio:token_hombro"), Integer.toString(ids.size()), -4408);
         if (ids.isEmpty()) {
            return this.centered(g, tr("no_changes"), y + 2, -2507111, 4);
         }

         y = this.centered(g, tr("changes_count", ids.size()), y + 2, -661034, 1);
         return this.centered(g, tr("changes_click"), y + 4, -2507111, 4);
      }
   }

   private Component ago(String id) {
      Long since = (Long)HandbookClient.activeSince.get(id);
      if (since != null && since > 0L) {
         long minutes = Math.max(0L, (System.currentTimeMillis() + HandbookClient.serverClockOffset - since) / 60000L);
         if (minutes < 1L) {
            return tr("ago.now");
         } else if (minutes < 60L) {
            return tr("ago.minutes", minutes);
         } else {
            return minutes < 2880L ? tr("ago.hours", minutes / 60L) : tr("ago.days", minutes / 1440L);
         }
      } else {
         return Component.empty();
      }
   }

   private static String when(String id) {
      Long since = (Long)HandbookClient.activeSince.get(id);
      return since != null && since > 0L ? DateTimeFormatter.ofPattern("dd/MM HH:mm").format(Instant.ofEpochMilli(since).atZone(ZoneId.systemDefault())) : "?";
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      boolean handled = true;
      if (this.page == HandbookScreen.Page.CHANGES && !this.hoveredChange.isEmpty()) {
         this.selectedChange = this.selectedChange.equals(this.hoveredChange) ? "" : this.hoveredChange;
         this.detailScroll = 0;
      } else if (this.page == HandbookScreen.Page.MISSIONS && HandbookClient.hasSnapshot && this.missionsPage.click(HandbookClient.snapshot.missions())) {
         this.detailScroll = 0;
      } else if (this.page == HandbookScreen.Page.WORLDS && !this.hoverWorld.isEmpty()) {
         this.selectedWorld = this.hoverWorld;
         this.detailScroll = 0;
      } else if (this.page == HandbookScreen.Page.RECIPES && this.hoverEntry != null) {
         this.select(this.hoverEntry);
      } else if (this.page == HandbookScreen.Page.RECIPES && this.hoverJump != null) {
         this.select(this.hoverJump);
      } else if (this.page == HandbookScreen.Page.RECIPES && this.hoverArrow != 0) {
         this.recipeIndex = this.recipeIndex + this.hoverArrow;
      } else {
         handled = false;
      }

      if (!handled) {
         return super.mouseClicked(event, doubleClick);
      }

      this.search.setFocused(false);
      this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
      return true;
   }

   public boolean mouseScrolled(double x, double y, double dx, double dy) {
      if (inside(x, y, this.viewX, this.viewY, this.viewW, this.viewH)) {
         this.scroll -= (int)(dy * 22.0);
         this.clampScroll();
         return true;
      } else if (this.inPanel(x, y)) {
         this.detailScroll = Math.max(0, this.detailScroll - (int)(dy * 20.0));
         return true;
      } else {
         return super.mouseScrolled(x, y, dx, dy);
      }
   }

   public boolean keyPressed(KeyEvent event) {
      if (!this.search.isFocused()) {
         if (C.matches(HandbookClient.OPEN_KEY, event)) {
            this.onClose();
            return true;
         }

         if (event.key() == 81) {
            this.scroll += 22;
            this.clampScroll();
            return true;
         }

         if (event.key() == 82) {
            this.scroll -= 22;
            this.clampScroll();
            return true;
         }

         if (this.page == HandbookScreen.Page.RECIPES && this.selected != null && event.key() == 79) {
            this.recipeIndex++;
            return true;
         }

         if (this.page == HandbookScreen.Page.RECIPES && this.selected != null && event.key() == 80) {
            this.recipeIndex--;
            return true;
         }
      }

      return super.keyPressed(event);
   }

   private int sectionEnd(int start) {
      int end = start;

      while (end < this.filtered.size() && ((Entry)this.filtered.get(end)).section().equals(((Entry)this.filtered.get(start)).section())) {
         end++;
      }

      return end;
   }

   private void drawItem(GuiGraphicsExtractor g, ItemStack stack, int x, int y, int size) {
      g.pose().pushMatrix();
      g.pose().translate(x, y);
      g.pose().scale(size / 16.0F, size / 16.0F);
      g.item(stack, 0, 0);
      g.pose().popMatrix();
   }

   private static ItemStack stack(String id) {
      ResourceLocation key = ResourceLocation.tryParse(id);
      Item item = key == null ? null : (Item)P.getValue(BuiltInRegistries.ITEM, key);
      return item == null ? ItemStack.EMPTY : item.getDefaultInstance();
   }

   private String clip(String text, int width) {
      return this.font.width(text) <= width ? text : this.font.plainSubstrByWidth(text, Math.max(0, width - this.font.width("…"))) + "…";
   }

   private void clampScroll() {
      this.scroll = Math.clamp(this.scroll, 0, Math.max(0, this.contentHeight - this.viewH));
   }

   private boolean inView(double mx, double my) {
      return inside(mx, my, this.viewX, this.viewY, this.viewW, this.viewH);
   }

   private boolean inPanel(double mx, double my) {
      return inside(mx, my, this.rightX, this.bodyY, this.rightW, this.bodyH);
   }

   private static boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }

   private static int sectionColor(String key) {
      return switch (key) {
         case "jungle" -> ROULETTE[3];
         case "gleba" -> ROULETTE[0];
         case "limbo" -> ROULETTE[6];
         case "magic" -> ROULETTE[7];
         case "space" -> ROULETTE[4];
         case "thalassa" -> ROULETTE[5];
         case "industry" -> ROULETTE[1];
         default -> ROULETTE[2];
      };
   }

   static void tile(GuiGraphicsExtractor g, int x, int y, int w, int h, int state) {
      if (w > 2 && h > 2) {
         int body = state == 2 ? -265542638 : (state == 1 ? -534631875 : -938273246);
         int light = state == 2 ? -14003 : (state == 1 ? -9402189 : -13879984);
         int dark = state == 2 ? -5740016 : (state == 1 ? -12035462 : -15723746);
         if (state == 2) {
            g.fill(x - 1, y, x + w + 1, y + h, 1090505037);
            g.fill(x, y - 1, x + w, y + h + 1, 1090505037);
         }

         g.fill(x + 1, y + 1, x + w - 1, y + h - 1, body);
         g.fill(x + 1, y, x + w - 1, y + 1, light);
         g.fill(x, y + 1, x + 1, y + h - 1, light);
         g.fill(x + w - 1, y + 1, x + w, y + h - 1, dark);
         g.fill(x + 1, y + h - 1, x + w - 1, y + h, dark);
         if (state > 0) {
            g.fill(x + 1, y + 1, x + w - 1, y + 2, state == 2 ? 1090515640 : 687865855);
         }
      }
   }

   static void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
      if (w > 0 && h > 0) {
         g.fill(x + 1, y, x + w - 1, y + h, color);
         if (h > 2) {
            g.fill(x, y + 1, x + 1, y + h - 1, color);
            g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
         }
      }
   }

   static void gold(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean hovered) {
      g.fill(x - 1, y - 1, x + w + 1, y + h + 1, hovered ? 1442830080 : 819235328);
      g.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, hovered ? -3928 : -8055, hovered ? -1007584 : -2520556);
      g.fill(x + 1, y, x + w - 1, y + 1, -2596);
      g.fill(x, y + 1, x + 1, y + h - 1, -1727721);
      g.fill(x + w - 1, y + 1, x + w, y + h - 1, -1727721);
      g.fill(x + 1, y + h - 1, x + w - 1, y + h, -11262976);
      g.fill(x + 2, y + 1, x + w - 2, y + 2, -544);
      g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, -8570880);
   }

   private static Component label(HandbookScreen.Page page) {
      return (Component)(switch (page) {
         case MISSIONS -> tr("missions");
         case RECIPES -> tr("recipes_short");
         case WORLDS -> Component.literal("Mundos");
         case CHANGES -> Component.literal("Cambios");
      });
   }

   private enum Page {
      MISSIONS,
      RECIPES,
      WORLDS,
      CHANGES;
   }

   private record WorldInfo(String id, String name, int color, String icon, String how, String danger, String loot, String bring) {
   }
}
