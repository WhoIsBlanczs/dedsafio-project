package ar.hombrosafio.auction;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.Hombrosafio;
import ar.hombrosafio.SafeFunds;
import ar.hombrosafio.gulag.GulagBets;
import ar.hombrosafio.gulag.GulagBets.Pool;
import ar.hombrosafio.gulag.GulagBets.Result;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

public final class AuctionStore {
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static final String MARKER = "hs_ah_tx_";
   private final MinecraftServer server;
   private final Path path;
   private AuctionStore.State state;
   private boolean failed;

   public AuctionStore(MinecraftServer server) {
      this.server = server;
      this.path = server.getWorldPath(LevelResource.ROOT).resolve("hombrosafio/auction_house.json");

      try {
         this.load();
      } catch (Exception e) {
         this.failed = true;
         System.err.println("[AH] Mercado cerrado: no se pudo recuperar " + this.path + ": " + e);
      }
   }

   public AuctionStore.State state() {
      this.check();
      return this.state;
   }

   private void check() {
      if (this.failed || this.state == null) {
         throw new IllegalStateException("El mercado está pausado por un error de guardado. Avisá a un administrador.");
      }

      if (!this.server.isSameThread()) {
         throw new IllegalStateException("Auction transactions require the server thread");
      }
   }

   public String encode(ItemStack stack) {
      return ((JsonElement)ItemStack.OPTIONAL_CODEC.encodeStart(this.server.registryAccess().createSerializationContext(JsonOps.INSTANCE), stack).getOrThrow())
         .toString();
   }

   public ItemStack decode(String encoded) {
      return (ItemStack)ItemStack.OPTIONAL_CODEC
         .parse(this.server.registryAccess().createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(encoded))
         .getOrThrow();
   }

   public static List<ItemStack> inventory(ServerPlayer p) {
      ArrayList<ItemStack> result = new ArrayList();

      for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
         result.add(p.getInventory().getItem(i).copy());
      }

