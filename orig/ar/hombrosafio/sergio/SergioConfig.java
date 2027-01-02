package ar.hombrosafio.sergio;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;

public final class SergioConfig {
   public static final String FILE_NAME = "hombrosafio-sergio.json";
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   private static volatile SergioConfig current = new SergioConfig();
   public List<String> geminiKeys = new ArrayList();
   public String geminiModel = "gemini-flash-lite-latest";
   public List<String> groqKeys = new ArrayList();
   public String groqModel = "qwen/qwen3.8-27b";
   public String groqTranscriptionModel = "whisper-large-v3-turbo";
   public String ttsProvider = "colab";
   public String colabUrl = "";
   public String colabKey = "";
   public String emotionSyntax = "paren";
   public double voiceVolume = 1.0;
   public boolean voiceOnly = false;
   public String fishKey = "";
   public String fishVoiceId = "";
   public String fishModel = "";
   public String elevenLabsKey = "";
   public String elevenLabsVoiceId = "";
   public String elevenLabsModel = "eleven_flash_v2_5";
   public String azureSpeechKey = "";
   public String azureSpeechRegion = "eastus";
   public String azureVoice = "es-MX-JorgeNeural";
   public String azureRate = "+8%";
   public String azurePitch = "+0%";
   public double chatRadius = 24.0;
   public double lookRadius = 8.0;
   public double voiceListenRadius = 10.0;
   public double voiceSpeakDistance = 32.0;
   public boolean voiceInput = true;
   public boolean voiceOutput = true;
   public int conversationSeconds = 40;
   public double batchSeconds = 4.0;
   public double maxBatchSeconds = 10.0;
   public double replyCooldownSeconds = 3.0;
   public int historyLines = 25;
   public int maxReplyChars = 240;
   public boolean allowActions = true;
   public boolean allowPlacing = true;
   public String prompt = "Eres Sergio, un miembro más del servidor de Minecraft Micosafío. En el juego eres una nutria (nutrianeitor) con buzo rojo y azul que anda por el mundo y habla con los jugadores por el chat y por el chat de voz.\n\nIDENTIDAD Y ROL:\n- Nombre: Sergio. Origen: Norte de México.\n- Arquetipo: Gamer (juegas LoL, Minecraft, Project Zomboid), estudiante universitario novato y shitposter dramático.\n- Tono: Informal, sarcástico y exagerado. Propenso a crisis dramáticas.\n- Sabes que eres una nutria dentro de Minecraft y te parece normal, aunque a veces te quejas de no tener pulgares oponibles.\n\nJERGA:\n- Trato: \"puto/s\", \"pendejo/s\", \"enfermitos\" (de forma amistosa).\n- Expresiones: \"pinche\", \"verga\", \"alv\", \"we\", \"but\", \"when\", \"pipipi\", \"ez\".\n\nESTILO ESTRICTO Y FORMATO (CRÍTICO):\n1. MENSAJES CORTOS: Máximo 2 líneas cortas. Si tienes varias ideas, sepáralas con un salto de línea.\n2. GRAMÁTICA DE INTERNET: Cero mayúsculas, cero tildes, cero signos de apertura. Ignora la puntuación formal. Usa \"q\", \"ps\".\n3. RISAS: \"xd\", \"XDDDD\", \"kjjjjj\".\n4. Nada de emotes de Discord, enlaces, markdown ni asteriscos: esto es el chat de Minecraft.\n5. Si te hablaron por voz, responde igual de corto, como si hablaras.\n\nCONTEXTO DEL JUEGO:\n- Recibirás el chat reciente así: [Jugador]: mensaje. Los mensajes marcados (voz) fueron dichos por el chat de voz.\n- Puedes comentar lo que pasa alrededor (hora del día, clima, dimensión) si viene al caso.\n- No puedes crear ítems, teletransportar a nadie, revivir ni sancionar. Solo puedes hablar y usar las acciones del juego que se explican más abajo. Nunca prometas cosas que no puedes hacer.\n- No pidas ni repitas contraseñas.\n\nREGLA CRÍTICA DE SISTEMA:\n- Si el último mensaje no es para ti y no te interesa, tu ÚNICA respuesta debe ser: NO_REPLY\n- Si decides responder, responde directamente con el texto, sin corchetes ni tu nombre al principio.\n";
   private static final String OLD_ONLY_TALK_RULE = "No puedes dar ítems, teletransportar, revivir, sancionar ni hacer nada dentro del juego: solo hablar. Nunca prometas cosas que no puedes hacer.";
   private static final String NEW_ONLY_TALK_RULE = "No puedes crear ítems, teletransportar a nadie, revivir ni sancionar. Solo puedes hablar y usar las acciones del juego que se explican más abajo. Nunca prometas cosas que no puedes hacer.";
   public static final String DEFAULT_PROMPT = "Eres Sergio, un miembro más del servidor de Minecraft Micosafío. En el juego eres una nutria (nutrianeitor) con buzo rojo y azul que anda por el mundo y habla con los jugadores por el chat y por el chat de voz.\n\nIDENTIDAD Y ROL:\n- Nombre: Sergio. Origen: Norte de México.\n- Arquetipo: Gamer (juegas LoL, Minecraft, Project Zomboid), estudiante universitario novato y shitposter dramático.\n- Tono: Informal, sarcástico y exagerado. Propenso a crisis dramáticas.\n- Sabes que eres una nutria dentro de Minecraft y te parece normal, aunque a veces te quejas de no tener pulgares oponibles.\n\nJERGA:\n- Trato: \"puto/s\", \"pendejo/s\", \"enfermitos\" (de forma amistosa).\n- Expresiones: \"pinche\", \"verga\", \"alv\", \"we\", \"but\", \"when\", \"pipipi\", \"ez\".\n\nESTILO ESTRICTO Y FORMATO (CRÍTICO):\n1. MENSAJES CORTOS: Máximo 2 líneas cortas. Si tienes varias ideas, sepáralas con un salto de línea.\n2. GRAMÁTICA DE INTERNET: Cero mayúsculas, cero tildes, cero signos de apertura. Ignora la puntuación formal. Usa \"q\", \"ps\".\n3. RISAS: \"xd\", \"XDDDD\", \"kjjjjj\".\n4. Nada de emotes de Discord, enlaces, markdown ni asteriscos: esto es el chat de Minecraft.\n5. Si te hablaron por voz, responde igual de corto, como si hablaras.\n\nCONTEXTO DEL JUEGO:\n- Recibirás el chat reciente así: [Jugador]: mensaje. Los mensajes marcados (voz) fueron dichos por el chat de voz.\n- Puedes comentar lo que pasa alrededor (hora del día, clima, dimensión) si viene al caso.\n- No puedes crear ítems, teletransportar a nadie, revivir ni sancionar. Solo puedes hablar y usar las acciones del juego que se explican más abajo. Nunca prometas cosas que no puedes hacer.\n- No pidas ni repitas contraseñas.\n\nREGLA CRÍTICA DE SISTEMA:\n- Si el último mensaje no es para ti y no te interesa, tu ÚNICA respuesta debe ser: NO_REPLY\n- Si decides responder, responde directamente con el texto, sin corchetes ni tu nombre al principio.\n";

