package ar.hombrosafio.sergio;

import ar.hombrosafio.compat.P;
import ar.hombrosafio.auth.AuthManager;
import ar.hombrosafio.sergio.SergioActions.Action;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class SergioBrain {
   static final ExecutorService WORKERS = Executors.newFixedThreadPool(2, r -> {
      Thread t = new Thread(r, "Hombrosafio-Sergio");
      t.setDaemon(true);
      return t;
   });
   static final boolean VOICECHAT = FabricLoader.getInstance().isModLoaded("voicechat");
   private static final Pattern NAME = Pattern.compile("(?iu)\\bserg(io|e|i|ito|iño)?\\b|\\bnutri");
   private static final Pattern THINK = Pattern.compile("(?is)<think>.*?</think>");
   private static final Pattern EMOTE = Pattern.compile("<a?:\\w+:\\d+>|:[a-z_]+:");
   private static final Pattern LEADING_TAG = Pattern.compile("(?i)^(\\s*\\[(\\d+|sergio)\\]\\s*)+");
   private static final Pattern EMOTION = Pattern.compile("^\\s*((?:[\\(\\[][a-zA-Z][a-zA-Z _-]{1,23}[\\)\\]]\\s*)+)");
   private static final Pattern EMOTION_WORD = Pattern.compile("[\\(\\[]([a-zA-Z][a-zA-Z _-]{1,23})[\\)\\]]");
   public static volatile List<String> VOICES = List.of();
   private static final Pattern SELF_PREFIX = Pattern.compile("(?i)^\\s*(sergio|\\[sergio\\])\\s*:\\s*");
   static final Set<SergioEntity> LIVE = Collections.newSetFromMap(new IdentityHashMap());
   private static final Map<UUID, SergioBrain.Mind> MINDS = new HashMap();
   private static final Map<UUID, Long> CONVERSATION = new HashMap();
   private static final List<SergioBrain.Line> OUTBOX = new ArrayList();
   static volatile List<SergioBrain.Spot> SPOTS = List.of();
   private static MinecraftServer server;
   private static long tick;

   private SergioBrain() {
   }

   public static short[] synthesizeForTest(String line) {
      return SergioAi.speak(SergioConfig.get(), line);
   }

   static void start(MinecraftServer s) {
      server = s;
   }

   static void stop() {
      server = null;
      LIVE.clear();
      MINDS.clear();
      CONVERSATION.clear();
      OUTBOX.clear();
      SPOTS = List.of();
   }

   static void tick(MinecraftServer s) {
      tick++;
      if (tick % 5L == 0L) {
         flushPending();
         updateIcons(s);
      }

      if (tick % 6000L == 1L) {
         refreshVoices();
      }

      Iterator<SergioBrain.Line> it = OUTBOX.iterator();

      while (it.hasNext()) {
         SergioBrain.Line line = (SergioBrain.Line)it.next();
         if (line.at <= tick) {
            it.remove();
            if (line.level.getEntity(line.sergio) instanceof SergioEntity sergio && sergio.isAlive()) {
               say(sergio, line.text);
            }
         }
      }

      if (tick % 10L == 0L) {
         long now = System.currentTimeMillis();
         ArrayList<SergioBrain.Spot> spots = new ArrayList(LIVE.size());

         for (SergioEntity e : LIVE) {
            if (e.isAlive()) {
               long talking = e.isTalking() ? now + 1500L : 0L;
               spots.add(new SergioBrain.Spot(e.level(), e.getX(), e.getY(), e.getZ(), talking));
            }
         }

         SPOTS = List.copyOf(spots);
      }
   }

   public static void refreshVoices() {
      SergioConfig cfg = SergioConfig.get();
      WORKERS.execute(() -> VOICES = SergioAi.colabVoices(cfg));
   }

   public static String chatText(String line) {
      return EMOTION.matcher(line).replaceFirst("").strip();
   }

   public static String voiceText(String line, SergioConfig cfg) {
      Matcher m = EMOTION.matcher(line);
      if (!m.find()) {
         return line.strip();
      }

      String rest = line.substring(m.end()).strip();
      String mode = cfg.emotionSyntax == null ? "paren" : cfg.emotionSyntax.trim().toLowerCase(Locale.ROOT);
      if (mode.equals("none")) {
         return rest;
      }

      StringBuilder sb = new StringBuilder();
      Matcher w = EMOTION_WORD.matcher(m.group(1));

      while (w.find()) {
         String e = w.group(1).strip().toLowerCase(Locale.ROOT);
         sb.append(mode.equals("bracket") ? "[" + e + "] " : "(" + e + ") ");
      }

      return (sb + rest).strip();
   }

   private static String voicePrompt(SergioConfig cfg) {
      if (VOICECHAT && cfg.voiceOutput && cfg.hasVoice()) {
         StringBuilder sb = new StringBuilder(
            "\nTU VOZ (lo que escribes también se escucha con tu voz en el chat de voz):\n- Puedes empezar cada línea con UNA emoción entre paréntesis para que tu voz suene así: (angry) (shouting) (sad) (crying) (laughing) (excited) (surprised) (scared) (whispering) (sarcastic) (relaxed). No se ve en el chat. Úsalas cuando encajen con lo que dices, no en todas las líneas.\n"
         );
         List<String> voices = VOICES;
         if (voices.size() > 1) {
            sb.append("- Además de tu voz normal (sergio) tienes estas voces para hacer el loco: ")
               .append(String.join(", ", voices.stream().filter(v -> !v.equals("sergio")).toList()))
               .append(
                  ". Para hablar con otra voz agrega al final la etiqueta <<voz:NOMBRE>>. Hazlo de vez en cuando por joda, para imitar a alguien o cuando te lo pidan; casi siempre usa tu voz normal.\n"
               );
         }

         return sb.toString();
      } else {
         return "";
      }
   }

   private static void updateIcons(MinecraftServer s) {
      Set<UUID> speaking = VOICECHAT ? SergioVoice.activeSpeakers() : Set.of();
      double r = SergioConfig.get().voiceListenRadius;

      for (SergioEntity sergio : LIVE) {
         SergioBrain.Mind mind = (SergioBrain.Mind)MINDS.get(sergio.getUUID());
         byte icon = 0;
         if (sergio.isTalking()) {
            icon = 3;
         } else if (mind != null && mind.busy) {
            icon = 2;
         } else if (mind != null && !mind.pendingSpeakers.isEmpty()) {
            icon = 1;
         } else {
            for (UUID id : speaking) {
               ServerPlayer p = s.getPlayerList().getPlayer(id);
               if (p != null && p.level() == sergio.level() && p.distanceToSqr(sergio) <= r * r) {
                  icon = 1;
                  break;
               }
            }
         }

         if (sergio.forcedIcon >= 0) {
            icon = sergio.forcedIcon;
         }

         sergio.setIcon(icon);
      }
   }

   static boolean nearSergio(Object level, double x, double y, double z, double radius, boolean ignoreTalking) {
      long now = System.currentTimeMillis();

      for (SergioBrain.Spot s : SPOTS) {
         if (s.level == level) {
            double dx = s.x - x;
            double dy = s.y - y;
            double dz = s.z - z;
            if (!(dx * dx + dy * dy + dz * dz > radius * radius)) {
               if (!ignoreTalking && s.talkingUntil > now) {
                  return false;
               }

               return true;
            }
         }
      }

      return false;
   }

   static void onChat(ServerPlayer player, String text, boolean voice) {
      if (server != null && !player.isSpectator() && text != null) {
         text = text.strip();
         if (!text.isEmpty() && !text.equalsIgnoreCase("(nada)")) {
            if (AuthManager.getInstance().isAuthenticated(player.getUUID())) {
               SergioConfig cfg = SergioConfig.get();
               SergioEntity nearest = null;
               double best = Double.MAX_VALUE;
               double radius = voice ? cfg.voiceListenRadius + 2.0 : cfg.chatRadius;
               String entry = "[" + player.getName().getString() + "]" + (voice ? " (voz)" : "") + ": " + text;

               for (SergioEntity sergio : LIVE) {
                  if (sergio.level() == player.level() && sergio.isAlive()) {
                     double d = sergio.distanceToSqr(player);
                     if (!(d > cfg.chatRadius * cfg.chatRadius)) {
                        remember(sergio, entry);
                        if (d < best && d <= radius * radius) {
                           best = d;
                           nearest = sergio;
                        }
                     }
                  }
               }

               if (nearest != null) {
                  if (addressed(player, nearest, text, cfg)) {
                     SergioBrain.Mind mind = mind(nearest);
                     long now = System.currentTimeMillis();
                     if (mind.pendingSpeakers.isEmpty()) {
                        mind.firstPending = now;
                     }

                     mind.lastPending = now;
                     mind.pendingSergio = nearest;
                     mind.pendingSpeakers.add(player.getUUID());
                     mind.lastSpeaker = player.getUUID();
                     mind.pendingVoice |= voice;
                     nearest.listenTo(player, 240);
                  }
               }
            }
         }
      }
   }

   private static void flushPending() {
      long now = System.currentTimeMillis();
      SergioConfig cfg = SergioConfig.get();

      for (SergioBrain.Mind mind : MINDS.values()) {
         if (!mind.pendingSpeakers.isEmpty() && !mind.busy) {
            boolean quiet = now - mind.lastPending >= cfg.batchSeconds * 1000.0;
            boolean tooLong = now - mind.firstPending >= cfg.maxBatchSeconds * 1000.0;
            if ((quiet || tooLong) && !(now - mind.lastReply < cfg.replyCooldownSeconds * 1000.0)) {
               SergioEntity sergio = mind.pendingSergio;
               List<String> names = new ArrayList();
               ServerPlayer main = null;

               for (UUID id : mind.pendingSpeakers) {
                  ServerPlayer p = server.getPlayerList().getPlayer(id);
                  if (p != null) {
                     names.add(p.getName().getString());
                     if (id.equals(mind.lastSpeaker)) {
                        main = p;
                     }
                  }
               }

               if (main == null && !names.isEmpty()) {
                  main = server.getPlayerList().getPlayerByName((String)names.getLast());
               }

               boolean voice = mind.pendingVoice;
               mind.pendingSpeakers.clear();
               mind.pendingVoice = false;
               mind.pendingSergio = null;
               if (sergio != null && sergio.isAlive() && !sergio.isRemoved() && main != null) {
                  String instruction = names.size() <= 1
                     ? null
                     : "Te escribieron varios a la vez (" + String.join(", ", names) + "). Responde en un solo mensaje a lo que te dijeron todos.";
                  ask(sergio, main, voice, instruction);
               }
            }
         }
      }
   }

   static void onVoice(UUID playerId, short[] pcm) {
      MinecraftServer s = server;
      if (s != null) {
         SergioConfig cfg = SergioConfig.get();
         if (cfg.hasModel()) {
            WORKERS.execute(() -> {
               String text = SergioAi.transcribe(cfg, pcm);
               if (text != null) {
                  s.execute(() -> {
                     ServerPlayer player = s.getPlayerList().getPlayer(playerId);
                     if (player != null) {
                        onChat(player, text, true);
                     }
                  });
               }
            });
         }
      }
   }

   static void onHit(SergioEntity sergio, ServerPlayer player) {
      SergioBrain.Mind mind = mind(sergio);
      long now = System.currentTimeMillis();
      if (now - mind.lastHit >= 6000L) {
         mind.lastHit = now;
         remember(sergio, "[SISTEMA]: " + player.getName().getString() + " te acaba de pegar un golpe.");
         ask(sergio, player, false, "Reacciona de forma dramática a que " + player.getName().getString() + " te pegó.", false);
      }
   }

   static void onGift(SergioEntity sergio, ServerPlayer player, ItemStack stack) {
      String what = stack.getCount() + " " + stack.getHoverName().getString() + " (" + BuiltInRegistries.ITEM.getKey(stack.getItem()) + ")";
      remember(sergio, "[SISTEMA]: " + player.getName().getString() + " te dio " + what + ".");
      SergioBrain.Mind mind = mind(sergio);
      long now = System.currentTimeMillis();
      if (now - mind.lastGift >= 15000L) {
         mind.lastGift = now;
         ask(sergio, player, false, "Reacciona corto a que " + player.getName().getString() + " te acaba de dar " + what + ".", false);
      }
   }

   static void sayNow(SergioEntity sergio, String text) {
      say(sergio, text);
      sergio.startTalking(30);
      remember(sergio, "[Sergio]: " + text);
   }

   private static boolean addressed(ServerPlayer player, SergioEntity sergio, String text, SergioConfig cfg) {
      if (NAME.matcher(text).find()) {
         return true;
      }

      Long until = (Long)CONVERSATION.get(player.getUUID());
      if (until != null && until > System.currentTimeMillis()) {
         return true;
      }

      if (player.distanceToSqr(sergio) > cfg.lookRadius * cfg.lookRadius) {
         return false;
      }

      Vec3 eye = player.getEyePosition();
      Vec3 to = sergio.position().add(0.0, sergio.getBbHeight() * 0.6, 0.0).subtract(eye).normalize();
      return player.getViewVector(1.0F).dot(to) > 0.9;
   }

   private static void ask(SergioEntity sergio, ServerPlayer player, boolean voice, String instruction) {
      ask(sergio, player, voice, instruction, true);
   }

   private static void ask(SergioEntity sergio, ServerPlayer player, boolean voice, String instruction, boolean act) {
      SergioBrain.Mind mind = mind(sergio);
      if (!mind.busy) {
         SergioConfig cfg = SergioConfig.get();
         sergio.listenTo(player, 240);
         if (!cfg.hasModel()) {
            mind.busy = true;
            queue(sergio, List.of("no tengo internet we", "diganle al admin q me ponga las keys pipipi"));
            mind.busy = false;
         } else {
            mind.busy = true;
            String system = cfg.prompt
               + (
                  cfg.allowActions && act
                     ? "\nACCIONES EN EL JUEGO (OPCIONAL):\nPuedes hacer cosas en el mundo agregando al FINAL de tu respuesta una o más etiquetas así: <<accion:argumento>>.\nÚsalas SOLO cuando un jugador te pide algo que se puede hacer con ellas (o si tú lo decides por tu cuenta y tiene sentido). Las etiquetas no se ven en el chat.\n- <<seguir:NOMBRE>> empezar a seguir a ese jugador (usa el nombre exacto; si te dicen \"sigueme\", usa el nombre de quien te habla).\n- <<dejar_de_seguir>> dejar de seguir y quedarte quieto donde estás.\n- <<quedarse>> quedarte quieto en el lugar.\n- <<libre>> volver a pasear por tu cuenta.\n- <<venir>> caminar hasta quien te habla.\n- <<ir:NOMBRE>> caminar hasta ese jugador (una vez, sin seguirlo).\n- <<mover:DIRECCION:BLOQUES>> caminar esa cantidad de bloques (máximo 32). DIRECCION: norte, sur, este, oeste, adelante, atras, izquierda, derecha (adelante/atras/izquierda/derecha son desde el punto de vista de quien te habla).\n- <<colocar:ITEM>> o <<colocar:ITEM:DIRECCION>> colocar un bloque de tu inventario al lado tuyo (por defecto adelante tuyo).\n- <<tirar:ITEM:CANTIDAD>> tirarle ítems de tu inventario a quien te habla. <<tirar:todo>> para tirar todo.\n- <<saltar>> pegar un salto.\nITEM es el id del inventario (por ejemplo minecraft:oak_planks). Solo puedes colocar o tirar lo que tienes en tu inventario; si no lo tienes, dilo y no pongas la etiqueta.\nLos jugadores te dan cosas tirándotelas o haciéndote clic derecho con el ítem en la mano.\n"
                     : ""
               )
               + voicePrompt(cfg)
               + "\n\n"
               + context(sergio, player);
            String conversation = String.join("\n", mind.history)
               + "\n\n[INSTRUCCIÓN]: "
               + (
                  instruction != null
                     ? instruction
                     : "Responde al último mensaje de " + player.getName().getString() + (voice ? ", que te habló por voz." : ".")
               );
            UUID sergioId = sergio.getUUID();
            UUID playerId = player.getUUID();
            ServerLevel level = (ServerLevel)sergio.level();
            MinecraftServer s = server;
            WORKERS.execute(() -> {
               List<String> lines = List.of();
               List<Action> actions = List.of();
               String chosenVoice = null;

               try {
                  String raw = SergioAi.reply(cfg, system, conversation);
                  if (raw != null && !raw.toUpperCase(Locale.ROOT).contains("NO_REPLY")) {
                     List<Action> all = SergioActions.parse(raw);

                     for (Action a : all) {
                        if (a.name().equals("voz") && !a.args().isEmpty()) {
                           chosenVoice = ((String)a.args().getFirst()).toLowerCase(Locale.ROOT);
                        }
                     }

                     if (act) {
                        actions = all.stream().filter(a -> !a.name().equals("voz")).toList();
                     }
                  }

                  lines = clean(SergioActions.strip(raw), cfg);
               } catch (Exception e) {
                  SergioAi.LOG.warn("Sergio no pudo responder: {}", e.toString());
               }

               SergioBrain.VoiceJob speech = !lines.isEmpty() && VOICECHAT && cfg.voiceOutput && cfg.hasVoice() ? new SergioBrain.VoiceJob() : null;
               List<String> finalLines = lines;
               List<Action> finalActions = actions;
               if (s != null) {
                  s.execute(() -> deliver(level, sergioId, playerId, finalLines, finalActions, speech));
               }

               if (speech != null) {
                  String voiceName = chosenVoice != null && VOICES.contains(chosenVoice) ? chosenVoice : null;
                  if (chosenVoice != null) {
                     SergioAi.LOG.info("Sergio: voz {}{}", chosenVoice, voiceName == null ? " (no existe en el notebook)" : "");
                  }

                  List<String> chat = lines.stream().map(SergioBrain::chatText).filter(l -> !l.isEmpty()).toList();
                  boolean voiced = false;

                  try {
                     String spoken = String.join(". ", lines.stream().map(l -> voiceText(l, cfg)).filter(l -> !l.isBlank()).toList());
                     short[] pcm = spoken.isBlank() ? null : SergioAi.speak(cfg, spoken, voiceName);
                     if (pcm != null && pcm.length > 0) {
                        voiced = true;
                        int ticks = (int)(pcm.length / 2400L) + 15;
                        speech.add(louder(pcm, cfg), () -> {
                           if (s != null) {
                              s.execute(() -> {
                                 if (level.getEntity(sergioId) instanceof SergioEntity ex) {
                                    if (!cfg.voiceOnly && !chat.isEmpty()) {
                                       queue(ex, chat);
                                    }

                                    ex.startTalking(ticks);
                                 }
                              });
                           }
                        });

                        for (String extra : speech.takeExtra()) {
                           short[] more = SergioAi.speak(cfg, extra, voiceName);
                           if (more != null && more.length != 0) {
                              int t2 = (int)(more.length / 2400L) + 15;
                              speech.add(louder(more, cfg), () -> {
                                 if (s != null) {
                                    s.execute(() -> {
                                       if (level.getEntity(sergioId) instanceof SergioEntity ex) {
                                          ex.startTalking(t2);
                                       }
                                    });
                                 }
                              });
                           } else {
                              speech.add(new short[0], () -> {
                                 if (s != null) {
                                    s.execute(() -> {
                                       if (level.getEntity(sergioId) instanceof SergioEntity ex) {
                                          say(ex, extra);
                                       }
                                    });
                                 }
                              });
                           }
                        }
                     }
                  } catch (Exception e) {
                     SergioAi.LOG.warn("Sergio: falló la voz: {}", e.toString());
                  } finally {
                     if (!voiced && !chat.isEmpty()) {
                        speech.add(new short[0], () -> {
                           if (s != null) {
                              s.execute(() -> {
                                 if (level.getEntity(sergioId) instanceof SergioEntity ex) {
                                    queue(ex, chat);
                                 }
                              });
                           }
                        });
                     }

                     speech.finish();
                  }
               }
            });
         }
      }
   }

   static short[] louder(short[] pcm, SergioConfig cfg) {
      int peak = 1;

      for (short v : pcm) {
         peak = Math.max(peak, Math.abs(v));
      }

      double gain = Math.min(8.0, 29000.0 / peak) * Math.max(0.0, cfg.voiceVolume);
      short[] out = new short[pcm.length];

      for (int i = 0; i < pcm.length; i++) {
         out[i] = (short)Math.clamp(Math.round(pcm[i] * gain), -32767, 32767);
      }

      return out;
   }

   private static void deliver(ServerLevel level, UUID sergioId, UUID playerId, List<String> lines, List<Action> actions, SergioBrain.VoiceJob voice) {
      if (!(level.getEntity(sergioId) instanceof SergioEntity sergio)) {
         if (voice != null) {
            voice.finish();
         }

         SergioBrain.Mind m = (SergioBrain.Mind)MINDS.get(sergioId);
         if (m != null) {
            m.busy = false;
         }
      } else {
         SergioBrain.Mind mind = mind(sergio);
         mind.busy = false;
         mind.lastReply = System.currentTimeMillis();
         ServerPlayer speaker = level.getServer().getPlayerList().getPlayer(playerId);
         List<String> complaints = speaker != null && !actions.isEmpty() ? SergioActions.run(sergio, speaker, actions) : List.of();
         if (!actions.isEmpty()) {
            SergioAi.LOG.info("Sergio: acciones {} -> {}", actions, complaints.isEmpty() ? "ok" : complaints);
            remember(
               sergio,
               "[SISTEMA]: hiciste "
                  + actions.stream().map(a -> a.name() + (a.args().isEmpty() ? "" : ":" + String.join(":", a.args()))).toList()
                  + (complaints.isEmpty() ? "" : " (falló: " + String.join("; ", complaints) + ")")
            );
         }

         if (!complaints.isEmpty()) {
            lines = new ArrayList(lines);
            lines.addAll(complaints);
         }

         if (lines.isEmpty()) {
            if (voice != null) {
               voice.finish();
            }
         } else {
            for (String line : lines) {
               remember(sergio, "[Sergio]: " + chatText(line));
            }

            CONVERSATION.put(playerId, System.currentTimeMillis() + SergioConfig.get().conversationSeconds * 1000L);
            List<String> now = voice != null ? complaints : lines.stream().map(SergioBrain::chatText).filter(l -> !l.isEmpty()).toList();
            if (voice != null && SergioConfig.get().voiceOnly && !complaints.isEmpty()) {
               voice.addExtra(complaints);
               now = List.of();
            }

            int talkTicks = now.isEmpty() ? 0 : queue(sergio, now);
            if (voice != null) {
               voice.setPlaying(SergioVoice.stream(sergio, voice::next));
            }

            sergio.startTalking(talkTicks);
         }
      }
   }

   private static int queue(SergioEntity sergio, List<String> lines) {
      long at = tick;

      for (int i = 0; i < lines.size(); i++) {
         if (i > 0) {
            at += 20 + Math.min(40, ((String)lines.get(i)).length());
         }

         OUTBOX.add(new SergioBrain.Line(sergio.getUUID(), (ServerLevel)sergio.level(), (String)lines.get(i), at));
      }

      int ticks = (int)(at - tick) + 30;
      sergio.startTalking(ticks);
      return ticks;
   }

   private static void say(SergioEntity sergio, String text) {
      double r = SergioConfig.get().chatRadius;
      Component message = Component.literal("<").append(Component.literal("Sergio").withStyle(ChatFormatting.GOLD)).append(Component.literal("> " + text));

      for (ServerPlayer p : ((ServerLevel)sergio.level()).players()) {
         if (p.distanceToSqr(sergio) <= r * r) {
            p.sendSystemMessage(message);
         }
      }
   }

   private static void remember(SergioEntity sergio, String line) {
      SergioBrain.Mind mind = mind(sergio);
      mind.history.addLast(line.length() > 300 ? line.substring(0, 300) : line);

      while (mind.history.size() > Math.max(4, SergioConfig.get().historyLines)) {
         mind.history.removeFirst();
      }
   }

   private static SergioBrain.Mind mind(SergioEntity sergio) {
      return (SergioBrain.Mind)MINDS.computeIfAbsent(sergio.getUUID(), k -> new SergioBrain.Mind());
   }

   static void forget(SergioEntity sergio) {
      if (sergio.isRemoved() && sergio.getRemovalReason() != null && sergio.getRemovalReason().shouldDestroy()) {
         MINDS.remove(sergio.getUUID());
      }
   }

   private static String context(SergioEntity sergio, ServerPlayer player) {
      ServerLevel level = (ServerLevel)sergio.level();
      long time = P.getOverworldClockTime(level) % 24000L;
      String moment = time < 1000L ? "amaneciendo" : (time < 12000L ? "de día" : (time < 13000L ? "atardeciendo" : "de noche"));
      List<String> near = new ArrayList();

      for (ServerPlayer p : level.players()) {
         if (p.distanceToSqr(sergio) <= SergioConfig.get().chatRadius * SergioConfig.get().chatRadius) {
            near.add(p.getName().getString());
         }
      }
      String doing = switch (sergio.order()) {
         case FOLLOW -> "siguiendo a " + sergio.followingName();
         case GOTO -> "caminando hacia un lugar";
         case STAY -> "quieto en el lugar";
         default -> "paseando por tu cuenta";
      };
      return "[DATOS DEL JUEGO]: Dimensión: "
         + level.dimension().location().getPath()
         + ". Es "
         + moment
         + (level.isRaining() ? ", está lloviendo" : "")
         + ". Jugadores cerca: "
         + String.join(", ", near)
         + ". Te está hablando: "
         + player.getName().getString()
         + ". Ahora estás "
         + doing
         + ". Miras hacia el "
         + direction(sergio.getDirection())
         + ". Tu inventario: "
         + SergioActions.inventory(sergio)
         + ".";
   }

   private static String direction(Direction d) {
      return switch (d) {
         case NORTH -> "norte";
         case SOUTH -> "sur";
         case EAST -> "este";
         case WEST -> "oeste";
         default -> d.getName();
      };
   }

   static List<String> clean(String raw, SergioConfig cfg) {
      if (raw == null) {
         return List.of();
      }

      String text = THINK.matcher(raw).replaceAll("").replace("*", "").replace("`", "").strip();
      if (!text.isEmpty() && !text.toUpperCase(Locale.ROOT).contains("NO_REPLY")) {
         List<String> lines = new ArrayList();
         int budget = cfg.maxReplyChars;

         for (String line : text.split("\\R")) {
            line = EMOTE.matcher(line).replaceAll("");
            line = LEADING_TAG.matcher(line).replaceFirst("");
            line = SELF_PREFIX.matcher(line).replaceFirst("");
            line = line.replaceAll("https?://\\S+", "").replaceAll("\\s+", " ").strip();
            if (!line.isEmpty()) {
               if (line.length() > budget) {
                  line = line.substring(0, Math.max(0, budget)).strip();
               }

               if (line.isEmpty()) {
                  break;
               }

               lines.add(line);
               budget -= line.length();
               if (lines.size() == 3 || budget <= 0) {
                  break;
               }
            }
         }

         return lines;
      } else {
         return List.of();
      }
   }

   private record Line(UUID sergio, ServerLevel level, String text, long at) {
   }

   private static final class Mind {
      final Deque<String> history = new ArrayDeque();
      boolean busy;
      long lastHit;
      long lastGift;
      long lastReply;
      SergioEntity pendingSergio;
      final LinkedHashSet<UUID> pendingSpeakers = new LinkedHashSet();
      UUID lastSpeaker;
      boolean pendingVoice;
      long firstPending;
      long lastPending;
   }

   record Spot(Object level, double x, double y, double z, long talkingUntil) {
   }

   static final class VoiceJob {
      static final int FRAME = 960;
      private static final short[] SILENCE = new short[960];
      private static final long MAX_WAIT_MS = 45000L;
      private final ConcurrentLinkedQueue<SergioBrain.VoiceJob.Frame> frames = new ConcurrentLinkedQueue();
      private final AtomicLong queued = new AtomicLong();
      private volatile boolean finished;
      private volatile long lastAudio = System.currentTimeMillis();
      private volatile Boolean playing;
      private final List<String> extra = new ArrayList();

      synchronized void addExtra(List<String> lines) {
         this.extra.addAll(lines);
      }

      synchronized List<String> takeExtra() {
         List<String> out = List.copyOf(this.extra);
         this.extra.clear();
         return out;
      }

      synchronized void setPlaying(boolean ok) {
         this.playing = ok;
         SergioBrain.VoiceJob.Frame f;
         if (!ok) {
            while ((f = (SergioBrain.VoiceJob.Frame)this.frames.poll()) != null) {
               if (f.onStart() != null) {
                  f.onStart().run();
               }
            }
         }
      }

      synchronized void add(short[] pcm, Runnable onStart) {
         if (Boolean.FALSE.equals(this.playing)) {
            if (onStart != null) {
               onStart.run();
            }
         } else if (pcm.length == 0) {
            this.frames.add(new SergioBrain.VoiceJob.Frame(SILENCE, onStart));
         } else {
            for (int i = 0; i < pcm.length; i += 960) {
               short[] f = new short[960];
               System.arraycopy(pcm, i, f, 0, Math.min(960, pcm.length - i));
               this.frames.add(new SergioBrain.VoiceJob.Frame(f, i == 0 ? onStart : null));
            }

            this.queued.addAndGet(pcm.length);
            this.lastAudio = System.currentTimeMillis();
         }
      }

      long queuedSamples() {
         return this.queued.get();
      }

      void finish() {
         this.finished = true;
      }

      short[] next() {
         SergioBrain.VoiceJob.Frame f = (SergioBrain.VoiceJob.Frame)this.frames.poll();
         if (f != null) {
            if (f.onStart() != null) {
               f.onStart().run();
            }

            return f.pcm();
         } else if (this.finished) {
            return null;
         } else {
            return System.currentTimeMillis() - this.lastAudio > 45000L ? null : SILENCE;
         }
      }

      private record Frame(short[] pcm, Runnable onStart) {
      }
   }
}
