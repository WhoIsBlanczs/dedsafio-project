package dev.qumara.model;

import java.util.Arrays;

public final class QumaraPose {
   private final QumaraRig rig;
   private final int nb;
   private final boolean[] mainMask;
   private final boolean[] tongueMask;
   private final QumaraPose.Layer main = new QumaraPose.Layer();
   private final QumaraPose.Layer tongue = new QumaraPose.Layer();
   private final float[] rot;
   private final float[] pos;
   private final float[] tmpRot;
   private final float[] tmpPos;
   private final float[] hRot;
   private final float[] hPos;
   private int hurtSeq = Integer.MIN_VALUE;
   private float hurtStart = -100.0F;
   public final float[] mats;

   public QumaraPose() {
      this.rig = QumaraRig.get();
      this.nb = this.rig.nb;
      this.verifyTongueChain();
      this.mainMask = new boolean[this.nb];
      this.tongueMask = new boolean[this.nb];

      for (int i = 0; i < this.nb; i++) {
         boolean t = this.rig.names[i].startsWith("lengua");
         this.tongueMask[i] = t;
         this.mainMask[i] = !t;
      }

      this.rot = new float[this.nb * 4];
      this.pos = new float[this.nb * 3];
      this.tmpRot = new float[this.nb * 4];
      this.tmpPos = new float[this.nb * 3];
      this.hRot = new float[this.nb * 4];
      this.hPos = new float[this.nb * 3];
      this.main.lastRot = new float[this.nb * 4];
      this.main.lastPos = new float[this.nb * 3];
      this.tongue.lastRot = new float[this.nb * 4];
      this.tongue.lastPos = new float[this.nb * 3];
      this.mats = new float[this.nb * 12];
   }

   private void verifyTongueChain() {
      int parent = this.rig.index.getOrDefault("cabeza", -1);
      if (parent < 0) {
         throw new IllegalStateException("Qumara QANI has no cabeza bone");
      } else {
         for (int i = 1; i <= 8; i++) {
            int bone = this.rig.index.getOrDefault("lengua_" + i, -1);
            if (bone < 0 || this.rig.parent[bone] != parent) {
               throw new IllegalStateException("Qumara tongue rig is disconnected at lengua_" + i);
            }

            parent = bone;
         }

         QumaraRig.Anim roar = this.rig.anims.get("lengua_rugir");
         if (roar == null) {
            throw new IllegalStateException("Qumara QANI has no lengua_rugir animation");
         } else {
            boolean[] driven = new boolean[this.nb];

            for (int bone : roar.rotBone) {
               if (bone >= 0 && bone < this.nb) {
                  driven[bone] = true;
               }
            }

            for (int i = 1; i <= 8; i++) {
               int bonex = this.rig.index.get("lengua_" + i);
               if (!driven[bonex]) {
                  throw new IllegalStateException("Qumara roar does not animate lengua_" + i);
               }
            }
         }
      }
   }

   private static void identity(float[] r, float[] p) {
      Arrays.fill(p, 0.0F);

      for (int i = 0; i < r.length; i += 4) {
         r[i] = 0.0F;
         r[i + 1] = 0.0F;
         r[i + 2] = 0.0F;
         r[i + 3] = 1.0F;
      }
   }

