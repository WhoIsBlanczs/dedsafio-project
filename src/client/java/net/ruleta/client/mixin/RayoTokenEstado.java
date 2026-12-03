package net.ruleta.client.mixin;

/** Datos del rayito cyan guardados en el estado de dibujo de un objeto tirado. */
public interface RayoTokenEstado {
   boolean ruleta$rayo();

   void ruleta$rayo(boolean rayo, float tiempo);

   float ruleta$tiempoRayo();
}
