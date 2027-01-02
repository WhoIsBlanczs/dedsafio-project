package ar.hombrosafio.compat;
import com.mojang.serialization.Codec; import net.minecraft.core.HolderLookup; import net.minecraft.nbt.*;
public class ValueOutput { final CompoundTag t; final HolderLookup.Provider r;
    public ValueOutput(CompoundTag t, HolderLookup.Provider r) { this.t = t; this.r = r; } public CompoundTag tag() { return t; } public HolderLookup.Provider lookup() { return r; }
    public void putInt(String k, int v) { t.putInt(k, v); } public void putLong(String k, long v) { t.putLong(k, v); } public void putFloat(String k, float v) { t.putFloat(k, v); } public void putDouble(String k, double v) { t.putDouble(k, v); } public void putBoolean(String k, boolean v) { t.putBoolean(k, v); } public void putString(String k, String v) { t.putString(k, v); } public void putShort(String k, short v) { t.putShort(k, v); } public void putByte(String k, byte v) { t.putByte(k, v); } public void putIntArray(String k, int[] v) { t.putIntArray(k, v); } public void discard(String k) { t.remove(k); }
    public <T> void store(String k, Codec<T> c, T v) { c.encodeStart(r.createSerializationContext(NbtOps.INSTANCE), v).result().ifPresent(x -> t.put(k, x)); } public <T> void storeNullable(String k, Codec<T> c, T v) { if (v != null) store(k, c, v); }
    public ValueOutput child(String k) { CompoundTag n = new CompoundTag(); t.put(k, n); return new ValueOutput(n, r); } }
