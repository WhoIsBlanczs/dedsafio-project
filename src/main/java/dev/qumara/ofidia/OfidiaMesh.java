package dev.qumara.ofidia;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;

public final class OfidiaMesh {
   public final int vertexCount;
   public final int triangleCount;
   public final int boneCount;
   public final float[] pivots;
   public final float[] positions;
   public final float[] uv;
   public final float[] normals;
   public final float[] weights;
   public final byte[] bones;
   public final int[] indices;
   private static OfidiaMesh instance;

   public static synchronized OfidiaMesh get() {
      if (instance == null) {
         try (InputStream raw = OfidiaMesh.class.getResourceAsStream("/assets/qumara/model/ofidia.mesh.gz")) {
            if (raw == null) {
               throw new IOException("Missing assets/qumara/model/ofidia.mesh.gz");
            }

            instance = new OfidiaMesh(new DataInputStream(new BufferedInputStream(new GZIPInputStream(raw), 65536)));
         } catch (IOException var5) {
            throw new RuntimeException("Could not load Ofidia's model mesh", var5);
         }
      }

      return instance;
   }

   private OfidiaMesh(DataInputStream in) throws IOException {
      byte[] magic = new byte[4];
      in.readFully(magic);
      if (magic[0] == 79 && magic[1] == 70 && magic[2] == 77 && magic[3] == 83) {
         int version = in.readInt();
         if (version != 1) {
            throw new IOException("Unsupported OFMS version " + version);
         } else {
            this.vertexCount = in.readInt();
            this.triangleCount = in.readInt();
            this.boneCount = in.readInt();
            if (this.vertexCount > 0 && this.triangleCount > 0 && this.boneCount == 9) {
               this.pivots = new float[this.boneCount * 3];

               for (int i = 0; i < this.pivots.length; i++) {
                  this.pivots[i] = in.readFloat();
               }

               this.positions = new float[this.vertexCount * 3];
               this.uv = new float[this.vertexCount * 2];
               this.normals = new float[this.vertexCount * 3];
               this.bones = new byte[this.vertexCount * 4];
               this.weights = new float[this.vertexCount * 4];
               this.indices = new int[this.triangleCount * 3];

               for (int v = 0; v < this.vertexCount; v++) {
                  for (int k = 0; k < 3; k++) {
                     this.positions[v * 3 + k] = in.readFloat();
                  }

                  for (int k = 0; k < 2; k++) {
                     this.uv[v * 2 + k] = in.readFloat();
                  }

                  for (int k = 0; k < 3; k++) {
                     this.normals[v * 3 + k] = in.readByte() / 127.0F;
                  }

                  for (int k = 0; k < 4; k++) {
                     this.bones[v * 4 + k] = in.readByte();
                  }

                  for (int k = 0; k < 4; k++) {
                     this.weights[v * 4 + k] = in.readUnsignedByte() / 255.0F;
                  }
               }

               for (int i = 0; i < this.indices.length; i++) {
                  int index = in.readInt();
                  if (index < 0 || index >= this.vertexCount) {
                     throw new IOException("Invalid vertex index in Ofidia mesh");
                  }

                  this.indices[i] = index;
               }
            } else {
               throw new IOException("Invalid Ofidia mesh dimensions");
            }
         }
      } else {
         throw new IOException("Invalid OFMS mesh header");
      }
   }

   public void skin(float[] matrices, float[] outPosition, float[] outNormal) {
      for (int v = 0; v < this.vertexCount; v++) {
         int p = v * 3;
         int b = v * 4;
         float px = this.positions[p];
         float py = this.positions[p + 1];
         float pz = this.positions[p + 2];
         float nx = this.normals[p];
         float ny = this.normals[p + 1];
         float nz = this.normals[p + 2];
         float ox = 0.0F;
         float oy = 0.0F;
         float oz = 0.0F;
         float mx = 0.0F;
         float my = 0.0F;
         float mz = 0.0F;

         for (int k = 0; k < 4; k++) {
            float w = this.weights[b + k];
            if (!(w <= 0.0F)) {
               int o = (this.bones[b + k] & 255) * 12;
               ox += w * (matrices[o] * px + matrices[o + 1] * py + matrices[o + 2] * pz + matrices[o + 9]);
               oy += w * (matrices[o + 3] * px + matrices[o + 4] * py + matrices[o + 5] * pz + matrices[o + 10]);
               oz += w * (matrices[o + 6] * px + matrices[o + 7] * py + matrices[o + 8] * pz + matrices[o + 11]);
               mx += w * (matrices[o] * nx + matrices[o + 1] * ny + matrices[o + 2] * nz);
               my += w * (matrices[o + 3] * nx + matrices[o + 4] * ny + matrices[o + 5] * nz);
               mz += w * (matrices[o + 6] * nx + matrices[o + 7] * ny + matrices[o + 8] * nz);
            }
         }

         outPosition[p] = ox;
         outPosition[p + 1] = oy;
         outPosition[p + 2] = oz;
         float length = (float)Math.sqrt(mx * mx + my * my + mz * mz);
         if (length < 1.0E-6F) {
            length = 1.0F;
         }

         outNormal[p] = mx / length;
         outNormal[p + 1] = my / length;
         outNormal[p + 2] = mz / length;
      }
   }
}
