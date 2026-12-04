package dev.qumara.vfx;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3f;

public final class Vfx {
   public static final ParticleOptions DIRT = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState());
   public static final ParticleOptions PODZOL = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PODZOL.defaultBlockState());
   public static final ParticleOptions MOSS = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState());
   public static final ParticleOptions LEAVES = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_LEAVES.defaultBlockState());
   public static final ParticleOptions AZALEA = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState());
   public static final ParticleOptions ROOT = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MANGROVE_ROOTS.defaultBlockState());
   public static final ParticleOptions STONE = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState());
   public static final ParticleOptions PINK_DUST = new DustParticleOptions(0xF2409E, 1.6F);
   public static final ParticleOptions PURPLE_DUST = new DustParticleOptions(0x8A4CF2, 1.7F);
   public static final ParticleOptions GREEN_DUST = new DustParticleOptions(0x4CBF33, 1.4F);
   public static final ParticleOptions RED_DUST = new DustParticleOptions(0xF21A1A, 1.8F);
   public static final ParticleOptions POISON_DUST = new DustParticleOptions(0x73F21F, 1.8F);
   public static final ParticleOptions BROWN_DUST = new DustParticleOptions(0x734C26, 2.2F);
   public static volatile double density = 1.0;

   private static int d(int n) {
      return n <= 1 ? n : Math.max(1, (int)Math.round(n * density));
   }

   public static void burst(ServerLevel w, ParticleOptions p, Vec3 at, int count, double spread, double speed) {
      w.sendParticles(p, at.x, at.y, at.z, d(count), spread, spread * 0.3, spread, speed);
   }

   public static void ring(ServerLevel w, ParticleOptions p, Vec3 c, double r, int points, double dy, double speed) {
      points = Math.max(6, d(points));

      for (int i = 0; i < points; i++) {
         double a = (Math.PI * 2) * i / points;
         w.sendParticles(p, c.x + Math.cos(a) * r, c.y + dy, c.z + Math.sin(a) * r, 1, 0.05, 0.05, 0.05, speed);
      }
   }

   public static void slamImpact(ServerLevel w, Vec3 c) {
      burst(w, DIRT, c.add(0.0, 0.3, 0.0), 130, 3.4, 0.28);
      burst(w, STONE, c.add(0.0, 0.5, 0.0), 60, 2.6, 0.38);
      burst(w, BROWN_DUST, c.add(0.0, 0.5, 0.0), 60, 3.6, 0.05);
      w.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.4, c.z, 3, 1.0, 0.1, 1.0, 0.0);
      w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 0.5, c.z, 22, 2.6, 0.1, 2.6, 0.03);

      for (int i = 0; i < 10; i++) {
         double a = (Math.PI * 2) * i / 10.0 + Math.random() * 0.3;

         for (double d = 1.8; d < 9.0; d += 0.6) {
            w.sendParticles(DIRT, c.x + Math.cos(a) * d, c.y + 0.1, c.z + Math.sin(a) * d, 1, 0.05, 0.02, 0.05, 0.02);
         }
      }
   }

   public static void blockLaunch(ServerLevel w, Vec3 center, int count) {
      for (int i = 0; i < d(count); i++) {
         double angle = Math.random() * Math.PI * 2.0;
         double radius = 0.5 + Math.random() * 2.2;
         double speed = 0.35 + Math.random() * 0.9;
         double x = center.x + Math.cos(angle) * radius;
         double y = center.y + Math.random() * 1.2;
         double z = center.z + Math.sin(angle) * radius;
         double vx = Math.cos(angle) * speed;
         double vy = 0.75 + Math.random() * 1.35;
         double vz = Math.sin(angle) * speed;
         w.sendParticles((i & 3) == 0 ? STONE : DIRT, x, y, z, 0, vx, vy, vz, 1.0);
      }
   }

   public static void cinematicImpact(ServerLevel w, Vec3 c) {
      burst(w, DIRT, c.add(0.0, 0.25, 0.0), 58, 2.7, 0.28);
      burst(w, STONE, c.add(0.0, 0.45, 0.0), 24, 2.1, 0.32);
      burst(w, ROOT, c.add(0.0, 0.35, 0.0), 18, 1.8, 0.24);
      burst(w, BROWN_DUST, c.add(0.0, 0.4, 0.0), 28, 2.8, 0.035);
      burst(w, LEAVES, c.add(0.0, 0.8, 0.0), 12, 2.2, 0.18);
      ring(w, PINK_DUST, c, 3.4, 28, 0.55, 0.025);
      w.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.3, c.z, 1, 0.7, 0.1, 0.7, 0.0);
   }

   public static void cinematicScream(ServerLevel w, Vec3 center, double radius, int pulse) {
      ParticleOptions wave = (pulse & 1) == 0 ? PINK_DUST : PURPLE_DUST;
      ring(w, wave, center, radius * (1.0 + pulse * 0.22), 28, 0.15 + pulse * 0.2, 0.035);
      burst(w, PINK_DUST, center, 20, 3.2 + pulse * 0.25, 0.06);
      burst(w, LEAVES, center.add(0.0, 0.25, 0.0), 8, 2.8, 0.17);
      w.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, center.x, center.y + 0.4, center.z, 8, 2.6, 1.6, 2.6, 0.025);
   }

   public static void drag(ServerLevel w, Vec3 tip, Vec3 dir) {
      burst(w, DIRT, tip.add(0.0, 0.2, 0.0), 8, 0.8, 0.12);
      burst(w, LEAVES, tip.add(0.0, 0.6, 0.0), 6, 0.9, 0.1);
      burst(w, STONE, tip.add(0.0, 0.3, 0.0), 4, 0.6, 0.18);
      w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, tip.x, tip.y + 0.3, tip.z, 1, 0.6, 0.1, 0.6, 0.01);
      w.sendParticles(ParticleTypes.COMPOSTER, tip.x, tip.y + 0.8, tip.z, 3, 0.7, 0.4, 0.7, 0.05);
   }

   public static void rootEruption(ServerLevel w, Vec3 c) {
      burst(w, DIRT, c.add(0.0, 0.2, 0.0), 28, 1.0, 0.22);
      burst(w, ROOT, c.add(0.0, 0.6, 0.0), 16, 0.8, 0.18);
      w.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.x, c.y + 0.8, c.z, 8, 0.8, 0.8, 0.8, 0.0);
      w.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, c.x, c.y + 1.2, c.z, 10, 1.0, 0.8, 1.0, 0.0);
   }

   public static void gardenBloom(ServerLevel w, Vec3 c) {
      burst(w, AZALEA, c.add(0.0, 0.8, 0.0), 22, 0.9, 0.12);
      burst(w, PINK_DUST, c.add(0.0, 1.2, 0.0), 14, 0.9, 0.02);
      w.sendParticles(ParticleTypes.CHERRY_LEAVES, c.x, c.y + 1.5, c.z, 8, 1.0, 1.0, 1.0, 0.02);
      w.sendParticles(ParticleTypes.FALLING_SPORE_BLOSSOM, c.x, c.y + 2.5, c.z, 6, 1.2, 0.6, 1.2, 0.0);
   }

   public static void tongueTrail(ServerLevel w, Vec3 a, Vec3 b) {
      Vec3 d = b.subtract(a);
      int n = Math.max(2, (int)(d.length() * 2.0));

      for (int i = 0; i <= n; i++) {
         Vec3 p = a.add(d.scale((double)i / n));
         w.sendParticles(PINK_DUST, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0.0);
         if (i % 3 == 0) {
            w.sendParticles(ParticleTypes.SPIT, p.x, p.y, p.z, 2, 0.15, 0.15, 0.15, 0.04);
         }
      }
   }

   public static void vineTrail(ServerLevel w, Vec3 p) {
      w.sendParticles(GREEN_DUST, p.x, p.y, p.z, 3, 0.15, 0.15, 0.15, 0.0);
      w.sendParticles(LEAVES, p.x, p.y, p.z, 2, 0.2, 0.2, 0.2, 0.02);
   }

   public static void glob(ServerLevel w, Vec3 p) {
      w.sendParticles(POISON_DUST, p.x, p.y, p.z, 4, 0.2, 0.2, 0.2, 0.0);
      w.sendParticles(ParticleTypes.ITEM_SLIME, p.x, p.y, p.z, 3, 0.25, 0.25, 0.25, 0.02);
   }

   public static void poisonBurst(ServerLevel w, Vec3 c, double r) {
      burst(w, POISON_DUST, c.add(0.0, 0.8, 0.0), 40, r * 0.5, 0.06);
      burst(w, MOSS, c.add(0.0, 0.3, 0.0), 24, r * 0.4, 0.2);
      w.sendParticles(ParticleTypes.SNEEZE, c.x, c.y + 0.8, c.z, d(16), r * 0.5, 0.5, r * 0.5, 0.05);
      w.sendParticles(ParticleTypes.ITEM_SLIME, c.x, c.y + 0.5, c.z, d(20), r * 0.5, 0.3, r * 0.5, 0.15);
   }

   public static void furyAura(ServerLevel w, Vec3 head) {
      w.sendParticles(PURPLE_DUST, head.x, head.y, head.z, d(8), 2.8, 2.0, 2.8, 0.0);
      w.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, head.x, head.y - 1.5, head.z, d(9), 3.4, 2.6, 3.4, 0.0);
      w.sendParticles(ParticleTypes.ANGRY_VILLAGER, head.x, head.y + 1.0, head.z, 1, 1.2, 0.4, 1.2, 0.0);
   }

   private Vfx() {
   }
}
