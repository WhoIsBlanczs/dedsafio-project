package net.ruleta.estatua.client;

import java.util.function.Predicate;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * El pedestal de canje de fichas de Micosafío (hombrosafio:chip_exchange_pedestal) se ve como la estatua de la nutria:
 * la mitad de abajo dibuja el modelo OBJ entero (mide dos bloques) y la de arriba no dibuja nada.
 * Va horneado en el chunk, así que no cuesta nada aunque haya muchos.
 */
public final class PedestalNutriaModelo {
   private static final String BLOQUE = "hombrosafio:chip_exchange_pedestal";

   private PedestalNutriaModelo() {
   }

   public static void registrar() {
      ModelLoadingPlugin.register(ctx -> ctx.modifyBlockModelAfterBake().register((modelo, c) -> {
         BlockState estado = c.state();

         if (!BLOQUE.equals(BuiltInRegistries.BLOCK.getKey(estado.getBlock()).toString())) {
            return modelo;
         }

         return arriba(estado) ? new Vacio(modelo) : new Estatua(modelo, c.baker());
      }));
   }

   private static boolean arriba(BlockState estado) {
      for (Property<?> p : estado.getProperties()) {
         if (p.getName().equals("half")) {
            return estado.getValue(p).toString().equalsIgnoreCase("upper");
         }
      }

      return false;
   }

   /** Mitad de arriba: no dibuja nada (la estatua ya sale entera desde abajo). */
   private static final class Vacio extends WrapperBlockStateModel {
      Vacio(BlockStateModel m) {
         super(m);
      }

      @Override
      public void emitQuads(QuadEmitter e, BlockAndTintGetter nivel, BlockPos pos, BlockState estado, RandomSource azar, Predicate<Direction> cull) {
      }
   }

   private static final class Estatua extends WrapperBlockStateModel {
      private final Material.Baked[] materiales;
      private final ObjModelo modelo;

      Estatua(BlockStateModel m, ModelBaker baker) {
         super(m);
         this.modelo = ObjModelo.obtener();
         this.materiales = new Material.Baked[this.modelo.grupos().size()];

         for (int i = 0; i < this.materiales.length; i++) {
            // ruletafanproject:textures/block/estatua_nutria/x.png -> ruletafanproject:block/estatua_nutria/x
            Identifier t = this.modelo.grupos().get(i).textura();
            String ruta = t.getPath().replaceFirst("^textures/", "").replaceFirst("\\.png$", "");
            this.materiales[i] = baker.materials().get(new Material(Identifier.fromNamespaceAndPath(t.getNamespace(), ruta)), () -> "estatua_nutria");
         }
      }

      @Override
      public void emitQuads(QuadEmitter e, BlockAndTintGetter nivel, BlockPos pos, BlockState estado, RandomSource azar, Predicate<Direction> cull) {
         for (int g = 0; g < this.materiales.length; g++) {
            float[] d = this.modelo.grupos().get(g).datos();

            for (int q = 0; q + 32 <= d.length; q += 32) {
               for (int v = 0; v < 4; v++) {
                  int k = q + v * 8;
                  // centrada en el bloque y girada 180° (mirando al sur, como la estatua puesta hacia el jugador)
                  e.pos(v, 0.5F - d[k], d[k + 1], 0.5F - d[k + 2]);
                  e.uv(v, d[k + 3], d[k + 4]);
                  e.normal(v, -d[k + 5], d[k + 6], -d[k + 7]);
                  e.color(v, -1);
               }

               e.materialBake(this.materiales[g], MutableQuadView.BAKE_NORMALIZED);
               e.chunkLayer(ChunkSectionLayer.CUTOUT);
               e.ambientOcclusion(TriState.FALSE);
               e.emit();
            }
         }
      }
   }
}
