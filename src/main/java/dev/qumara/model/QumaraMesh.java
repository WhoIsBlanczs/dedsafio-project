package dev.qumara.model;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public final class QumaraMesh {
   public final int nv;
   public final int nq;
   public final float[] pos;
   public final float[] uv;
   public final float[] nrm;
   public final float[] weight;
   public final int[] bone;
   public final int[] quads;
   private final int[] skinSource;
   private final int[] uniqueVertices;
   private static QumaraMesh instance;

   public static synchronized QumaraMesh get() {
      if (instance == null) {
         try (InputStream in = QumaraMesh.class.getResourceAsStream("/assets/qumara/model/qumara.mesh")) {
            if (in == null) {
               throw new IOException("falta assets/qumara/model/qumara.mesh (ejecuta tools/build_model.py)");
            }

            instance = new QumaraMesh(new DataInputStream(new BufferedInputStream(in, 65536)));
         } catch (IOException var5) {
            throw new RuntimeException("No se pudo cargar qumara.mesh", var5);
         }
      }

      return instance;
   }

   private QumaraMesh(DataInputStream in) throws IOException {
      byte[] m = new byte[4];
      in.readFully(m);
      if (m[0] == 81 && m[1] == 77 && m[2] == 83 && m[3] == 72) {
         in.readInt();
         this.nv = in.readInt();
         this.nq = in.readInt();
         this.pos = new float[this.nv * 3];
         this.uv = new float[this.nv * 2];
         this.nrm = new float[this.nv * 3];
         this.weight = new float[this.nv * 4];
         this.bone = new int[this.nv * 4];
         this.quads = new int[this.nq * 4];

         for (int i = 0; i < this.pos.length; i++) {
            this.pos[i] = in.readFloat();
         }

         for (int i = 0; i < this.uv.length; i++) {
            this.uv[i] = in.readFloat();
         }

         for (int i = 0; i < this.nrm.length; i++) {
            this.nrm[i] = in.readByte() / 127.0F;
         }

         for (int i = 0; i < this.bone.length; i++) {
            this.bone[i] = in.readUnsignedByte();
         }

         for (int i = 0; i < this.weight.length; i++) {
            this.weight[i] = in.readUnsignedByte() / 255.0F;
         }

         for (int i = 0; i < this.quads.length; i++) {
            this.quads[i] = in.readInt();
         }

         for (int v = 0; v < this.nv; v++) {
            int base = v * 4;
            float sum = this.weight[base] + this.weight[base + 1] + this.weight[base + 2] + this.weight[base + 3];
            if (sum > 0.0F) {
               for (int k = 0; k < 4; k++) {
                  this.weight[base + k] = this.weight[base + k] / sum;
               }
            }
         }

         this.skinSource = new int[this.nv];
         int[] unique = new int[this.nv];
         Map<QumaraMesh.SkinKey, Integer> representatives = new HashMap<>(Math.max(16, this.nv * 4 / 3));
         int uniqueCount = 0;

         for (int vx = 0; vx < this.nv; vx++) {
            int p = vx * 3;
            int w = vx * 4;
            QumaraMesh.SkinKey key = new QumaraMesh.SkinKey(
               Float.floatToIntBits(this.pos[p]),
               Float.floatToIntBits(this.pos[p + 1]),
               Float.floatToIntBits(this.pos[p + 2]),
               Float.floatToIntBits(this.nrm[p]),
               Float.floatToIntBits(this.nrm[p + 1]),
               Float.floatToIntBits(this.nrm[p + 2]),
               this.bone[w],
               this.bone[w + 1],
               this.bone[w + 2],
               this.bone[w + 3],
               Float.floatToIntBits(this.weight[w]),
               Float.floatToIntBits(this.weight[w + 1]),
               Float.floatToIntBits(this.weight[w + 2]),
               Float.floatToIntBits(this.weight[w + 3])
            );
            Integer representative = representatives.putIfAbsent(key, vx);
            if (representative == null) {
               this.skinSource[vx] = vx;
               unique[uniqueCount++] = vx;
            } else {
               this.skinSource[vx] = representative;
            }
         }

         this.uniqueVertices = Arrays.copyOf(unique, uniqueCount);
      } else {
         throw new IOException("formato QMSH invalido");
      }
   }

   public void skin(float[] mats, float[] outPos, float[] outNrm) {
      for (int uniqueIndex = 0; uniqueIndex < this.uniqueVertices.length; uniqueIndex++) {
         int v = this.uniqueVertices[uniqueIndex];
         float px = this.pos[v * 3];
         float py = this.pos[v * 3 + 1];
         float pz = this.pos[v * 3 + 2];
         float nx = this.nrm[v * 3];
         float ny = this.nrm[v * 3 + 1];
         float nz = this.nrm[v * 3 + 2];
         float ox = 0.0F;
         float oy = 0.0F;
         float oz = 0.0F;
         float mx = 0.0F;
         float my = 0.0F;
         float mz = 0.0F;

         for (int k = 0; k < 4; k++) {
            float w = this.weight[v * 4 + k];
            if (!(w <= 0.0F)) {
               int o = this.bone[v * 4 + k] * 12;
               ox += w * (mats[o] * px + mats[o + 1] * py + mats[o + 2] * pz + mats[o + 9]);
               oy += w * (mats[o + 3] * px + mats[o + 4] * py + mats[o + 5] * pz + mats[o + 10]);
               oz += w * (mats[o + 6] * px + mats[o + 7] * py + mats[o + 8] * pz + mats[o + 11]);
               mx += w * (mats[o] * nx + mats[o + 1] * ny + mats[o + 2] * nz);
               my += w * (mats[o + 3] * nx + mats[o + 4] * ny + mats[o + 5] * nz);
               mz += w * (mats[o + 6] * nx + mats[o + 7] * ny + mats[o + 8] * nz);
            }
         }

         outPos[v * 3] = ox;
         outPos[v * 3 + 1] = oy;
         outPos[v * 3 + 2] = oz;
         float l = (float)Math.sqrt(mx * mx + my * my + mz * mz);
         if (l < 1.0E-6F) {
            l = 1.0F;
         }

         outNrm[v * 3] = mx / l;
         outNrm[v * 3 + 1] = my / l;
         outNrm[v * 3 + 2] = mz / l;
      }

      for (int v = 0; v < this.nv; v++) {
         int source = this.skinSource[v];
         if (source != v) {
            System.arraycopy(outPos, source * 3, outPos, v * 3, 3);
            System.arraycopy(outNrm, source * 3, outNrm, v * 3, 3);
         }
      }
   }

   private record SkinKey(int px, int py, int pz, int nx, int ny, int nz, int b0, int b1, int b2, int b3, int w0, int w1, int w2, int w3) {
   }
}
