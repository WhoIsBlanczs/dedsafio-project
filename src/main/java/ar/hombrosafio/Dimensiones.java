package ar.hombrosafio;

import ar.hombrosafio.jurasico.JurassicChunkGenerator;
import ar.hombrosafio.limbo.LimboChunkGenerator;
import ar.hombrosafio.space.GlebaChunkGenerator;
import ar.hombrosafio.space.ThalassaChunkGenerator;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class Dimensiones implements ModInitializer {
    public static final Map<String, ResourceLocation> TODAS = new LinkedHashMap<>();
    static {
        for (String[] s : new String[][]{{"limbo", "limbo"}, {"selva", "selva_ancestral"}, {"gleba", "red_planet"}, {"thalassa", "thalassa"}, {"espacio", "space"}, {"espacio_gleba", "space_gleba"}, {"espacio_thalassa", "space_thalassa"}, {"gulag", "gulag"}}) TODAS.put(s[0], Contenido.id(s[1]));
        TODAS.put("jurasico", Contenido.viejo("jurassic"));
    }
    public static ResourceKey<Level> clave(String n) { return ResourceKey.create(Registries.DIMENSION, TODAS.get(n)); }

    @Override public void onInitialize() {
        Contenido.registra();
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Contenido.id("limbo"), LimboChunkGenerator.CODEC);
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Contenido.id("jurassic"), JurassicChunkGenerator.CODEC);
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Contenido.id("gleba"), GlebaChunkGenerator.CODEC);
        Registry.register(BuiltInRegistries.CHUNK_GENERATOR, Contenido.id("thalassa"), ThalassaChunkGenerator.CODEC);
        com.nahuel.hombroafio.worldgen.ModTrunkPlacers.registerModTrunkPlacers();
        com.nahuel.hombroafio.worldgen.ModFoliagePlacers.registerModFoliagePlacers();
        CommandRegistrationCallback.EVENT.register((d, a, e) -> d.register(Commands.literal("dimension").requires(s -> s.hasPermission(2))
            .then(Commands.literal("salir").executes(c -> { ServerPlayer j = c.getSource().getPlayerOrException(); sale(j); return 1; }))
            .then(Commands.argument("nombre", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(TODAS.keySet(), b)).executes(c -> ve(c.getSource(), StringArgumentType.getString(c, "nombre"))))));
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (s.getTickCount() % 5 == 0) for (ServerPlayer j : List.copyOf(s.getPlayerList().getPlayers()))
                if (j.level().dimension().equals(clave("limbo")) && !j.isSpectator() && j.level().getBlockState(j.blockPosition()).is(Contenido.bloque("limbo_exit"))) sale(j);
        });
        UseBlockCallback.EVENT.register((j, l, m, h) -> { // en la 26.3 las camas no explotaban aquí: solo no dejaban dormir
            if (!(l.getBlockState(h.getBlockPos()).getBlock() instanceof BedBlock) || !TODAS.containsValue(l.dimension().location()) || j.isSecondaryUseActive() && !j.getItemInHand(m).isEmpty()) return InteractionResult.PASS;
            if (!l.isClientSide) j.displayClientMessage(Component.literal("Aquí no puedes dormir."), true);
            return InteractionResult.sidedSuccess(l.isClientSide);
        });
    }
    private static void sale(ServerPlayer j) {
        ServerLevel o = j.server.overworld(); BlockPos p = o.getSharedSpawnPos(); o.getChunk(p);
        j.fallDistance = 0; j.teleportTo(o, p.getX() + .5, o.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()), p.getZ() + .5, j.getYRot(), 0);
    }
    private static int ve(CommandSourceStack f, String n) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer j = f.getPlayerOrException();
        if (!TODAS.containsKey(n)) { f.sendFailure(Component.literal("No existe. Prueba: " + String.join(", ", TODAS.keySet()))); return 0; }
        ServerLevel l = f.getServer().getLevel(clave(n));
        if (l == null) { f.sendFailure(Component.literal("Esa dimensión no está cargada.")); return 0; }
        BlockPos p = sitio(l, n); j.fallDistance = 0;
        j.teleportTo(l, p.getX() + .5, p.getY(), p.getZ() + .5, 0, 0);
        return 1;
    }
    /** Un sitio seguro donde aparecer. En las dimensiones vacías pone una plataforma de 7x7. */
    public static BlockPos sitio(ServerLevel l, String n) {
        if (n.equals("limbo")) return new BlockPos(8192, 65, -251);
        if (n.startsWith("espacio") || n.equals("gulag")) {
            BlockPos c = new BlockPos(0, n.equals("gulag") ? 100 : 560, 0); BlockState s = Contenido.bloque("gleba_landing_frame").defaultBlockState();
            for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (l.getBlockState(c.offset(x, 0, z)).isAir()) l.setBlock(c.offset(x, 0, z), s, 2);
            return c.above();
        }
        if (n.equals("selva")) {
            long s = ((Generador) l.getChunkSource().getGenerator()).seed();
            for (int r = 0; r < 400; r++) { // claro con techo alto y sin agua, buscando en espiral desde el centro
                double a = r * 2.4; int x = (int) (Math.cos(a) * r * 3), z = (int) (Math.sin(a) * r * 3); var c = ar.hombrosafio.jurasico.JurassicTerrain.column(s, x, z);
                if (c.floor() <= c.water() + 1 || c.pillar() != null) continue;
                l.getChunk(x >> 4, z >> 4); BlockPos p = new BlockPos(x, c.floor() + 1, z);
                if (l.getBlockState(p).getCollisionShape(l, p).isEmpty() && l.getBlockState(p.above()).getCollisionShape(l, p).isEmpty() && l.getBlockState(p.below()).isSolidRender(l, p.below())) return p;
            }
        }
        for (int r = 0; r < 60; r++) for (int a = 0; a < 8; a++) {
            int x = (int) Math.round(Math.cos(a * Math.PI / 4) * r * 24), z = (int) Math.round(Math.sin(a * Math.PI / 4) * r * 24); var g = l.getChunkSource().getGenerator();
            if (g.getBaseHeight(x, z, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, l, l.getChunkSource().randomState()) <= g.getSeaLevel() + 1) continue; // agua: ni lo genera
            l.getChunk(x >> 4, z >> 4);
            int techo = l.getMaxBuildHeight() - 4;
            for (int y = techo; y > l.getMinBuildHeight() + 3; y--) {
                BlockPos p = new BlockPos(x, y, z); BlockState s = l.getBlockState(p);
                if (s.isAir()) continue;
                if (s.getFluidState().isEmpty() && s.isSolidRender(l, p) && !s.is(Blocks.BEDROCK) && l.getBlockState(p.above()).isAir() && l.getBlockState(p.above(2)).isAir()) return p.above();
                break;
            }
        }
        return new BlockPos(0, 120, 0);
    }
}
