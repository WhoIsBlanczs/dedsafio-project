package ar.hombrosafio;

import java.util.List;

/** Solo para compilar: la clase real está en Micosafío. */
public record BonfireViewPayload(boolean soulAvailable, boolean canRevive, boolean busy, int spoons, int forks, List<ViewSnapshot.Fallen> fallen, String message, boolean started) {
}
