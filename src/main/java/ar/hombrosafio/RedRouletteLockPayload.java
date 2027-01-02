package ar.hombrosafio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record RedRouletteLockPayload(boolean active) implements CustomPacketPayload {
   public static final Type<RedRouletteLockPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "red_roulette_lock"));
   public static final StreamCodec<RegistryFriendlyByteBuf, RedRouletteLockPayload> CODEC = StreamCodec.of(
      (buf, value) -> buf.writeBoolean(value.active()), buf -> new RedRouletteLockPayload(buf.readBoolean())
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
