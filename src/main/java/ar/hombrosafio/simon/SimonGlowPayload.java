package ar.hombrosafio.simon;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record SimonGlowPayload(List<UUID> players) implements CustomPacketPayload {
   public static final Type<SimonGlowPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "simon_glow"));
   public static final StreamCodec<RegistryFriendlyByteBuf, SimonGlowPayload> CODEC = StreamCodec.composite(
      UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.collection(ArrayList::new)), SimonGlowPayload::players, SimonGlowPayload::new
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
