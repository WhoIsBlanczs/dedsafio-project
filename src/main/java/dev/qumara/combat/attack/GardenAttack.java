package dev.qumara.combat.attack;

import dev.qumara.combat.DangerShape;
import dev.qumara.combat.DangerZone;
import dev.qumara.combat.Lingering;
import dev.qumara.combat.RootedManager;
import dev.qumara.entity.QumaraEntity;
import dev.qumara.registry.ModSounds;
import dev.qumara.vfx.Vfx;
import dev.qumara.world.ArenaTransformer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.SweetBerryBushBlock;

public class GardenAttack extends BossAttack {
   public static final float IMPACT = 36.0F;
   public static final float TOTAL = 60.0F;
   private final List<GardenAttack.Plant> plants = new ArrayList<>();

   @Override
   public String animation() {
      return "garden_cast";
   }

   @Override
   public float total() {
      return 60.0F;
   }

   @Override
   public void start(QumaraEntity b, LivingEntity target) {
      List<ServerPlayer> ps = b.players();
      int n = Math.min(48, (b.phase() >= 2 ? 26 : (b.fury() ? 20 : 14)) + Math.min(ps.size(), 24));
      List<Vec3> pts = new ArrayList<>();
      int guard = 0;

      while (pts.size() < n && guard++ < 300) {
         Vec3 p;
         if (ps.isEmpty() || pts.size() >= 2 && !(b.rng().nextFloat() < 0.4F)) {
            double a = b.rng().nextDouble() * Math.PI * 2.0;
            double r = (4.5 + b.rng().nextDouble() * 11.5) * 2.6F;
            p = b.position().add(Math.cos(a) * r, 0.0, Math.sin(a) * r);
         } else {
            ServerPlayer t = ps.get(b.rng().nextInt(ps.size()));
            p = t.position().add((b.rng().nextDouble() - 0.5) * 6.0, 0.0, (b.rng().nextDouble() - 0.5) * 6.0);
         }

         if (!(p.distanceToSqr(b.position().x, p.y, b.position().z) < 38.440000000000005)) {
            boolean ok = true;
            Iterator kind = pts.iterator();

            while (true) {
               if (kind.hasNext()) {
                  Vec3 q = (Vec3)kind.next();
                  if (!(q.distanceToSqr(p.x, q.y, p.z) < 17.64)) {
                     continue;
                  }

                  ok = false;
               }

               if (ok) {
                  pts.add(p);
               }
               break;
            }
         }
      }

      for (int i = 0; i < pts.size(); i++) {
         Vec3 px = pts.get(i);
         int kind = i % 10 < 4 ? 0 : (i % 10 < 7 ? 1 : 2);
         float r = kind == 0 ? 2.5F : (kind == 1 ? 2.2F : 1.7F);
         double y = b.groundY(px.x, px.z);
         int style = kind == 0 ? 4 : (kind == 1 ? 7 : 8);
         float linger = kind == 1 ? 62.0F : 6.0F;
         this.plants
            .add(
               new GardenAttack.Plant(
                  this.show(b, new DangerShape.Circle(px.x, px.z, r), y, 36.0F, linger, style),
                  kind,
                  new Vec3(px.x, y, px.z),
                  r
               )
            );
      }

      BlockPos c = b.blockPosition();
      long now = b.sw().getGameTime();
      b.arena().mossDisc(b.sw(), c, 26, now + b.ticks(20.0F), b.ticks(36.0F) + 150);
      b.sound(ModSounds.WARNING, 2.5F, 0.7F);
      b.sound(ModSounds.GARDEN_BLOOM, 3.0F, 0.6F);
   }

   @Override
   public void tick(QumaraEntity b, float prev, float now) {
      if (now < 36.0F && (int)now % 4 == 0) {
         for (GardenAttack.Plant pl : this.plants) {
            Vfx.burst(b.sw(), Vfx.MOSS, pl.at.add(0.0, 0.2, 0.0), 2, 0.8, 0.03);
         }
      }

      if (crossed(prev, now, 36.0F)) {
         long t = b.sw().getGameTime();

         label43:
         for (GardenAttack.Plant pl : this.plants) {
            BlockPos g;
            int h;
            switch (pl.kind) {
               case 0:
                  Vfx.gardenBloom(b.sw(), pl.at);
                  b.plants().sprout(Blocks.MANGROVE_ROOTS.defaultBlockState(), pl.at, 1.3F, 3.3F, 0.0F, 0.0F, 0.0F, 0, 6, 40, 10);
                  b.plants().sprout(Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState(), pl.at.add(0.0, 2.4, 0.0), 3.1F, 2.2F, 0.0F, 0.0F, 0.0F, 2, 6, 38, 10);
                  Iterator var11 = b.zones().playersIn(pl.zone).iterator();

                  while (true) {
                     if (!var11.hasNext()) {
                        continue label43;
                     }

                     ServerPlayer p = (ServerPlayer)var11.next();
                     b.hurtPlayer(p, 6.0F);
                     RootedManager.root(p, 40);
                  }
               case 1:
                  Vfx.gardenBloom(b.sw(), pl.at);
                  b.plants()
                     .sprout(
                        (BlockState)Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3),
                        pl.at,
                        2.8F,
                        2.5F,
                        0.0F,
                        0.0F,
                        0.0F,
                        0,
                        6,
                        64,
                        10
                     );
                  b.addLingering(new GardenAttack.Thorns(pl.zone, t));
                  continue;
               default:
                  g = ArenaTransformer.groundAbove(b.sw(), (int)Math.floor(pl.at.x), (int)Math.floor(pl.at.z), (int)pl.at.y);
                  h = 0;
            }

            while (h < 3) {
               b.arena().place(g.above(h), Blocks.MANGROVE_ROOTS.defaultBlockState(), t + h * 3L);
               h++;
            }

            Vfx.rootEruption(b.sw(), pl.at);
         }

         b.arena().scheduleRestore(t + 150L);
         b.sound(ModSounds.GARDEN_BLOOM, 4.0F, 0.8F);
         b.sound(ModSounds.ROOTS_GROW, 3.0F, 0.7F);
         b.shake(12, 0.35F);
      }
   }

   private record Plant(DangerZone zone, int kind, Vec3 at, float radius) {
   }

   private static final class Thorns implements Lingering {
      private final DangerZone zone;
      private final long born;

      Thorns(DangerZone zone, long born) {
         this.zone = zone;
         this.born = born;
      }

      @Override
      public boolean tick(QumaraEntity b) {
         long age = b.sw().getGameTime() - this.born;
         if (age % 10L == 0L) {
            for (ServerPlayer p : b.zones().playersIn(this.zone)) {
               b.hurtPlayer(p, 2.5F);
            }
         }

         return age >= 62L;
      }
   }
}
