package ar.hombrosafio.sergio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class SergioAi {
   static final Logger LOG = LoggerFactory.getLogger("Hombrosafio/Sergio");
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8L)).build();
   private static final AtomicInteger GEMINI_KEY = new AtomicInteger();
   private static final AtomicInteger GROQ_KEY = new AtomicInteger();

   private SergioAi() {
   }

   static String reply(SergioConfig cfg, String system, String conversation) {
      if (!cfg.geminiKeys.isEmpty()) {
         JsonObject body = new JsonObject();
         body.add("systemInstruction", parts(text(system)));
         JsonArray contents = new JsonArray();
         JsonObject user = parts(text(conversation));
         user.addProperty("role", "user");
         contents.add(user);
         body.add("contents", contents);
         body.add("generationConfig", generation(0.75, 300));
         String out = gemini(cfg, body);
         if (out != null && !out.isBlank()) {
            return out;
         }
      }

      if (!cfg.groqKeys.isEmpty()) {
         JsonObject body = new JsonObject();
         body.addProperty("model", cfg.groqModel);
         body.addProperty("temperature", 0.7);
         body.addProperty("max_tokens", 300);
         JsonArray messages = new JsonArray();
         messages.add(message("system", system));
         messages.add(message("user", conversation));
         body.add("messages", messages);
         return groqChat(cfg, body);
      } else {
         return null;
      }
   }

   static String transcribe(SergioConfig cfg, short[] pcm) {
      byte[] wav = wav(pcm, 48000);
      if (!cfg.geminiKeys.isEmpty()) {
         JsonObject audio = new JsonObject();
         JsonObject inline = new JsonObject();
         inline.addProperty("mimeType", "audio/wav");
         inline.addProperty("data", Base64.getEncoder().encodeToString(wav));
         audio.add("inlineData", inline);
         JsonArray p = new JsonArray();
         p.add(audio);
         p.add(
            text(
               "Transcribe palabra por palabra lo que dice este audio de un jugador de Minecraft (probablemente en español). Devuelve solo la transcripción, sin comillas ni comentarios. Si no se entiende ninguna palabra, devuelve exactamente: (nada)"
            )
         );
         JsonObject user = new JsonObject();
         user.add("parts", p);
         user.addProperty("role", "user");
         JsonArray contents = new JsonArray();
         contents.add(user);
         JsonObject body = new JsonObject();
         body.add("contents", contents);
         body.add("generationConfig", generation(0.0, 200));
         String out = gemini(cfg, body);
         if (out != null) {
            return out;
         }
      }

      return !cfg.groqKeys.isEmpty() ? groqWhisper(cfg, wav) : null;
   }

   static short[] speak(SergioConfig cfg, String line) {
      return speak(cfg, line, null);
   }

   static short[] speak(SergioConfig cfg, String line, String voice) {
      if (!cfg.hasVoice()) {
         return null;
      }

      try {
         return switch (cfg.ttsProvider.trim().toLowerCase(Locale.ROOT)) {
            case "colab" -> colab(cfg, line, voice);
            case "fish" -> fish(cfg, line);
            case "elevenlabs" -> elevenLabs(cfg, line);
            case "azure" -> azure(cfg, line);
            default -> null;
         };
      } catch (Exception e) {
         LOG.warn("TTS {} falló: {}", cfg.ttsProvider, e.toString());
         return null;
      }
   }

   private static short[] colab(SergioConfig cfg, String line, String voice) throws Exception {
      JsonObject body = new JsonObject();
      body.addProperty("text", line);
      if (voice != null && !voice.isBlank()) {
         body.addProperty("voice", voice);
      }

      String base = cfg.colabUrl.trim().replaceAll("/+$", "");
      HttpRequest request = HttpRequest.newBuilder(URI.create(base + "/tts"))
         .timeout(Duration.ofSeconds(45L))
         .header("Content-Type", "application/json")
         .header("X-Sergio-Key", cfg.colabKey == null ? "" : cfg.colabKey.trim())
         .POST(BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
         .build();
      HttpResponse<byte[]> response = HTTP.send(request, BodyHandlers.ofByteArray());
      if (response.statusCode() != 200) {
         LOG.warn("Colab TTS respondió {}: {}", response.statusCode(), brief(new String((byte[])response.body(), StandardCharsets.UTF_8)));
         return null;
      } else {
         return fromWav((byte[])response.body());
      }
   }

   static List<String> colabVoices(SergioConfig cfg) {
      if ("colab".equalsIgnoreCase(cfg.ttsProvider == null ? "" : cfg.ttsProvider.trim()) && cfg.colabUrl != null && !cfg.colabUrl.isBlank()) {
         try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(cfg.colabUrl.trim().replaceAll("/+$", "") + "/voices"))
               .timeout(Duration.ofSeconds(10L))
               .header("X-Sergio-Key", cfg.colabKey == null ? "" : cfg.colabKey.trim())
               .GET()
               .build();
            HttpResponse<String> response = HTTP.send(request, BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
               return List.of();
            }

            ArrayList<String> list = new ArrayList();

            for (JsonElement v : JsonParser.parseString((String)response.body()).getAsJsonObject().getAsJsonArray("voices")) {
               list.add(v.getAsString());
            }

            return List.copyOf(list);
         } catch (Exception e) {
            return List.of();
         }
      } else {
         return List.of();
      }
   }

   private static short[] fish(SergioConfig cfg, String line) throws Exception {
      JsonObject body = new JsonObject();
      body.addProperty("text", line);
      body.addProperty("reference_id", cfg.fishVoiceId.trim());
      body.addProperty("format", "wav");
      body.addProperty("normalize", true);
      body.addProperty("latency", "normal");
      Builder builder = HttpRequest.newBuilder(URI.create("https://api.fish.audio/v1/tts"))
         .timeout(Duration.ofSeconds(30L))
         .header("Authorization", "Bearer " + cfg.fishKey.trim())
         .header("Content-Type", "application/json");
      if (cfg.fishModel != null && !cfg.fishModel.isBlank()) {
         builder.header("model", cfg.fishModel.trim());
      }

      HttpResponse<byte[]> response = HTTP.send(
         builder.POST(BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8)).build(), BodyHandlers.ofByteArray()
      );
      if (response.statusCode() != 200) {
         LOG.warn("Fish Audio respondió {}: {}", response.statusCode(), brief(new String((byte[])response.body(), StandardCharsets.UTF_8)));
         return null;
      } else {
         return fromWav((byte[])response.body());
      }
   }

   private static short[] elevenLabs(SergioConfig cfg, String line) throws Exception {
      JsonObject body = new JsonObject();
      body.addProperty("text", line);
      body.addProperty("model_id", cfg.elevenLabsModel);
      HttpRequest request = HttpRequest.newBuilder(
            URI.create(
               "https://api.elevenlabs.io/v1/text-to-speech/"
                  + URLEncoder.encode(cfg.elevenLabsVoiceId.trim(), StandardCharsets.UTF_8)
                  + "?output_format=pcm_24000"
            )
         )
         .timeout(Duration.ofSeconds(30L))
         .header("xi-api-key", cfg.elevenLabsKey.trim())
         .header("Content-Type", "application/json")
         .POST(BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
         .build();
      HttpResponse<byte[]> response = HTTP.send(request, BodyHandlers.ofByteArray());
      if (response.statusCode() != 200) {
         LOG.warn("ElevenLabs respondió {}: {}", response.statusCode(), brief(new String((byte[])response.body(), StandardCharsets.UTF_8)));
         return null;
      } else {
         return resample(pcm16((byte[])response.body(), 0, ((byte[])response.body()).length), 1, 24000);
      }
   }

   private static short[] azure(SergioConfig cfg, String line) throws Exception {
      String ssml = "<speak version=\"1.0\" xmlns=\"http://www.w3.org/2001/10/synthesis\" xml:lang=\"es-MX\"><voice name=\""
         + xml(cfg.azureVoice)
         + "\"><prosody rate=\""
         + xml(cfg.azureRate)
         + "\" pitch=\""
         + xml(cfg.azurePitch)
         + "\">"
         + xml(line)
         + "</prosody></voice></speak>";
      HttpRequest request = HttpRequest.newBuilder(URI.create("https://" + cfg.azureSpeechRegion.trim() + ".tts.speech.microsoft.com/cognitiveservices/v1"))
         .timeout(Duration.ofSeconds(20L))
         .header("Ocp-Apim-Subscription-Key", cfg.azureSpeechKey.trim())
         .header("Content-Type", "application/ssml+xml")
         .header("X-Microsoft-OutputFormat", "raw-48khz-16bit-mono-pcm")
         .header("User-Agent", "hombrosafio-sergio")
         .POST(BodyPublishers.ofString(ssml, StandardCharsets.UTF_8))
         .build();
      HttpResponse<byte[]> response = HTTP.send(request, BodyHandlers.ofByteArray());
      if (response.statusCode() != 200) {
         LOG.warn("Azure TTS respondió {}", response.statusCode());
         return null;
      } else {
         return pcm16((byte[])response.body(), 0, ((byte[])response.body()).length);
      }
   }

   static short[] fromWav(byte[] wav) {
      ByteBuffer b = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
      int channels = 1;
      int rate = 48000;
      int bits = 16;
      int pos = 12;

      while (pos + 8 <= wav.length) {
         String id = new String(wav, pos, 4, StandardCharsets.US_ASCII);
         int size = b.getInt(pos + 4);
         if (id.equals("fmt ")) {
            channels = b.getShort(pos + 10);
            rate = b.getInt(pos + 12);
            bits = b.getShort(pos + 22);
         }

         if (id.equals("data")) {
            if (bits != 16) {
               throw new IllegalStateException("WAV de " + bits + " bits");
            }

            int len = size >= 0 && pos + 8 + size <= wav.length ? size : wav.length - pos - 8;
            return resample(pcm16(wav, pos + 8, len), channels, rate);
         }

         pos += 8 + size + (size & 1);
      }

      throw new IllegalStateException("WAV sin datos");
   }

   private static short[] pcm16(byte[] raw, int offset, int length) {
      short[] pcm = new short[length / 2];
      ByteBuffer.wrap(raw, offset, length - (length & 1)).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm);
      return pcm;
   }

   static short[] resample(short[] in, int channels, int rate) {
      channels = Math.max(1, channels);
      int frames = in.length / channels;
      float[] mono = new float[frames];

      for (int i = 0; i < frames; i++) {
         int sum = 0;

         for (int c = 0; c < channels; c++) {
            sum += in[i * channels + c];
         }

         mono[i] = (float)sum / channels;
      }

      if (rate == 48000) {
         short[] out = new short[frames];

         for (int i = 0; i < frames; i++) {
            out[i] = (short)mono[i];
         }

         return out;
      } else {
         int outLen = (int)(frames * 48000L / rate);
         short[] out = new short[outLen];

         for (int i = 0; i < outLen; i++) {
            double src = (double)i * rate / 48000.0;
            int a = Math.min((int)src, frames - 1);
            int c = Math.min(a + 1, frames - 1);
            double t = src - (int)src;
            out[i] = (short)Math.round(mono[a] * (1.0 - t) + mono[c] * t);
         }

         return out;
      }
   }

   private static String gemini(SergioConfig cfg, JsonObject body) {
      List<String> keys = cfg.geminiKeys;

      for (int attempt = 0; attempt < keys.size(); attempt++) {
         int idx = Math.floorMod(GEMINI_KEY.get(), keys.size());

         try {
            HttpRequest request = HttpRequest.newBuilder(
                  URI.create("https://generativelanguage.googleapis.com/v1beta/models/" + cfg.geminiModel + ":generateContent")
               )
               .timeout(Duration.ofSeconds(25L))
               .header("Content-Type", "application/json")
               .header("x-goog-api-key", (String)keys.get(idx))
               .POST(BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
               .build();
            HttpResponse<String> response = HTTP.send(request, BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() == 200) {
               JsonObject json = JsonParser.parseString((String)response.body()).getAsJsonObject();
               JsonArray candidates = json.getAsJsonArray("candidates");
               if (candidates != null && !candidates.isEmpty()) {
                  JsonObject content = candidates.get(0).getAsJsonObject().getAsJsonObject("content");
                  if (content != null && content.has("parts")) {
                     StringBuilder sb = new StringBuilder();

                     for (JsonElement part : content.getAsJsonArray("parts")) {
                        JsonObject o = part.getAsJsonObject();
                        boolean thought = o.has("thought") && o.get("thought").getAsBoolean();
                        if (o.has("text") && !thought) {
                           sb.append(o.get("text").getAsString());
                        }
                     }

                     return sb.toString().trim();
                  }

                  return "";
               }

               return "";
            }

            LOG.warn("Gemini key #{} respondió {}: {}", new Object[]{idx + 1, response.statusCode(), brief((String)response.body())});
         } catch (Exception e) {
            LOG.warn("Gemini key #{} falló: {}", idx + 1, e.toString());
         }

         GEMINI_KEY.incrementAndGet();
      }

      return null;
   }

   private static String groqChat(SergioConfig cfg, JsonObject body) {
      List<String> keys = cfg.groqKeys;

      for (int attempt = 0; attempt < keys.size(); attempt++) {
         int idx = Math.floorMod(GROQ_KEY.get(), keys.size());

         try {
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.groq.com/openai/v1/chat/completions"))
               .timeout(Duration.ofSeconds(25L))
               .header("Content-Type", "application/json")
               .header("Authorization", "Bearer " + (String)keys.get(idx))
               .POST(BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8))
               .build();
            HttpResponse<String> response = HTTP.send(request, BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() == 200) {
               JsonObject json = JsonParser.parseString((String)response.body()).getAsJsonObject();
               return json.getAsJsonArray("choices").get(0).getAsJsonObject().getAsJsonObject("message").get("content").getAsString().trim();
            }

            LOG.warn("Groq key #{} respondió {}: {}", new Object[]{idx + 1, response.statusCode(), brief((String)response.body())});
         } catch (Exception e) {
            LOG.warn("Groq key #{} falló: {}", idx + 1, e.toString());
         }

         GROQ_KEY.incrementAndGet();
      }

      return null;
   }

   private static String groqWhisper(SergioConfig cfg, byte[] wav) {
      List<String> keys = cfg.groqKeys;

      for (int attempt = 0; attempt < keys.size(); attempt++) {
         int idx = Math.floorMod(GROQ_KEY.get(), keys.size());

         try {
            String boundary = "----hombrosafio" + UUID.randomUUID();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            field(out, boundary, "model", cfg.groqTranscriptionModel);
            field(out, boundary, "language", "es");
            field(out, boundary, "response_format", "text");
            out.writeBytes(
               ("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"voz.wav\"\r\nContent-Type: audio/wav\r\n\r\n")
                  .getBytes(StandardCharsets.UTF_8)
            );
            out.writeBytes(wav);
            out.writeBytes(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.groq.com/openai/v1/audio/transcriptions"))
               .timeout(Duration.ofSeconds(25L))
               .header("Content-Type", "multipart/form-data; boundary=" + boundary)
               .header("Authorization", "Bearer " + (String)keys.get(idx))
               .POST(BodyPublishers.ofByteArray(out.toByteArray()))
               .build();
            HttpResponse<String> response = HTTP.send(request, BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() == 200) {
               return ((String)response.body()).trim();
            }

            LOG.warn("Groq Whisper key #{} respondió {}: {}", new Object[]{idx + 1, response.statusCode(), brief((String)response.body())});
         } catch (Exception e) {
            LOG.warn("Groq Whisper key #{} falló: {}", idx + 1, e.toString());
         }

         GROQ_KEY.incrementAndGet();
      }

      return null;
   }

   private static void field(ByteArrayOutputStream out, String boundary, String name, String value) {
      out.writeBytes(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n" + value + "\r\n").getBytes(StandardCharsets.UTF_8));
   }

   static byte[] wav(short[] pcm, int rate) {
      ByteBuffer b = ByteBuffer.allocate(44 + pcm.length * 2).order(ByteOrder.LITTLE_ENDIAN);
      b.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + pcm.length * 2).put("WAVE".getBytes(StandardCharsets.US_ASCII));
      b.put("fmt ".getBytes(StandardCharsets.US_ASCII))
         .putInt(16)
         .putShort((short)1)
         .putShort((short)1)
         .putInt(rate)
         .putInt(rate * 2)
         .putShort((short)2)
         .putShort((short)16);
      b.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(pcm.length * 2);

      for (short s : pcm) {
         b.putShort(s);
      }

      return b.array();
   }

   private static JsonObject text(String t) {
      JsonObject o = new JsonObject();
      o.addProperty("text", t);
      return o;
   }

   private static JsonObject parts(JsonObject part) {
      JsonObject o = new JsonObject();
      JsonArray a = new JsonArray();
      a.add(part);
      o.add("parts", a);
      return o;
   }

   private static JsonObject message(String role, String content) {
      JsonObject o = new JsonObject();
      o.addProperty("role", role);
      o.addProperty("content", content);
      return o;
   }

   private static JsonObject generation(double temperature, int tokens) {
      JsonObject o = new JsonObject();
      o.addProperty("temperature", temperature);
      o.addProperty("maxOutputTokens", tokens);
      return o;
   }

   private static String xml(String s) {
      return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("'", "&apos;").replace("\"", "&quot;");
   }

   private static String brief(String s) {
      return s == null ? "" : (s.length() > 200 ? s.substring(0, 200) : s);
   }
}
