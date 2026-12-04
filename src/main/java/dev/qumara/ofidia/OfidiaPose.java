package dev.qumara.ofidia;

public final class OfidiaPose {
   private final OfidiaMesh mesh = OfidiaMesh.get();
   public final float[] matrices = new float[this.mesh.boneCount * 12];
   private String previous = "idle";
   private float changedAt;
   private String current = "idle";
   private int observedSequence = Integer.MIN_VALUE;

   public void update(String animation, int sequence, float time, boolean fury, boolean flying) {
      if (sequence != this.observedSequence) {
         this.observedSequence = sequence;
         this.previous = this.current;
         this.current = animation;
         this.changedAt = time;
      } else if (!animation.equals(this.current)) {
         this.previous = this.current;
         this.current = animation;
         this.changedAt = time;
      }

      float blend = Math.min(1.0F, Math.max(0.0F, (time - this.changedAt) / 0.32F));
      blend = blend * blend * (3.0F - 2.0F * blend);
      float phase = time * (fury ? 2.8F : 2.0F);
      float[] pivots = this.mesh.pivots;

      for (int bone = 0; bone < this.mesh.boneCount; bone++) {
         float along = (float)bone / (this.mesh.boneCount - 1);
         float wave = (float)Math.sin(phase - bone * 0.62F);
         float theta = (flying ? 0.12F : 0.18F) * wave;
         float vertical = (float)Math.cos(phase - bone * 0.62F) * (flying ? 2.6F : 4.5F);
         float sideways = wave * (4.0F + along * 13.0F) * (fury ? 1.35F : 1.0F);
         float pitch = 0.0F;
         String anim = blend < 1.0F ? (blend < 0.52F ? this.previous : this.current) : this.current;
         if (bone == this.mesh.boneCount - 1) {
            if (anim.contains("roar")) {
               pitch = 0.28F * (float)Math.sin(Math.min(1.0F, (time - this.changedAt) * 2.0F) * Math.PI);
            } else if (anim.contains("bite")) {
               pitch = 0.36F * (float)Math.sin(Math.min(1.0F, (time - this.changedAt) * 2.2F) * Math.PI);
            } else if (anim.contains("grab")) {
               pitch = -0.16F;
            } else if (anim.contains("abyss")) {
               pitch = -0.24F;
            } else if (anim.contains("death")) {
               pitch = 0.3F * Math.min(1.0F, (time - this.changedAt) * 0.8F);
            } else if (anim.contains("lunge")) {
               pitch = -0.2F;
            }

            theta *= 0.45F;
         }

         if (anim.contains("roar")) {
            theta += 0.045F * (bone / 8.0F);
            vertical += (float)Math.sin((time - this.changedAt) * 13.0F) * 2.4F;
         }

         if (anim.contains("spiral")) {
            theta += 0.14F * wave;
            vertical += (float)Math.sin((time - this.changedAt) * 10.0F - bone * 0.45F) * 3.2F;
         }

         if (anim.contains("abyss")) {
            vertical -= (float)Math.sin((time - this.changedAt) * 5.0F - bone * 0.5F) * 2.8F;
         }

         if (anim.contains("lunge")) {
            sideways *= 0.45F;
            vertical -= 5.0F * along;
         }

         if (anim.contains("storm")) {
            theta += 0.08F * wave;
         }

         if (anim.contains("death")) {
            theta *= 0.35F;
            vertical -= along * 8.0F;
         }

         theta *= blend;
         sideways *= blend;
         vertical *= blend;
         pitch *= blend;
         this.setBone(bone, pivots[bone * 3], pivots[bone * 3 + 1], pivots[bone * 3 + 2], theta, pitch, sideways, vertical);
      }
   }

   private void setBone(int bone, float px, float py, float pz, float yaw, float pitch, float tx, float ty) {
      float cy = (float)Math.cos(yaw);
      float sy = (float)Math.sin(yaw);
      float cx = (float)Math.cos(pitch);
      float sx = (float)Math.sin(pitch);
      float r01 = sy * sx;
      float r02 = sy * cx;
      float r10 = 0.0F;
      float r12 = -sx;
      float r20 = -sy;
      float r21 = cy * sx;
      float r22 = cy * cx;
      int o = bone * 12;
      this.matrices[o] = cy;
      this.matrices[o + 1] = r01;
      this.matrices[o + 2] = r02;
      this.matrices[o + 3] = r10;
      this.matrices[o + 4] = cx;
      this.matrices[o + 5] = r12;
      this.matrices[o + 6] = r20;
      this.matrices[o + 7] = r21;
      this.matrices[o + 8] = r22;
      this.matrices[o + 9] = px + tx - (cy * px + r01 * py + r02 * pz);
      this.matrices[o + 10] = py + ty - (r10 * px + cx * py + r12 * pz);
      this.matrices[o + 11] = pz - (r20 * px + r21 * py + r22 * pz);
   }
}
