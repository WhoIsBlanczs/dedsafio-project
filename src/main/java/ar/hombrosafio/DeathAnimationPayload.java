package ar.hombrosafio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record DeathAnimationPayload(String playerName, String deathMessage) implements CustomPacketPayload {
   public static final Type<DeathAnimationPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "death_animation"));
   public static final StreamCodec<RegistryFriendlyByteBuf, DeathAnimationPayload> CODEC = StreamCodec.of((buf, v) -> {
      buf.writeUtf(v.playerName != null ? v.playerName : "", 64);
      buf.writeUtf(v.deathMessage != null ? v.deathMessage : "", 256);
   }, buf -> new DeathAnimationPayload(buf.readUtf(64), buf.readUtf(256)));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
