package ar.hombrosafio.limbo;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

public final class LimboData extends ar.hombrosafio.compat.SavedData26 {
   public static final Codec<LimboData> CODEC = RecordCodecBuilder.create(
      i -> i.group(
            Codec.BOOL.optionalFieldOf("doors_open", false).forGetter(d -> d.open),
            BlockPos.CODEC.optionalFieldOf("mountain_return").forGetter(d -> Optional.ofNullable(d.returnPos))
         )
         .apply(i, LimboData::new)
   );
   public static final SavedDataType<LimboData> TYPE = new SavedDataType(Limbo.id("limbo"), LimboData::new, CODEC, DataFixTypes.LEVEL);
   private boolean open;
   private BlockPos returnPos;

   public LimboData() {
      this(false, Optional.empty());
   }

   private LimboData(boolean open, Optional<BlockPos> pos) {
      this.open = open;
      this.returnPos = (BlockPos)pos.orElse(null);
   }

   public static LimboData get(ServerLevel level) {
      return (LimboData)ar.hombrosafio.compat.P.dato(level.getDataStorage(), TYPE);
   }

   public boolean open() {
      return this.open;
   }

   public void open(boolean value) {
      this.open = value;
      this.setDirty();
   }

   public BlockPos returnPos() {
      return this.returnPos;
   }

   public void returnPos(BlockPos p) {
      this.returnPos = p.immutable();
      this.setDirty();
   }
}
