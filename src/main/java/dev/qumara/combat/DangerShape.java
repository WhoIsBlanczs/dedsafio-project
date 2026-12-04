package dev.qumara.combat;

import net.minecraft.network.FriendlyByteBuf;

public sealed interface DangerShape permits DangerShape.Circle, DangerShape.Arc, DangerShape.Strip {
   byte CIRCLE = 0;
   byte ARC = 1;
   byte STRIP = 2;

   boolean contains(double var1, double var3);

   byte type();

   void write(FriendlyByteBuf var1);

   static DangerShape read(FriendlyByteBuf buf) {
      byte t = buf.readByte();

      return (DangerShape)(switch (t) {
         case 0 -> new DangerShape.Circle(buf.readDouble(), buf.readDouble(), buf.readFloat());
         case 1 -> new DangerShape.Arc(buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
         default -> new DangerShape.Strip(buf.readDouble(), buf.readDouble(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
      });
   }

   static double wrap(double a) {
      while (a >= Math.PI) {
         a -= Math.PI * 2;
      }

      while (a < -Math.PI) {
         a += Math.PI * 2;
      }

      return a;
   }

   public record Arc(double x, double z, float rIn, float rOut, float start, float sweep) implements DangerShape {
      @Override
      public boolean contains(double px, double pz) {
         double dx = px - this.x;
         double dz = pz - this.z;
         double d2 = dx * dx + dz * dz;
         if (!(d2 < (double)this.rIn * this.rIn) && !(d2 > (double)this.rOut * this.rOut)) {
            double delta = DangerShape.wrap(Math.atan2(dz, dx) - this.start);
            if (this.sweep >= 0.0F) {
               if (delta < 0.0) {
                  delta += Math.PI * 2;
               }

               return delta <= this.sweep;
            } else {
               if (delta > 0.0) {
                  delta -= Math.PI * 2;
               }

               return delta >= this.sweep;
            }
         } else {
            return false;
         }
      }

      @Override
      public byte type() {
         return 1;
      }

      @Override
      public void write(FriendlyByteBuf b) {
         b.writeByte(1)
            .writeDouble(this.x)
            .writeDouble(this.z)
            .writeFloat(this.rIn)
            .writeFloat(this.rOut)
            .writeFloat(this.start)
            .writeFloat(this.sweep);
      }
   }

   public record Circle(double x, double z, float radius) implements DangerShape {
      @Override
      public boolean contains(double px, double pz) {
         double dx = px - this.x;
         double dz = pz - this.z;
         return dx * dx + dz * dz <= (double)this.radius * this.radius;
      }

      @Override
      public byte type() {
         return 0;
      }

      @Override
      public void write(FriendlyByteBuf b) {
         b.writeByte(0).writeDouble(this.x).writeDouble(this.z).writeFloat(this.radius);
      }
   }

   public record Strip(double x, double z, float dx, float dz, float length, float halfWidth) implements DangerShape {
      @Override
      public boolean contains(double px, double pz) {
         double rx = px - this.x;
         double rz = pz - this.z;
         double along = rx * this.dx + rz * this.dz;
         double side = -rx * this.dz + rz * this.dx;
         return along >= 0.0 && along <= this.length && Math.abs(side) <= this.halfWidth;
      }

      @Override
      public byte type() {
         return 2;
      }

      @Override
      public void write(FriendlyByteBuf b) {
         b.writeByte(2)
            .writeDouble(this.x)
            .writeDouble(this.z)
            .writeFloat(this.dx)
            .writeFloat(this.dz)
            .writeFloat(this.length)
            .writeFloat(this.halfWidth);
      }
   }
}
