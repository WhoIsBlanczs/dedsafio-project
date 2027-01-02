package ar.hombrosafio.compat;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
/** Movimiento suave en el cliente para entidades que no son seres vivos. */
public final class Interpolador { final Entity e; final int pasos; int quedan; double x, y, z, yr, xr;
    public Interpolador(Entity e, int pasos) { this.e = e; this.pasos = pasos; }
    public void objetivo(double x, double y, double z, float yr, float xr) { this.x = x; this.y = y; this.z = z; this.yr = yr; this.xr = xr; quedan = pasos; }
    public void cancel() { quedan = 0; }
    public void interpolate() { if (quedan <= 0) return; double f = 1.0 / quedan; e.setPos(Mth.lerp(f, e.getX(), x), Mth.lerp(f, e.getY(), y), Mth.lerp(f, e.getZ(), z)); e.setYRot((float) (e.getYRot() + Mth.wrapDegrees(yr - e.getYRot()) * f)); e.setXRot((float) Mth.lerp(f, e.getXRot(), xr)); quedan--; } }
