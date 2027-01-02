import java.lang.reflect.*;import java.nio.file.*;import java.util.*;
/** Lista metodos del mod que no sobrescriben nada aunque la clase herede de fuera (posibles metodos muertos tras el cambio de version). */
public class Revisa { public static void main(String[] a) throws Exception {
  Path r = Path.of(a[0]); List<String> cs = new ArrayList<>(); try (var s = Files.walk(r)) { s.filter(p -> p.toString().endsWith(".class")).forEach(p -> cs.add(r.relativize(p).toString().replace('/', '.').replaceAll("\\.class$", ""))); }
  Collections.sort(cs); ClassLoader l = Revisa.class.getClassLoader();
  for (String n : cs) { if (n.contains(".compat.") || n.contains(".mixin")) continue; try { Class<?> c = Class.forName(n, false, l); if (c.isInterface() || c.isEnum() || c.isRecord()) continue; Set<Class<?>> up = new LinkedHashSet<>(); sube(c.getSuperclass(), up); for (Class<?> i : c.getInterfaces()) sube(i, up); if (up.stream().allMatch(x -> x == Object.class || mod(x))) continue;
    for (Method m : c.getDeclaredMethods()) { int f = m.getModifiers(); if (Modifier.isStatic(f) || Modifier.isPrivate(f) || m.isSynthetic()) continue; boolean ok = false; for (Class<?> u : up) for (Method q : u.getDeclaredMethods()) if (q.getName().equals(m.getName()) && Arrays.equals(q.getParameterTypes(), m.getParameterTypes())) { ok = true; }
      if (!ok) System.out.println(n + " " + m.getName() + " " + m.getParameterCount()); } } catch (Throwable t) { System.out.println("!! " + n + " " + t); } } }
  static boolean mod(Class<?> x) { String n = x.getName(); return n.startsWith("ar.hombrosafio") || n.startsWith("com.nahuel") || n.startsWith("com.alvaro"); }
  static void sube(Class<?> c, Set<Class<?>> s) { if (c == null || !s.add(c)) return; sube(c.getSuperclass(), s); for (Class<?> i : c.getInterfaces()) sube(i, s); } }
