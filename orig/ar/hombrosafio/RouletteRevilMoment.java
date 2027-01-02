package ar.hombrosafio;

public enum RouletteRevilMoment {
   REFUGE(
      "refugio",
      "¡Refugio: tenés 5 minutos para ponerte a salvo!",
      "El Momento Micosafío desató una catástrofe en todo el mundo: ¡tenemos que ir al refugio antes de que se agote el tiempo o morirán, incluso con tótem! Sigan las coordenadas de la barra."
   ),
   POSITION_SWAP(
      "intercambio_posiciones",
      "Intercambio aleatorio de posiciones activado",
      "El Momento Micosafío distorsiona el espacio: cada minuto los jugadores fuera del refugio intercambian posiciones al azar entre dimensiones. ¡Cuidado dónde pisan!"
   ),
   TOXIC_GAS_BELOW_250(
      "gas_debajo_250",
      "Gas tóxico por debajo de Y=250: preparación de 3 minutos",
      "El Momento Micosafío invocó un gas tóxico en todo el mundo: suban a Y=250 o más en 3 minutos. Quienes sigan abajo perderán 1 corazón por segundo ignorando armadura."
   ),
   TOXIC_GAS_ABOVE_MINUS_10(
      "gas_arriba_menos_10",
      "Gas tóxico por encima de Y=-10: preparación de 3 minutos",
      "El Momento Micosafío cubrió la superficie con gas tóxico: bajen a Y=-10 o menos en 3 minutos. Quienes sigan arriba perderán 1 corazón por segundo ignorando armadura."
   ),
   JURASSIC_EXODUS(
      "dimension_jurasica",
      "¡Todos a la dimensión jurásica! Tenés 3 minutos",
      "El Momento Micosafío exige entrar a la Selva Ancestral en 3 minutos y quedarse allí. Al vencer el plazo, estar fuera causa 4 corazones/s de daño, sin importar la armadura."
   ),
   NUCLEAR_BOMBS(
      "bombas_nucleares",
      "¡Tres bombas nucleares! Tenés 3 minutos para desactivarlas",
      "El Momento Micosafío dejó 3 bombas en Overworld: desactiven en 3 min; errar detona. Radio 1500: 20 corazones + 1/s. Dimensiones cerradas; los que ya estaban fuera se salvan. Coordenadas en chat."
   ),
   ACID_RAIN(
      "lluvia_acida",
      "¡Lluvia ácida en el Overworld!",
      "El Momento Micosafío desató lluvia ácida en todo el Overworld: sin techo, 1 corazón cada 8 ticks, ignorando armadura. Dimensiones cerradas; quienes ya estaban en otra se salvan."
   ),
   TARGET_BIOME(
      "bioma",
      "¡Busquen el bioma indicado antes de que termine el plazo!",
      "El Momento Micosafío exige llegar al bioma indicado a tiempo y quedarse allí hasta el final. Tras el plazo, estar fuera causa 2 corazones/s de daño ignorando armadura."
   ),
   DEATH_VOTE(
      "votacion",
      "¡Votación obligatoria de muerte!",
      "El Momento Micosafío exige un voto único e irrevocable por otra persona. Al vencer el plazo, los más votados mueren al instante, incluso con tótem. Los empates del último puesto se sortean."
   ),
   ELECTRIC_CREEPERS(
      "creepers_electricos",
      "Creepers eléctricos de 1 de vida activados",
      "El Momento Micosafío desató una tormenta eléctrica: cada 45 a 120 segundos aparecerá un creeper cargado sobre cada jugador. Tienen solo 1 de vida pero su explosión es letal."
   ),
   GLEBA_EXODUS(
      "dimension_gleba",
      "¡Todos a Gleba! Tenés 3 minutos",
      "El Momento Micosafío exige viajar a Gleba en 3 minutos y quedarse allí. Al vencer el plazo, estar fuera causa 4 corazones/s de daño, sin importar la armadura."
   ),
   LIMBO_EXODUS(
      "dimension_limbo",
      "¡Todos al Limbo! Tenés 3 minutos",
      "El Momento Micosafío exige ir al Limbo en 3 minutos y quedarse allí: rompan una cama y dejen que la Parca los alcance. Al vencer el plazo, estar fuera causa 4 corazones/s de daño, sin importar armadura."
   ),
   LIMBO_WATER(
      "agua_limbo_mortal",
      "¡El agua del Limbo se volvió mortal!",
      "El Momento Micosafío envenenó el mar del Limbo: su agua quita 3 corazones por segundo, sin importar la armadura, y puede matar. Al terminar, vuelve a su efecto normal y deja de matar."
   ),
   METEOR_SHOWER(
      "lluvia_meteoritos",
      "¡Lluvia de meteoritos sobre el mundo!",
      "El Momento Micosafío desató una lluvia de meteoritos: rocas incandescentes caen cerca de cada jugador, destrozan el terreno y causan un daño letal al impactar."
   ),
   GIANT_TORNADO(
      "tornado",
      "¡Un tornado gigante arrasa el mundo!",
      "El Momento Micosafío invocó un tornado gigante: destruye el terreno a su paso, arrastra a los jugadores hacia su vórtice y los lanza por los aires."
   ),
   MOUNTAIN("montana", "¡Todos a la montaña! Tenés 5 minutos", "El Momento Micosafío exige que todos estén en la montaña en 5 minutos.");

   public final String id;
   public final String announcement;
   public final String description;

   RouletteRevilMoment(String id, String announcement, String description) {
      this.id = id;
      this.announcement = announcement;
      this.description = description;
   }

   public static RouletteRevilMoment byId(String id) {
      for (RouletteRevilMoment moment : values()) {
         if (moment.id.equals(id)) {
            return moment;
         }
      }

      if ("gas_arriba_250".equals(id)) {
         return TOXIC_GAS_BELOW_250;
      } else {
         return "gas_debajo_menos_10".equals(id) ? TOXIC_GAS_ABOVE_MINUS_10 : null;
      }
   }
}
