package dev.qumara.world;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display.BlockDisplay;

public class PlantManager {
   private static final int MAX_ACTIVE = 150;
   private final ServerLevel world;
   private final List<PlantManager.Sprout> sprouts = new ArrayList<>();
   private final List<BlockDisplay> free = new ArrayList<>();

   public PlantManager(ServerLevel world) {
      this.world = world;
   }

   public void sprout(
      BlockState state, Vec3 base, float w, float h, float tiltXdeg, float tiltZdeg, float yawDeg, int delay, int grow, int life, int retract
   ) {
      if (this.sprouts.size() < 150) {
         BlockDisplay e = (BlockDisplay)net.minecraft.world.entity.EntityTypes.BLOCK_DISPLAY.create(this.world, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
         if (e != null) {
            e.snapTo(base.x, base.y, base.z, 0.0F, 0.0F);
            PlantManager.Sprout s = new PlantManager.Sprout();
            s.ent = e;
            s.base = base;
            s.w = w;
            s.h = h;
            s.tiltX = tiltXdeg;
            s.tiltZ = tiltZdeg;
            s.yawDeg = yawDeg;
            s.born = this.world.getGameTime();
            s.growAt = s.born + Math.max(2, delay);
            s.grow = grow;
            s.life = life;
            s.retract = retract;
            CompoundTag n = dev.qumara.compat.Compat.guardar(e);
            n.put("block_state", NbtUtils.writeBlockState(state));
            n.put("transformation", this.transform(s, 0.12F, 0.02F));
            n.putInt("interpolation_duration", 0);
            n.putFloat("view_range", 2.5F);
            dev.qumara.compat.Compat.cargar(e, n);
            this.world.addFreshEntity(e);
            this.sprouts.add(s);
         }
      }
   }

   public void tick() {
      long now = this.world.getGameTime();
      Iterator<PlantManager.Sprout> it = this.sprouts.iterator();

      while (it.hasNext()) {
         PlantManager.Sprout s = it.next();
         if (s.ent.isRemoved()) {
            it.remove();
         } else {
            if (!s.growStarted && now >= s.growAt) {
               s.growStarted = true;
               this.apply(s, 1.0F, 1.0F, s.grow);
            }

            long retractAt = s.growAt + s.life;
            if (!s.retractStarted && now >= retractAt) {
               s.retractStarted = true;
               this.apply(s, 0.1F, 0.01F, s.retract);
            }

            if (now >= retractAt + s.retract + 2L) {
               s.ent.discard();
               it.remove();
            }
         }
      }
   }

   private void apply(PlantManager.Sprout s, float fw, float fh, int interp) {
      CompoundTag n = dev.qumara.compat.Compat.guardar(s.ent);
      n.put("transformation", this.transform(s, fw, fh));
      n.putInt("start_interpolation", 0);
      n.putInt("interpolation_duration", Math.max(1, interp));
      dev.qumara.compat.Compat.cargar(s.ent, n);
   }

   private CompoundTag transform(PlantManager.Sprout s, float fw, float fh) {
      float sx = s.w * fw;
      float sy = s.h * fh;
      double ry = Math.toRadians(s.yawDeg) / 2.0;
      double rx = Math.toRadians(s.tiltX) / 2.0;
      double rz = Math.toRadians(s.tiltZ) / 2.0;
      double[] qy = new double[]{0.0, Math.sin(ry), 0.0, Math.cos(ry)};
      double[] qx = new double[]{Math.sin(rx), 0.0, 0.0, Math.cos(rx)};
      double[] qz = new double[]{0.0, 0.0, Math.sin(rz), Math.cos(rz)};
      double[] q = mul(qy, mul(qx, qz));
      float tx = -sx / 2.0F;
      float tz = -sx / 2.0F;
      CompoundTag t = new CompoundTag();
      t.put("translation", floats(tx, 0.0F, tz));
      t.put("scale", floats(sx, sy, sx));
      t.put("left_rotation", floats((float)q[0], (float)q[1], (float)q[2], (float)q[3]));
      t.put("right_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
      return t;
   }

   private static double[] mul(double[] a, double[] b) {
      return new double[]{
         a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1],
         a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0],
         a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3],
         a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2]
      };
   }

   private static ListTag floats(float... v) {
      ListTag l = new ListTag();

      for (float f : v) {
         l.add(FloatTag.valueOf(f));
      }

      return l;
   }

   public BlockDisplay createFloating(BlockState state, Vec3 at, float size) {
      BlockDisplay e = (BlockDisplay)net.minecraft.world.entity.EntityTypes.BLOCK_DISPLAY.create(this.world, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
      if (e == null) {
         return null;
      } else {
         e.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
         CompoundTag n = dev.qumara.compat.Compat.guardar(e);
         n.put("block_state", NbtUtils.writeBlockState(state));
         CompoundTag t = new CompoundTag();
         t.put("translation", floats(-size / 2.0F, -size / 2.0F, -size / 2.0F));
         t.put("scale", floats(0.01F, 0.01F, 0.01F));
         t.put("left_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
         t.put("right_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
         n.put("transformation", t);
         n.putFloat("view_range", 2.5F);
         dev.qumara.compat.Compat.cargar(e, n);
         this.world.addFreshEntity(e);
         this.free.add(e);
         return e;
      }
   }

   public static void moveFloating(BlockDisplay e, Vec3 worldPos, float size, int interp) {
      Vec3 a = e.position();
      CompoundTag n = dev.qumara.compat.Compat.guardar(e);
      CompoundTag t = new CompoundTag();
      t.put(
         "translation",
         floats(
            (float)(worldPos.x - a.x) - size / 2.0F,
            (float)(worldPos.y - a.y) - size / 2.0F,
            (float)(worldPos.z - a.z) - size / 2.0F
         )
      );
      t.put("scale", floats(size, size, size));
      t.put("left_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
      t.put("right_rotation", floats(0.0F, 0.0F, 0.0F, 1.0F));
      n.put("transformation", t);
      n.putInt("start_interpolation", 0);
      n.putInt("interpolation_duration", interp);
      dev.qumara.compat.Compat.cargar(e, n);
   }

   public void clearAll() {
      for (PlantManager.Sprout s : this.sprouts) {
         if (!s.ent.isRemoved()) {
            s.ent.discard();
         }
      }

      this.sprouts.clear();

      for (BlockDisplay e : this.free) {
         if (!e.isRemoved()) {
            e.discard();
         }
      }

      this.free.clear();
   }

   public void discardFloating(BlockDisplay e) {
      if (e != null && !e.isRemoved()) {
         e.discard();
      }

      this.free.remove(e);
   }

   private static final class Sprout {
      BlockDisplay ent;
      Vec3 base;
      float w;
      float h;
      float tiltX;
      float tiltZ;
      float yawDeg;
      long born;
      long growAt;
      int grow;
      int life;
      int retract;
      boolean growStarted;
      boolean retractStarted;
   }
}
