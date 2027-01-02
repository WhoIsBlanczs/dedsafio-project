package ar.hombrosafio;

public enum RouletteDifficultyChange {
   NATURAL_REGEN_OFF(
      "regeneracion",
      "Regeneración natural desactivada",
      "El Momento Micosafío consumió la vitalidad natural: la comida ya no regenera vida. Solo curan las pociones o efectos directos."
   ),
   PEARL_DAMAGE_10(
      "perlas_10",
      "Las Ender Pearls hacen 10 de daño",
      "El Momento Micosafío corrompió el End: las Ender Pearls ahora causan 10 de daño base (5 corazones) al teletransportarse."
   ),
   PEARL_BYPASS_ARMOR(
      "perlas_ignoran_armadura",
      "El daño de Ender Pearls ignora la armadura",
      "El Momento Micosafío desgarró las defensas del vacío: el daño de las Ender Pearls ahora ignora por completo la armadura."
   ),
   FIRE_DAMAGE_X3(
      "fuego_x3",
      "El fuego y la lava hacen el triple de daño",
      "El Momento Micosafío avivó las llamas infernales: el fuego, la lava y el magma ahora infligen el triple de daño."
   ),
   FIRE_DAMAGE_X10(
      "fuego_x10",
      "El fuego y la lava hacen 10 veces más daño",
      "El Momento Micosafío desató un calor abrasador: el fuego, la lava y el magma hacen 10 veces más daño. El contacto es mortal."
   ),
   FALL_DAMAGE_X2(
      "caida_x2", "El daño por caída se duplica", "El Momento Micosafío alteró la gravedad: el daño por caída se duplica en todo el mundo. Midan cada salto."
   ),
   SPIDERS_STRENGTH_3(
      "aranas_fuerza_3", "Las arañas tienen Fuerza III", "El Momento Micosafío mutó a los arácnidos: todas las arañas obtienen Fuerza III permanente."
   ),
   SPIDERS_STRENGTH_4(
      "aranas_fuerza_4",
      "Las arañas tienen Fuerza IV",
      "El Momento Micosafío desató la furia de las arañas: ahora poseen Fuerza IV permanente. Un golpe puede ser mortal."
   ),
   AIR_X5(
      "oxigeno_x5",
      "El oxígeno se consume cinco veces más rápido",
      "El Momento Micosafío volvió sofocantes las aguas: el oxígeno se consume 5 veces más rápido al sumergirse."
   ),
   DROWNING_X10(
      "ahogamiento_x10",
      "El ahogamiento hace 10 veces más daño",
      "El Momento Micosafío volvió letales las profundidades: el daño por ahogamiento se multiplica por 10. No se queden sin aire."
   ),
   MILK_DISABLED(
      "leche_desactivada",
      "La leche deja de quitar efectos",
      "El Momento Micosafío anuló los efectos lácteos: beber leche ya no quitará ningún efecto ni veneno."
   ),
   GOLEMS_DISABLED(
      "golems_desactivados",
      "No se pueden invocar Gólems de Hierro ni de Nieve",
      "El Momento Micosafío expulsó a los protectores: no se pueden crear gólems de hierro ni de nieve con bloques."
   ),
   NO_SAPLINGS(
      "sin_brotes",
      "Los árboles ya no dejan brotes",
      "El Momento Micosafío marchitó los bosques: talar árboles ya no soltará brotes. Cuiden la madera que tienen."
   ),
   COWS_NO_MILK(
      "vacas_sin_leche",
      "No se puede obtener leche de las vacas",
      "El Momento Micosafío secó al ganado: las vacas y champivacas ya no permiten ordeñar leche con un cubo."
   ),
   NO_DOOR_AIR(
      "puertas_sin_aire",
      "Puertas y trampillas ya no permiten respirar bajo el agua",
      "El Momento Micosafío inundó todo resquicio: puertas y trampillas ya no crean bolsas de aire para respirar bajo el agua."
   ),
   MAGMA_INSTANT_KILL(
      "magma_instakill",
      "Los bloques de magma matan al instante",
      "El Momento Micosafío sobrecalentó las piedras del Nether: pisar un bloque de magma mata al instante ignorando armadura."
   ),
   SPIDERS_SPEED_1(
      "aranas_velocidad_1",
      "Las arañas tienen Velocidad I permanente",
      "El Momento Micosafío agilizó a las arañas: obtienen Velocidad I permanente para perseguir a sus presas."
   ),
   NUCLEAR_CREEPERS(
      "creepers_nucleares",
      "Los creepers normales son ahora Creepers Nucleares",
      "El Momento Micosafío irradió a los creepers: todo creeper que aparezca solo será un Creeper Nuclear, con una explosión que mata a 40 bloques. Escudo y distancia."
   ),
   NUCLEAR_CREEPERS_10(
      "creepers_nucleares_10",
      "Uno de cada diez creepers es Nuclear",
      "El Momento Micosafío dejó radiación suelta: uno de cada diez creepers que aparezcan solos será un Creeper Nuclear. Nunca sabés cuál."
   ),
   JURASSIC_CREEPERS(
      "creepers_jurasicos",
      "Todos los creepers son Creepers Jurásicos",
      "El Momento Micosafío trajo al pasado: todo creeper que aparezca solo será un Creeper Jurásico, en cualquier dimensión."
   ),
   ZOMBIES_CLIMBERS(
      "zombis_trepadores",
      "Los zombis trepan, no se queman y llevan espada",
      "El Momento Micosafío fortaleció a los zombis: trepan paredes como arañas, no se queman con el sol y llevan una espada que quita 3 corazones a una armadura del Limbo completa."
   ),
   ZOMBIES_FAST(
      "zombis_rapidos",
      "Los zombis tienen Velocidad II permanente",
      "El Momento Micosafío aceleró a los muertos: todos los zombis corren con Velocidad II permanente. Ya no alcanza con caminar para escaparles."
   ),
   ZOMBIES_DIAMOND(
      "zombis_diamante",
      "Los zombis llevan armadura de diamante Protección IV",
      "El Momento Micosafío acorazó a los muertos: todos los zombis llevan armadura completa de diamante con Protección IV. No la sueltan al morir."
   ),
   PHANTOMS_TNT(
      "phantoms_tnt",
      "Los phantoms llevan TNT y explotan al golpearte",
      "El Momento Micosafío armó a los phantoms: llevan una TNT encima y, en vez de morderte, explotan como un creeper eléctrico y mueren."
   ),
   ZOMBIES_ANY_LIGHT(
      "zombis_cualquier_luz",
      "Los zombis aparecen sin importar la luz",
      "El Momento Micosafío despertó a los muertos: los zombis aparecen en cualquier lugar, incluso a plena luz del día."
   ),
   CREEPERS_ANY_LIGHT(
      "creepers_cualquier_luz",
      "Los creepers aparecen sin importar la luz",
      "El Momento Micosafío sacó a los creepers de las sombras: aparecen en cualquier lugar, incluso a plena luz del día y junto a las antorchas."
   ),
   MOON_KILLS(
      "luna_mortal",
      "Mirar la Luna mata al instante",
      "El Momento Micosafío maldijo la Luna: quien la mire de frente, de noche y a cielo abierto, muere al instante, incluso con tótem."
   ),
   FLASHBANG_OVERWORLD(
      "flashbang_overworld",
      "Los Flashbang aparecen en el Overworld",
      "El Momento Micosafío dejó escapar a los Flashbang del Limbo: aparecen en todo el Overworld, de día y de noche, y ciegan al explotar."
   ),
   ZOMBIFICATION(
      "zombificacion",
      "Los zombis contagian la Zombificación",
      "El Momento Micosafío volvió contagiosos a los zombis: su golpe te infecta para siempre con 4 horas de Zombificación imborrable que al terminar mata o salta un tótem. Cada píldora suma 4 h."
   ),
   MOON_LIMBO(
      "luna_limbo",
      "Mirar la Luna te manda al Limbo",
      "El Momento Micosafío abrió un portal en la Luna: quien la mire de frente, de noche y a cielo abierto, es desterrado al Limbo al instante."
   ),
   LIMBO_HEARTS_ONE_BAR(
      "corazones_limbo_una_barra",
      "Los Corazones del Limbo curan solo una barra de vida",
      "El Momento Micosafío debilitó los Corazones del Limbo: cada uno devuelve y cura como mucho una barra de vida (10 corazones), no toda."
   ),
   TEXT("texto", "Texto personalizado", ""),
   GLEBA_BATS(
      "gleba_murcielagos",
      "Gleba se llena de Murciélagos Warden",
      "El Momento Micosafío despertó algo en Gleba: el planeta rojo se llena de Murciélagos Warden."
   ),
   BUTTONS_KILL(
      "botones_mortales",
      "Presionar un botón te mata",
      "El Momento Micosafío maldijo los botones: quien presione uno muere al instante, incluso con tótem. Piensen antes de abrir una puerta."
   ),
   PLATES_KILL(
      "placas_mortales",
      "Pisar una placa de presión te mata",
      "El Momento Micosafío maldijo las placas de presión: quien pise una muere al instante, incluso con tótem. Miren bien el suelo."
   );

   public final String id;
   public final String announcement;
   public final String description;

   RouletteDifficultyChange(String nullxx, String nullxxx, String nullxxxx) {
      this.id = nullxx;
      this.announcement = nullxxx;
      this.description = nullxxxx;
   }
}
