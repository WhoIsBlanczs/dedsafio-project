package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.compat.TagValueInput;
import ar.hombrosafio.Sanctuary.Data;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.zip.GZIPInputStream;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;

public final class ImportedMountain {
   public static final int REVISION = 8;
   public static final int RADIUS = 199;
   public final int minX;
   public final int minZ;
   public final int width;
   public final int depth;
   public final int height;
   public final int heartHeight;
   private final BlockState[] palette;
   private final short[][] columns;
   private final Map<Integer, List<CompoundTag>> tiles = new HashMap();
   private static ImportedMountain instance;
   private int qx0;
   private int qy0;
   private int qz0;
   private int bw;
   private int bh;
   private int bd;
   private String[] biomeNames;
   private byte[] biomeData;

   public static ImportedMountain get() {
      if (instance == null) {
         instance = new ImportedMountain();
      }

      return instance;
   }

   private ImportedMountain() {
      try {
         InputStream raw = ImportedMountain.class.getResourceAsStream("/data/hombrosafio/mountain/montana.bin.gz");

         try {
            if (raw == null) {
               throw new IOException("Missing imported mountain");
            }

            DataInputStream in = new DataInputStream(new GZIPInputStream(raw));

            try {
               label242: {
                  if (in.readInt() != 1213418801) {
                     throw new IOException("Invalid mountain format");
                  }

                  this.minX = in.readInt();
                  this.minZ = in.readInt();
                  this.width = in.readInt();
                  this.depth = in.readInt();
                  this.height = in.readInt();
                  this.heartHeight = in.readInt();
                  if (in.readInt() == 199 && this.width == 367 && this.depth == 340 && this.height == 205) {
                     int count = in.readInt();
                     if (count >= 1 && count <= 4096) {
                        this.palette = new BlockState[count];

                        for (int i = 0; i < count; i++) {
                           this.palette[i] = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), in.readUTF(), false).blockState();
                        }

                        this.columns = new short[this.total()][];

                        for (int i = 0; i < this.total(); i++) {
                           int runs = in.readUnsignedShort();
                           if (runs > this.height) {
                              throw new IOException("Invalid column length");
                           }

                           short[] col = new short[runs * 2];
                           int sum = 0;

                           for (int j = 0; j < col.length; j += 2) {
                              int state = in.readUnsignedShort();
                              int length = in.readUnsignedShort();
                              if (state >= count || length < 1) {
                                 throw new IOException("Invalid column run");
                              }

                              col[j] = (short)state;
                              col[j + 1] = (short)length;
                              sum += length;
                           }

                           if (runs > 0 && sum != this.height) {
                              throw new IOException("Incomplete column");
                           }

                           this.columns[i] = col;
                        }

                        if (in.read() == -1) {
                           break label242;
                        }

                        throw new IOException("Unexpected trailing mountain data");
                     }

                     throw new IOException("Invalid palette");
                  }

                  throw new IOException("Invalid mountain bounds");
               }
            } catch (Throwable var16) {
               try {
                  in.close();
               } catch (Throwable var15) {
                  var16.addSuppressed(var15);
               }

               throw var16;
            }

            in.close();
            InputStream var22 = ImportedMountain.class.getResourceAsStream("/data/hombrosafio/mountain/montana_tiles.nbt.gz");

            try {
               if (var22 == null) {
                  throw new IOException("Missing mountain tile data");
               }

               CompoundTag saved = NbtIo.readCompressed(var22, NbtAccounter.create(32000000L));

               for (Tag tag : P.getListOrEmpty(saved, "tiles")) {
                  CompoundTag tile = (CompoundTag)tag;
                  int x = P.getIntOr(tile, "x", Integer.MIN_VALUE) - this.minX;
                  int z = P.getIntOr(tile, "z", Integer.MIN_VALUE) - this.minZ;
                  if (x < 0 || x >= this.width || z < 0 || z >= this.depth) {
                     throw new IOException("Tile outside mountain bounds");
                  }

                  ((List)this.tiles.computeIfAbsent(z * this.width + x, k -> new ArrayList())).add(tile);
               }
            } catch (Throwable var17) {
               if (var22 != null) {
                  try {
                     var22.close();
                  } catch (Throwable var14) {
                     var17.addSuppressed(var14);
                  }
               }

               throw var17;
            }

            if (var22 != null) {
               var22.close();
            }

            InputStream biomeStream = ImportedMountain.class.getResourceAsStream("/data/hombrosafio/mountain/montana_biomes.bin.gz");

            try {
               DataInputStream inx = new DataInputStream(new GZIPInputStream((InputStream)Objects.requireNonNull(biomeStream)));

               try {
                  if (inx.readInt() != 1213415985) {
                     throw new IOException("Invalid biome data");
                  }

                  this.qx0 = inx.readInt();
                  this.qy0 = inx.readInt();
                  this.qz0 = inx.readInt();
                  this.bw = inx.readInt();
                  this.bh = inx.readInt();
                  this.bd = inx.readInt();
                  int count = inx.readInt();
                  if (count < 1 || count > 255 || this.bw != 92 || this.bh != 52 || this.bd != 86) {
                     throw new IOException("Invalid biome bounds");
                  }

                  this.biomeNames = new String[count];

                  for (int i = 0; i < count; i++) {
                     this.biomeNames[i] = inx.readUTF();
                  }

                  this.biomeData = inx.readNBytes(this.bw * this.bh * this.bd);
                  if (this.biomeData.length != this.bw * this.bh * this.bd || inx.read() != -1) {
                     throw new IOException("Incomplete biome data");
                  }
               } catch (Throwable var18) {
                  try {
                     inx.close();
                  } catch (Throwable var13) {
                     var18.addSuppressed(var13);
                  }

                  throw var18;
               }

               inx.close();
            } catch (Throwable var19) {
               if (biomeStream != null) {
                  try {
                     biomeStream.close();
                  } catch (Throwable var12) {
                     var19.addSuppressed(var12);
                  }
               }

               throw var19;
            }

            if (biomeStream != null) {
               biomeStream.close();
            }
         } catch (Throwable var20) {
            if (raw != null) {
               try {
                  raw.close();
               } catch (Throwable var11) {
                  var20.addSuppressed(var11);
               }
            }

            throw var20;
         }

