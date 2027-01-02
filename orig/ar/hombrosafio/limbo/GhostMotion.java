package ar.hombrosafio.limbo;

public final class GhostMotion {
   private boolean initialized;
   private float lastYaw;
   private float lastAttack;
   private float arm;
   private float armOld;
   private float armVelocity;
   private float sleeve;
   private float sleeveOld;
   private float sleeveVelocity;
   private float pitch;
   private float pitchOld;
   private float pitchVelocity;
   private float recoil;
   private float recoilOld;

   public void tick(float yaw, float forward, float attack, float hurt) {
      if (!this.initialized) {
         this.lastYaw = yaw;
         this.initialized = true;
      }

      float turn = wrap(yaw - this.lastYaw) * (float) (Math.PI / 180.0);
      float swing = swing(attack);
      float impulse = clamp(-(turn + swing - this.lastAttack) * 1.1F, -0.8F, 0.8F);
      this.lastYaw = yaw;
      this.lastAttack = swing;
      this.armOld = this.arm;
      this.sleeveOld = this.sleeve;
      this.pitchOld = this.pitch;
      this.recoilOld = this.recoil;
      this.armVelocity = (this.armVelocity + (impulse - this.arm) * 0.3F) * 0.72F;
      this.arm = this.arm + this.armVelocity;
      this.sleeveVelocity = (this.sleeveVelocity + (this.armOld - this.sleeve) * 0.16F) * 0.74F;
      this.sleeve = this.sleeve + this.sleeveVelocity;
      this.recoil = this.recoil + (hurt - this.recoil) * 0.35F;
      float drag = clamp(forward * 0.7F, -0.14F, 0.25F) + this.recoil * 0.16F;
      this.pitchVelocity = (this.pitchVelocity + (drag - this.pitch) * 0.16F) * 0.76F;
      this.pitch = this.pitch + this.pitchVelocity;
   }

   public static float swing(float progress) {
      return !(progress <= 0.0F) && !(progress >= 1.0F) ? (float)(Math.sin(progress * Math.PI * 4.0) * Math.sin(progress * Math.PI)) * 0.95F : 0.0F;
   }

   public static float wrap(float degrees) {
      float value = degrees % 360.0F;
      if (value >= 180.0F) {
         value -= 360.0F;
      }

      if (value < -180.0F) {
         value += 360.0F;
      }

      return value;
   }

   private static float clamp(float value, float low, float high) {
      return Math.max(low, Math.min(high, value));
   }

   private static float lerp(float a, float b, float t) {
      return a + (b - a) * Math.max(0.0F, Math.min(1.0F, t));
   }

   public float arm(float partial) {
      return lerp(this.armOld, this.arm, partial);
   }

   public float sleeve(float partial) {
      return lerp(this.sleeveOld, this.sleeve, partial);
   }

   public float pitch(float partial) {
      return lerp(this.pitchOld, this.pitch, partial);
   }

   public float recoil(float partial) {
      return lerp(this.recoilOld, this.recoil, partial);
   }
}
