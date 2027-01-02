package ar.hombrosafio;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record TotemActivationPayload() implements CustomPacketPayload {
   public static final Type<TotemActivationPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "inventory_totem_activation"));
   public static final StreamCodec<RegistryFriendlyByteBuf, TotemActivationPayload> CODEC = StreamCodec.unit(new TotemActivationPayload());

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
