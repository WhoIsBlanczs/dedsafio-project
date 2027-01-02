package ar.hombrosafio;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record PinChestSubmitPayload(UUID session, String pin, boolean cancel) implements CustomPacketPayload {
   public static final Type<PinChestSubmitPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "pin_chest_submit"));
   public static final StreamCodec<RegistryFriendlyByteBuf, PinChestSubmitPayload> CODEC = StreamCodec.of((buf, v) -> {
      buf.writeUUID(v.session);
      buf.writeUtf(v.pin, 8);
      buf.writeBoolean(v.cancel);
   }, buf -> new PinChestSubmitPayload(buf.readUUID(), buf.readUtf(8), buf.readBoolean()));

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
