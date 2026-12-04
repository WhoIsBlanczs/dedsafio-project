package dev.qumara.model;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public final class QumaraRig {
   public static final float FPS = 30.0F;
   public final int nb;
   public final String[] names;
   public final int[] parent;
   public final float[] pivot;
   public final Map<String, QumaraRig.Anim> anims = new HashMap<>();
   public final Map<String, Integer> index = new HashMap<>();
   private static QumaraRig instance;

   public static synchronized QumaraRig get() {
      if (instance == null) {
         try (InputStream in = QumaraRig.class.getResourceAsStream("/assets/qumara/model/qumara.qani")) {
            if (in == null) {
               throw new IOException("falta assets/qumara/model/qumara.qani (ejecuta tools/build_model.py)");
            }

            instance = new QumaraRig(new DataInputStream(new BufferedInputStream(in, 65536)));
         } catch (IOException var5) {
            throw new RuntimeException("No se pudo cargar qumara.qani", var5);
         }
      }

      return instance;
   }

   private QumaraRig(DataInputStream in) throws IOException {
      byte[] magic = new byte[4];
      in.readFully(magic);
      if (magic[0] == 81 && magic[1] == 65 && magic[2] == 78 && magic[3] == 73) {
         in.readInt();
         this.nb = in.readInt();
         this.names = new String[this.nb];
         this.parent = new int[this.nb];
         this.pivot = new float[this.nb * 3];

         for (int i = 0; i < this.nb; i++) {
            this.names[i] = in.readUTF();
            this.index.put(this.names[i], i);
            this.parent[i] = in.readShort();

            for (int k = 0; k < 3; k++) {
               this.pivot[i * 3 + k] = in.readFloat();
            }
         }

         int na = in.readInt();

         for (int a = 0; a < na; a++) {
            QumaraRig.Anim an = new QumaraRig.Anim();
            an.name = in.readUTF();
            an.length = in.readFloat();
            an.loop = in.readByte();
            an.frames = in.readInt();
            int nr = in.readShort();
            an.rotBone = new int[nr];
            an.rot = new float[nr][an.frames * 4];

            for (int i = 0; i < nr; i++) {
               an.rotBone[i] = in.readShort();

               for (int f = 0; f < an.frames * 4; f++) {
                  an.rot[i][f] = in.readFloat();
               }
            }

            int np = in.readShort();
            an.posBone = new int[np];
            an.pos = new float[np][an.frames * 3];

            for (int i = 0; i < np; i++) {
               an.posBone[i] = in.readShort();

               for (int f = 0; f < an.frames * 3; f++) {
                  an.pos[i][f] = in.readFloat();
               }
            }

            if (in.readByte() != 0) {
               an.hand = new float[an.frames * 3];

               for (int f = 0; f < an.hand.length; f++) {
                  an.hand[f] = in.readFloat();
               }
            }

            this.anims.put(an.name, an);
         }
      } else {
         throw new IOException("formato QANI invalido");
      }
   }

   public static float wrap(QumaraRig.Anim a, float t) {
      if (a.loop == 1) {
         t %= a.length;
         if (t < 0.0F) {
            t += a.length;
         }

         return t;
      } else {
         return Math.max(0.0F, Math.min(a.length, t));
      }
   }

   public float[] handAt(String anim, float t) {
      QumaraRig.Anim a = this.anims.get(anim);
      if (a != null && a.hand != null) {
         float f = wrap(a, t) * 30.0F;
         int i0 = Math.min((int)f, a.frames - 1);
         int i1 = Math.min(i0 + 1, a.frames - 1);
         float u = f - i0;
         float[] o = new float[3];

         for (int k = 0; k < 3; k++) {
            o[k] = a.hand[i0 * 3 + k] * (1.0F - u) + a.hand[i1 * 3 + k] * u;
         }

         return o;
      } else {
         return null;
      }
   }

   public void sample(QumaraRig.Anim a, float t, float[] rot, float[] pos, boolean[] mask) {
      float f = wrap(a, t) * 30.0F;
      int i0 = Math.min((int)f, a.frames - 1);
      int i1 = Math.min(i0 + 1, a.frames - 1);
      float u = f - i0;

      for (int i = 0; i < a.rotBone.length; i++) {
         int b = a.rotBone[i];
         if (mask[b]) {
            float[] d = a.rot[i];
            float x0 = d[i0 * 4];
            float y0 = d[i0 * 4 + 1];
            float z0 = d[i0 * 4 + 2];
            float w0 = d[i0 * 4 + 3];
            float x1 = d[i1 * 4];
            float y1 = d[i1 * 4 + 1];
            float z1 = d[i1 * 4 + 2];
            float w1 = d[i1 * 4 + 3];
            if (x0 * x1 + y0 * y1 + z0 * z1 + w0 * w1 < 0.0F) {
               x1 = -x1;
               y1 = -y1;
               z1 = -z1;
               w1 = -w1;
            }

            float x = x0 + (x1 - x0) * u;
            float y = y0 + (y1 - y0) * u;
            float z = z0 + (z1 - z0) * u;
            float w = w0 + (w1 - w0) * u;
            float n = (float)Math.sqrt(x * x + y * y + z * z + w * w);
            if (n < 1.0E-6F) {
               z = 0.0F;
               y = 0.0F;
               x = 0.0F;
               w = 1.0F;
               n = 1.0F;
            }

            rot[b * 4] = x / n;
            rot[b * 4 + 1] = y / n;
            rot[b * 4 + 2] = z / n;
            rot[b * 4 + 3] = w / n;
         }
      }

      for (int ix = 0; ix < a.posBone.length; ix++) {
         int b = a.posBone[ix];
         if (mask[b]) {
            float[] dx = a.pos[ix];

            for (int k = 0; k < 3; k++) {
               pos[b * 3 + k] = dx[i0 * 3 + k] * (1.0F - u) + dx[i1 * 3 + k] * u;
            }
         }
      }
   }

   public static final class Anim {
      public String name;
      public float length;
      public int loop;
      public int frames;
      public int[] rotBone;
      public float[][] rot;
      public int[] posBone;
      public float[][] pos;
      public float[] hand;
   }
}
