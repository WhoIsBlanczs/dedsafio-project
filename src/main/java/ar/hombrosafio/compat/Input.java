package ar.hombrosafio.compat;
/** Teclas del jugador. La 1.21.1 no las manda al servidor: se deducen de su movimiento (P.getLastClientInput). */
public record Input(boolean forward, boolean backward, boolean left, boolean right, boolean jump, boolean shift, boolean sprint) { public static final Input EMPTY = new Input(false, false, false, false, false, false, false); }