   private void layer(QumaraPose.Layer L, String name, int seq, float now, float speed, float fadeLen, boolean[] mask) {
      QumaraRig.Anim a = this.rig.anims.get(name);
      if (a == null) {
         a = this.rig.anims.get("idle");
      }

      if (L.seq != seq || L.name == null || !L.name.equals(name)) {
         boolean first = L.name == null;
         L.fromRot = (float[])L.lastRot.clone();
         L.fromPos = (float[])L.lastPos.clone();
         L.fade = first ? 0.0F : fadeLen;
         L.start = now;
         L.name = name;
         L.seq = seq;
      }

      identity(this.tmpRot, this.tmpPos);
      this.rig.sample(a, (now - L.start) * speed, this.tmpRot, this.tmpPos, mask);
      float k = L.fade <= 0.0F ? 1.0F : Math.min(1.0F, (now - L.start) / L.fade);
      k = k * k * (3.0F - 2.0F * k);
      if (k < 1.0F) {
         for (int b = 0; b < this.nb; b++) {
            if (mask[b]) {
               float dx = 0.0F;

               for (int j = 0; j < 4; j++) {
                  dx += L.fromRot[b * 4 + j] * this.tmpRot[b * 4 + j];
               }

               float sg = dx < 0.0F ? -1.0F : 1.0F;
               float n = 0.0F;

               for (int j = 0; j < 4; j++) {
                  float v = L.fromRot[b * 4 + j] * sg * (1.0F - k) + this.tmpRot[b * 4 + j] * k;
                  this.tmpRot[b * 4 + j] = v;
                  n += v * v;
               }

               n = (float)Math.sqrt(n);

               for (int j = 0; j < 4; j++) {
                  this.tmpRot[b * 4 + j] = this.tmpRot[b * 4 + j] / n;
               }

               for (int j = 0; j < 3; j++) {
                  this.tmpPos[b * 3 + j] = L.fromPos[b * 3 + j] * (1.0F - k) + this.tmpPos[b * 3 + j] * k;
               }
            }
         }
      }

      System.arraycopy(this.tmpRot, 0, L.lastRot, 0, this.tmpRot.length);
      System.arraycopy(this.tmpPos, 0, L.lastPos, 0, this.tmpPos.length);

      for (int bx = 0; bx < this.nb; bx++) {
         if (mask[bx]) {
            System.arraycopy(this.tmpRot, bx * 4, this.rot, bx * 4, 4);
            System.arraycopy(this.tmpPos, bx * 3, this.pos, bx * 3, 3);
         }
      }
   }

   public void update(String mainName, int mainSeq, float mainSpeed, String tongueName, int tongueSeq, float tongueSpeed, int hurtCounter, float now) {
      identity(this.rot, this.pos);
      boolean hold = mainName.equals("spawn") || mainName.equals("death");
      this.layer(this.main, mainName, mainSeq, now, mainSpeed, hold ? 0.05F : 0.25F, this.mainMask);
      this.layer(this.tongue, tongueName, tongueSeq, now, tongueSpeed, 0.18F, this.tongueMask);
      this.applyActionFollowThrough(mainName, Math.max(0.0F, now - this.main.start));
      if (this.hurtSeq == Integer.MIN_VALUE) {
         this.hurtSeq = hurtCounter;
      }

      if (hurtCounter != this.hurtSeq) {
         this.hurtSeq = hurtCounter;
         this.hurtStart = now;
      }

      QumaraRig.Anim h = this.rig.anims.get("hurt");
      boolean hurt = h != null && now - this.hurtStart < h.length;
      if (hurt) {
         identity(this.hRot, this.hPos);
         this.rig.sample(h, now - this.hurtStart, this.hRot, this.hPos, this.mainMask);
      }

      for (int b = 0; b < this.nb; b++) {
         float x = this.rot[b * 4];
         float y = this.rot[b * 4 + 1];
         float z = this.rot[b * 4 + 2];
         float w = this.rot[b * 4 + 3];
         float px = this.pos[b * 3];
         float py = this.pos[b * 3 + 1];
         float pz = this.pos[b * 3 + 2];
         if (hurt && this.mainMask[b]) {
            float hx = this.hRot[b * 4];
            float hy = this.hRot[b * 4 + 1];
            float hz = this.hRot[b * 4 + 2];
            float hw = this.hRot[b * 4 + 3];
            float nx = hw * x + hx * w + hy * z - hz * y;
            float ny = hw * y - hx * z + hy * w + hz * x;
            float nz = hw * z + hx * y - hy * x + hz * w;
            float nw = hw * w - hx * x - hy * y - hz * z;
            x = nx;
            y = ny;
            z = nz;
            w = nw;
            px += this.hPos[b * 3];
            py += this.hPos[b * 3 + 1];
            pz += this.hPos[b * 3 + 2];
         }

         float r00 = 1.0F - 2.0F * (y * y + z * z);
         float r01 = 2.0F * (x * y - z * w);
         float r02 = 2.0F * (x * z + y * w);
         float r10 = 2.0F * (x * y + z * w);
         float r11 = 1.0F - 2.0F * (x * x + z * z);
         float r12 = 2.0F * (y * z - x * w);
         float r20 = 2.0F * (x * z - y * w);
         float r21 = 2.0F * (y * z + x * w);
         float r22 = 1.0F - 2.0F * (x * x + y * y);
         int p = this.rig.parent[b];
         float vx = this.rig.pivot[b * 3];
         float vy = this.rig.pivot[b * 3 + 1];
         float vz = this.rig.pivot[b * 3 + 2];
         float tx = vx + px - (r00 * vx + r01 * vy + r02 * vz);
         float ty = vy + py - (r10 * vx + r11 * vy + r12 * vz);
         float tz = vz + pz - (r20 * vx + r21 * vy + r22 * vz);
         int o = b * 12;
         if (p < 0) {
            this.set(o, r00, r01, r02, r10, r11, r12, r20, r21, r22, tx, ty, tz);
         } else {
            int q = p * 12;
            float a00 = this.mats[q];
            float a01 = this.mats[q + 1];
            float a02 = this.mats[q + 2];
            float a10 = this.mats[q + 3];
            float a11 = this.mats[q + 4];
            float a12 = this.mats[q + 5];
            float a20 = this.mats[q + 6];
            float a21 = this.mats[q + 7];
            float a22 = this.mats[q + 8];
            this.set(
               o,
               a00 * r00 + a01 * r10 + a02 * r20,
               a00 * r01 + a01 * r11 + a02 * r21,
               a00 * r02 + a01 * r12 + a02 * r22,
               a10 * r00 + a11 * r10 + a12 * r20,
               a10 * r01 + a11 * r11 + a12 * r21,
               a10 * r02 + a11 * r12 + a12 * r22,
               a20 * r00 + a21 * r10 + a22 * r20,
               a20 * r01 + a21 * r11 + a22 * r21,
               a20 * r02 + a21 * r12 + a22 * r22,
               a00 * tx + a01 * ty + a02 * tz + this.mats[q + 9],
               a10 * tx + a11 * ty + a12 * tz + this.mats[q + 10],
               a20 * tx + a21 * ty + a22 * tz + this.mats[q + 11]
            );
         }
      }
   }