      return result;
   }

   private static void apply(ServerPlayer p, List<ItemStack> items) {
      if (items.size() != p.getInventory().getContainerSize()) {
         throw new IllegalArgumentException("Inventory size changed");
      }

      for (int i = 0; i < items.size(); i++) {
         p.getInventory().setItem(i, ((ItemStack)items.get(i)).copy());
      }

      p.getInventory().setChanged();
      p.inventoryMenu.broadcastChanges();
   }

   private boolean savedMarker(String player, String marker) throws IOException {
      Path playerFile = this.server.getWorldPath(LevelResource.PLAYER_DATA_DIR).resolve(UUID.fromString(player) + ".dat");
      if (!Files.isRegularFile(playerFile, new LinkOption[0])) {
         return false;
      }

      CompoundTag nbt = NbtIo.readCompressed(playerFile, NbtAccounter.unlimitedHeap());
      return P.getListOrEmpty(nbt, "Tags").stream().anyMatch(tag -> ((String)P.asString(tag).orElse("")).equals(marker));
   }

   private void load() throws IOException {
      if (!Files.exists(this.path, new LinkOption[0])) {
         this.state = new AuctionStore.State();
      } else {
         AuctionStore.FileData file = (AuctionStore.FileData)JSON.fromJson(Files.readString(this.path), AuctionStore.FileData.class);
         if (file != null && file.schema() == 1 && file.state() != null) {
            AuctionStore.State recovered = file.state();
            if (file.pending() != null && file.bankPending() != null) {
               throw new IOException("Conflicting auction journals");
            }

            if (file.bankPending() != null) {
               AuctionStore.BankPending pending = file.bankPending();
               if (Hombrosafio.instance().auctionBankTransactionSaved(UUID.fromString(pending.player()), pending.marker())) {
                  recovered = pending.after();
               }

               this.validate(recovered);
               this.write(new AuctionStore.FileData(1, recovered, null));
               System.out.println("[AH] Se recuperó la liquidación bancaria de una subasta.");
            }

            if (file.pending() != null) {
               AuctionStore.Pending pending = file.pending();
               if (this.savedMarker(pending.player(), pending.marker())) {
                  recovered = pending.after();
               }

               this.validate(recovered);
               this.write(new AuctionStore.FileData(1, recovered, null));
               System.out.println("[AH] Se recuperó una transacción interrumpida con el guardado del jugador.");
            }

            this.validate(recovered);
            this.state = recovered;
         } else {
            throw new IOException("Invalid AH schema");
         }
      }
   }

   private void validate(AuctionStore.State value) throws IOException {
      if (value != null && value.listings != null && value.proceeds != null && value.inbox != null) {
         for (Entry<String, AuctionStore.Listing> entry : value.listings.entrySet()) {
            AuctionStore.Listing listing = (AuctionStore.Listing)entry.getValue();
            UUID.fromString(listing.seller());
            if (!((String)entry.getKey()).equals(listing.id())
               || listing.price() < 1L
               || listing.price() > 1000000000L
               || this.decode(listing.item()).isEmpty()) {
               throw new IOException("Invalid listing");
            }
         }

         for (Long amount : value.proceeds.values()) {
            if (amount == null || amount < 0L) {
               throw new IOException("Invalid proceeds");
            }
         }

         for (List<String> items : value.inbox.values()) {
            for (String item : items) {
               if (this.decode(item).isEmpty()) {
                  throw new IOException("Invalid inbox item");
               }
            }
         }

         if (value.auctionHistory == null) {
            throw new IOException("Invalid auction history");
         }

         if (value.gulagHistory == null) {
            throw new IOException("Invalid gulag betting history");
         }

         if (value.gulagPool != null) {
            GulagBets.validate(value.gulagPool);
         }

         if (value.auction != null) {
            AuctionStore.LiveAuction auction = value.auction;
            UUID.fromString(auction.id());
            UUID.fromString(auction.host());
            if (auction.initial() < 1L
               || auction.price() < auction.initial()
               || auction.price() > 1000000000L
               || auction.bids() < 0
               || auction.leader() == null
               || auction.leaderName() == null) {
               throw new IOException("Invalid active auction");
            }

            if (!auction.leader().isEmpty()) {
               UUID.fromString(auction.leader());
            }

            if (auction.leader().isEmpty() != (auction.bids() == 0) || auction.bids() == 0 && auction.price() != auction.initial()) {
               throw new IOException("Invalid auction leader");
            }
         }
      } else {
         throw new IOException("Incomplete AH file");
      }
   }

   private void write(AuctionStore.FileData data) throws IOException {
      Files.createDirectories(this.path.getParent(), new FileAttribute[0]);
      Path temporary = this.path.resolveSibling(this.path.getFileName() + ".tmp");
      byte[] bytes = JSON.toJson(data).getBytes(StandardCharsets.UTF_8);
      FileChannel channel = FileChannel.open(
         temporary, new OpenOption[]{StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE}
      );

      try {
         ByteBuffer buffer = ByteBuffer.wrap(bytes);

         while (buffer.hasRemaining()) {
            channel.write(buffer);
         }

         channel.force(true);
      } catch (Throwable var8) {
         if (channel != null) {
            try {
               channel.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }
         }

         throw var8;
      }

      if (channel != null) {
         channel.close();
      }

      Files.move(temporary, this.path, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});
   }

   public void change(AuctionStore.State next) {
      this.check();

      try {
         this.write(new AuctionStore.FileData(1, next, null));
         this.state = next;
      } catch (IOException e) {
         throw new IllegalStateException("No se pudo guardar el mercado. No se completó la operación.", e);
      }
   }

   public void transact(ServerPlayer player, List<ItemStack> nextInventory, AuctionStore.State next) {
      this.check();
      List<ItemStack> before = inventory(player);
      String marker = "hs_ah_tx_" + UUID.randomUUID();

      try {
         this.write(new AuctionStore.FileData(1, this.state, new AuctionStore.Pending(player.getUUID().toString(), marker, next)));
      } catch (IOException e) {
         throw new IllegalStateException("No se pudo preparar el guardado. No se movieron objetos.", e);
      }

      HashSet<String> oldMarkers = new HashSet();

      for (String tag : P.entityTags(player)) {
         if (tag.startsWith("hs_ah_tx_")) {
            oldMarkers.add(tag);
         }
      }

      try {
         apply(player, nextInventory);
         P.entityTags(player).removeAll(oldMarkers);
         P.entityTags(player).add(marker);
         this.server.getPlayerList().save(player);
         if (!this.savedMarker(player.getUUID().toString(), marker)) {
            throw new IOException("Vanilla player save did not commit");
         }

         this.write(new AuctionStore.FileData(1, next, null));
         this.state = next;
      } catch (Exception e) {
         try {
            boolean committed = this.savedMarker(player.getUUID().toString(), marker);
            if (!committed) {
               apply(player, before);
               P.entityTags(player).remove(marker);
               P.entityTags(player).addAll(oldMarkers);
            }

            this.load();
            if (committed) {
               return;
            }
         } catch (Exception recovery) {
            this.failed = true;
            e.addSuppressed(recovery);
         }

         throw new IllegalStateException("La operación no pudo guardarse; el mercado conservó su registro de recuperación.", e);
      }
   }

   public void settleBank(UUID winner, Map<UUID, SafeFunds> balances, AuctionStore.State next) {
      this.check();
      String marker = UUID.randomUUID().toString();
      Hombrosafio main = Hombrosafio.instance();

      try {
         this.write(new AuctionStore.FileData(1, this.state, null, new AuctionStore.BankPending(winner.toString(), marker, next)));
      } catch (IOException e) {
         throw new IllegalStateException("No se pudo preparar el cobro; la subasta sigue abierta.", e);
      }

      try {
         main.settleAuctionAccounts(balances, winner, marker);
         if (!main.auctionBankTransactionSaved(winner, marker)) {
            throw new IOException("Bank save did not commit");
         }

         this.write(new AuctionStore.FileData(1, next, null));
         this.state = next;
      } catch (Exception e) {
         try {
            boolean committed = main.auctionBankTransactionSaved(winner, marker);
            this.load();
            if (committed) {
               return;
            }
         } catch (Exception recovery) {
            this.failed = true;
            e.addSuppressed(recovery);
         }

         throw new IllegalStateException("No se pudo completar la liquidación. Se conservó el registro para recuperarla.", e);
      }
   }

   public record AuctionResult(String id, String winner, String name, long price, String outcome, long closedAt) {
   }

   public record BankPending(String player, String marker, AuctionStore.State after) {
   }

   public record FileData(int schema, AuctionStore.State state, AuctionStore.Pending pending, AuctionStore.BankPending bankPending) {
      public FileData(int schema, AuctionStore.State state, AuctionStore.Pending pending) {
         this(schema, state, pending, null);
      }
   }

   public record Listing(String id, String seller, String name, String item, long price, long expires) {
   }

   public record LiveAuction(String id, String host, String hostName, long initial, long price, String leader, String leaderName, int bids, long startedAt) {
   }

   public record Pending(String player, String marker, AuctionStore.State after) {
   }

   public static final class State {
      public Map<String, AuctionStore.Listing> listings = new LinkedHashMap();
      public Map<String, Long> proceeds = new LinkedHashMap();
      public Map<String, List<String>> inbox = new LinkedHashMap();
      public AuctionStore.LiveAuction auction;
      public List<AuctionStore.AuctionResult> auctionHistory = new ArrayList();
      public Pool gulagPool;
      public List<Result> gulagHistory = new ArrayList();

      public AuctionStore.State copy() {
         return (AuctionStore.State)AuctionStore.JSON.fromJson(AuctionStore.JSON.toJson(this), AuctionStore.State.class);
      }
   }
}
