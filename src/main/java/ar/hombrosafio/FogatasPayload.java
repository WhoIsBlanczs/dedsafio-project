package ar.hombrosafio;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record FogatasPayload(List<BlockPos> sitios) implements CustomPacketPayload {
   public static final Type<FogatasPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "fogatas"));
   public static final StreamCodec<RegistryFriendlyByteBuf, FogatasPayload> CODEC = new StreamCodec<RegistryFriendlyByteBuf, FogatasPayload>() {
      public FogatasPayload decode(RegistryFriendlyByteBuf var1) {
         RegistryFriendlyByteBuf var2 = var1;
         ArrayList var3 = new ArrayList();

         for (int var4 = var2.readInt(); var4 > 0; var4--) {
            int var5 = var2.readInt();
            int var6 = var2.readInt();
            int var7 = var2.readInt();
            var3.add(new BlockPos(var5, var6, var7));
         }

         return new FogatasPayload(var3);
      }

      public void encode(RegistryFriendlyByteBuf var1, FogatasPayload var2) {
         RegistryFriendlyByteBuf var3 = var1;
         var3.writeInt(var2.sitios.size());

         for (BlockPos var5 : var2.sitios) {
            var3.writeInt(var5.getX());
            var3.writeInt(var5.getY());
            var3.writeInt(var5.getZ());
         }
      }
   };

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