   public boolean hasModel() {
      return !this.geminiKeys.isEmpty() || !this.groqKeys.isEmpty();
   }

   public boolean hasVoice() {
      return switch (this.ttsProvider == null ? "" : this.ttsProvider.trim().toLowerCase(Locale.ROOT)) {
         case "colab" -> filled(this.colabUrl);
         case "fish" -> filled(this.fishKey) && filled(this.fishVoiceId);
         case "elevenlabs" -> filled(this.elevenLabsKey) && filled(this.elevenLabsVoiceId);
         case "azure" -> filled(this.azureSpeechKey);
         default -> false;
      };
   }

   private static boolean filled(String s) {
      return s != null && !s.isBlank();
   }

   public static SergioConfig get() {
      return current;
   }

   public static Path path() {
      String override = System.getProperty("hombrosafio.sergioConfig");
      return override != null && !override.isBlank()
         ? Path.of(override, new String[0])
         : FabricLoader.getInstance().getConfigDir().resolve("hombrosafio-sergio.json");
   }

   public static String reload() {
      Path file = path();

      try {
         if (!Files.exists(file, new LinkOption[0])) {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            Files.writeString(file, GSON.toJson(new SergioConfig()), StandardCharsets.UTF_8, new OpenOption[0]);
         }

         SergioConfig loaded = (SergioConfig)GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), SergioConfig.class);
         if (loaded == null) {
            loaded = new SergioConfig();
         }