         if (raw != null) {
            raw.close();
         }
      } catch (Exception e) {
         throw new IllegalStateException("Could not read imported mountain", e);
      }
   }

   public int total() {
      return this.width * this.depth;
   }

   public boolean active(int cursor) {
      return this.columns[cursor].length > 0;
   }

   public BlockState stateAt(int x, int y, int z) {
      int ix = x - this.minX;
      int iz = z - this.minZ;
      if (ix >= 0 && ix < this.width && iz >= 0 && iz < this.depth && y >= 0 && y < this.height) {
         short[] col = this.columns[iz * this.width + ix];
         int end = 0;

         for (int i = 0; i < col.length; i += 2) {
            end += col[i + 1];
            if (y < end) {
               return this.palette[Short.toUnsignedInt(col[i])];
            }
         }

         return Blocks.AIR.defaultBlockState();
      } else {
         return Blocks.AIR.defaultBlockState();
      }
   }

   public void placeColumn(ServerLevel level, Data data, int cursor) {
      short[] col = this.columns[cursor];
      if (col.length != 0) {
         int x = data.x + cursor % this.width + this.minX;
         int z = data.z + cursor / this.width + this.minZ;
         MutableBlockPos pos = new MutableBlockPos(x, data.y, z);
         int ground = level.getHeight(Types.OCEAN_FLOOR, x, z) - 1;
         int oldTop = level.getHeight(Types.MOTION_BLOCKING, x, z) + 2;

         for (int y = Math.max(P.getMinY(level), Math.min(ground, data.y)); y < data.y; y++) {
            pos.setY(y);
            if (!level.getBlockState(pos).is(Blocks.BEDROCK)) {
               put(level, pos, Blocks.STONE.defaultBlockState());
            }
         }

         int y = data.y;

         for (int i = 0; i < col.length; i += 2) {
            BlockState state = this.palette[Short.toUnsignedInt(col[i])];

            for (int end = y + col[i + 1]; y < end; y++) {
               pos.setY(y);
               if (!level.getBlockState(pos).is(Blocks.BEDROCK)) {
                  put(level, pos, state);
               }
            }
         }

         for (; y <= Math.min(P.getMaxY(level) - 1, oldTop); y++) {
            pos.setY(y);
            if (!level.getBlockState(pos).is(Blocks.BEDROCK)) {
               put(level, pos, Blocks.AIR.defaultBlockState());
            }
         }

         for (CompoundTag saved : (List<CompoundTag>)(List)this.tiles.getOrDefault(cursor, List.of())) {
            pos.setY(data.y + P.getIntOr(saved, "y", 0));
            BlockEntity entity = level.getBlockEntity(pos);
            if (entity != null) {
               CompoundTag tag = saved.copy();
               tag.putInt("x", x);
               tag.putInt("y", pos.getY());
               tag.putInt("z", z);
               entity.loadWithComponents(tag, level.registryAccess());
               entity.setChanged();
               level.sendBlockUpdated(pos, entity.getBlockState(), entity.getBlockState(), 2);
            }
         }
      }
   }

   private static void put(ServerLevel level, BlockPos pos, BlockState state) {
      if (level.getBlockState(pos) != state) {
         level.setBlock(pos, state, 50);
      }
   }

   public void decorate(ServerLevel level, Data d) {
      BlockPos heart = new BlockPos(d.x, d.y + this.heartHeight, d.z);

      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 2; z++) {
            if (x * x + z * z <= 5) {
               level.setBlock(heart.offset(x, -1, z), Blocks.COAL_BLOCK.defaultBlockState(), 2);
               level.setBlock(heart.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
            }
         }
      }

      level.setBlock(heart, Blocks.CAMPFIRE.defaultBlockState(), 2);
      BonfireModel.place(level, heart);

      for (int x = -1; x <= 1; x++) {
         for (int z = 7; z <= 9; z++) {
            level.setBlock(heart.offset(x, -1, z), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);
            level.setBlock(heart.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(heart.offset(x, 1, z), Blocks.AIR.defaultBlockState(), 2);
         }
      }
   }

   public int biomeChunks(Data d) {
      int w = Math.floorDiv(d.x + this.minX + this.width - 1, 16) - Math.floorDiv(d.x + this.minX, 16) + 1;
      int z = Math.floorDiv(d.z + this.minZ + this.depth - 1, 16) - Math.floorDiv(d.z + this.minZ, 16) + 1;
      return w * z;
   }

   public void placeBiomes(ServerLevel level, Data d, int cursor) {
      Registry<Biome> registry = level.registryAccess().registryOrThrow(Registries.BIOME);
      ArrayList<Holder<Biome>> holders = new ArrayList();

      for (String name : this.biomeNames) {
         holders.add(registry.getHolderOrThrow(ResourceKey.create(Registries.BIOME, ResourceLocation.parse(name))));
      }

      int cw = Math.floorDiv(d.x + this.minX + this.width - 1, 16) - Math.floorDiv(d.x + this.minX, 16) + 1;
      int cx = Math.floorDiv(d.x + this.minX, 16) + cursor % cw;
      int cz = Math.floorDiv(d.z + this.minZ, 16) + cursor / cw;
      LevelChunk chunk = level.getChunk(cx, cz);
      chunk.fillBiomesFromNoise((qx, qy, qz, muestra) -> {
         int dx = qx * 4 + 2 - d.x;
         int dz = qz * 4 + 2 - d.z;
         int dy = qy * 4 + 2 - d.y;
         int ix = dx - this.minX;
         int iz = dz - this.minZ;
         if (ix >= 0 && ix < this.width && iz >= 0 && iz < this.depth && dy >= 0 && dy < this.height && this.active(iz * this.width + ix)) {
            int sx = Math.floorDiv(-540 + dx, 4) - this.qx0;
            int sy = Math.floorDiv(60 + dy, 4) - this.qy0;
            int sz = Math.floorDiv(-268 + dz, 4) - this.qz0;
            return (Holder)holders.get(Byte.toUnsignedInt(this.biomeData[(sz * this.bw + sx) * this.bh + sy]));
         } else {
            return chunk.getNoiseBiome(qx, qy, qz);
         }
      }, level.getChunkSource().randomState().sampler());
      P.markUnsaved(chunk);
      level.getChunkSource().chunkMap.resendBiomesForChunks(List.of(chunk));
   }
}
