package ar.hombrosafio.jurasico;

import ar.hombrosafio.compat.P;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

public final class QueenArenaSnapshot {
   private static Path path(ServerLevel level, String id, ChunkPos chunk) {
      UUID.fromString(id);
      return level.getServer()
         .getWorldPath(LevelResource.ROOT)
         .resolve("hombrosafio/queen-arena-snapshots")
         .resolve(id)
         .resolve("c_" + chunk.x + "_" + chunk.z + ".nbt");
   }

   public static boolean exists(ServerLevel level, String id, ChunkPos chunk) {
      return !id.isEmpty() && Files.exists(path(level, id, chunk), new LinkOption[0]);
   }

   public static void capture(ServerLevel level, BlockPos center, String id, ChunkPos chunk) {
      if (exists(level, id, chunk)) {
         read(level, center, id, chunk);
      } else {
         int min = QueenArena.minY(center);
         int height = 138;
         LinkedHashMap<BlockState, Integer> palette = new LinkedHashMap();
         palette.put(Blocks.AIR.defaultBlockState(), 0);
         int[] states = new int[256 * height];
         MutableBlockPos p = new MutableBlockPos();

         for (int column = 0; column < 256; column++) {
            int x = chunk.getMinBlockX() + column % 16;
            int z = chunk.getMinBlockZ() + column / 16;
            if (!(Math.hypot(x - center.getX(), z - center.getZ()) > 90.0)) {
               for (int y = 0; y < height; y++) {
                  p.set(x, min + y, z);
                  BlockState state = level.getBlockState(p);
                  if (state.hasBlockEntity()) {
                     throw new IllegalArgumentException("La copia se detuvo para conservar el bloque con datos en " + p.toShortString());
                  }

                  states[column * height + y] = (Integer)palette.computeIfAbsent(state, s -> palette.size());
               }
            }
         }

         CompoundTag tag = new CompoundTag();
         tag.putInt("Version", 1);
         tag.putLong("Seed", level.getSeed());
         tag.putString("Dimension", level.dimension().location().toString());
         tag.putIntArray("Center", new int[]{center.getX(), center.getY(), center.getZ()});
         tag.putIntArray("Chunk", new int[]{chunk.x, chunk.z});
         tag.putInt("MinY", min);
         ListTag list = new ListTag();
         palette.keySet().forEach(s -> list.add(NbtUtils.writeBlockState(s)));
         tag.put("Palette", list);
         tag.putIntArray("States", states);
         Path file = path(level, id, chunk);
         Path temp = file.resolveSibling(file.getFileName() + ".tmp");

         try {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            NbtIo.writeCompressed(tag, temp);

            try {
               Files.move(temp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE});
            } catch (AtomicMoveNotSupportedException e) {
               Files.move(temp, file, new CopyOption[0]);
            }
         } catch (Exception e) {
            throw new IllegalStateException("No se pudo guardar la copia del chunk " + chunk, e);
         }
      }
   }

   public static QueenArenaSnapshot.Contents read(ServerLevel level, BlockPos center, String id, ChunkPos chunk) {
      try {
         CompoundTag d = NbtIo.readCompressed(path(level, id, chunk), NbtAccounter.create(16777216L));
         if (P.getIntOr(d, "Version", 0) == 1
            && P.getLongOr(d, "Seed", 0L) == level.getSeed()
            && P.getStringOr(d, "Dimension", "").equals(level.dimension().location().toString())
            && Arrays.equals((int[])d.getIntArray("Center").orElseThrow(), new int[]{center.getX(), center.getY(), center.getZ()})
            && Arrays.equals((int[])d.getIntArray("Chunk").orElseThrow(), new int[]{chunk.x, chunk.z})
            && P.getIntOr(d, "MinY", Integer.MIN_VALUE) == QueenArena.minY(center)) {
            ListTag entries = P.getListOrEmpty(d, "Palette");
            BlockState[] palette = new BlockState[entries.size()];
            int n = 0;

            for (Tag entry : entries) {
               if (!(entry instanceof CompoundTag tag)) {
                  throw new IllegalStateException("Paleta inválida");
               }

               ResourceLocation name = ResourceLocation.parse(P.getStringOr(tag, "id", ""));
               if (!BuiltInRegistries.BLOCK.containsKey(name)) {
                  throw new IllegalStateException("Falta el bloque " + name);
               }

               palette[n++] = NbtUtils.readBlockState(level.registryAccess().lookupOrThrow(Registries.BLOCK), tag);
            }

            int[] indices = (int[])d.getIntArray("States").orElseThrow();
            if (indices.length == 35328 && palette.length != 0) {
               for (int i : indices) {
                  if (i < 0 || i >= palette.length) {
                     throw new IllegalStateException("Índice inválido");
                  }
               }

               return new QueenArenaSnapshot.Contents(palette, indices);
            } else {
               throw new IllegalStateException("Copia incompleta");
            }
         } else {
            throw new IllegalStateException("La copia pertenece a otra ubicación");
         }
      } catch (Exception e) {
         throw new IllegalStateException("No se pudo leer la copia del chunk " + chunk, e);
      }
   }

   private QueenArenaSnapshot() {
   }

   public record Contents(BlockState[] palette, int[] indices) {
      public BlockState state(int cell) {
         return this.palette[this.indices[cell]];
      }
   }
}
