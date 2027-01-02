package ar.hombrosafio.config;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public enum Feature {
   MUERTE_HARDCORE(
      "muerte_hardcore",
      Category.BASE,
      "Muerte hardcore",
      "Al morir, el jugador queda eliminado como espectador hasta que lo revivan.",
      true,
      Feature.Applies.LIVE,
      null
   ),
   FOGATA(
      "fogata",
      Category.BASE,
      "Fogata y revivir",
      "El ritual de la fogata revive con la cuchara o el tenedor. Junto al fuego no se recibe daño de fuego.",
      true,
      Feature.Applies.LIVE,
      null
   ),
   TIENDA_FOGATA(
      "tienda_fogata",
      Category.BASE,
      "Tienda de la fogata",
      "Comprar comida, antorchas y manzana dorada con esmeraldas en la fogata.",
      true,
      Feature.Applies.LIVE,
      null,
      "fogata"
   ),
   PROTECCION_SPAWN(
      "proteccion_spawn",
      Category.BASE,
      "Protección del spawn",
      "En el radio del spawn: sin PvP, sin mobs hostiles, y solo los admins construyen.",
      true,
      Feature.Applies.LIVE,
      null
   ),
   BOVEDA("boveda", Category.BASE, "Bóveda de equipo y cajero", "La caja fuerte del equipo y el cajero personal.", true, Feature.Applies.LIVE, null),
   TRADEO("tradeo", Category.BASE, "Tradeo entre jugadores", "El comando /trade para intercambiar cosas de forma segura.", true, Feature.Applies.LIVE, null),
   NETHERITE_PROHIBIDA(
      "netherite_prohibida",
      Category.REGLAS,
      "Armadura de netherite prohibida",
      "No se puede craftear, agarrar ni usar armadura de netherite.",
      false,
      Feature.Applies.RELOAD,
      "netherite_prohibida"
   ),
   SIN_MENDING(
      "sin_mending",
      Category.REGLAS,
      "Sin Reparación (Mending)",
      "El encantamiento Reparación no existe: no sale en libros, mesas ni botín, y se quita de los objetos.",
      false,
      Feature.Applies.RESTART,
      "sin_mending"
   ),
   TOTEM_VANILLA_OFF(
      "totem_vanilla_off",
      Category.REGLAS,
      "Tótem vanilla desactivado",
      "El Tótem de la Inmortalidad de vanilla no salva de la muerte y los evocadores no lo sueltan. Los tótems del mod siguen funcionando.",
      false,
      Feature.Applies.RELOAD,
      "totem_vanilla_off"
   ),
   ALDEANOS_RETIRADOS(
      "aldeanos_retirados",
      Category.REGLAS,
      "Sin aldeanos",
      "Los aldeanos y comerciantes ambulantes desaparecen y no se pueden curar zombis aldeanos.",
      false,
      Feature.Applies.LIVE,
      null
   ),
   END(
      "end",
      Category.DIMENSIONES,
      "End",
      "Se puede entrar al End, como en vanilla. Al desactivarlo nadie puede entrar y los que estén adentro vuelven al overworld.",
      true,
      Feature.Applies.LIVE,
      null
   ),
   SELVA_ANCESTRAL(
      "selva_ancestral",
      Category.DIMENSIONES,
      "Selva Ancestral",
      "Bajar por la soga a la niebla lleva a la Selva Ancestral, y los admins pueden crear entradas.",
      false,
      Feature.Applies.LIVE,
      null
   ),
   LIMBO("limbo", Category.DIMENSIONES, "Limbo", "Se puede entrar al Limbo y usar sus objetos.", false, Feature.Applies.LIVE, null),
   LIMBO_CAMAS(
      "limbo_camas",
      Category.DIMENSIONES,
      "Camas invocan a la Parca",
      "Romper una cama invoca a la Parca, que se lleva a alguien al Limbo.",
      false,
      Feature.Applies.LIVE,
      null,
      "limbo"
   ),
   GLEBA("gleba", Category.DIMENSIONES, "Gleba (viaje espacial)", "La nave espacial puede despegar y aterrizar en Gleba.", false, Feature.Applies.LIVE, null),
   THALASSA(
      "thalassa",
      Category.DIMENSIONES,
      "Thalassa (planeta océano)",
      "Desde la órbita, la nave puede saltar a Thalassa, el planeta océano.",
      false,
      Feature.Applies.LIVE,
      null
   ),
   CUBO(
      "cubo",
      Category.DIMENSIONES,
      "Cubo Phora",
      "Permite que un admin llame al Cubo Phora con /cubo crear: un cubo gigante en el espacio de la Tierra con salas sin gravedad, naves con láser y un reactor que, al caer, lo autodestruye.",
      false,
      Feature.Applies.LIVE,
      null,
      "gleba"
   ),
   JURASICA_VIEJA(
      "jurasica_vieja",
      Category.DIMENSIONES,
      "Dimensión jurásica vieja",
      "El portal de obsidiana ancestral con el Elixir Primordial.",
      false,
      Feature.Applies.LIVE,
      null
   ),
   PORTALES_MONTANA(
      "portales_montana",
      Category.DIMENSIONES,
      "Portales de la montaña",
      "Los portales entre la cima y el interior de la montaña.",
      false,
      Feature.Applies.LIVE,
      null
   ),
   CRAFTEO_SELVA(
      "crafteo_selva",
      Category.CRAFTEOS,
      "Recetas de la Selva",
      "Armadura de la jungla, objetos primitivos, bolsa primitiva, collar de hueso y fruta de preservación.",
      false,
      Feature.Applies.RELOAD,
      "crafteo_selva"
   ),
   CRAFTEO_INDUSTRIA(
      "crafteo_industria",
      Category.CRAFTEOS,
      "Recetas de industria",
      "Compresor, acero, extractor de petróleo, torre de destilación y bidón.",
      false,
      Feature.Applies.RELOAD,
      "crafteo_industria",
      "crafteo_selva"
   ),
   CRAFTEO_ESPACIO(
      "crafteo_espacio",
      Category.CRAFTEOS,
      "Recetas del espacio",
      "La nave espacial, sus partes, la plataforma de lanzamiento y el traje espacial.",
      false,
      Feature.Applies.RELOAD,
      "crafteo_espacio",
      "crafteo_industria"
   ),
   CRAFTEO_GLEBA(
      "crafteo_gleba",
      Category.CRAFTEOS,
      "Recetas de Gleba",
      "Armadura y armas glebanoides, cuero engrasado, antorcha de dilitio.",
      false,
      Feature.Applies.RELOAD,
      "crafteo_gleba",
      "crafteo_selva"
   ),
   CRAFTEO_LIMBO(
      "crafteo_limbo",
      Category.CRAFTEOS,
      "Recetas del Limbo",
      "Polvos, tridente, recolector de almas, armadura del Limbo y corazón dorado.",
      false,
      Feature.Applies.RELOAD,
      "crafteo_limbo",
      "crafteo_gleba"
   ),
   CRAFTEO_MAGIA(
      "crafteo_magia",
      Category.CRAFTEOS,
      "Recetas mágicas",
      "Cristales comprimidos y la armadura mágica.",
      false,
      Feature.Applies.RELOAD,
      "crafteo_magia",
      "crafteo_limbo"
   ),
   CRAFTEO_MARTILLO(
      "crafteo_martillo",
      Category.CRAFTEOS,
      "Martillo de netherite",
      "El martillo que repara con experiencia.",
      false,
      Feature.Applies.RELOAD,
      "crafteo_martillo"
   ),
   CRAFTEO_KIT_COFRES(
      "crafteo_kit_cofres",
      Category.CRAFTEOS,
      "Kit de protección de cofres",
      "Para poner contraseña a los cofres.",
      false,
      Feature.Applies.RELOAD,
      "crafteo_kit_cofres"
   ),
   CRAFTEO_ARCO_WARDEN(
      "crafteo_arco_warden",
      Category.CRAFTEOS,
      "Arco del Warden",
      "Se craftea con el corazón del Warden.",
      false,
      Feature.Applies.RELOAD,
      "crafteo_arco_warden"
   ),
   CRAFTEO_ESCUDO_COLOSO(
      "crafteo_escudo_coloso",
      Category.CRAFTEOS,
      "Escudo del coloso",
      "Se craftea con el núcleo del Coloso de Ámbar.",
      false,
      Feature.Applies.RELOAD,
      "crafteo_escudo_coloso"
   ),
   CRAFTEO_CUCHARA(
      "crafteo_cuchara",
      Category.CRAFTEOS,
      "Cuchara para revivir",
      "La cuchara del ritual de la fogata (hecha con cosas del Limbo).",
      false,
      Feature.Applies.RELOAD,
      "crafteo_cuchara"
   ),
   CRAFTEO_PILDORA(
      "crafteo_pildora", Category.CRAFTEOS, "Píldora contra la zombificación", "La cura de la zombificación.", false, Feature.Applies.RELOAD, "crafteo_pildora"
   ),
   TRAGAMONEDAS("tragamonedas", Category.CASINO, "Tragamonedas", "Las máquinas tragamonedas aceptan fichas y dan premios.", false, Feature.Applies.LIVE, null),
   CAMBISTA("cambista", Category.CASINO, "Cambista e intercambio", "El cambista de fichas y el pedestal de intercambio.", false, Feature.Applies.LIVE, null),
   TOKEN_HOMBRO(
      "token_hombro",
      Category.CASINO,
      "Token Micosafío",
      "La tirada rarísima del tragamonedas que recarga los premios de las misiones.",
      false,
      Feature.Applies.LIVE,
      null,
      "tragamonedas"
   ),
   SUBASTAS("subastas", Category.ECONOMIA, "Subastas", "La casa de subastas (/ah) y las subastas de los admins (/subasta).", false, Feature.Applies.LIVE, null),
   COMERCIANTES(
      "comerciantes",
      Category.ECONOMIA,
      "Comerciantes robot",
      "Los comerciantes verdes comercian. Sus talleres aparecen en terreno nuevo.",
      false,
      Feature.Applies.LIVE,
      null
   ),
   MISIONES("misiones", Category.ECONOMIA, "Misiones diarias", "El pedestal de misiones diarias y sus premios.", false, Feature.Applies.LIVE, null),
   CREEPERS_JURASICOS(
      "creepers_jurasicos", Category.MOBS, "Creepers jurásicos", "Algunos creepers nuevos aparecen como creepers jurásicos.", false, Feature.Applies.LIVE, null
   ),
   CORAZON_WARDEN("corazon_warden", Category.MOBS, "Corazón del Warden", "El Warden suelta su corazón al morir.", false, Feature.Applies.LIVE, null),
   EVENTO_CRISTALES(
      "evento_cristales",
      Category.EVENTOS,
      "Evento de cristales automático",
      "Cada tanto aparece un cristal gigante custodiado. Los admins igual pueden empezarlo a mano.",
      false,
      Feature.Applies.LIVE,
      null
   ),
   HORA_DEL_TESORO(
      "hora_del_tesoro",
      Category.EVENTOS,
      "Hora del tesoro",
      "Los admins pueden activar la hora del tesoro, que hace más probable el Token Micosafío.",
      false,
      Feature.Applies.LIVE,
      null,
      "token_hombro"
   );

   public final String id;
   public final Category category;
   public final String title;
   public final String description;
   public final boolean defaultNewWorld;
   public final Feature.Applies applies;
   public final String pack;
   private final String[] requires;

   Feature(String id, Category category, String title, String description, boolean defaultNewWorld, Feature.Applies applies, String pack, String... requires) {
      this.id = id;
      this.category = category;
      this.title = title;
      this.description = description;
      this.defaultNewWorld = defaultNewWorld;
      this.applies = applies;
      this.pack = pack;
      this.requires = requires;
   }

   public boolean on() {
      return SeasonConfig.on(this);
   }

   public List<Feature> requires() {
      return Arrays.stream(this.requires).map(id -> (Feature)byId(id).orElseThrow()).toList();
   }

   public static Optional<Feature> byId(String id) {
      for (Feature f : values()) {
         if (f.id.equals(id)) {
            return Optional.of(f);
         }
      }

      return Optional.empty();
   }

   public enum Applies {
      LIVE("Al instante"),
      RELOAD("Al instante (recarga los datos)"),
      RESTART("Al reiniciar el servidor");

      public final String text;

      Applies(String text) {
         this.text = text;
      }
   }
}
