package ar.hombrosafio.compat;
import net.minecraft.core.HolderLookup; import net.minecraft.nbt.CompoundTag; public final class TagValueInput { public static ValueInput create(Object problemas, HolderLookup.Provider r, CompoundTag t) { return new ValueInput(t, r); } }
