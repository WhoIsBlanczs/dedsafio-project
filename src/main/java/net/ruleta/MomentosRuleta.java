package net.ruleta;

import java.util.List;

/**
 * Los 14 Momentos Reviil del DEDsafío 4 Ruleta Fan Project. Salen en la ruleta roja junto a los de Micosafío;
 * su id lleva el prefijo «r:» y los activa MomentosReviil (no Micosafío).
 */
public final class MomentosRuleta {
	public static final String PREFIJO = "r:";

	public static final List<MomentosHS.Momento> TODOS = List.of(
			new MomentosHS.Momento(PREFIJO + "gas_arriba", null, "Gas tóxico invisible (subir)", "Reviil libera un gas tóxico invisible en todas las dimensiones. Durante este evento, todos deben permanecer por encima de la capa 250 o recibirán daño continuo hasta morir.", MomentosHS.Parametro.MINUTOS, 5, "gas"),
			new MomentosHS.Momento(PREFIJO + "gas_abajo", null, "Gas tóxico invisible (bajar)", "¡Reviil ha liberado un gas tóxico invisible! Antes que termine el temporizador TODOS deben DESCENDER a una Capa negativa (desde la -1 hacia abajo), o recibirán daño hasta morir.", MomentosHS.Parametro.MINUTOS, 5, "gas"),
			new MomentosHS.Momento(PREFIJO + "vida_oculta", null, "Vida oculta", "Reviil lanzó un conjuro con la Ruleta. Hasta que termine el contador no podrán ver su vida.", MomentosHS.Parametro.NINGUNO, 0, ""),
			new MomentosHS.Momento(PREFIJO + "sin_regeneracion", null, "Sin regeneración natural", "Reviil lanzó un conjuro con la Ruleta. Hasta que termine el contador no se puede regenerar vida de manera natural.", MomentosHS.Parametro.NINGUNO, 0, ""),
			new MomentosHS.Momento(PREFIJO + "creepers", null, "Lluvia de Creepers Eléctricos", "¡Reviil está haciendo llover Creepers Eléctricos! En un momento aleatorio y en más de una ocasión, puede aparecer un Creeper Eléctrico con 1 de Vida en tu posición.", MomentosHS.Parametro.NINGUNO, 0, ""),
			new MomentosHS.Momento(PREFIJO + "vida_oculta_creepers", null, "Vida oculta y Creepers Eléctricos", "Reviil lanzó un conjuro con la Ruleta. Hasta que termine el contador, no podrán ver su vida. Además, en un momento aleatorio y en más de una ocasión, puede aparecer un Creeper Eléctrico con 1 de Vida en tu posición.", MomentosHS.Parametro.NINGUNO, 0, ""),
			new MomentosHS.Momento(PREFIJO + "ceguera_creepers", null, "Ceguera y Creepers Eléctricos", "Reviil lanzó un conjuro con la Ruleta y dio ceguera por unos momentos! Además, en un momento aleatorio, y en más de una ocasión, puede aparecer un Creeper Eléctrico con 1 de Vida en tu posición.", MomentosHS.Parametro.NINGUNO, 0, ""),
			new MomentosHS.Momento(PREFIJO + "luna", null, "Maldición de la Luna", "¡Vaya horrible noche para tener una maldición! El primer jugador en mirar a la Luna recibirá daño instantáneo y morirá. Este cambio permanecerá hasta que alguien muera por esa razón. Luego será desactivado.", MomentosHS.Parametro.NINGUNO, 0, ""),
			new MomentosHS.Momento(PREFIJO + "creepers_negativas", null, "Creepers Eléctricos en Capas Negativas", "Reviil lanzó un conjuro con la Ruleta. En cualquier momento y de manera aleatoria aparecerán Creepers Eléctricos con 1 de Vida en tu posición. También activo: Deben estar en Capas Negativas.", MomentosHS.Parametro.MINUTOS, 5, ""),
			new MomentosHS.Momento(PREFIJO + "bunker_rayo", null, "Rayo mortal y Búnker", "¡Reviil nos está observando y quiere lanzar un rayo mortal! Eón construyó un Búnker para salvarnos. Todos deben estar DENTRO antes que termine el contador o recibirán daño hasta morir. Diríjanse a {bunker}.", MomentosHS.Parametro.MINUTOS, 5, "lugar"),
			new MomentosHS.Momento(PREFIJO + "bunker_agujeros", null, "Agujeros Negros", "¡No puede ser! ¡Reviil comprimió más de 700 millones de toneladas de Materia Roja y creó Agujeros Negros! Debemos llegar al Búnker creado por Eón antes que termine el contador para evitar ser absorbidos. Quien no esté dentro al finalizar el tiempo recibirá daño hasta morir. El Nether ha sido desactivado. Diríjanse a {bunker}.", MomentosHS.Parametro.MINUTOS, 5, "lugar"),
			new MomentosHS.Momento(PREFIJO + "bunker_meteoritos", null, "Lluvia de Meteoritos", "¡ReviiL ha iniciado una Lluvia de Meteoritos! Eón creó un Búnker para refugiarnos hasta que termine. Deben llegar allí antes que termine el contador o morirán. Diríjanse a {bunker}.", MomentosHS.Parametro.MINUTOS, 5, "lugar"),
			new MomentosHS.Momento(PREFIJO + "bunker_meteoritos_tornados", null, "Tornados y Bunkers", "¡Reviil ha iniciado una Tormenta con Tornados por toda la superficie! Eón creó un Búnker para refugiarnos hasta que termine. Antes que finalice el contador TODOS deben estar adentro o morirán. Diríjanse a {bunker}.", MomentosHS.Parametro.MINUTOS, 5, "lugar"),
			new MomentosHS.Momento(PREFIJO + "phora", null, "Momento Phora", "Los phoras han llegado, ponte a salvo!. Refúgiense en el búnker: {bunker}.", MomentosHS.Parametro.MINUTOS, 5, "phora"),
			new MomentosHS.Momento(PREFIJO + "eclipse", null, "Eclipse Solar", "Se acerca un Eclipse Solar. Regresen a sus bases inmediatamente.", MomentosHS.Parametro.NINGUNO, 0, "eclipse"));

	private MomentosRuleta() {
	}

	public static boolean esDeLaRuleta(String id) {
		return id != null && id.startsWith(PREFIJO);
	}
}
