package ar.hombrosafio.compat;
import com.mojang.serialization.Codec; import java.util.function.Supplier; import net.minecraft.nbt.*; import net.minecraft.resources.*; import net.minecraft.util.datafix.DataFixTypes; import net.minecraft.world.level.saveddata.SavedData;
public record SavedDataType<T extends SavedData26>(ResourceLocation id, Supplier<T> nuevo, Codec<T> codec, DataFixTypes fix) {
    public String archivo() { return id.getNamespace() + "_" + id.getPath().replace((char) 47, (char) 95); }
    private T con(T t) { t.tipo = this; return t; }
    public SavedData.Factory<T> fabrica() { return new SavedData.Factory<>(() -> con(nuevo.get()), (n, r) -> con(codec.parse(r.createSerializationContext(NbtOps.INSTANCE), n.get("datos")).getOrThrow()), null); } }
