package ar.hombrosafio.cliente;

import ar.hombrosafio.Dimensiones;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Solo para probar al compilar: abre un mundo, va a cada dimensión y saca una foto. */
public final class Fotos implements net.fabricmc.api.ClientModInitializer {
    @Override public void onInitializeClient() { arranca(); }
    private static int t = -1, i; private static boolean creado, enviado; private static int k, fin;
    private static final List<String> L = List.copyOf(Dimensiones.TODAS.keySet());
    static void arranca() { ClientTickEvents.END_CLIENT_TICK.register(Fotos::tic); }
    private static void tic(Minecraft m) {
        if (!creado) {
            if (m.screen == null || m.getOverlay() != null) return;
            creado = true; m.options.renderDistance().set(8); m.options.pauseOnLostFocus = false;
            m.createWorldOpenFlows().createFreshLevel("prueba", new LevelSettings("prueba", GameType.SPECTATOR, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT), new WorldOptions(20261225L, true, false), r -> r.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.NORMAL).value().createWorldDimensions(), new TitleScreen());
            return;
        }
        if (m.player == null || m.getSingleplayerServer() == null) return;
        if (m.screen != null) m.setScreen(null);
        if (++t < 60) return;
        if (i >= L.size() && fin++ < 60) return;
        if (!enviado) {
            if (i >= L.size()) { System.out.println("FOTOS FIN"); System.out.flush(); Runtime.getRuntime().halt(0); }
            enviado = true; k = 0; String n = L.get(i); m.options.hideGui = true;
            m.getSingleplayerServer().execute(() -> { ServerPlayer j = m.getSingleplayerServer().getPlayerList().getPlayers().get(0); ServerLevel l = m.getSingleplayerServer().getLevel(Dimensiones.clave(n)); BlockPos p = Dimensiones.sitio(l, n); int alto = switch (n) { case "limbo" -> 3; case "selva" -> 9; default -> n.startsWith("esp") || n.equals("gulag") ? 3 : 24; }; double mejor = -1; float giro = 0; var o = new net.minecraft.world.phys.Vec3(p.getX() + .5, p.getY() + alto + 1.6, p.getZ() + .5);
                if (n.equals("limbo") || n.equals("selva")) for (int a = 0; a < 360; a += 15) { var v = net.minecraft.world.phys.Vec3.directionFromRotation(0, a); var g = l.clip(new net.minecraft.world.level.ClipContext(o, o.add(v.scale(90)), net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, j)); double q = g.getLocation().distanceTo(o); if (q > mejor) { mejor = q; giro = a; } }
                j.teleportTo(l, p.getX() + .5, p.getY() + alto, p.getZ() + .5, mejor < 0 ? 35 : giro, mejor < 0 ? 18 : 0); });
        }
        if (!m.level.dimension().equals(Dimensiones.clave(L.get(i)))) return;
        k++;
        if (k == 400) { Screenshot.grab(m.gameDirectory, "foto_" + L.get(i) + ".png", m.getMainRenderTarget(), c -> System.out.println("FOTO " + c.getString())); i++; enviado = false; }
    }
}
