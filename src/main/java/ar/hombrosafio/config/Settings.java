package ar.hombrosafio.config;

import ar.hombrosafio.config.Setting.Kind;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public final class Settings {
   private static final List<Setting> ALL = new ArrayList();
   public static final Setting CASINO_CORAZON_ROJO = percent("casino_corazon_rojo", Category.CASINO, "Corazón rojo (triple)", "Probabilidad por tirada.", 0.1);
   public static final Setting CASINO_CORAZON_DORADO = percent("casino_corazon_dorado", Category.CASINO, "Corazón dorado", "Probabilidad por tirada.", 0.3);
   public static final Setting CASINO_CORAZON_VIOLETA = percent("casino_corazon_violeta", Category.CASINO, "Corazón violeta", "Probabilidad por tirada.", 2.0);
   public static final Setting CASINO_TOTEM_NUTRIA = percent("casino_totem_nutria", Category.CASINO, "Tótem nutria", "Probabilidad por tirada.", 0.5);
   public static final Setting CASINO_TOTEM_GLEBANOIDE = percent(
      "casino_totem_glebanoide", Category.CASINO, "Tótem glebanoide", "Probabilidad por tirada.", 0.2
   );
   public static final Setting CASINO_TOTEM_GOLEM = percent("casino_totem_golem", Category.CASINO, "Tótem golem", "Probabilidad por tirada.", 0.2);
   public static final Setting CASINO_TOTEM_YUNQUE = percent("casino_totem_yunque", Category.CASINO, "Tótem yunque", "Probabilidad por tirada.", 0.2);
   public static final Setting CASINO_CHATARRA = percent(
      "casino_chatarra_netherite", Category.CASINO, "Chatarra de netherite", "Probabilidad por tirada (un tercio de las veces es triple).", 1.5
   );
   public static final Setting CASINO_NAUTILO = percent("casino_caparazon_nautilo", Category.CASINO, "Caparazón de nautilo", "Probabilidad por tirada.", 0.08);
   public static final Setting CASINO_TRIDENTE_LIMBO = percent("casino_tridente_limbo", Category.CASINO, "Tridente del Limbo", "Probabilidad por tirada.", 0.05);
   public static final Setting CASINO_ESPADA_LIMBO = percent("casino_espada_limbo", Category.CASINO, "Espada del Limbo", "Probabilidad por tirada.", 0.05);
   public static final Setting CASINO_JACKPOT_SELVA = percent(
      "casino_jackpot_selva", Category.CASINO, "Armadura de la jungla encantada (triple)", "Probabilidad por tirada.", 0.05
   );
   public static final Setting CASINO_PAR_SELVA = percent("casino_par_selva", Category.CASINO, "Pieza de la jungla (par)", "Probabilidad por tirada.", 0.8);
   public static final Setting CASINO_JACKPOT_GLEBA = percent(
      "casino_jackpot_gleba", Category.CASINO, "Armadura glebanoide encantada (triple)", "Probabilidad por tirada.", 0.03
   );
   public static final Setting CASINO_PAR_GLEBA = percent("casino_par_gleba", Category.CASINO, "Pieza glebanoide (par)", "Probabilidad por tirada.", 0.6);
   public static final Setting TOKEN_HOMBRO_NORMAL = add(
      "token_hombro_normal",
      Category.CASINO,
      "Token Micosafío: 1 cada",
      "Cada cuántas tiradas sale el Token Micosafío, en promedio.",
      Kind.INT,
      80000.0,
      1.0,
      1.0E7,
      1000.0,
      "tiradas"
   );
   public static final Setting TOKEN_HOMBRO_TESORO = add(
      "token_hombro_tesoro",
      Category.CASINO,
      "Token Micosafío en la hora del tesoro: 1 cada",
      "Cada cuántas tiradas sale durante la hora del tesoro.",
      Kind.INT,
      16000.0,
      1.0,
      1.0E7,
      1000.0,
      "tiradas"
   );
   public static final Setting INTERCAMBIO_AZULES_POR_NARANJA = add(
      "intercambio_azules_por_naranja",
      Category.CASINO,
      "Pedestal: fichas azules por una naranja",
      "Cuántas fichas azules cuesta una ficha naranja en el pedestal de intercambio.",
      Kind.INT,
      4.0,
      1.0,
      100.0,
      1.0,
      "fichas"
   );
   public static final Setting TIENDA_PRECIO_COMIDA = add(
      "tienda_precio_comida", Category.ECONOMIA, "Tienda: precio del pan", "En esmeraldas.", Kind.INT, 2.0, 0.0, 64.0, 1.0, "esmeraldas"
   );
   public static final Setting TIENDA_CANTIDAD_COMIDA = add(
      "tienda_cantidad_comida", Category.ECONOMIA, "Tienda: panes por compra", "", Kind.INT, 8.0, 1.0, 64.0, 1.0, ""
   );
   public static final Setting TIENDA_PRECIO_ANTORCHAS = add(
      "tienda_precio_antorchas", Category.ECONOMIA, "Tienda: precio de las antorchas", "En esmeraldas.", Kind.INT, 2.0, 0.0, 64.0, 1.0, "esmeraldas"
   );
   public static final Setting TIENDA_CANTIDAD_ANTORCHAS = add(
      "tienda_cantidad_antorchas", Category.ECONOMIA, "Tienda: antorchas por compra", "", Kind.INT, 32.0, 1.0, 64.0, 1.0, ""
   );
   public static final Setting TIENDA_PRECIO_MANZANA = add(
      "tienda_precio_manzana", Category.ECONOMIA, "Tienda: precio de la manzana dorada", "En esmeraldas.", Kind.INT, 6.0, 0.0, 64.0, 1.0, "esmeraldas"
   );
   public static final Setting COMERCIANTE_LIMITE_DIARIO = add(
      "comerciante_limite_diario",
      Category.ECONOMIA,
      "Comerciantes: tradeos por día",
      "Cuántas veces por día se puede comerciar con cada comerciante robot.",
      Kind.INT,
      16.0,
      1.0,
      1000.0,
      1.0,
      ""
   );
   public static final Setting SUBASTA_DURACION = add(
      "subasta_duracion_dias", Category.ECONOMIA, "Subastas: duración", "Cuánto dura una publicación en /ah.", Kind.INT, 7.0, 1.0, 60.0, 1.0, "días"
   );
   public static final Setting SUBASTA_MAXIMO = add(
      "subasta_max_publicaciones",
      Category.ECONOMIA,
      "Subastas: publicaciones por jugador",
      "Cuántas cosas puede tener publicadas a la vez cada jugador.",
      Kind.INT,
      20.0,
      1.0,
      200.0,
      1.0,
      ""
   );
   public static final Setting CREEPER_JURASICO = percent(
      "creeper_jurasico", Category.MOBS, "Creepers jurásicos", "Probabilidad de que un creeper nuevo aparezca como creeper jurásico.", 5.0
   );
   public static final Setting CORAZON_WARDEN = add(
      "corazon_warden_cantidad", Category.MOBS, "Corazones por Warden", "Cuántos corazones del Warden suelta.", Kind.INT, 1.0, 0.0, 16.0, 1.0, ""
   );
   public static final Setting DROPS_DINOSAURIOS = add(
      "drops_dinosaurios",
      Category.MOBS,
      "Botín de dinosaurios (×)",
      "Multiplica lo que sueltan los dinosaurios y criaturas de la Selva.",
      Kind.DECIMAL,
      1.0,
      0.0,
      10.0,
      0.25,
      "×"
   );
   public static final Setting DROPS_GLEBA = add(
      "drops_gleba", Category.MOBS, "Botín de mobs de Gleba (×)", "Multiplica lo que sueltan los mobs de Gleba.", Kind.DECIMAL, 1.0, 0.0, 10.0, 0.25, "×"
   );
   public static final Setting DROPS_CRIPTA = add(
      "drops_cripta",
      Category.MOBS,
      "Botín de mobs de la cripta (×)",
      "Multiplica lo que sueltan los mobs de la Cripta del Coloso.",
      Kind.DECIMAL,
      1.0,
      0.0,
      10.0,
      0.25,
      "×"
   );
   public static final Setting DROPS_JEFES = add(
      "drops_jefes",
      Category.MOBS,
      "Botín de jefes (×)",
      "Multiplica lo que sueltan la Reina, el Coloso de Ámbar, el Juggernaut y el Creeper nuclear.",
      Kind.DECIMAL,
      1.0,
      0.0,
      10.0,
      0.25,
      "×"
   );
   public static final Setting COFRES_GLEBA = add(
      "cofres_gleba", Category.MOBS, "Cofres de Gleba (×)", "Multiplica las cantidades de los cofres de Gleba.", Kind.DECIMAL, 1.0, 0.0, 10.0, 0.25, "×"
   );
   public static final Setting COFRES_CRIPTA = add(
      "cofres_cripta",
      Category.MOBS,
      "Cofres de la cripta (×)",
      "Multiplica las cantidades de los cofres de la Cripta del Coloso.",
      Kind.DECIMAL,
      1.0,
      0.0,
      10.0,
      0.25,
      "×"
   );
   public static final Setting LIMBO_FANTASMAS_CERCA = add(
      "limbo_fantasmas_cerca",
      Category.MOBS,
      "Limbo: fantasmas cerca de cada jugador",
      "Máximo de fantasmas alrededor de un jugador.",
      Kind.INT,
      14.0,
      0.0,
      100.0,
      1.0,
      ""
   );
   public static final Setting LIMBO_FANTASMAS_TOTAL = add(
      "limbo_fantasmas_total", Category.MOBS, "Limbo: fantasmas en total", "Máximo de fantasmas en todo el Limbo.", Kind.INT, 160.0, 0.0, 1000.0, 10.0, ""
   );
   public static final Setting CRISTAL_INTERVALO_MIN = add(
      "cristal_intervalo_min",
      Category.EVENTOS,
      "Cristales: espera mínima",
      "Tiempo mínimo entre un evento de cristales automático y el siguiente.",
      Kind.INT,
      30.0,
      1.0,
      1440.0,
      5.0,
      "min"
   );
   public static final Setting CRISTAL_INTERVALO_MAX = add(
      "cristal_intervalo_max",
      Category.EVENTOS,
      "Cristales: espera máxima",
      "Tiempo máximo entre un evento de cristales automático y el siguiente.",
      Kind.INT,
      50.0,
      1.0,
      1440.0,
      5.0,
      "min"
   );
   public static final Setting CRISTAL_FRAGMENTOS_MIN = add(
      "cristal_fragmentos_min", Category.EVENTOS, "Cristales: fragmentos por criatura (mín.)", "", Kind.INT, 1.0, 0.0, 64.0, 1.0, ""
   );
   public static final Setting CRISTAL_FRAGMENTOS_MAX = add(
      "cristal_fragmentos_max", Category.EVENTOS, "Cristales: fragmentos por criatura (máx.)", "", Kind.INT, 4.0, 0.0, 64.0, 1.0, ""
   );
   public static final Setting HORA_TESORO_MINUTOS = add(
      "hora_tesoro_minutos",
      Category.EVENTOS,
      "Hora del tesoro: duración",
      "Cuánto dura /horadeltesoro si no se dice otra cosa.",
      Kind.INT,
      60.0,
      1.0,
      1440.0,
      5.0,
      "min"
   );
   public static final Setting REVIVIR_RESISTENCIA = add(
      "revivir_resistencia", Category.BASE, "Resistencia al revivir", "Segundos de Resistencia V que recibe el revivido.", Kind.INT, 10.0, 0.0, 300.0, 1.0, "s"
   );
   public static final Setting ALMAS_POR_RECOLECTOR = add(
      "almas_por_recolector",
      Category.BASE,
      "Almas para recuperar el alma",
      "Cuántas almas debe juntar el recolector para devolver un alma.",
      Kind.INT,
      100.0,
      1.0,
      10000.0,
      10.0,
      "almas"
   );
   public static final Setting NAVE_COMBUSTIBLE_MINIMO = add(
      "nave_combustible_minimo",
      Category.DIMENSIONES,
      "Nave: combustible para despegar",
      "Cuánto combustible necesita la nave como mínimo para despegar. Después se gasta de a poco mientras vuela.",
      Kind.INT,
      5.0,
      0.0,
      100.0,
      1.0,
      "%"
   );
   public static final Setting NAVE_CONSUMO = add(
      "nave_consumo",
      Category.DIMENSIONES,
      "Nave: consumo al acelerar",
      "Cuánto combustible gasta un minuto entero acelerando (el nitro gasta 4 veces más).",
      Kind.INT,
      20.0,
      1.0,
      100.0,
      1.0,
      "%"
   );
   public static final Setting NAVE_RECARGA_MIN = add(
      "nave_recarga_min",
      Category.DIMENSIONES,
      "Nave: recarga por bidón (mín.)",
      "Combustible que suma un bidón de gasolina, como mínimo.",
      Kind.INT,
      4.0,
      1.0,
      100.0,
      1.0,
      "%"
   );
   public static final Setting NAVE_RECARGA_MAX = add(
      "nave_recarga_max",
      Category.DIMENSIONES,
      "Nave: recarga por bidón (máx.)",
      "Combustible que suma un bidón de gasolina, como máximo.",
      Kind.INT,
      7.0,
      1.0,
      100.0,
      1.0,
      "%"
   );
   public static final Setting NAVE_VELOCIDAD = add(
      "nave_velocidad_espacio",
      Category.DIMENSIONES,
      "Nave: velocidad máxima",
      "Qué tan rápido puede volar la nave en el espacio (con nitro, 2,5 veces más).",
      Kind.INT,
      90.0,
      10.0,
      300.0,
      10.0,
      "m/s"
   );
   public static final Setting NAVE_RADIO = add(
      "nave_radio_orbita",
      Category.DIMENSIONES,
      "Nave: distancia para bajar al planeta",
      "En el espacio la nave vuela sin límite, pero para bajar al planeta tiene que estar a menos de esta distancia de su plataforma (más lejos, el piloto automático la trae por el espacio).",
      Kind.INT,
      800.0,
      100.0,
      5000.0,
      50.0,
      "bloques"
   );
   public static final Setting TRAJE_ESPACIAL_VELOCIDAD = add(
      "traje_espacial_velocidad",
      Category.DIMENSIONES,
      "Traje espacial: velocidad máxima",
      "Qué tan rápido puede volar el jugador en el espacio usando el traje espacial completo.",
      Kind.INT,
      20.0,
      4.0,
      120.0,
      2.0,
      "m/s"
   );

   private Settings() {
   }

   private static Setting add(
      String key, Category category, String title, String description, Kind kind, double def, double min, double max, double step, String unit
   ) {
      Setting s = new Setting(ALL.size(), key, category, title, description, kind, def, min, max, step, unit);

      for (Setting other : ALL) {
         if (other.key.equals(key)) {
            throw new IllegalStateException("Duplicate setting " + key);
         }
      }

      ALL.add(s);
      return s;
   }

   private static Setting percent(String key, Category c, String title, String description, double def) {
      return add(key, c, title, description, Kind.PERCENT, def, 0.0, 100.0, 0.01, "");
   }

   public static List<Setting> all() {
      return Collections.unmodifiableList(ALL);
   }

   public static Optional<Setting> byKey(String key) {
      for (Setting s : ALL) {
         if (s.key.equals(key)) {
            return Optional.of(s);
         }
      }

      return Optional.empty();
   }
}
