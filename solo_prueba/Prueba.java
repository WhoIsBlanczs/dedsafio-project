package ar.hombrosafio;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Solo para probar al compilar: genera terreno de cada dimensión y dice qué salió. No se activa en un servidor normal. */
public final class Prueba implements net.fabricmc.api.ModInitializer, net.fabricmc.fabric.api.gametest.v1.FabricGameTest {
    @net.minecraft.gametest.framework.GameTest(template = EMPTY_STRUCTURE) public void nada(net.minecraft.gametest.framework.GameTestHelper h) { h.succeed(); }
    @Override public void onInitialize() { if (Boolean.getBoolean("hombro.prueba")) arranca(); }
    static void arranca() { ServerLifecycleEvents.SERVER_STARTED.register(s -> { int mal = 0; try { for (String n : Dimensiones.TODAS.keySet()) mal += una(s, n) ? 0 : 1; } catch (Throwable t) { t.printStackTrace(); mal = 99; } System.out.println("PRUEBA FIN mal=" + mal); System.out.flush(); if (s.isDedicatedServer() || s instanceof net.minecraft.gametest.framework.GameTestServer) Runtime.getRuntime().halt(0); }); }
    private static boolean una(MinecraftServer s, String n) throws Exception {
        ServerLevel l = s.getLevel(Dimensiones.clave(n));
        if (l == null) { System.out.println("PRUEBA " + n + " NO EXISTE"); return false; }
        long t = System.nanoTime(); BlockPos c = Dimensiones.sitio(l, n); int R = n.startsWith("espacio") || n.equals("gulag") ? 1 : 7, N = (2 * R + 1) * 16, x0 = (c.getX() >> 4) - R << 4, z0 = (c.getZ() >> 4) - R << 4;
        Map<String, Integer> h = new HashMap<>(); BufferedImage im = new BufferedImage(N, N, 1); BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); long suma = 17;
        for (int x = 0; x < N; x++) for (int z = 0; z < N; z++) {
            l.getChunk(x0 + x >> 4, z0 + z >> 4); boolean visto = false; int techo = n.equals("limbo") ? 73 : n.equals("selva") ? 150 : l.getMaxBuildHeight() - 1;
            for (int y = l.getMaxBuildHeight() - 1; y >= l.getMinBuildHeight(); y--) {
                BlockState b = l.getBlockState(p.set(x0 + x, y, z0 + z)); if (b.isAir()) continue;
                String id = BuiltInRegistries.BLOCK.getKey(b.getBlock()).toString(); h.merge(id, 1, Integer::sum); suma = suma * 31 + id.hashCode() * 7L + y;
                if (!visto && y <= techo) { visto = true; int k = b.getMapColor(l, p).col; double q = .55 + .45 * Math.min(1, Math.max(0, (y - 40) / 110.0)); if ((y & 1) == 0) q *= .94; im.setRGB(x, z, (int) ((k >> 16 & 255) * q) << 16 | (int) ((k >> 8 & 255) * q) << 8 | (int) ((k & 255) * q)); }
            }
        }
        javax.imageio.ImageIO.write(im, "png", new File(System.getProperty("hombro.sal", "."), "mapa_" + n + ".png"));
        StringBuilder o = new StringBuilder(); h.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(14).forEach(e -> o.append(e.getKey().replace("minecraft:", "").replace("hombrosafio:", "*")).append('=').append(e.getValue()).append(' '));
        System.out.println("PRUEBA " + n + " ok sitio=" + c.toShortString() + " tipos=" + h.size() + " huella=" + Long.toHexString(suma) + " ms=" + (System.nanoTime() - t) / 1000000 + " | " + o);
        return !h.isEmpty();
    }
}
