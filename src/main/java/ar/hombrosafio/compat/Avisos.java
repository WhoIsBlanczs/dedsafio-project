package ar.hombrosafio.compat;
/** Avisos de setBlock que trae la 26.3 y la 1.21.1 no: 256 = no soltar lo guardado, 512 = no llamar a onPlace. */
public final class Avisos { private static final ThreadLocal<Integer> AHORA = ThreadLocal.withInitial(() -> 0); public static int pon(int f) { int a = AHORA.get(); AHORA.set(f); return a; } public static boolean sinPoner() { return (AHORA.get() & 512) != 0; } private Avisos() { } }
