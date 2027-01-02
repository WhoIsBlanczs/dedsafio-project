package ar.hombrosafio.compat;
import java.util.*; import java.util.function.*; import net.minecraft.world.item.DyeColor;
public final class ColorCollection<T> { private final Function<DyeColor, T> f; public ColorCollection(Function<DyeColor, T> f) { this.f = f; } public T pick(DyeColor d) { return f.apply(d); } public List<T> asList() { return Arrays.stream(DyeColor.values()).map(f).toList(); } public <R> ColorCollection<R> map(Function<T, R> g) { return new ColorCollection<>(d -> g.apply(f.apply(d))); } public void forEach(Consumer<T> c) { asList().forEach(c); } }