   private void set(int o, float a, float b, float c, float d, float e, float f, float g, float h, float i, float x, float y, float z) {
      this.mats[o] = a;
      this.mats[o + 1] = b;
      this.mats[o + 2] = c;
      this.mats[o + 3] = d;
      this.mats[o + 4] = e;
      this.mats[o + 5] = f;
      this.mats[o + 6] = g;
      this.mats[o + 7] = h;
      this.mats[o + 8] = i;
      this.mats[o + 9] = x;
      this.mats[o + 10] = y;
      this.mats[o + 11] = z;
   }

   private void applyActionFollowThrough(String animation, float elapsed) {
      float neckPitch = 0.0F;
      float neckYaw = 0.0F;
      float headPitch = 0.0F;
      float headYaw = 0.0F;
      switch (animation) {
         case "grab_r":
            float reach = smooth(clamp01(elapsed / 0.55F)) * (1.0F - smooth(clamp01((elapsed - 1.35F) / 0.65F)));
            neckPitch = 0.08F * reach;
            neckYaw = -0.06F * reach;
            headPitch = 0.13F * reach;
            headYaw = -0.09F * reach;
            break;
         case "grip_throw": {
            float windup = (float)Math.sin(Math.PI * clamp01(elapsed / 3.9F));
            float release = smooth(clamp01((elapsed - 2.8F) / 0.9F));
            neckPitch = 0.06F * windup - 0.13F * release;
            headPitch = -0.04F * windup - 0.18F * release;
            headYaw = 0.07F * windup;
            break;
         }
         case "drag":
            float sway = (float)Math.sin(elapsed * 2.7F);
            neckPitch = -0.05F - 0.05F * Math.abs(sway);
            neckYaw = 0.09F * sway;
            headYaw = -0.13F * sway;
            break;
         case "taunt": {
            float breath = (float)Math.sin(elapsed * 2.4F);
            float charge = smooth(clamp01(elapsed / 0.7F));
            float roar = smooth(clamp01((elapsed - 0.68F) / 0.18F)) * (1.0F - smooth(clamp01((elapsed - 2.55F) / 0.35F)));
            float vocalPulse = 0.72F + 0.28F * (float)Math.abs(Math.sin((elapsed - 0.68F) * 9.0F));
            neckPitch = -0.1F + 0.025F * breath - 0.07F * charge - 0.075F * roar * vocalPulse;
            neckYaw = 0.035F * (float)Math.sin(elapsed * 3.2F) + 0.035F * roar * (float)Math.sin(elapsed * 10.5F);
            headPitch = -0.13F + 0.045F * breath - 0.1F * charge - 0.16F * roar * vocalPulse;
            headYaw = 0.06F * breath + 0.08F * roar * (float)Math.sin((elapsed - 0.68F) * 8.0F);
            break;
         }
         case "grip_slam": {
            float windup = smooth(clamp01(elapsed / 1.55F));
            float firstHit = pulse(elapsed, 2.05F, 0.16F);
            float secondHit = pulse(elapsed, 2.85F, 0.16F);
            float recoil = firstHit + secondHit;
            float roarHold = 1.0F - smooth(clamp01((elapsed - 3.25F) / 0.25F));
            float vocalPulse = 0.76F + 0.24F * (float)Math.abs(Math.sin(elapsed * 8.0F));
            neckPitch = 0.09F * windup - 0.22F * recoil - 0.055F * roarHold * vocalPulse;
            neckYaw = 0.025F * roarHold * (float)Math.sin(elapsed * 6.0F);
            headPitch = -0.08F * windup - 0.28F * recoil - 0.17F * roarHold * vocalPulse;
            headYaw = 0.045F * (firstHit - secondHit) + 0.055F * roarHold * (float)Math.sin(elapsed * 5.0F);
            break;
         }
         default:
            return;
      }

      this.addLocalEuler(this.rig.index.getOrDefault("cuello", -1), neckPitch, neckYaw, 0.0F);
      this.addLocalEuler(this.rig.index.getOrDefault("cabeza", -1), headPitch, headYaw, 0.0F);
   }

