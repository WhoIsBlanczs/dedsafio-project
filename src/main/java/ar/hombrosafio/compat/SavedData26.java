package ar.hombrosafio.compat;
import com.mojang.serialization.Codec; import net.minecraft.core.HolderLookup; import net.minecraft.nbt.*; import net.minecraft.world.level.saveddata.SavedData;
/** Datos guardados con un Codec, como en la 26.3. */
public abstract class SavedData26 extends SavedData { SavedDataType<?> tipo;
    @SuppressWarnings("unchecked") @Override public CompoundTag save(CompoundTag n, HolderLookup.Provider r) { n.put("datos", ((Codec<Object>) (Codec<?>) tipo.codec()).encodeStart(r.createSerializationContext(NbtOps.INSTANCE), this).getOrThrow()); return n; } }
