package ar.hombrosafio.compat;
/** Carga lo que otros contenidos necesitan antes de registrarse. */
public final class Arranque implements net.fabricmc.api.ModInitializer { @Override public void onInitialize() { Componentes.cargar(); } }
