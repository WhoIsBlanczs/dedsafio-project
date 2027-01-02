package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.Sanctuary.Data;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents.ModifyEntries;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.Before;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;

public final class Fogatas implements ModInitializer {
   private static final int RADIO = 13;
   private static final int PEDESTAL = 9;
   private static final int SEPARADAS = 28;
   private static final String MODELO = "hs_bonfire_model_v3";
   static final List<BlockPos> todas = new ArrayList();
   private static BlockPos pide;
   private static BlockPos ritual;
   private static MinecraftServer servidor;
   private static Sanctuary santuario;
   private static BlockPos apagada;
   private static BlockPos apuntada;
   public static Item HUEVO;
   private static boolean enRitual;

   private static BlockPos cerca(Level var0, double var1, double var3, double var5, double var7) {
      if (!todas.isEmpty() && Level.OVERWORLD.equals(var0.dimension())) {
         for (BlockPos var10 : todas) {
            if (Math.abs(var3 - var10.getY()) < var7 && Math.hypot(var1 - var10.getX(), var5 - var10.getZ()) <= 13.0) {
               return var10;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static boolean near(Sanctuary var0, Level var1, double var2, double var4, double var6) {
      return !quitada(var0.heart()) && var0.near(var1, var2, var4, var6) || cerca(var1, var2, var4, var6, 8.0) != null;
   }

   private static boolean quitada(BlockPos var0) {
      return apagada != null && apagada.getX() == var0.getX() && apagada.getZ() == var0.getZ();
   }

   public static boolean encendida(Data var0) {
      return var0.ready && (apagada == null || apagada.getX() != var0.x || apagada.getZ() != var0.z);
   }

   private static void revisa(boolean var0) {
      Hombrosafio var1 = Hombrosafio.instance();
      Data var2 = var1 == null ? null : var1.sanctuaryData();
      if (servidor != null && var2 != null && santuario != null && !todas.isEmpty() && encendida(var2) && (!enRitual || ritual != null)) {
         ServerLevel var3 = servidor.overworld();
         BlockPos var4 = santuario.heart();
         if ((var0 || var3.isLoaded(var4)) && !vivaVieja(var3, var4)) {
            apagada = var4;
            quita(var3, var4);
         }
      }
   }

   private static BlockPos ultima() {
      if (servidor == null) {
         return null;
      }

      ServerLevel var0 = servidor.overworld();

      for (int var1 = todas.size() - 1; var1 >= 0; var1--) {
         BlockPos var2 = (BlockPos)todas.get(var1);
         if (viva(var0, var2)) {
            return var2;
         }

         quita(var0, var2);
      }

      return null;
   }

   public static void principal() {
      revisa(true);
      Hombrosafio var0 = Hombrosafio.instance();
      Data var1 = var0 == null ? null : var0.sanctuaryData();
      pide = var1 != null && encendida(var1) ? null : ultima();
   }

   public static void prueba(ServerPlayer var0) {
      pide(var0);
      if (pide == null) {
         if (santuario == null || !near(santuario, var0.level(), var0.getX(), var0.getY(), var0.getZ())) {
            pide = ultima();
         }
      }
   }

   public static void pide(ServerPlayer var0) {
      revisa(true);
      pide = var0 == null ? null : cerca(var0.level(), var0.getX(), var0.getY(), var0.getZ(), 16.0);
   }

   public static boolean lista(Data var0) {
      return pide != null || encendida(var0);
   }

   public static boolean ocupada(Sanctuary var0) {
      return pide == null && var0.busy();
   }

   public static BlockPos llegada(Sanctuary var0) {
      return pide != null ? pide.offset(0, 0, 9) : var0.arrival();
   }

   public static void empieza() {
      ritual = pide;
   }

   public static void cuadro(int var0, int var1) {
      enRitual = var0 > 0;
      if (var0 <= 0 && var1 <= 0) {
         ritual = null;
      }
   }

   public static BlockPos corazonRitual(Sanctuary var0) {
      santuario = var0;
      return ritual != null ? ritual : var0.heart();
   }

   public static BlockPos llegadaRitual(Sanctuary var0) {
      return ritual != null ? ritual.offset(0, 0, 9) : var0.arrival();
   }

   public static boolean listaVista(Data var0) {
      return ritual != null || encendida(var0);
   }

   public static int xVista(Data var0) {
      return ritual != null ? ritual.getX() : var0.x;
   }

   public static int zVista(Data var0) {
      return ritual != null ? ritual.getZ() : var0.z;
   }

   private static boolean brasa(int var0, int var1) {
      return var0 * var0 + var1 * var1 <= 5;
   }

   private static boolean parte(BlockPos var0, BlockPos var1) {
      int var2 = var1.getX() - var0.getX();
      int var3 = var1.getY() - var0.getY();
      int var4 = var1.getZ() - var0.getZ();
      return var2 == 0 && var3 == 0 && var4 == 0 ? true : var3 == -1 && (brasa(var2, var4) || Math.abs(var2) <= 1 && var4 >= 7 && var4 <= 9);
   }

   private static boolean junto(BlockPos var0, BlockPos var1) {
      return Math.abs(var0.getY() - var1.getY()) < 34 && Math.hypot(var0.getX() - var1.getX(), var0.getZ() - var1.getZ()) < 28.0;
   }

   private static boolean viva(ServerLevel var0, BlockPos var1) {
      var0.getChunk(var1.getX() >> 4, var1.getZ() >> 4);
      return var0.getBlockState(var1).getBlock() == Blocks.CAMPFIRE;
   }

   private static boolean vivaVieja(ServerLevel var0, BlockPos var1) {
      for (byte var2 = -2; var2 <= 2; var2 += 4) {
         for (byte var3 = -2; var3 <= 2; var3 += 4) {
            var0.getChunk(var1.getX() + var2 >> 4, var1.getZ() + var3 >> 4);
         }
      }

      for (int var6 = -2; var6 <= 2; var6++) {
         for (int var7 = -2; var7 <= 2; var7++) {
            for (int var4 = -1; var4 <= 2; var4++) {
               BlockPos var5 = var1.offset(var6, var4, var7);
               if (var0.getBlockState(var5).getBlock() == Blocks.CAMPFIRE && !todas.contains(var5)) {
                  return true;
               }
            }
         }
      }

      return false;
   }

   static String pon(ServerLevel var0, BlockPos var1) {
      if (!Level.OVERWORLD.equals(var0.dimension())) {
         return "La fogata solo se puede poner en el mundo normal, como la del santuario.";
      }

      if (var1.getY() - 1 >= P.getMinY(var0) && var1.getY() + 9 <= P.getMaxY(var0)) {
         for (BlockPos var3 : List.copyOf(todas)) {
            if (junto(var3, var1)) {
               if (viva(var0, var3)) {
                  return "Demasiado cerca de otra fogata: deja al menos 28 bloques, o quita esa con la llave de limpieza (/llave).";
               }

               quita(var0, var3);
            }
         }

         Hombrosafio var8 = Hombrosafio.instance();
         Data var9 = var8 == null ? null : var8.sanctuaryData();
         BlockPos var4 = var9 != null && santuario != null && encendida(var9) ? santuario.heart() : null;
         if (var4 != null && junto(var4, var1)) {
            if (enRitual && ritual == null) {
               return "Hay un ritual en marcha en la fogata del santuario: espera a que termine.";
            }

            if (vivaVieja(var0, var4)) {
               return "La fogata del santuario está muy cerca, en "
                  + var4.getX()
                  + " "
                  + var4.getY()
                  + " "
                  + var4.getZ()
                  + ". Quítala con la llave de limpieza (/llave) o deja 28 bloques.";
            }

            apagada = var4;
            quita(var0, var4);
         }

         for (int var5 = -2; var5 <= 2; var5++) {
            for (int var6 = -2; var6 <= 9; var6++) {
               for (int var7 = -1; var7 <= 1; var7++) {
                  if ((brasa(var5, var6) || Math.abs(var5) <= 1 && var6 >= 7) && var0.getBlockEntity(var1.offset(var5, var7, var6)) != null) {
                     return "Hay un cofre u otro bloque con cosas dentro donde va la fogata o su pedestal.";
                  }
               }
            }
         }

         for (int var10 = -2; var10 <= 2; var10++) {
            for (int var12 = -2; var12 <= 2; var12++) {
               if (brasa(var10, var12)) {
                  bloque(var0, var1.offset(var10, -1, var12), Blocks.COAL_BLOCK);
                  bloque(var0, var1.offset(var10, 0, var12), Blocks.AIR);
               }
            }
         }

         bloque(var0, var1, Blocks.CAMPFIRE);
         BonfireModel.place(var0, var1);

         for (int var11 = -1; var11 <= 1; var11++) {
            for (int var13 = 7; var13 <= 9; var13++) {
               bloque(var0, var1.offset(var11, -1, var13), Blocks.MOSSY_COBBLESTONE);
               bloque(var0, var1.offset(var11, 0, var13), Blocks.AIR);
               bloque(var0, var1.offset(var11, 1, var13), Blocks.AIR);
            }
         }

         todas.add(new BlockPos(var1.getX(), var1.getY(), var1.getZ()));
         var0.playSound(null, var1, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 0.8F);
         guarda();
         cuenta();
         return null;
      } else {
         return "Aquí no cabe la fogata.";
      }
   }

   private static void bloque(ServerLevel var0, BlockPos var1, Block var2) {
      var0.setBlock(var1, var2.defaultBlockState(), 2);
   }

   private static void quita(ServerLevel var0, BlockPos var1) {
      todas.remove(var1);

      for (Object var3 : var0.getEntitiesOfClass(Display.class, new AABB(var1).inflate(10.0))) {
         Display var4 = (Display)var3;
         if (P.entityTags(var4).contains("hs_bonfire_model_v3")) {
            var4.discard();
         }
      }

      guarda();
      cuenta();
   }

   private static BlockPos original() {
      Hombrosafio var0 = Hombrosafio.instance();
      Data var1 = var0 == null ? null : var0.sanctuaryData();
      return var1 != null && santuario != null && encendida(var1) ? santuario.heart() : null;
   }

   private static List<BlockPos> conOriginal() {
      ArrayList var0 = new ArrayList(todas);
      BlockPos var1 = original();
      if (var1 != null) {
         var0.add(var1);
      }

      return var0;
   }

   public static double rayo(Level var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13) {
      apuntada = null;
      if (!Level.OVERWORLD.equals(var0.dimension())) {
         return -1.0;
      }

      List var15 = conOriginal();
      if (!var15.isEmpty()) {
         for (double var16 = 0.0; var16 <= var13; var16 += 0.2) {
            for (BlockPos var19 : (Iterable<BlockPos>)(Object)var15) {
               double var20 = var1 + var7 * var16 - var19.getX() - 0.5;
               double var22 = var3 + var9 * var16 - var19.getY();
               double var24 = var5 + var11 * var16 - var19.getZ() - 0.5;
               if (!(var22 < -0.6) && !(var22 > 8.0) && !(Math.hypot(var20, var24) > 2.7 - 0.2 * Math.max(0.0, var22))) {
                  apuntada = var19;
                  return var16;
               }
            }
         }
      }

      return -1.0;
   }

   public static String quitaApuntada(ServerLevel var0) {
      return apuntada == null ? "Ahí ya no hay fogata." : fuera(var0, apuntada);
   }

   public static int cercanas(ServerLevel var0, double var1, double var3, double var5, double var7, boolean var9) {
      int var10 = 0;
      if (Level.OVERWORLD.equals(var0.dimension())) {
         for (BlockPos var12 : conOriginal()) {
            if (Math.abs(var3 - var12.getY()) <= var7 && Math.hypot(var1 - var12.getX(), var5 - var12.getZ()) <= var7 && (!var9 || fuera(var0, var12) == null)) {
               var10++;
            }
         }
      }

      return var10;
   }

   private static String fuera(ServerLevel var0, BlockPos var1) {
      boolean var2 = todas.contains(var1);
      if (ritual != null ? !ritual.equals(var1) : var2 || !enRitual) {
         var0.getChunk(var1.getX() >> 4, var1.getZ() >> 4);
         if (var2) {
            if (viva(var0, var1)) {
               bloque(var0, var1, Blocks.AIR);
            }
         } else {
            for (int var3 = -2; var3 <= 2; var3++) {
               for (int var4 = -2; var4 <= 2; var4++) {
                  for (int var5 = -1; var5 <= 2; var5++) {
                     BlockPos var6 = var1.offset(var3, var5, var4);
                     if (var0.getBlockState(var6).getBlock() == Blocks.CAMPFIRE && !todas.contains(var6)) {
                        bloque(var0, var6, Blocks.AIR);
                     }
                  }
               }
            }
         }

         BlockState var8 = suelo(var0, var1);

         for (int var9 = -2; var9 <= 2; var9++) {
            for (int var10 = -2; var10 <= 9; var10++) {
               BlockPos var11 = var1.offset(var9, -1, var10);
               Block var7 = var0.getBlockState(var11).getBlock();
               if (brasa(var9, var10) && var7 == Blocks.COAL_BLOCK || var2 && Math.abs(var9) <= 1 && var10 >= 7 && var7 == Blocks.MOSSY_COBBLESTONE) {
                  var0.setBlock(var11, var8, 2);
               }
            }
         }

         if (!var2) {
            apagada = var1;
         }

         quita(var0, var1);
         return null;
      } else {
         return "Hay un ritual en marcha: espera a que termine.";
      }
   }

   private static BlockState suelo(ServerLevel var0, BlockPos var1) {
      HashMap<BlockState, Integer> var2 = new HashMap<>();
      BlockState var3 = Blocks.DIRT.defaultBlockState();
      int var4 = 0;

      for (int var5 = -4; var5 <= 4; var5++) {
         for (int var6 = -4; var6 <= 4; var6++) {
            BlockPos var7 = var1.offset(var5, -1, var6);
            if (!brasa(var5, var6) && !var0.isEmptyBlock(var7) && var0.isEmptyBlock(var1.offset(var5, 0, var6)) && var0.getBlockEntity(var7) == null) {
               BlockState var8 = var0.getBlockState(var7);
               int var9 = (Integer)var2.merge(var8, 1, Integer::sum);
               if (var9 > var4) {
                  var4 = var9;
                  var3 = var8;
               }
            }
         }
      }

      return var3;
   }

   private static void tick(MinecraftServer var0) {
      int var1 = var0.getTickCount();
      if (var1 % 40 == 0) {
         revisa(false);
      }

      if (apagada != null && var1 % 40 == 0) {
         ServerLevel var2 = var0.overworld();
         if (var2.isLoaded(apagada) && vivaVieja(var2, apagada)) {
            apagada = null;
            guarda();
         }
      }

      if (!todas.isEmpty() && var1 % 10 == 0) {
         ServerLevel var8 = var0.overworld();

         for (BlockPos var4 : List.copyOf(todas)) {
            boolean var5 = false;

            for (ServerPlayer var7 : var8.players()) {
               if (Math.hypot(var7.getX() - var4.getX(), var7.getZ() - var4.getZ()) < 48.0) {
                  var5 = true;
               }
            }

            if (var5 && var8.isLoaded(var4)) {
               if (var8.getBlockState(var4).getBlock() != Blocks.CAMPFIRE) {
                  quita(var8, var4);
               } else if (!var4.equals(ritual)) {
                  var8.sendParticles(ParticleTypes.FLAME, var4.getX() + 0.5, var4.getY() + 2, var4.getZ() + 0.5, 18, 1.5, 1.0, 1.5, 0.025);
                  var8.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, var4.getX() + 0.5, var4.getY() + 6, var4.getZ() + 0.5, 4, 0.8, 1.0, 0.8, 0.02);
               }
            }
         }
      }
   }

   private static boolean rompe(Level var0, Player var1, BlockPos var2) {
      if (!var0.isClientSide() && Level.OVERWORLD.equals(var0.dimension())) {
         for (BlockPos var4 : List.copyOf(todas)) {
            if (parte(var4, var2)) {
               if (!SpawnProtection.isOp(var1)) {
                  if (var1 instanceof ServerPlayer var5) {
                     P.sendOverlayMessage(var5, Component.literal("§cLa fogata está protegida."));
                  }

                  return false;
               }

               if (var4.equals(var2)) {
                  quita((ServerLevel)var0, var4);
               }

               return true;
            }
         }

         return true;
      } else {
         return true;
      }
   }

   private static Path archivo() {
      return servidor.getWorldPath(LevelResource.ROOT).resolve("micosafio_fogatas.txt");
   }

   private static void guarda() {
      if (servidor != null) {
         StringBuilder var0 = new StringBuilder();

         for (BlockPos var2 : todas) {
            var0.append(var2.getX()).append(' ').append(var2.getY()).append(' ').append(var2.getZ()).append('\n');
         }

         if (apagada != null) {
            var0.append("santuario ").append(apagada.getX()).append(' ').append(apagada.getY()).append(' ').append(apagada.getZ()).append('\n');
         }

         try {
            Files.writeString(archivo(), var0.toString(), StandardCharsets.UTF_8, new OpenOption[0]);
         } catch (IOException var3) {
            System.err.println("[Micosafio] No se pudieron guardar las fogatas: " + var3);
         }
      }
   }

   private static void lee(MinecraftServer var0) {
      servidor = var0;
      todas.clear();
      apuntada = null;
      apagada = null;
      ritual = null;
      pide = null;
      santuario = null;
      enRitual = false;

      try {
         if (!Files.exists(archivo(), new LinkOption[0])) {
            return;
         }

         for (String var2 : Files.readAllLines(archivo(), StandardCharsets.UTF_8)) {
            String[] var3 = var2.trim().split(" ");
            if (var3.length == 4) {
               apagada = new BlockPos(Integer.parseInt(var3[1]), Integer.parseInt(var3[2]), Integer.parseInt(var3[3]));
            }

            if (var3.length == 3) {
               todas.add(new BlockPos(Integer.parseInt(var3[0]), Integer.parseInt(var3[1]), Integer.parseInt(var3[2])));
            }
         }
      } catch (IOException | RuntimeException var4) {
         System.err.println("[Micosafio] No se pudieron leer las fogatas: " + var4);
      }
   }

   private static void cuenta() {
      if (servidor != null) {
         for (ServerPlayer var1 : servidor.getPlayerList().getPlayers()) {
            manda(var1);
         }
      }
   }

   private static void manda(ServerPlayer var0) {
      if (ServerPlayNetworking.canSend(var0, FogatasPayload.TYPE)) {
         ServerPlayNetworking.send(var0, new FogatasPayload(List.copyOf(todas)));
      }
   }

   public void onInitialize() {
      ResourceKey var1 = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("hombrosafio", "fogata_spawn_egg"));
      HUEVO = (Item)Registry.register(BuiltInRegistries.ITEM, var1, new Fogatas.Huevo(new Properties()));
      ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register((ModifyEntries)var0 -> var0.accept(HUEVO));
      PayloadTypeRegistry.playS2C().register(FogatasPayload.TYPE, FogatasPayload.CODEC);
      ServerLifecycleEvents.SERVER_STARTED.register(Fogatas::lee);
      ServerTickEvents.END_SERVER_TICK.register(Fogatas::tick);
      ServerPlayConnectionEvents.JOIN.register((Join)(var0, var1x, var2) -> manda(var0.getPlayer()));
      PlayerBlockBreakEvents.BEFORE.register((Before)(var0, var1x, var2, var3, var4) -> rompe(var0, var1x, var2));
   }

   private static final class Huevo extends Item {
      Huevo(Properties var1) {
         super(var1);
      }

      public InteractionResult useOn(UseOnContext var1) {
         Level var2 = var1.getLevel();
         if (var2.isClientSide()) {
            return InteractionResult.SUCCESS;
         }

         if (var1.getPlayer() instanceof ServerPlayer var3) {
            String var5 = Fogatas.pon((ServerLevel)var2, var1.getClickedPos().relative(var1.getClickedFace()));
            if (var5 != null) {
               var3.sendSystemMessage(Component.literal("§c" + var5));
               return InteractionResult.FAIL;
            } else {
               var1.getItemInHand().consume(1, var3);
               return InteractionResult.SUCCESS;
            }
         } else {
            return InteractionResult.FAIL;
         }
      }
   }
}