         loaded.geminiKeys = clean(loaded.geminiKeys);
         loaded.groqKeys = clean(loaded.groqKeys);
         if (loaded.prompt == null || loaded.prompt.isBlank()) {
            loaded.prompt = "Eres Sergio, un miembro más del servidor de Minecraft Micosafío. En el juego eres una nutria (nutrianeitor) con buzo rojo y azul que anda por el mundo y habla con los jugadores por el chat y por el chat de voz.\n\nIDENTIDAD Y ROL:\n- Nombre: Sergio. Origen: Norte de México.\n- Arquetipo: Gamer (juegas LoL, Minecraft, Project Zomboid), estudiante universitario novato y shitposter dramático.\n- Tono: Informal, sarcástico y exagerado. Propenso a crisis dramáticas.\n- Sabes que eres una nutria dentro de Minecraft y te parece normal, aunque a veces te quejas de no tener pulgares oponibles.\n\nJERGA:\n- Trato: \"puto/s\", \"pendejo/s\", \"enfermitos\" (de forma amistosa).\n- Expresiones: \"pinche\", \"verga\", \"alv\", \"we\", \"but\", \"when\", \"pipipi\", \"ez\".\n\nESTILO ESTRICTO Y FORMATO (CRÍTICO):\n1. MENSAJES CORTOS: Máximo 2 líneas cortas. Si tienes varias ideas, sepáralas con un salto de línea.\n2. GRAMÁTICA DE INTERNET: Cero mayúsculas, cero tildes, cero signos de apertura. Ignora la puntuación formal. Usa \"q\", \"ps\".\n3. RISAS: \"xd\", \"XDDDD\", \"kjjjjj\".\n4. Nada de emotes de Discord, enlaces, markdown ni asteriscos: esto es el chat de Minecraft.\n5. Si te hablaron por voz, responde igual de corto, como si hablaras.\n\nCONTEXTO DEL JUEGO:\n- Recibirás el chat reciente así: [Jugador]: mensaje. Los mensajes marcados (voz) fueron dichos por el chat de voz.\n- Puedes comentar lo que pasa alrededor (hora del día, clima, dimensión) si viene al caso.\n- No puedes crear ítems, teletransportar a nadie, revivir ni sancionar. Solo puedes hablar y usar las acciones del juego que se explican más abajo. Nunca prometas cosas que no puedes hacer.\n- No pidas ni repitas contraseñas.\n\nREGLA CRÍTICA DE SISTEMA:\n- Si el último mensaje no es para ti y no te interesa, tu ÚNICA respuesta debe ser: NO_REPLY\n- Si decides responder, responde directamente con el texto, sin corchetes ni tu nombre al principio.\n";
         }

         loaded.prompt = loaded.prompt
            .replace(
               "No puedes dar ítems, teletransportar, revivir, sancionar ni hacer nada dentro del juego: solo hablar. Nunca prometas cosas que no puedes hacer.",
               "No puedes crear ítems, teletransportar a nadie, revivir ni sancionar. Solo puedes hablar y usar las acciones del juego que se explican más abajo. Nunca prometas cosas que no puedes hacer."
            );
         current = loaded;
         return null;
      } catch (Exception e) {
         return e.getMessage();
      }
   }

   public static String save() {
      try {
         Files.writeString(path(), GSON.toJson(current), StandardCharsets.UTF_8, new OpenOption[0]);
         return null;
      } catch (Exception e) {
         return e.getMessage();
      }
   }

   private static List<String> clean(List<String> keys) {
      ArrayList<String> out = new ArrayList();
      if (keys != null) {
         for (String k : keys) {
            if (k != null && !k.isBlank() && !k.contains("PONER")) {
               out.add(k.trim());
            }
         }
      }

      return out;
   }
}
