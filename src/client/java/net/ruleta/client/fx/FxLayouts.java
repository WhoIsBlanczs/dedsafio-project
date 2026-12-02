package net.ruleta.client.fx;

import java.util.Map;

/** Generado por tools_guia/fxshaders.py: uniforms (en el orden del bloque FxParams) y texturas de cada shader. */
final class FxLayouts {
   private FxLayouts() {
   }

   static final Map<String, String[]> UNIFORMS = Map.ofEntries(
      Map.entry("meteoritos", new String[]{"mat4 ModelViewMat", "mat4 ProjMat", "float Modo", "vec3 CamPos", "vec4 HumoA", "vec4 HumoB", "vec4 HumoC", "float Tiempo", "float Semilla", "float Fuerza", "float Avance", "float Polvo"}),
      Map.entry("agujero_bake", new String[]{"float Tiempo", "float Cara", "float Modo", "mat4 ModelViewMat", "mat4 ProjMat"}),
      Map.entry("agujero_cielo", new String[]{"mat4 ModelViewMat", "mat4 ProjMat", "float Alfa", "float Tiempo"}),
      Map.entry("agujero_objeto", new String[]{"mat4 ModelViewMat", "mat4 ProjMat", "mat4 VistaMundo", "float MezclaCielo", "vec3 CamRel", "vec3 QDer", "vec3 QArr", "float Tiempo", "float Escala", "float Gris"}),
      Map.entry("tornado_embudo", new String[]{"mat4 ModelViewMat", "mat4 ProjMat", "float Tiempo", "vec3 Niebla", "vec4 Capa", "vec4 Base", "vec4 Datos"}),
      Map.entry("tormenta_cielo", new String[]{"mat4 ModelViewMat", "mat4 ProjMat", "float Tiempo", "float Nivel", "float Rayo", "vec3 Niebla", "vec3 CamPos", "vec2 Losa", "vec4 Torn"}),
      Map.entry("phora", new String[]{"mat4 ModelViewMat", "mat4 ProjMat", "float Modo", "float Tiempo", "float Semilla", "vec4 HongoA", "vec4 HongoB", "vec4 HongoC"}),
      Map.entry("phora_cielo", new String[]{"mat4 ModelViewMat", "mat4 ProjMat", "float Tiempo", "float Fuerza", "float Destello"}),
      Map.entry("supernova", new String[]{"mat4 ModelViewMat", "mat4 ProjMat", "float Time", "float Charge", "float Expl", "float Fade", "float Debug", "float Mode", "float Intensity", "float SkyMix", "float SkyBright", "float SkyDark", "vec3 SphereCenter", "vec3 ViewDirW", "vec3 AxX", "vec3 AxY", "vec3 AxZ", "float Aparece", "vec3 StarDirW", "float CamY", "float Apoc", "float CloudQ", "float Radius"}),
      Map.entry("agujero_tinte", new String[]{"float Fuerza", "vec4 Neblina", "vec4 Rango", "mat4 ModelViewMat", "mat4 ProjMat"}),
      Map.entry("cielo_reviil", new String[]{"mat4 ModelViewMat", "mat4 ProjMat", "float Tiempo", "float Cubre", "vec4 Forma", "vec4 Grieta", "vec4 GrietaForma"}),
      Map.entry("eclipse", new String[]{"mat4 ModelViewMat", "mat4 ProjMat", "float Tiempo", "vec3 SolDir", "vec3 Lado", "vec3 Cielo", "vec3 Horizonte", "vec4 Fase", "vec2 Brillo"}),
      Map.entry("textura", new String[]{"mat4 ModelViewMat", "mat4 ProjMat"}),
      Map.entry("color", new String[]{"mat4 ModelViewMat", "mat4 ProjMat"})
   );

   static final Map<String, String[]> TEXTURAS = Map.ofEntries(
      Map.entry("meteoritos", new String[]{}),
      Map.entry("agujero_bake", new String[]{}),
      Map.entry("agujero_cielo", new String[]{"Nebulosa", "Constelaciones"}),
      Map.entry("agujero_objeto", new String[]{"Nebulosa", "Constelaciones", "Escena", "EscenaProf"}),
      Map.entry("tornado_embudo", new String[]{}),
      Map.entry("tormenta_cielo", new String[]{}),
      Map.entry("phora", new String[]{}),
      Map.entry("phora_cielo", new String[]{}),
      Map.entry("supernova", new String[]{"DepthSampler"}),
      Map.entry("agujero_tinte", new String[]{"DiffuseSampler", "DepthSampler"}),
      Map.entry("cielo_reviil", new String[]{}),
      Map.entry("eclipse", new String[]{}),
      Map.entry("textura", new String[]{"Sampler0"}),
      Map.entry("color", new String[]{})
   );
}
