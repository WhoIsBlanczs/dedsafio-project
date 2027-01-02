package ar.hombrosafio;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record PinChestPayload(UUID session, boolean setup, String message, boolean legacy) implements CustomPacketPayload {
   public static final Type<PinChestPayload> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("hombrosafio", "pin_chest_prompt"));
   public static final StreamCodec<RegistryFriendlyByteBuf, PinChestPayload> CODEC = StreamCodec.of((buf, v) -> {
      buf.writeUUID(v.session);
      buf.writeBoolean(v.setup);
      buf.writeUtf(v.message, 256);
      buf.writeBoolean(v.legacy);
   }, buf -> new PinChestPayload(buf.readUUID(), buf.readBoolean(), buf.readUtf(256), buf.readBoolean()));

   public PinChestPayload(UUID session, boolean setup, String message) {
      this(session, setup, message, false);
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
