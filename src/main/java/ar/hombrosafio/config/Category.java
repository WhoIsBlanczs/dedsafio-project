package ar.hombrosafio.config;

public enum Category {
   BASE("Base", "Lo básico del hardcore: muerte, fogata y spawn."),
   REGLAS("Reglas", "Cambios a cosas de vanilla."),
   DIMENSIONES("Dimensiones", "A qué dimensiones se puede entrar."),
   CRAFTEOS("Crafteos", "Recetas nuevas, por grupo."),
   CASINO("Casino", "Tragamonedas, fichas y probabilidades."),
   ECONOMIA("Economía", "Tienda, comerciantes y subastas."),
   MOBS("Mobs y drops", "Mobs nuevos, apariciones y botín."),
   EVENTOS("Eventos", "Eventos que arrancan solos.");

   public final String title;
   public final String description;

   Category(String title, String description) {
      this.title = title;
      this.description = description;
   }
}