   private void addLocalEuler(int bone, float pitch, float yaw, float roll) {
      if (bone >= 0 && !(Math.abs(pitch) + Math.abs(yaw) + Math.abs(roll) < 1.0E-5F)) {
         float sx = (float)Math.sin(pitch * 0.5F);
         float cx = (float)Math.cos(pitch * 0.5F);
         float sy = (float)Math.sin(yaw * 0.5F);
         float cy = (float)Math.cos(yaw * 0.5F);
         float sz = (float)Math.sin(roll * 0.5F);
         float cz = (float)Math.cos(roll * 0.5F);
         float ex = sx * cy * cz + cx * sy * sz;
         float ey = cx * sy * cz - sx * cy * sz;
         float ez = cx * cy * sz + sx * sy * cz;
         float ew = cx * cy * cz - sx * sy * sz;
         int o = bone * 4;
         float x = this.rot[o];
         float y = this.rot[o + 1];
         float z = this.rot[o + 2];
         float w = this.rot[o + 3];
         this.rot[o] = w * ex + x * ew + y * ez - z * ey;
         this.rot[o + 1] = w * ey - x * ez + y * ew + z * ex;
         this.rot[o + 2] = w * ez + x * ey - y * ex + z * ew;
         this.rot[o + 3] = w * ew - x * ex - y * ey - z * ez;
      }
   }

   private static float clamp01(float value) {
      return Math.max(0.0F, Math.min(1.0F, value));
   }

   private static float smooth(float value) {
      return value * value * (3.0F - 2.0F * value);
   }

   private static float pulse(float time, float center, float width) {
      float d = (time - center) / width;
      return (float)Math.exp(-d * d);
   }

   private static final class Layer {
      String name = null;
      int seq = -1;
      float start;
      float[] fromRot;
      float[] fromPos;
      float[] lastRot;
      float[] lastPos;
      float fade;
   }
}
