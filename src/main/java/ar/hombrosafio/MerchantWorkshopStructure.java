package ar.hombrosafio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.config.Feature;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationStub;
import net.minecraft.world.level.levelgen.structure.Structure.StructureSettings;

public final class MerchantWorkshopStructure extends Structure {
   public static final MapCodec<MerchantWorkshopStructure> CODEC = simpleCodec(MerchantWorkshopStructure::new);

   public MerchantWorkshopStructure(StructureSettings settings) {
      super(settings);
   }

   protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
      if (!context.couldValidBiomeExistOnTopOfChunkCenter()) {
         return Optional.empty();
      }

      if (!Feature.COMERCIANTES.on()) {
         return Optional.empty();
      }

      WorldgenRandom random = context.random();
      Direction direction = Plane.HORIZONTAL.getRandomDirection(random);
      int width = direction.getAxis() == Axis.Z ? 37 : 35;
      int depth = direction.getAxis() == Axis.Z ? 35 : 37;
      int x = context.chunkPos().getMinBlockX();
      int z = context.chunkPos().getMinBlockZ();
      int lowest = Integer.MAX_VALUE;
      int highest = Integer.MIN_VALUE;
      ChunkGenerator generator = context.chunkGenerator();

      for (int dx : new int[]{0, width / 2, width - 1}) {
         for (int dz : new int[]{0, depth / 2, depth - 1}) {
            int surface = generator.getFirstOccupiedHeight(x + dx, z + dz, Types.MOTION_BLOCKING_NO_LEAVES, context.heightAccessor(), context.randomState());
            if (surface < generator.getSeaLevel() - 1) {
               return Optional.empty();
            }

            NoiseColumn column = generator.getBaseColumn(x + dx, z + dz, context.heightAccessor(), context.randomState());
            if (column.getBlock(surface).isAir() || !column.getBlock(surface).getFluidState().isEmpty()) {
               return Optional.empty();
            }

            lowest = Math.min(lowest, surface);
            highest = Math.max(highest, surface);
         }
      }

      if P.getMaxY((highest - lowest <= 10 && highest + 26 - 1 <= context.heightAccessor())) {
         int floor = highest;
         int merchants = 2 + random.nextInt(4);
         long seed = random.nextLong();
         return Optional.of(
            new GenerationStub(
               new BlockPos(x + width / 2, floor, z + depth / 2),
               builder -> builder.addPiece(new MerchantWorkshopPiece(x, floor, z, direction, merchants, seed))
            )
         );
      } else {
         return Optional.empty();
      }
   }

   public StructureType<?> type() {
      return MerchantWorkshop.STRUCTURE_TYPE;
   }
}
